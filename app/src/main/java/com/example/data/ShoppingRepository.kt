package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DraftIngredient(
    val name: String,
    val quantity: Int = 1,
)

class ShoppingRepository(private val dao: ShoppingDao) : ShoppingDataSource {

    val allLists: Flow<List<ShoppingListEntity>> = dao.observeAllLists()
    val allItems: Flow<List<ShoppingItemEntity>> = dao.observeAllItems()
    val allMenus: Flow<List<MenuEntity>> = dao.observeAllMenus()
    val allMenuIngredients: Flow<List<MenuIngredientEntity>> = dao.observeAllMenuIngredients()

    override val listSummaries: Flow<List<ShoppingListSummary>> = combine(allLists, allItems) { lists, items ->
        val grouped = items.groupBy { it.listId }
        lists.map { list ->
            val listItems = grouped[list.id].orEmpty()
            val checkedCount = listItems.count { it.isChecked }
            val bestTotal = listItems
                .filter { !it.isChecked }
                .sumOf { item ->
                    val unitPrice = item.cheapestStorePrice()?.second ?: 0.0
                    unitPrice * item.quantity
                }
            ShoppingListSummary(
                list = list,
                totalCount = listItems.size,
                checkedCount = checkedCount,
                estimatedBestTotal = bestTotal,
            )
        }
    }

    override val menusWithIngredients: Flow<List<MenuWithIngredients>> = combine(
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

    override fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>> = dao.observeItemsForList(listId)

    override suspend fun createMenuWithLinkedList(
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ): Pair<Long, Long> {
        val cleanName = name.trim()
        val now = System.currentTimeMillis()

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

        if (ingredients.isNotEmpty()) {
            dao.insertMenuIngredients(
                ingredients.map { ing ->
                    MenuIngredientEntity(
                        menuId = menuId,
                        name = ing.name.trim(),
                        quantity = ing.quantity.coerceAtLeast(1),
                    )
                },
            )
            dao.insertItems(
                ingredients.mapIndexed { index, ing ->
                    ShoppingItemEntity(
                        listId = listId,
                        name = ing.name.trim(),
                        quantity = ing.quantity.coerceAtLeast(1),
                        createdAt = now + index,
                        updatedAt = now + index,
                    )
                },
            )
        }

        return menuId to listId
    }

    override suspend fun updateMenu(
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
                        quantity = ing.quantity.coerceAtLeast(1),
                    )
                },
            )
        }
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

    override suspend fun deleteMenu(menu: MenuEntity) {
        dao.deleteMenu(menu)
    }

    override suspend fun syncMenuIngredientsToList(
        menu: MenuEntity,
        explicitTargetListId: Long?,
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
                    quantity = ing.quantity,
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

    override suspend fun createList(
        name: String,
        themeKey: String,
        iconKey: String,
        shoppingTypeKey: String,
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

    override suspend fun updateList(list: ShoppingListEntity) {
        dao.updateList(list.copy(updatedAt = System.currentTimeMillis()))
    }

    override suspend fun deleteList(list: ShoppingListEntity) {
        dao.deleteList(list)
    }

    override suspend fun duplicateList(source: ShoppingListEntity): Long {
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

    override suspend fun addItem(
        listId: Long,
        name: String,
        quantity: Int,
    ): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertItem(
            ShoppingItemEntity(
                listId = listId,
                name = name.trim(),
                quantity = quantity.coerceAtLeast(1),
                createdAt = now,
                updatedAt = now,
            ),
        )
        dao.touchList(listId, now)
        return id
    }

    override suspend fun restoreItem(item: ShoppingItemEntity) {
        dao.insertItem(item)
        dao.touchList(item.listId)
    }

    override suspend fun restoreItems(items: List<ShoppingItemEntity>) {
        if (items.isEmpty()) return
        dao.insertItems(items)
        dao.touchList(items.first().listId)
    }

    override suspend fun updateItem(item: ShoppingItemEntity) {
        val now = System.currentTimeMillis()
        dao.updateItem(item.copy(updatedAt = now))
        dao.touchList(item.listId, now)
    }

    override suspend fun updateItemPrices(
        item: ShoppingItemEntity,
        tesco: Double?,
        asda: Double?,
        lidl: Double?,
        morrisons: Double?,
        aldi: Double?,
    ) {
        val now = System.currentTimeMillis()
        dao.updateItem(
            item.copy(
                priceTesco = tesco?.takeIf { it > 0.0 },
                priceAsda = asda?.takeIf { it > 0.0 },
                priceLidl = lidl?.takeIf { it > 0.0 },
                priceMorrisons = morrisons?.takeIf { it > 0.0 },
                priceAldi = aldi?.takeIf { it > 0.0 },
                updatedAt = now,
            ),
        )
        dao.touchList(item.listId, now)
    }

    override suspend fun deleteItem(item: ShoppingItemEntity) {
        dao.deleteItem(item)
        dao.touchList(item.listId)
    }

    override suspend fun toggleChecked(item: ShoppingItemEntity) {
        val now = System.currentTimeMillis()
        dao.setItemChecked(item.id, !item.isChecked, now)
        dao.touchList(item.listId, now)
    }

    override suspend fun adjustQuantity(item: ShoppingItemEntity, delta: Int) {
        val newQty = (item.quantity + delta).coerceIn(1, 99)
        if (newQty == item.quantity) return
        val now = System.currentTimeMillis()
        dao.setItemQuantity(item.id, newQty, now)
        dao.touchList(item.listId, now)
    }

    override suspend fun clearChecked(listId: Long): List<ShoppingItemEntity> {
        val checked = dao.getItemsForListOnce(listId).filter { it.isChecked }
        dao.clearCheckedItems(listId)
        dao.touchList(listId)
        return checked
    }

    override suspend fun uncheckAll(listId: Long) {
        val now = System.currentTimeMillis()
        dao.uncheckAllItems(listId, now)
        dao.touchList(listId, now)
    }
}
