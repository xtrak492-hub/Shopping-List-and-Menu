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

    @Query("SELECT COUNT(*) FROM shopping_lists")
    suspend fun getListCount(): Int

    @Query("SELECT * FROM shopping_items WHERE listId = :listId")
    suspend fun getItemsForListOnce(listId: Long): List<ShoppingItemEntity>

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
}
