package com.example.ai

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

data class AiActionResult(
    val summaries: List<String>,
    val suggestedActiveListId: Long? = null,
)

class ChatActionExecutor(private val repository: ShoppingRepository) {

    suspend fun buildLiveContext(activeListId: Long?): String {
        val lists = repository.getAllListsOnce()
        val itemsByList = repository.getAllItemsOnce().groupBy { it.listId }
        val menus = repository.getAllMenusOnce()
        val ingredientsByMenu = repository.getAllMenuIngredientsOnce().groupBy { it.menuId }

        val sb = StringBuilder()
        val activeName = lists.firstOrNull { it.id == activeListId }?.name
        sb.appendLine("Active shopping list: ${activeName ?: "(none selected)"}")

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
                    listItems.take(40).joinToString(", ") { item ->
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
        var currentActiveListId = activeListId
        var suggestedActiveListId: Long? = null

        for (i in 0 until actionsArray.length()) {
            val obj = actionsArray.optJSONObject(i) ?: continue
            val type = obj.optString("type").trim().lowercase(Locale.ROOT)
            when (type) {
                "create_list" -> {
                    val name = obj.optString("listName").trim()
                    if (name.isEmpty()) continue
                    val shoppingType = parseShoppingType(obj.optString("shoppingType"))
                    val existing = findListByName(name)
                    if (existing != null) {
                        summaries.add("List \"${existing.name}\" already exists")
                        if (suggestedActiveListId == null) {
                            suggestedActiveListId = existing.id
                            currentActiveListId = existing.id
                        }
                    } else {
                        val icon = if (shoppingType == ShoppingType.COSHH) ListIcon.COSHH else ListIcon.BASKET
                        val theme = if (shoppingType == ShoppingType.COSHH) ListTheme.SLATE else ListTheme.EMERALD
                        val id = repository.createList(
                            name = name,
                            themeKey = theme.key,
                            iconKey = icon.key,
                            shoppingTypeKey = shoppingType.key,
                        )
                        suggestedActiveListId = id
                        currentActiveListId = id
                        summaries.add("Created ${shoppingType.shortLabel} list \"$name\"")
                    }
                }

                "add_items" -> {
                    val items = parseDraftItems(obj.optJSONArray("items"))
                    if (items.isEmpty()) continue
                    val shoppingType = parseShoppingType(obj.optString("shoppingType"))
                    val requestedListName = obj.optString("listName").trim()
                    val targetList = resolveOrCreateListForAdd(
                        requestedName = requestedListName,
                        activeListId = currentActiveListId,
                        shoppingType = shoppingType,
                    )
                    if (currentActiveListId == null || suggestedActiveListId == null) {
                        suggestedActiveListId = targetList.id
                        currentActiveListId = targetList.id
                    }

                    val existingItems = repository.getItemsForListOnce(targetList.id)
                    val addedLabels = mutableListOf<String>()
                    items.forEach { draft ->
                        val matchingUnticked = existingItems.firstOrNull {
                            !it.isChecked && it.name.equals(draft.name, ignoreCase = true)
                        }
                        if (matchingUnticked != null) {
                            val newQty = (matchingUnticked.quantity + draft.quantity).coerceAtMost(99)
                            repository.updateItem(matchingUnticked.copy(quantity = newQty))
                            addedLabels.add("${draft.name} (x$newQty)")
                        } else {
                            repository.addItem(targetList.id, draft.name, draft.quantity)
                            addedLabels.add(
                                if (draft.quantity > 1) "${draft.name} x${draft.quantity}" else draft.name,
                            )
                        }
                    }
                    summaries.add("Added ${addedLabels.joinToString(", ")} to \"${targetList.name}\"")
                }

                "toggle_item" -> {
                    val itemName = obj.optString("itemName").trim()
                    if (itemName.isEmpty()) continue
                    val checked = obj.optBoolean("checked", true)
                    val targetList = resolveExistingList(obj.optString("listName").trim(), currentActiveListId)
                        ?: continue
                    val item = findItemByName(targetList.id, itemName) ?: continue
                    if (item.isChecked != checked) {
                        repository.toggleChecked(item)
                    }
                    val verb = if (checked) "Ticked" else "Unticked"
                    summaries.add("$verb ${item.name} in \"${targetList.name}\"")
                }

                "remove_item" -> {
                    val itemName = obj.optString("itemName").trim()
                    if (itemName.isEmpty()) continue
                    val targetList = resolveExistingList(obj.optString("listName").trim(), currentActiveListId)
                        ?: continue
                    val item = findItemByName(targetList.id, itemName) ?: continue
                    repository.deleteItem(item)
                    summaries.add("Removed ${item.name} from \"${targetList.name}\"")
                }

                "clear_checked" -> {
                    val targetList = resolveExistingList(obj.optString("listName").trim(), currentActiveListId)
                        ?: continue
                    val cleared = repository.clearChecked(targetList.id)
                    if (cleared.isNotEmpty()) {
                        summaries.add("Cleared ${cleared.size} ticked item(s) from \"${targetList.name}\"")
                    }
                }

                "create_menu" -> {
                    val menuName = obj.optString("menuName").trim()
                    if (menuName.isEmpty()) continue
                    val dishesNote = obj.optString("dishesNote").trim()
                    val ingredients = parseDraftItems(obj.optJSONArray("items"))
                    val (_, listId) = repository.createMenuWithLinkedList(
                        name = menuName,
                        dishesNote = dishesNote,
                        themeKey = ListTheme.AMBER.key,
                        ingredients = ingredients,
                    )
                    suggestedActiveListId = listId
                    currentActiveListId = listId
                    val countNote = if (ingredients.isNotEmpty()) " (${ingredients.size} items)" else ""
                    summaries.add("Created menu \"$menuName\" + linked list$countNote")
                }

                "sync_menu_to_list" -> {
                    val menuName = obj.optString("menuName").trim()
                    val menu = findMenuByName(menuName) ?: continue
                    val explicitList = obj.optString("listName").trim().takeIf { it.isNotEmpty() }
                        ?.let { findListByName(it) }
                    val (listId, addedCount) = repository.syncMenuIngredientsToList(
                        menu = menu,
                        explicitTargetListId = explicitList?.id,
                    )
                    suggestedActiveListId = listId
                    val targetName = explicitList?.name ?: menu.name
                    summaries.add("Added $addedCount ingredient(s) from \"${menu.name}\" to \"$targetName\"")
                }

                "delete_menu" -> {
                    val menu = findMenuByName(obj.optString("menuName").trim()) ?: continue
                    repository.deleteMenu(menu)
                    summaries.add("Deleted menu \"${menu.name}\"")
                }

                "delete_list" -> {
                    val list = findListByName(obj.optString("listName").trim()) ?: continue
                    repository.deleteList(list)
                    if (currentActiveListId == list.id) {
                        currentActiveListId = null
                    }
                    summaries.add("Deleted list \"${list.name}\"")
                }
            }
        }

        return AiActionResult(
            summaries = summaries,
            suggestedActiveListId = suggestedActiveListId,
        )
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
        val matchingActive = lists.firstOrNull { it.id == activeListId }
        if (matchingActive != null) return matchingActive
        val matchingType = lists.firstOrNull { ShoppingType.fromKey(it.shoppingTypeKey) == shoppingType }
        if (matchingType != null) return matchingType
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

    private suspend fun findItemByName(listId: Long, itemName: String): ShoppingItemEntity? {
        val items = repository.getItemsForListOnce(listId)
        return items.firstOrNull { it.name.equals(itemName, ignoreCase = true) }
            ?: items.firstOrNull { it.name.contains(itemName, ignoreCase = true) || itemName.contains(it.name, ignoreCase = true) }
    }
}
