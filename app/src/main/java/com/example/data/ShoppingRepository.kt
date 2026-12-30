package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DraftIngredient(
    val name: String,
    val category: ShoppingCategory = ShoppingCategory.PRODUCE,
    val quantity: Int = 1,
    val unit: String = "pcs",
)

class ShoppingRepository(private val dao: ShoppingDao) {

    val allLists: Flow<List<ShoppingListEntity>> = dao.observeAllLists()
    val allItems: Flow<List<ShoppingItemEntity>> = dao.observeAllItems()
    val allMenus: Flow<List<MenuEntity>> = dao.observeAllMenus()
    val allMenuIngredients: Flow<List<MenuIngredientEntity>> = dao.observeAllMenuIngredients()

    val listSummaries: Flow<List<ShoppingListSummary>> = combine(allLists, allItems) { lists, items ->
        val grouped = items.groupBy { it.listId }
        lists.map { list ->
            val listItems = grouped[list.id].orEmpty()
            val checkedCount = listItems.count { it.isChecked }
            val distinctCategories = listItems
                .filter { !it.isChecked }
                .ifEmpty { listItems }
                .map { it.categoryKey }
                .distinct()
                .take(5)
            ShoppingListSummary(
                list = list,
                totalCount = listItems.size,
                checkedCount = checkedCount,
                categoryKeys = distinctCategories,
            )
        }
    }

    val menusWithIngredients: Flow<List<MenuWithIngredients>> = combine(
        allMenus,
        allMenuIngredients,
        allLists,
    ) { menus, ingredients, lists ->
        val ingMap = ingredients.groupBy { it.menuId }
        val listMap = lists.associateBy { it.id }
        menus.map { menu ->
            MenuWithIngredients(
                menu = menu,
                ingredients = ingMap[menu.id].orEmpty(),
                linkedListName = menu.linkedListId?.let { listMap[it]?.name },
            )
        }
    }

    fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>> = dao.observeItemsForList(listId)

