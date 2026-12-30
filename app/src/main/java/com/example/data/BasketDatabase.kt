package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShoppingListEntity::class,
        ShoppingItemEntity::class,
        MenuEntity::class,
        MenuIngredientEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class BasketDatabase : RoomDatabase() {
    abstract fun shoppingDao(): ShoppingDao

    companion object {
        @Volatile
        private var INSTANCE: BasketDatabase? = null

        fun getInstance(context: Context): BasketDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BasketDatabase::class.java,
                    "shopping_list_and_menu.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
