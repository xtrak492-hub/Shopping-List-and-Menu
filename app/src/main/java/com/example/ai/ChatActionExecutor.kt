package com.example.ai

import android.util.Log
import com.example.data.DraftIngredient
import com.example.data.ListIcon
import com.example.data.ListTheme
import com.example.data.MenuEntity
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingRepository
import com.example.data.ShoppingType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private const val TAG = "ChatActionExecutor"

data class AiActionResult(
    val summaries: List<String>,
    val suggestedActiveListId: Long? = null,
    val createdOrModifiedCount: Int = 0,
    val failedSummaries: List<String> = emptyList(),
)

class ChatActionExecutor(private val repository: ShoppingRepository) {

    suspend fun buildLiveContext(activeListId: Long?): String {
        val lists = repository.getAllListsOnce()
        val itemsByList = repository.getAllItemsOnce().groupBy { it.listId }
        val menus = repository.getAllMenusOnce()
        val ingredientsByMenu = repository.getAllMenuIngredientsOnce().groupBy { it.menuId }

        val sb = StringBuilder()
        val activeName = lists.firstOrNull { it.id == activeListId }?.name
        sb.appendLine("Active shopping list: ${activeName ?: "(none yet)"}")

        sb.appendLine("Shopping lists (${lists.size}):")
        if (lists.isEmpty()) {
            sb.appendLine("  - none")
        } else {
            lists.forEach { list ->
                val listItems = itemsByList[list.id].orEmpty()
                val type = ShoppingType.fromKey(list.shoppingTypeKey).name
                val itemText = if (listItems.isEmpty()) {
                    "empty"
                } else {
                    listItems.take(50).joinToString(", ") { item ->
                        val tick = if (item.isChecked) "[ticked]" else "[todo]"
                        val price = item.cheapestStorePrice()
                            ?.let { " £${String.format(Locale.UK, "%.2f", it.second)}@${it.first.displayName}" }
                            .orEmpty()
                        "${item.name} x${item.quantity} $tick$price"
                    }
                }
                sb.appendLine("  - \"${list.name}\" [$type]: $itemText")
            }
        }

        sb.appendLine("Menus (${menus.size}):")
        if (menus.isEmpty()) {
            sb.appendLine("  - none")
        } else {
            menus.forEach { menu ->
                val ings = ingredientsByMenu[menu.id].orEmpty()
                val ingText = if (ings.isEmpty()) {
                    "no ingredients"
                } else {
                    ings.joinToString(", ") { "${it.name} x${it.quantity}" }
                }
                val note = if (menu.dishesNote.isNotBlank()) " (${menu.dishesNote})" else ""
                sb.appendLine("  - \"${menu.name}\"$note: $ingText")
            }
        }
        return sb.toString().trim()
    }

