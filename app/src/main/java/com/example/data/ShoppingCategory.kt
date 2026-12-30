package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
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

enum class ShoppingCategory(
    val key: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: Color,
    val tintLight: Color,
    val tintDark: Color,
) {
    PRODUCE(
        key = "produce",
        label = "Fresh Produce",
        shortLabel = "Produce",
        description = "Fruits, greens, herbs & veggies",
        icon = Icons.Rounded.Eco,
        accentColor = CatProduceAccent,
        tintLight = CatProduceTintLight,
        tintDark = CatProduceTintDark,
    ),
    DAIRY(
        key = "dairy",
        label = "Dairy & Eggs",
        shortLabel = "Dairy",
        description = "Milk, yogurt, butter & eggs",
        icon = Icons.Rounded.Egg,
        accentColor = CatDairyAccent,
        tintLight = CatDairyTintLight,
        tintDark = CatDairyTintDark,
    ),
    BAKERY(
        key = "bakery",
        label = "Bakery",
        shortLabel = "Bakery",
        description = "Bread, pastries & bagels",
        icon = Icons.Rounded.BakeryDining,
        accentColor = CatBakeryAccent,
        tintLight = CatBakeryTintLight,
        tintDark = CatBakeryTintDark,
    ),
    MEAT_FISH(
        key = "meat",
        label = "Meat & Fish",
        shortLabel = "Protein",
        description = "Poultry, beef, salmon & tofu",
        icon = Icons.Rounded.SetMeal,
        accentColor = CatMeatAccent,
        tintLight = CatMeatTintLight,
        tintDark = CatMeatTintDark,
    ),
    PANTRY(
        key = "pantry",
        label = "Pantry",
        shortLabel = "Pantry",
        description = "Pasta, oils, spices & grains",
        icon = Icons.Rounded.Kitchen,
        accentColor = CatPantryAccent,
        tintLight = CatPantryTintLight,
        tintDark = CatPantryTintDark,
    ),
    BEVERAGES(
        key = "beverages",
        label = "Beverages",
        shortLabel = "Drinks",
        description = "Coffee, tea, juice & water",
        icon = Icons.Rounded.LocalCafe,
        accentColor = CatBeveragesAccent,
        tintLight = CatBeveragesTintLight,
        tintDark = CatBeveragesTintDark,
    ),
    SNACKS(
        key = "snacks",
        label = "Snacks",
        shortLabel = "Snacks",
        description = "Nuts, chips, bars & sweets",
        icon = Icons.Rounded.Cookie,
        accentColor = CatSnacksAccent,
        tintLight = CatSnacksTintLight,
        tintDark = CatSnacksTintDark,
    ),
    FROZEN(
        key = "frozen",
        label = "Frozen",
        shortLabel = "Frozen",
        description = "Berries, ice cream & meals",
        icon = Icons.Rounded.AcUnit,
        accentColor = CatFrozenAccent,
        tintLight = CatFrozenTintLight,
        tintDark = CatFrozenTintDark,
    ),
    HOUSEHOLD(
        key = "household",
        label = "Household",
        shortLabel = "Home",
        description = "Paper goods, soap & cleaning",
        icon = Icons.Rounded.CleaningServices,
        accentColor = CatHouseholdAccent,
        tintLight = CatHouseholdTintLight,
        tintDark = CatHouseholdTintDark,
    ),
    CARE(
        key = "care",
        label = "Personal Care",
        shortLabel = "Care",
        description = "Skincare, dental & wellness",
        icon = Icons.Rounded.Spa,
        accentColor = CatCareAccent,
        tintLight = CatCareTintLight,
        tintDark = CatCareTintDark,
    );

    fun tint(isDark: Boolean): Color = if (isDark) tintDark else tintLight

    companion object {
        fun fromKey(key: String): ShoppingCategory =
            entries.firstOrNull { it.key == key } ?: PRODUCE
    }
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
    TEAL("teal", "Lagoon", CatBeveragesAccent, CatBeveragesTintLight, CatBeveragesTintDark);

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
    CART("cart", Icons.Rounded.ShoppingCart, "Cart"),
    STORE("store", Icons.Rounded.Storefront, "Market"),
    DINING("dining", Icons.Rounded.Restaurant, "Dining"),
    PARTY("party", Icons.Rounded.Celebration, "Party"),
    HOME("home", Icons.Rounded.Home, "Home"),
    LUNCH("lunch", Icons.Rounded.LunchDining, "Meal");

    companion object {
        fun fromKey(key: String): ListIcon =
            entries.firstOrNull { it.key == key } ?: BASKET
    }
}

val CommonUnits = listOf("pcs", "pack", "bag", "box", "bunch", "bottle", "kg", "lb", "L")

data class StaplePreset(
    val name: String,
    val category: ShoppingCategory,
    val quantity: Int = 1,
    val unit: String = "pcs",
)

