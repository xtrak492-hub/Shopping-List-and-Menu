package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ShoppingRepository(private val dao: ShoppingDao) {

    val allLists: Flow<List<ShoppingListEntity>> = dao.observeAllLists()
    val allItems: Flow<List<ShoppingItemEntity>> = dao.observeAllItems()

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

    fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>> = dao.observeItemsForList(listId)

    suspend fun ensureSeeded() {
        if (dao.getListCount() > 0) return
        val now = System.currentTimeMillis()

        val weeklyId = dao.insertList(
            ShoppingListEntity(
                name = "Weekly Market",
                themeKey = ListTheme.EMERALD.key,
                iconKey = ListIcon.BASKET.key,
                createdAt = now,
                updatedAt = now,
            ),
        )

        dao.insertItems(
            listOf(
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Honeycrisp Apples",
                    categoryKey = ShoppingCategory.PRODUCE.key,
                    quantity = 6,
                    unit = "pcs",
                    note = "crisp & sweet",
                    createdAt = now - 9000,
                    updatedAt = now - 9000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Avocados",
                    categoryKey = ShoppingCategory.PRODUCE.key,
                    quantity = 3,
                    unit = "pcs",
                    note = "slightly soft",
                    createdAt = now - 8500,
                    updatedAt = now - 8500,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Greek Yogurt",
                    categoryKey = ShoppingCategory.DAIRY.key,
                    quantity = 1,
                    unit = "pcs",
                    note = "plain whole milk",
                    createdAt = now - 8000,
                    updatedAt = now - 8000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Sourdough Loaf",
                    categoryKey = ShoppingCategory.BAKERY.key,
                    quantity = 1,
                    unit = "pcs",
                    note = "sliced thick",
                    createdAt = now - 7500,
                    updatedAt = now - 7500,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Atlantic Salmon",
                    categoryKey = ShoppingCategory.MEAT_FISH.key,
                    quantity = 2,
                    unit = "pcs",
                    note = "skin-on fillets",
                    createdAt = now - 7000,
                    updatedAt = now - 7000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Extra Virgin Olive Oil",
                    categoryKey = ShoppingCategory.PANTRY.key,
                    quantity = 1,
                    unit = "bottle",
                    note = "cold-pressed",
                    createdAt = now - 6500,
                    updatedAt = now - 6500,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Oat Cold Brew",
                    categoryKey = ShoppingCategory.BEVERAGES.key,
                    quantity = 2,
                    unit = "bottle",
                    createdAt = now - 6000,
                    updatedAt = now - 6000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Sea Salt Almonds",
                    categoryKey = ShoppingCategory.SNACKS.key,
                    quantity = 1,
                    unit = "bag",
                    createdAt = now - 5500,
                    updatedAt = now - 5500,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Frozen Wild Berries",
                    categoryKey = ShoppingCategory.FROZEN.key,
                    quantity = 1,
                    unit = "bag",
                    isChecked = true,
                    createdAt = now - 5000,
                    updatedAt = now - 5000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Baby Spinach",
                    categoryKey = ShoppingCategory.PRODUCE.key,
                    quantity = 1,
                    unit = "bag",
                    isChecked = true,
                    createdAt = now - 4500,
                    updatedAt = now - 4500,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Dish Soap",
                    categoryKey = ShoppingCategory.HOUSEHOLD.key,
                    quantity = 1,
                    unit = "bottle",
                    note = "lemon scent",
                    createdAt = now - 4000,
                    updatedAt = now - 4000,
                ),
                ShoppingItemEntity(
                    listId = weeklyId,
                    name = "Lip Balm",
                    categoryKey = ShoppingCategory.CARE.key,
                    quantity = 2,
                    unit = "pcs",
                    createdAt = now - 3500,
                    updatedAt = now - 3500,
                ),
            ),
        )

        val brunchId = dao.insertList(
            ShoppingListEntity(
                name = "Sunday Brunch",
                themeKey = ListTheme.AMBER.key,
                iconKey = ListIcon.DINING.key,
                createdAt = now - 10_000,
                updatedAt = now - 10_000,
            ),
        )

        dao.insertItems(
            listOf(
                ShoppingItemEntity(
                    listId = brunchId,
                    name = "Pasture Eggs",
                    categoryKey = ShoppingCategory.DAIRY.key,
                    quantity = 1,
                    unit = "box",
                    createdAt = now - 10_000,
                    updatedAt = now - 10_000,
                ),
                ShoppingItemEntity(
                    listId = brunchId,
                    name = "Butter Croissants",
                    categoryKey = ShoppingCategory.BAKERY.key,
                    quantity = 4,
                    unit = "pcs",
                    createdAt = now - 9_500,
                    updatedAt = now - 9_500,
                ),
                ShoppingItemEntity(
                    listId = brunchId,
                    name = "Fresh Strawberries",
                    categoryKey = ShoppingCategory.PRODUCE.key,
                    quantity = 2,
                    unit = "pack",
                    createdAt = now - 9_000,
                    updatedAt = now - 9_000,
                ),
                ShoppingItemEntity(
                    listId = brunchId,
                    name = "Orange Juice",
                    categoryKey = ShoppingCategory.BEVERAGES.key,
                    quantity = 1,
                    unit = "bottle",
                    note = "fresh squeezed",
                    isChecked = true,
                    createdAt = now - 8_500,
                    updatedAt = now - 8_500,
                ),
            ),
        )
    }

    suspend fun createList(name: String, themeKey: String, iconKey: String): Long {
        val now = System.currentTimeMillis()
        return dao.insertList(
            ShoppingListEntity(
                name = name.trim(),
                themeKey = themeKey,
                iconKey = iconKey,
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

    suspend fun addMealKit(listId: Long, kit: MealKit): Int {
        val now = System.currentTimeMillis()
        val existingNames = dao.getItemsForListOnce(listId)
            .filter { !it.isChecked }
            .map { it.name.lowercase() }
            .toSet()
        val newItems = kit.items
            .filter { it.name.lowercase() !in existingNames }
            .mapIndexed { index, preset ->
                ShoppingItemEntity(
                    listId = listId,
                    name = preset.name,
                    categoryKey = preset.category.key,
                    quantity = preset.quantity,
                    unit = preset.unit,
                    createdAt = now + index,
                    updatedAt = now + index,
                )
            }
        if (newItems.isNotEmpty()) {
            dao.insertItems(newItems)
            dao.touchList(listId, now)
        }
        return newItems.size
    }
}