    suspend fun executeActions(
        actionsArray: JSONArray?,
        activeListId: Long?,
    ): AiActionResult {
        if (actionsArray == null || actionsArray.length() == 0) {
            return AiActionResult(emptyList())
        }

        val summaries = mutableListOf<String>()
        val failed = mutableListOf<String>()
        var currentActiveListId = activeListId
        var suggestedActiveListId: Long? = null
        var changedCount = 0

        for (i in 0 until actionsArray.length()) {
            val obj = actionsArray.optJSONObject(i) ?: continue
            val type = obj.optString("type").trim().lowercase(Locale.ROOT)
            val targetListName = obj.optString("targetList")
                .ifBlank { obj.optString("listName") }
                .trim()
            val name = obj.optString("name")
                .ifBlank { obj.optString("itemName") }
                .ifBlank { obj.optString("menuName") }
                .ifBlank { obj.optString("listName") }
                .trim()
            val shoppingType = parseShoppingType(obj.optString("shoppingType"))
            val qty = obj.optInt("quantity", 1).coerceIn(1, 99)

            Log.d(TAG, "Executing action type=$type name='$name' targetList='$targetListName' qty=$qty")

            when (type) {
                "create_list" -> {
                    val listName = name.ifBlank { targetListName }
                    if (listName.isEmpty()) {
                        failed.add("Missing list name")
                        continue
                    }
                    val existing = findListByName(listName)
                    if (existing != null) {
                        summaries.add("Using existing list \"${existing.name}\"")
                        suggestedActiveListId = existing.id
                        currentActiveListId = existing.id
                    } else {
                        val icon = if (shoppingType == ShoppingType.COSHH) ListIcon.COSHH else ListIcon.BASKET
                        val theme = if (shoppingType == ShoppingType.COSHH) ListTheme.SLATE else ListTheme.EMERALD
                        val id = repository.createList(
                            name = listName,
                            themeKey = theme.key,
                            iconKey = icon.key,
                            shoppingTypeKey = shoppingType.key,
                        )
                        suggestedActiveListId = id
                        currentActiveListId = id
                        changedCount++
                        summaries.add("Created ${shoppingType.shortLabel} list \"$listName\"")
                    }
                }

                "add_item" -> {
                    if (name.isEmpty()) {
                        failed.add("Missing item name to add")
                        continue
                    }
                    val targetList = resolveOrCreateListForAdd(
                        requestedName = targetListName,
                        activeListId = currentActiveListId,
                        shoppingType = shoppingType,
                    )
                    suggestedActiveListId = targetList.id
                    currentActiveListId = targetList.id
                    val addedLabel = addSingleItem(targetList, name, qty)
                    changedCount++
                    summaries.add("Added $addedLabel to \"${targetList.name}\"")
                }

                "add_items" -> {
                    val drafts = parseDraftItems(obj.optJSONArray("items").takeIf { it != null } ?: obj.optJSONArray("ingredients"))
                    val allDrafts = if (drafts.isNotEmpty()) drafts else if (name.isNotEmpty()) listOf(DraftIngredient(name, qty)) else emptyList()
                    if (allDrafts.isEmpty()) continue
                    val targetList = resolveOrCreateListForAdd(
                        requestedName = targetListName,
                        activeListId = currentActiveListId,
                        shoppingType = shoppingType,
                    )
                    suggestedActiveListId = targetList.id
                    currentActiveListId = targetList.id
                    val labels = allDrafts.map { addSingleItem(targetList, it.name, it.quantity) }
                    changedCount += allDrafts.size
                    summaries.add("Added ${labels.joinToString(", ")} to \"${targetList.name}\"")
                }

                "remove_item", "delete_item" -> {
                    if (name.isEmpty()) {
                        failed.add("Missing item name to remove")
                        continue
                    }
                    val match = findItemAcrossLists(
                        itemName = name,
                        preferredListName = targetListName,
                        activeListId = currentActiveListId,
                    )
                    if (match == null) {
                        failed.add("Could not find \"$name\" on any list")
                        continue
                    }
                    val (list, item) = match
                    repository.deleteItem(item)
                    suggestedActiveListId = list.id
                    changedCount++
                    summaries.add("Removed ${item.name} from \"${list.name}\"")
                }

                "tick_item", "check_item" -> {
                    if (name.isEmpty()) continue
                    val match = findItemAcrossLists(name, targetListName, currentActiveListId)
                    if (match == null) {
                        failed.add("Could not find \"$name\" to tick off")
                        continue
                    }
                    val (list, item) = match
                    if (!item.isChecked) {
                        repository.toggleChecked(item)
                        changedCount++
                    }
                    suggestedActiveListId = list.id
                    summaries.add("Ticked ${item.name} in \"${list.name}\"")
                }

                "untick_item", "uncheck_item" -> {
                    if (name.isEmpty()) continue
                    val match = findItemAcrossLists(name, targetListName, currentActiveListId)
                    if (match == null) {
                        failed.add("Could not find \"$name\" to untick")
                        continue
                    }
                    val (list, item) = match
                    if (item.isChecked) {
                        repository.toggleChecked(item)
                        changedCount++
                    }
                    suggestedActiveListId = list.id
                    summaries.add("Unticked ${item.name} in \"${list.name}\"")
                }

                "clear_checked" -> {
                    val targetList = resolveExistingList(targetListName, currentActiveListId)
                    if (targetList == null) {
                        failed.add("No shopping list found")
                        continue
                    }
                    val cleared = repository.clearChecked(targetList.id)
                    if (cleared.isNotEmpty()) {
                        changedCount += cleared.size
                        suggestedActiveListId = targetList.id
                        summaries.add("Cleared ${cleared.size} ticked item(s) from \"${targetList.name}\"")
                    } else {
                        summaries.add("No ticked items to clear in \"${targetList.name}\"")
                    }
                }

                "create_menu" -> {
                    if (name.isEmpty()) {
                        failed.add("Missing menu name")
                        continue
                    }
                    val dishesNote = obj.optString("dishesNote").trim()
                    val ingredients = parseDraftItems(obj.optJSONArray("ingredients") ?: obj.optJSONArray("items"))
                    val (_, listId) = repository.createMenuWithLinkedList(
                        name = name,
                        dishesNote = dishesNote,
                        themeKey = ListTheme.AMBER.key,
                        ingredients = ingredients,
                    )
                    suggestedActiveListId = listId
                    currentActiveListId = listId
                    changedCount++
                    val countNote = if (ingredients.isNotEmpty()) " (${ingredients.size} items)" else ""
                    summaries.add("Created menu \"$name\" + linked list$countNote")
                }

                "sync_menu_to_list" -> {
                    val menu = findMenuByName(name)
                    if (menu == null) {
                        failed.add("Could not find menu \"$name\"")
                        continue
                    }
                    val explicitList = targetListName.takeIf { it.isNotEmpty() }?.let { findListByName(it) }
                    val (listId, addedCount) = repository.syncMenuIngredientsToList(
                        menu = menu,
                        explicitTargetListId = explicitList?.id,
                    )
                    suggestedActiveListId = listId
                    changedCount += addedCount
                    val targetName = explicitList?.name ?: menu.name
                    summaries.add("Added $addedCount ingredient(s) from \"${menu.name}\" to \"$targetName\"")
                }

                "delete_menu" -> {
                    val menu = findMenuByName(name)
                    if (menu == null) {
                        failed.add("Could not find menu \"$name\"")
                        continue
                    }
                    repository.deleteMenu(menu)
                    changedCount++
                    summaries.add("Deleted menu \"${menu.name}\"")
                }

                "delete_list" -> {
                    val listName = name.ifBlank { targetListName }
                    val list = findListByName(listName)
                    if (list == null) {
                        failed.add("Could not find list \"$listName\"")
                        continue
                    }
                    repository.deleteList(list)
                    if (currentActiveListId == list.id) {
                        currentActiveListId = null
                    }
                    changedCount++
                    summaries.add("Deleted list \"${list.name}\"")
                }

                else -> {
                    Log.w(TAG, "Unknown AI action type: '$type'")
                }
            }
        }

        return AiActionResult(
            summaries = summaries,
            suggestedActiveListId = suggestedActiveListId,
            createdOrModifiedCount = changedCount,
            failedSummaries = failed,
        )
    }

