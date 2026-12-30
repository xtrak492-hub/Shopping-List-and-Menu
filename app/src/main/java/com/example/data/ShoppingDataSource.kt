package com.example.data

import kotlinx.coroutines.flow.Flow

interface ShoppingDataSource {
    val listSummaries: Flow<List<ShoppingListSummary>>
    val menusWithIngredients: Flow<List<MenuWithIngredients>>

    fun observeItems(listId: Long): Flow<List<ShoppingItemEntity>>

    suspend fun createMenuWithLinkedList(
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ): Pair<Long, Long>

    suspend fun updateMenu(
        original: MenuEntity,
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    )

    suspend fun deleteMenu(menu: MenuEntity)

    suspend fun syncMenuIngredientsToList(
        menu: MenuEntity,
        explicitTargetListId: Long? = null,
    ): Pair<Long, Int>

    suspend fun createList(
        name: String,
        themeKey: String,
        iconKey: String,
        shoppingTypeKey: String = ShoppingType.FOOD.key,
    ): Long

    suspend fun updateList(list: ShoppingListEntity)

    suspend fun deleteList(list: ShoppingListEntity)

    suspend fun duplicateList(source: ShoppingListEntity): Long

    suspend fun addItem(
        listId: Long,
        name: String,
        quantity: Int,
    ): Long

    suspend fun restoreItem(item: ShoppingItemEntity)

    suspend fun restoreItems(items: List<ShoppingItemEntity>)

    suspend fun updateItem(item: ShoppingItemEntity)

    suspend fun updateItemPrices(
        item: ShoppingItemEntity,
        tesco: Double?,
        asda: Double?,
        lidl: Double?,
        morrisons: Double?,
        aldi: Double?,
    )

    suspend fun deleteItem(item: ShoppingItemEntity)

    suspend fun toggleChecked(item: ShoppingItemEntity)

    suspend fun adjustQuantity(item: ShoppingItemEntity, delta: Int)

    suspend fun clearChecked(listId: Long): List<ShoppingItemEntity>

    suspend fun uncheckAll(listId: Long)
}
