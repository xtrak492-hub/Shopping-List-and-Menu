package com.example.data

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatBakeryAccent
import com.example.ui.theme.CatBakeryTintDark
import com.example.ui.theme.CatBakeryTintLight
import com.example.ui.theme.CatBeveragesAccent
import com.example.ui.theme.CatBeveragesTintDark
import com.example.ui.theme.CatBeveragesTintLight
import com.example.ui.theme.CatCareAccent
import com.example.ui.theme.CatCareTintDark
import com.example.ui.theme.CatCareTintLight
import com.example.ui.theme.CatDairyAccent
import com.example.ui.theme.CatDairyTintDark
import com.example.ui.theme.CatDairyTintLight
import com.example.ui.theme.CatFrozenAccent
import com.example.ui.theme.CatFrozenTintDark
import com.example.ui.theme.CatFrozenTintLight
import com.example.ui.theme.CatHouseholdAccent
import com.example.ui.theme.CatHouseholdTintDark
import com.example.ui.theme.CatHouseholdTintLight
import com.example.ui.theme.CatMeatAccent
import com.example.ui.theme.CatMeatTintDark
import com.example.ui.theme.CatMeatTintLight
import com.example.ui.theme.CatPantryAccent
import com.example.ui.theme.CatPantryTintDark
import com.example.ui.theme.CatPantryTintLight
import com.example.ui.theme.CatProduceAccent
import com.example.ui.theme.CatProduceTintDark
import com.example.ui.theme.CatProduceTintLight
import com.example.ui.theme.CatSnacksAccent
import com.example.ui.theme.CatSnacksTintDark
import com.example.ui.theme.CatSnacksTintLight

enum class ShoppingType(
    val key: String,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    val defaultTheme: String,
) {
    FOOD(
        key = "food",
        label = "Food Shopping",
        shortLabel = "Food",
        icon = Icons.Rounded.LocalGroceryStore,
        accentColor = CatProduceAccent,
        defaultTheme = "emerald",
    ),
    COSHH(
        key = "coshh",
        label = "COSHH Shopping",
        shortLabel = "COSHH",
        icon = Icons.Rounded.Science,
        accentColor = CatHouseholdAccent,
        defaultTheme = "slate",
    );

    companion object {
        fun fromKey(key: String): ShoppingType =
            entries.firstOrNull { it.key == key } ?: FOOD
    }
}

enum class UkSupermarket(
    val key: String,
    val displayName: String,
    val brandColor: Color,
    private val searchUrlTemplate: String,
) {
    TESCO("tesco", "Tesco", Color(0xFF00539F), "https://www.tesco.com/groceries/en-GB/search?query="),
    ASDA("asda", "ASDA", Color(0xFF538E16), "https://groceries.asda.com/search/"),
    LIDL("lidl", "Lidl", Color(0xFF0050AA), "https://www.lidl.co.uk/q/search?q="),
    MORRISONS("morrisons", "Morrisons", Color(0xFF006837), "https://groceries.morrisons.com/search?entry="),
    ALDI("aldi", "ALDI", Color(0xFF001E7E), "https://groceries.aldi.co.uk/en-GB/Search?keywords=");

    fun searchUrlFor(itemName: String): String = searchUrlTemplate + Uri.encode(itemName.trim())
}

// Vivid card palettes so the visual grid stays colourful without a Category field
data class CardPalette(
    val accent: Color,
    val tintLight: Color,
    val tintDark: Color,
) {
    fun tint(isDark: Boolean): Color = if (isDark) tintDark else tintLight
}

private val FoodCardPalettes = listOf(
    CardPalette(CatProduceAccent, CatProduceTintLight, CatProduceTintDark),
    CardPalette(CatBakeryAccent, CatBakeryTintLight, CatBakeryTintDark),
    CardPalette(CatMeatAccent, CatMeatTintLight, CatMeatTintDark),
    CardPalette(CatDairyAccent, CatDairyTintLight, CatDairyTintDark),
    CardPalette(CatPantryAccent, CatPantryTintLight, CatPantryTintDark),
    CardPalette(CatSnacksAccent, CatSnacksTintLight, CatSnacksTintDark),
)

private val CoshhCardPalettes = listOf(
    CardPalette(CatHouseholdAccent, CatHouseholdTintLight, CatHouseholdTintDark),
    CardPalette(CatBeveragesAccent, CatBeveragesTintLight, CatBeveragesTintDark),
    CardPalette(CatFrozenAccent, CatFrozenTintLight, CatFrozenTintDark),
    CardPalette(CatCareAccent, CatCareTintLight, CatCareTintDark),
)

fun cardPaletteFor(itemId: Long, type: ShoppingType): CardPalette {
    val pool = if (type == ShoppingType.COSHH) CoshhCardPalettes else FoodCardPalettes
    val idx = ((itemId % pool.size) + pool.size).toInt() % pool.size
    return pool[idx]
}

enum class ListTheme(
    val key: String,
    val label: String,
    val accent: Color,
    val containerLight: Color,
    val containerDark: Color,
) {
    EMERALD("emerald", "Emerald", CatProduceAccent, CatProduceTintLight, CatProduceTintDark),
    CORAL("coral", "Coral", CatMeatAccent, CatMeatTintLight, CatMeatTintDark),
    AMBER("amber", "Honey", CatBakeryAccent, CatBakeryTintLight, CatBakeryTintDark),
    SKY("sky", "Sky", CatDairyAccent, CatDairyTintLight, CatDairyTintDark),
    PLUM("plum", "Lavender", CatSnacksAccent, CatSnacksTintLight, CatSnacksTintDark),
    TEAL("teal", "Lagoon", CatBeveragesAccent, CatBeveragesTintLight, CatBeveragesTintDark),
    SLATE("slate", "Slate", CatHouseholdAccent, CatHouseholdTintLight, CatHouseholdTintDark);

    fun container(isDark: Boolean): Color = if (isDark) containerDark else containerLight

    companion object {
        fun fromKey(key: String): ListTheme =
            entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

enum class ListIcon(
    val key: String,
    val icon: ImageVector,
    val label: String,
) {
    BASKET("basket", Icons.Rounded.ShoppingBasket, "Basket"),
    CART("cart", Icons.Rounded.ShoppingCart, "Trolley"),
    STORE("store", Icons.Rounded.Storefront, "Market"),
    DINING("dining", Icons.Rounded.Restaurant, "Menu"),
    COSHH("coshh", Icons.Rounded.Science, "COSHH"),
    PARTY("party", Icons.Rounded.Celebration, "Event"),
    HOME("home", Icons.Rounded.Home, "Kitchen"),
    LUNCH("lunch", Icons.Rounded.LunchDining, "Prep");

    companion object {
        fun fromKey(key: String): ListIcon =
            entries.firstOrNull { it.key == key } ?: BASKET
    }
}

val MenuDayPresets = listOf(
    "Monday Menu",
    "Tuesday Menu",
    "Wednesday Menu",
    "Thursday Menu",
    "Friday Menu",
    "Saturday Menu",
    "Sunday Roast Menu",
)