    private suspend fun addSingleItem(
        targetList: ShoppingListEntity,
        itemName: String,
        qty: Int,
    ): String {
        val existingItems = repository.getItemsForListOnce(targetList.id)
        val matchingUnticked = existingItems.firstOrNull {
            !it.isChecked && namesMatch(it.name, itemName)
        }
        return if (matchingUnticked != null) {
            val newQty = (matchingUnticked.quantity + qty).coerceAtMost(99)
            repository.updateItem(matchingUnticked.copy(quantity = newQty))
            "${matchingUnticked.name} (x$newQty)"
        } else {
            val clean = itemName.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.UK) else it.toString() }
            repository.addItem(targetList.id, clean, qty)
            if (qty > 1) "$clean x$qty" else clean
        }
    }

    private fun parseShoppingType(raw: String): ShoppingType =
        if (raw.trim().equals("COSHH", ignoreCase = true)) ShoppingType.COSHH else ShoppingType.FOOD

    private fun parseDraftItems(array: JSONArray?): List<DraftIngredient> {
        if (array == null) return emptyList()
        val result = mutableListOf<DraftIngredient>()
        for (i in 0 until array.length()) {
            val itemObj: JSONObject = array.optJSONObject(i) ?: continue
            val name = itemObj.optString("name").trim()
            if (name.isEmpty()) continue
            val qty = itemObj.optInt("quantity", 1).coerceIn(1, 99)
            result.add(DraftIngredient(name = name, quantity = qty))
        }
        return result
    }

    private suspend fun findListByName(name: String): ShoppingListEntity? {
        if (name.isBlank()) return null
        val lists = repository.getAllListsOnce()
        return lists.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: lists.firstOrNull { it.name.contains(name, ignoreCase = true) || name.contains(it.name, ignoreCase = true) }
    }

    private suspend fun findMenuByName(name: String): MenuEntity? {
        if (name.isBlank()) return null
        val menus = repository.getAllMenusOnce()
        return menus.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: menus.firstOrNull { it.name.contains(name, ignoreCase = true) || name.contains(it.name, ignoreCase = true) }
    }

    private suspend fun resolveExistingList(requestedName: String, activeListId: Long?): ShoppingListEntity? {
        if (requestedName.isNotEmpty()) {
            findListByName(requestedName)?.let { return it }
        }
        val lists = repository.getAllListsOnce()
        return lists.firstOrNull { it.id == activeListId } ?: lists.firstOrNull()
    }

    private suspend fun resolveOrCreateListForAdd(
        requestedName: String,
        activeListId: Long?,
        shoppingType: ShoppingType,
    ): ShoppingListEntity {
        if (requestedName.isNotEmpty()) {
            findListByName(requestedName)?.let { return it }
            val icon = if (shoppingType == ShoppingType.COSHH) ListIcon.COSHH else ListIcon.BASKET
            val theme = if (shoppingType == ShoppingType.COSHH) ListTheme.SLATE else ListTheme.EMERALD
            val id = repository.createList(
                name = requestedName,
                themeKey = theme.key,
                iconKey = icon.key,
                shoppingTypeKey = shoppingType.key,
            )
            return ShoppingListEntity(
                id = id,
                name = requestedName,
                themeKey = theme.key,
                iconKey = icon.key,
                shoppingTypeKey = shoppingType.key,
            )
        }
        val lists = repository.getAllListsOnce()
        lists.firstOrNull { it.id == activeListId }?.let { return it }
        lists.firstOrNull { ShoppingType.fromKey(it.shoppingTypeKey) == shoppingType }?.let { return it }
        if (lists.isNotEmpty()) return lists.first()

        val defaultName = if (shoppingType == ShoppingType.COSHH) "COSHH List" else "Shopping List"
        val icon = if (shoppingType == ShoppingType.COSHH) ListIcon.COSHH else ListIcon.BASKET
        val theme = if (shoppingType == ShoppingType.COSHH) ListTheme.SLATE else ListTheme.EMERALD
        val id = repository.createList(
            name = defaultName,
            themeKey = theme.key,
            iconKey = icon.key,
            shoppingTypeKey = shoppingType.key,
        )
        return ShoppingListEntity(
            id = id,
            name = defaultName,
            themeKey = theme.key,
            iconKey = icon.key,
            shoppingTypeKey = shoppingType.key,
        )
    }

    /**
     * Searches preferred list first, then active list, then ALL remaining lists so
     * "remove milk" works even if the user didn't name which list milk is on.
     */
    private suspend fun findItemAcrossLists(
        itemName: String,
        preferredListName: String,
        activeListId: Long?,
    ): Pair<ShoppingListEntity, ShoppingItemEntity>? {
        val allLists = repository.getAllListsOnce()
        if (allLists.isEmpty()) return null

        val orderedLists = buildList {
            if (preferredListName.isNotEmpty()) {
                findListByName(preferredListName)?.let { add(it) }
            }
            allLists.firstOrNull { it.id == activeListId }?.let { if (it !in this) add(it) }
            allLists.forEach { if (it !in this) add(it) }
        }

        // Pass 1: exact / plural-stem match
        for (list in orderedLists) {
            val items = repository.getItemsForListOnce(list.id)
            items.firstOrNull { namesMatch(it.name, itemName) }?.let { return list to it }
        }
        // Pass 2: substring match
        for (list in orderedLists) {
            val items = repository.getItemsForListOnce(list.id)
            items.firstOrNull {
                it.name.contains(itemName, ignoreCase = true) ||
                    itemName.contains(it.name, ignoreCase = true)
            }?.let { return list to it }
        }
        return null
    }

    private fun namesMatch(a: String, b: String): Boolean {
        val na = normalize(a)
        val nb = normalize(b)
        return na == nb || singularize(na) == singularize(nb)
    }

    private fun normalize(s: String): String =
        s.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")

    private fun singularize(s: String): String = when {
        s.length > 3 && s.endsWith("oes") -> s.dropLast(2)
        s.length > 3 && s.endsWith("ies") -> s.dropLast(3) + "y"
        s.length > 2 && s.endsWith("s") && !s.endsWith("ss") -> s.dropLast(1)
        else -> s
    }
}