    suspend fun ensureSeeded() {
        if (dao.getListCount() > 0) return
        val now = System.currentTimeMillis()

        // 1. Starter UK Day's Menu automatically paired with a Food Shopping List of the exact same name
        val (_, mondayListId) = createMenuWithLinkedList(
            name = "Monday Menu",
            dishesNote = "Shepherd's Pie · Leek & Potato Soup · Apple Crumble",
            themeKey = ListTheme.EMERALD.key,
            ingredients = listOf(
                DraftIngredient("Lamb Mince", ShoppingCategory.MEAT_FISH, 1, "kg"),
                DraftIngredient("Maris Piper Potatoes", ShoppingCategory.PRODUCE, 2, "kg"),
                DraftIngredient("Carrots", ShoppingCategory.PRODUCE, 1, "kg"),
                DraftIngredient("Onions", ShoppingCategory.PRODUCE, 1, "kg"),
                DraftIngredient("Leeks", ShoppingCategory.PRODUCE, 3, "pcs"),
                DraftIngredient("Garden Peas", ShoppingCategory.FROZEN, 1, "bag"),
                DraftIngredient("Bramley Apples", ShoppingCategory.PRODUCE, 6, "pcs"),
                DraftIngredient("Unsalted Butter", ShoppingCategory.DAIRY, 1, "pack"),
                DraftIngredient("Plain Flour", ShoppingCategory.PANTRY, 1, "bag"),
                DraftIngredient("Double Cream", ShoppingCategory.DAIRY, 1, "tub"),
                DraftIngredient("Sourdough Loaf", ShoppingCategory.BAKERY, 1, "pcs"),
            ),
        )

        // Keep seeded list clearly ordered after COSHH so Monday Menu opens first
        val coshhId = dao.insertList(
            ShoppingListEntity(
                name = "Weekly COSHH Order",
                themeKey = ListTheme.SLATE.key,
                iconKey = ListIcon.COSHH.key,
                shoppingTypeKey = ShoppingType.COSHH.key,
                createdAt = now - 5_000,
                updatedAt = now - 5_000,
            ),
        )

        dao.insertItems(
            listOf(
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Food-Safe Sanitiser",
                    categoryKey = ShoppingCategory.SANITISER.key,
                    quantity = 2,
                    unit = "bottle",
                    note = "BS EN 1276",
                    createdAt = now - 5_000,
                    updatedAt = now - 5_000,
                ),
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Blue Centrefeed Roll",
                    categoryKey = ShoppingCategory.PAPER_GOODS.key,
                    quantity = 6,
                    unit = "pcs",
                    createdAt = now - 4_800,
                    updatedAt = now - 4_800,
                ),
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Washing-Up Liquid",
                    categoryKey = ShoppingCategory.DISHWASH.key,
                    quantity = 2,
                    unit = "bottle",
                    note = "5L refill",
                    createdAt = now - 4_600,
                    updatedAt = now - 4_600,
                ),
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Nitrile Gloves (M)",
                    categoryKey = ShoppingCategory.PPE.key,
                    quantity = 1,
                    unit = "box",
                    note = "powder-free",
                    createdAt = now - 4_400,
                    updatedAt = now - 4_400,
                ),
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Black Bin Liners",
                    categoryKey = ShoppingCategory.WASTE.key,
                    quantity = 2,
                    unit = "pack",
                    note = "heavy duty",
                    isChecked = true,
                    createdAt = now - 4_200,
                    updatedAt = now - 4_200,
                ),
                ShoppingItemEntity(
                    listId = coshhId,
                    name = "Dishwasher Rinse Aid",
                    categoryKey = ShoppingCategory.DISHWASH.key,
                    quantity = 1,
                    unit = "bottle",
                    createdAt = now - 4_000,
                    updatedAt = now - 4_000,
                ),
            ),
        )

        // Ensure Monday Menu list stays most recent on first launch
        dao.touchList(mondayListId, now + 100)
    }

    /**
     * Always creates a matching Food Shopping List with the exact same name as the Day's Menu
     * and adds all the menu's ingredients into that shopping list.
     */
    suspend fun createMenuWithLinkedList(
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ): Pair<Long, Long> {
        val cleanName = name.trim()
        val now = System.currentTimeMillis()

        // 1. Insert the Menu first (linkedListId updated right after list creation)
        val menuId = dao.insertMenu(
            MenuEntity(
                name = cleanName,
                dishesNote = dishesNote.trim(),
                themeKey = themeKey,
                linkedListId = null,
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 2. Automatically create a Shopping List with the SAME name as the Day's Menu
        val listId = dao.insertList(
            ShoppingListEntity(
                name = cleanName,
                themeKey = themeKey,
                iconKey = ListIcon.DINING.key,
                shoppingTypeKey = ShoppingType.FOOD.key,
                linkedMenuId = menuId,
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 3. Link menu -> shopping list
        dao.updateMenu(
            MenuEntity(
                id = menuId,
                name = cleanName,
                dishesNote = dishesNote.trim(),
                themeKey = themeKey,
                linkedListId = listId,
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 4. Save ingredients on the menu & add them straight into the matching shopping list
        if (ingredients.isNotEmpty()) {
            dao.insertMenuIngredients(
                ingredients.map { ing ->
                    MenuIngredientEntity(
                        menuId = menuId,
                        name = ing.name.trim(),
                        categoryKey = ing.category.key,
                        quantity = ing.quantity.coerceAtLeast(1),
                        unit = ing.unit,
                    )
                },
            )
            dao.insertItems(
                ingredients.mapIndexed { index, ing ->
                    ShoppingItemEntity(
                        listId = listId,
                        name = ing.name.trim(),
                        categoryKey = ing.category.key,
                        quantity = ing.quantity.coerceAtLeast(1),
                        unit = ing.unit,
                        note = cleanName,
                        createdAt = now + index,
                        updatedAt = now + index,
                    )
                },
            )
        }

        return menuId to listId
    }

    suspend fun updateMenu(
        original: MenuEntity,
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ) {
        val cleanName = name.trim()
        val now = System.currentTimeMillis()
        dao.updateMenu(
            original.copy(
                name = cleanName,
                dishesNote = dishesNote.trim(),
                themeKey = themeKey,
                updatedAt = now,
            ),
        )
        dao.deleteIngredientsForMenu(original.id)
        if (ingredients.isNotEmpty()) {
            dao.insertMenuIngredients(
                ingredients.map { ing ->
                    MenuIngredientEntity(
                        menuId = original.id,
                        name = ing.name.trim(),
                        categoryKey = ing.category.key,
                        quantity = ing.quantity.coerceAtLeast(1),
                        unit = ing.unit,
                    )
                },
            )
        }
        // Keep the linked shopping list name & colour in sync with the Day's Menu
        original.linkedListId?.let { linkedId ->
            dao.getListById(linkedId)?.let { linkedList ->
                dao.updateList(
                    linkedList.copy(
                        name = cleanName,
                        themeKey = themeKey,
                        updatedAt = now,
                    ),
                )
            }
        }
    }

    suspend fun deleteMenu(menu: MenuEntity) {
        dao.deleteMenu(menu)
    }

    /**
     * Sends all ingredients from a Menu into either its linked shopping list (creating one if missing/deleted)
     * or a user-chosen target list. Skips exact duplicates already waiting on the list.
     */
    suspend fun syncMenuIngredientsToList(
        menu: MenuEntity,
        explicitTargetListId: Long? = null,
    ): Pair<Long, Int> {
        val now = System.currentTimeMillis()
        val existingLinked = menu.linkedListId?.let { dao.getListById(it) }
        val targetListId = when {
            explicitTargetListId != null -> explicitTargetListId
            existingLinked != null -> existingLinked.id
            else -> {
                val createdId = dao.insertList(
                    ShoppingListEntity(
                        name = menu.name,
                        themeKey = menu.themeKey,
                        iconKey = ListIcon.DINING.key,
                        shoppingTypeKey = ShoppingType.FOOD.key,
                        linkedMenuId = menu.id,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                dao.updateMenu(menu.copy(linkedListId = createdId, updatedAt = now))
                createdId
            }
        }

        val ingredients = dao.getIngredientsForMenuOnce(menu.id)
        val existingNames = dao.getItemsForListOnce(targetListId)
            .filter { !it.isChecked }
            .map { it.name.lowercase() }
            .toSet()

        val toInsert = ingredients
            .filter { it.name.lowercase() !in existingNames }
            .mapIndexed { index, ing ->
                ShoppingItemEntity(
                    listId = targetListId,
                    name = ing.name,
                    categoryKey = ing.categoryKey,
                    quantity = ing.quantity,
                    unit = ing.unit,
                    note = menu.name,
                    createdAt = now + index,
                    updatedAt = now + index,
                )
            }

        if (toInsert.isNotEmpty()) {
            dao.insertItems(toInsert)
            dao.touchList(targetListId, now)
        }
        return targetListId to toInsert.size
    }

    suspend fun createList(
        name: String,
        themeKey: String,
        iconKey: String,
        shoppingTypeKey: String = ShoppingType.FOOD.key,
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertList(
            ShoppingListEntity(
                name = name.trim(),
                themeKey = themeKey,
                iconKey = iconKey,
                shoppingTypeKey = shoppingTypeKey,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun updateList(list: ShoppingListEntity) {
        dao.updateList(list.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteList(list: ShoppingListEntity) {
        dao.deleteList(list)
    }

    suspend fun duplicateList(source: ShoppingListEntity): Long {
        val now = System.currentTimeMillis()
        val newListId = dao.insertList(
            ShoppingListEntity(
                name = "${source.name} Copy",
                themeKey = source.themeKey,
                iconKey = source.iconKey,
                shoppingTypeKey = source.shoppingTypeKey,
                linkedMenuId = null,
                createdAt = now,
                updatedAt = now,
            ),
        )
        val sourceItems = dao.getItemsForListOnce(source.id)
        if (sourceItems.isNotEmpty()) {
            dao.insertItems(
                sourceItems.map { item ->
                    item.copy(
                        id = 0,
                        listId = newListId,
                        isChecked = false,
                        createdAt = now,
                        updatedAt = now,
                    )
                },
            )
        }
        return newListId
    }

    suspend fun addItem(
        listId: Long,
        name: String,
        categoryKey: String,
        quantity: Int,
        unit: String,
        note: String,
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertItem(
            ShoppingItemEntity(
                listId = listId,
                name = name.trim(),
                categoryKey = categoryKey,
                quantity = quantity.coerceAtLeast(1),
                unit = unit,
                note = note.trim(),
                createdAt = now,
                updatedAt = now,
            ),
        )
        dao.touchList(listId, now)
        return id
    }

    suspend fun restoreItem(item: ShoppingItemEntity) {
        dao.insertItem(item)
        dao.touchList(item.listId)
    }

    suspend fun restoreItems(items: List<ShoppingItemEntity>) {
        if (items.isEmpty()) return
        dao.insertItems(items)
        dao.touchList(items.first().listId)
    }

    suspend fun updateItem(item: ShoppingItemEntity) {
        val now = System.currentTimeMillis()
        dao.updateItem(item.copy(updatedAt = now))
        dao.touchList(item.listId, now)
    }

    suspend fun deleteItem(item: ShoppingItemEntity) {
        dao.deleteItem(item)
        dao.touchList(item.listId)
    }

    suspend fun toggleChecked(item: ShoppingItemEntity) {
        val now = System.currentTimeMillis()
        dao.setItemChecked(item.id, !item.isChecked, now)
        dao.touchList(item.listId, now)
    }

    suspend fun adjustQuantity(item: ShoppingItemEntity, delta: Int) {
        val newQty = (item.quantity + delta).coerceIn(1, 99)
        if (newQty == item.quantity) return
        val now = System.currentTimeMillis()
        dao.setItemQuantity(item.id, newQty, now)
        dao.touchList(item.listId, now)
    }

    suspend fun clearChecked(listId: Long): List<ShoppingItemEntity> {
        val checked = dao.getItemsForListOnce(listId).filter { it.isChecked }
        dao.clearCheckedItems(listId)
        dao.touchList(listId)
        return checked
    }

    suspend fun uncheckAll(listId: Long) {
        val now = System.currentTimeMillis()
        dao.uncheckAllItems(listId, now)
        dao.touchList(listId, now)
    }
}