val QuickStaples: List<StaplePreset> = listOf(
    StaplePreset("Avocados", ShoppingCategory.PRODUCE, 3, "pcs"),
    StaplePreset("Bananas", ShoppingCategory.PRODUCE, 1, "bunch"),
    StaplePreset("Cherry Tomatoes", ShoppingCategory.PRODUCE, 1, "pack"),
    StaplePreset("Baby Spinach", ShoppingCategory.PRODUCE, 1, "bag"),
    StaplePreset("Lemons", ShoppingCategory.PRODUCE, 4, "pcs"),
    StaplePreset("Whole Milk", ShoppingCategory.DAIRY, 1, "bottle"),
    StaplePreset("Free-Range Eggs", ShoppingCategory.DAIRY, 1, "box"),
    StaplePreset("Greek Yogurt", ShoppingCategory.DAIRY, 1, "pcs"),
    StaplePreset("Butter", ShoppingCategory.DAIRY, 1, "pack"),
    StaplePreset("Sourdough Loaf", ShoppingCategory.BAKERY, 1, "pcs"),
    StaplePreset("Croissants", ShoppingCategory.BAKERY, 4, "pcs"),
    StaplePreset("Chicken Breast", ShoppingCategory.MEAT_FISH, 1, "pack"),
    StaplePreset("Atlantic Salmon", ShoppingCategory.MEAT_FISH, 2, "pcs"),
    StaplePreset("Olive Oil", ShoppingCategory.PANTRY, 1, "bottle"),
    StaplePreset("Artisan Pasta", ShoppingCategory.PANTRY, 2, "box"),
    StaplePreset("Basmati Rice", ShoppingCategory.PANTRY, 1, "bag"),
    StaplePreset("Coffee Beans", ShoppingCategory.BEVERAGES, 1, "bag"),
    StaplePreset("Sparkling Water", ShoppingCategory.BEVERAGES, 1, "pack"),
    StaplePreset("Roasted Almonds", ShoppingCategory.SNACKS, 1, "bag"),
    StaplePreset("Dark Chocolate", ShoppingCategory.SNACKS, 1, "pcs"),
    StaplePreset("Frozen Berries", ShoppingCategory.FROZEN, 1, "bag"),
    StaplePreset("Paper Towels", ShoppingCategory.HOUSEHOLD, 1, "pack"),
    StaplePreset("Dish Soap", ShoppingCategory.HOUSEHOLD, 1, "bottle"),
    StaplePreset("Hand Lotion", ShoppingCategory.CARE, 1, "bottle"),
)

data class MealKit(
    val id: String,
    val title: String,
    val subtitle: String,
    val theme: ListTheme,
    val items: List<StaplePreset>,
)

val StarterMealKits: List<MealKit> = listOf(
    MealKit(
        id = "brunch",
        title = "Weekend Brunch",
        subtitle = "6 fresh favorites",
        theme = ListTheme.AMBER,
        items = listOf(
            StaplePreset("Free-Range Eggs", ShoppingCategory.DAIRY, 1, "box"),
            StaplePreset("Sourdough Loaf", ShoppingCategory.BAKERY, 1, "pcs"),
            StaplePreset("Avocados", ShoppingCategory.PRODUCE, 3, "pcs"),
            StaplePreset("Fresh Berries", ShoppingCategory.PRODUCE, 2, "pack"),
            StaplePreset("Orange Juice", ShoppingCategory.BEVERAGES, 1, "bottle"),
            StaplePreset("Butter", ShoppingCategory.DAIRY, 1, "pack"),
        ),
    ),
    MealKit(
        id = "taco",
        title = "Taco Night",
        subtitle = "6 colorful cards",
        theme = ListTheme.CORAL,
        items = listOf(
            StaplePreset("Corn Tortillas", ShoppingCategory.BAKERY, 1, "pack"),
            StaplePreset("Limes", ShoppingCategory.PRODUCE, 4, "pcs"),
            StaplePreset("Fresh Cilantro", ShoppingCategory.PRODUCE, 1, "bunch"),
            StaplePreset("Avocados", ShoppingCategory.PRODUCE, 2, "pcs"),
            StaplePreset("Black Beans", ShoppingCategory.PANTRY, 2, "pcs"),
            StaplePreset("Cheddar Cheese", ShoppingCategory.DAIRY, 1, "pack"),
        ),
    ),
    MealKit(
        id = "prep",
        title = "Healthy Prep",
        subtitle = "6 clean staples",
        theme = ListTheme.EMERALD,
        items = listOf(
            StaplePreset("Baby Spinach", ShoppingCategory.PRODUCE, 2, "bag"),
            StaplePreset("Chicken Breast", ShoppingCategory.MEAT_FISH, 2, "pack"),
            StaplePreset("Sweet Potatoes", ShoppingCategory.PRODUCE, 4, "pcs"),
            StaplePreset("Greek Yogurt", ShoppingCategory.DAIRY, 1, "pcs"),
            StaplePreset("Quinoa", ShoppingCategory.PANTRY, 1, "bag"),
            StaplePreset("Blueberries", ShoppingCategory.PRODUCE, 2, "pack"),
        ),
    ),
    MealKit(
        id = "movie",
        title = "Movie Night",
        subtitle = "5 cozy treats",
        theme = ListTheme.PLUM,
        items = listOf(
            StaplePreset("Popcorn Kernels", ShoppingCategory.SNACKS, 1, "bag"),
            StaplePreset("Dark Chocolate", ShoppingCategory.SNACKS, 2, "pcs"),
            StaplePreset("Vanilla Ice Cream", ShoppingCategory.FROZEN, 1, "pcs"),
            StaplePreset("Sparkling Water", ShoppingCategory.BEVERAGES, 1, "pack"),
            StaplePreset("Mixed Nuts", ShoppingCategory.SNACKS, 1, "bag"),
        ),
    ),
)
