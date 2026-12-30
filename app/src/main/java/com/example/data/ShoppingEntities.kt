package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_lists")
data class ShoppingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val themeKey: String = ListTheme.EMERALD.key,
    val iconKey: String = ListIcon.BASKET.key,
    val shoppingTypeKey: String = ShoppingType.FOOD.key,
    val linkedMenuId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["listId"])],
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val name: String,
    val quantity: Int = 1,
    val isChecked: Boolean = false,
    val priceTesco: Double? = null,
    val priceAsda: Double? = null,
    val priceLidl: Double? = null,
    val priceMorrisons: Double? = null,
    val priceAldi: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun priceFor(store: UkSupermarket): Double? = when (store) {
        UkSupermarket.TESCO -> priceTesco
        UkSupermarket.ASDA -> priceAsda
        UkSupermarket.LIDL -> priceLidl
        UkSupermarket.MORRISONS -> priceMorrisons
        UkSupermarket.ALDI -> priceAldi
    }

    fun cheapestStorePrice(): Pair<UkSupermarket, Double>? =
        UkSupermarket.entries
            .mapNotNull { store -> priceFor(store)?.takeIf { it > 0.0 }?.let { store to it } }
            .minByOrNull { it.second }
}

@Entity(tableName = "menus")
data class MenuEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dishesNote: String = "",
    val themeKey: String = ListTheme.AMBER.key,
    val linkedListId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "menu_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = MenuEntity::class,
            parentColumns = ["id"],
            childColumns = ["menuId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["menuId"])],
)
data class MenuIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val menuId: Long,
    val name: String,
    val quantity: Int = 1,
)

data class ShoppingListSummary(
    val list: ShoppingListEntity,
    val totalCount: Int,
    val checkedCount: Int,
    val estimatedBestTotal: Double,
) {
    val remainingCount: Int get() = (totalCount - checkedCount).coerceAtLeast(0)
    val progress: Float get() = if (totalCount == 0) 0f else checkedCount.toFloat() / totalCount.toFloat()
    val shoppingType: ShoppingType get() = ShoppingType.fromKey(list.shoppingTypeKey)
}

data class MenuWithIngredients(
    val menu: MenuEntity,
    val ingredients: List<MenuIngredientEntity>,
    val linkedListName: String?,
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isUser: Boolean,
    val actionsSummary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
