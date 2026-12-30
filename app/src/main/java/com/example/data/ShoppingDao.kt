package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {

    @Query("SELECT * FROM shopping_lists ORDER BY updatedAt DESC, id DESC")
    fun observeAllLists(): Flow<List<ShoppingListEntity>>

    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, updatedAt DESC, id DESC")
    fun observeAllItems(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE listId = :listId ORDER BY isChecked ASC, updatedAt DESC, id DESC")
    fun observeItemsForList(listId: Long): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM menus ORDER BY updatedAt DESC, id DESC")
    fun observeAllMenus(): Flow<List<MenuEntity>>

    @Query("SELECT * FROM menu_ingredients ORDER BY id ASC")
    fun observeAllMenuIngredients(): Flow<List<MenuIngredientEntity>>

    @Query("SELECT COUNT(*) FROM shopping_lists")
    suspend fun getListCount(): Int

    @Query("SELECT * FROM shopping_lists WHERE id = :listId LIMIT 1")
    suspend fun getListById(listId: Long): ShoppingListEntity?

    @Query("SELECT * FROM shopping_items WHERE listId = :listId")
    suspend fun getItemsForListOnce(listId: Long): List<ShoppingItemEntity>

    @Query("SELECT * FROM menu_ingredients WHERE menuId = :menuId")
    suspend fun getIngredientsForMenuOnce(menuId: Long): List<MenuIngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: ShoppingListEntity): Long

    @Update
    suspend fun updateList(list: ShoppingListEntity)

    @Delete
    suspend fun deleteList(list: ShoppingListEntity)

    @Query("UPDATE shopping_lists SET updatedAt = :timestamp WHERE id = :listId")
    suspend fun touchList(listId: Long, timestamp: Long = System.currentTimeMillis())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: ShoppingItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ShoppingItemEntity>)

    @Update
    suspend fun updateItem(item: ShoppingItemEntity)

    @Delete
    suspend fun deleteItem(item: ShoppingItemEntity)

    @Query("UPDATE shopping_items SET isChecked = :checked, updatedAt = :timestamp WHERE id = :itemId")
    suspend fun setItemChecked(itemId: Long, checked: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE shopping_items SET quantity = :quantity, updatedAt = :timestamp WHERE id = :itemId")
    suspend fun setItemQuantity(itemId: Long, quantity: Int, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM shopping_items WHERE listId = :listId AND isChecked = 1")
    suspend fun clearCheckedItems(listId: Long)

    @Query("UPDATE shopping_items SET isChecked = 0, updatedAt = :timestamp WHERE listId = :listId")
    suspend fun uncheckAllItems(listId: Long, timestamp: Long = System.currentTimeMillis())

    // Menu operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenu(menu: MenuEntity): Long

    @Update
    suspend fun updateMenu(menu: MenuEntity)

    @Delete
    suspend fun deleteMenu(menu: MenuEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuIngredients(ingredients: List<MenuIngredientEntity>)

    @Query("DELETE FROM menu_ingredients WHERE menuId = :menuId")
    suspend fun deleteIngredientsForMenu(menuId: Long)

    // Snapshot queries for AI assistant actions
    @Query("SELECT * FROM shopping_lists ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllListsOnce(): List<ShoppingListEntity>

    @Query("SELECT * FROM shopping_items ORDER BY isChecked ASC, updatedAt DESC, id DESC")
    suspend fun getAllItemsOnce(): List<ShoppingItemEntity>

    @Query("SELECT * FROM menus ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllMenusOnce(): List<MenuEntity>

    @Query("SELECT * FROM menu_ingredients ORDER BY id ASC")
    suspend fun getAllMenuIngredientsOnce(): List<MenuIngredientEntity>

    // Persistent chat history
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAt DESC, id DESC LIMIT :limit")
    suspend fun getRecentChatMessagesOnce(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()
}
