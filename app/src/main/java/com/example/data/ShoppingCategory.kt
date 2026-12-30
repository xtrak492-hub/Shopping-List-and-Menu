package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sanitizer
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Soap
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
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
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val defaultTheme: String,
) {
    FOOD(
        key = "food",
        label = "Food Shopping",
        shortLabel = "Food",
        subtitle = "Fresh produce, chilled, dry goods & drinks",
        icon = Icons.Rounded.LocalGroceryStore,
        accentColor = CatProduceAccent,
        defaultTheme = "emerald",
    ),
    COSHH(
        key = "coshh",
        label = "COSHH Shopping",
        shortLabel = "COSHH",
        subtitle = "Sanitisers, chemicals, paper & PPE",
        icon = Icons.Rounded.Science,
        accentColor = CatHouseholdAccent,
        defaultTheme = "sky",
    );

    companion object {
        fun fromKey(key: String): ShoppingType =
            entries.firstOrNull { it.key == key } ?: FOOD
    }
}

enum class ShoppingCategory(
    val key: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val shoppingType: ShoppingType,
    val icon: ImageVector,
    val accentColor: Color,
    val tintLight: Color,
    val tintDark: Color,
) {
    // FOOD categories (UK)
    PRODUCE(
        key = "produce",
        label = "Fresh Produce",
        shortLabel = "Produce",
        description = "Fruit, veg, herbs & salad",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.Eco,
        accentColor = CatProduceAccent,
        tintLight = CatProduceTintLight,
        tintDark = CatProduceTintDark,
    ),
    DAIRY(
        key = "dairy",
        label = "Dairy & Eggs",
        shortLabel = "Dairy",
        description = "Milk, butter, cheese & eggs",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.Egg,
        accentColor = CatDairyAccent,
        tintLight = CatDairyTintLight,
        tintDark = CatDairyTintDark,
    ),
    BAKERY(
        key = "bakery",
        label = "Bakery",
        shortLabel = "Bakery",
        description = "Loaves, rolls & pastries",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.BakeryDining,
        accentColor = CatBakeryAccent,
        tintLight = CatBakeryTintLight,
        tintDark = CatBakeryTintDark,
    ),
    MEAT_FISH(
        key = "meat",
        label = "Meat & Fish",
        shortLabel = "Meat/Fish",
        description = "Poultry, beef, lamb & fish",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.SetMeal,
        accentColor = CatMeatAccent,
        tintLight = CatMeatTintLight,
        tintDark = CatMeatTintDark,
    ),
    PANTRY(
        key = "pantry",
        label = "Dry Pantry",
        shortLabel = "Pantry",
        description = "Pasta, oils, tins & spices",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.Kitchen,
        accentColor = CatPantryAccent,
        tintLight = CatPantryTintLight,
        tintDark = CatPantryTintDark,
    ),
    BEVERAGES(
        key = "beverages",
        label = "Drinks",
        shortLabel = "Drinks",
        description = "Tea, coffee, juice & water",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.LocalCafe,
        accentColor = CatBeveragesAccent,
        tintLight = CatBeveragesTintLight,
        tintDark = CatBeveragesTintDark,
    ),
    SNACKS(
        key = "snacks",
        label = "Snacks & Treats",
        shortLabel = "Snacks",
        description = "Biscuits, crisps & nuts",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.Cookie,
        accentColor = CatSnacksAccent,
        tintLight = CatSnacksTintLight,
        tintDark = CatSnacksTintDark,
    ),
    FROZEN(
        key = "frozen",
        label = "Frozen",
        shortLabel = "Frozen",
        description = "Chips, berries, peas & ice cream",
        shoppingType = ShoppingType.FOOD,
        icon = Icons.Rounded.AcUnit,
        accentColor = CatFrozenAccent,
        tintLight = CatFrozenTintLight,
        tintDark = CatFrozenTintDark,
    ),

    // COSHH categories (UK)
    SANITISER(
        key = "sanitiser",
        label = "Sanitiser & Bleach",
        shortLabel = "Sanitiser",
        description = "Food-safe sprays & disinfectants",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.Sanitizer,
        accentColor = CatBeveragesAccent,
        tintLight = CatBeveragesTintLight,
        tintDark = CatBeveragesTintDark,
    ),
    CHEMICALS(
        key = "chemicals",
        label = "Kitchen Chemicals",
        shortLabel = "Chemicals",
        description = "Degreaser, oven cleaner & descaler",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.Science,
        accentColor = CatMeatAccent,
        tintLight = CatMeatTintLight,
        tintDark = CatMeatTintDark,
    ),
    DISHWASH(
        key = "dishwash",
        label = "Dishwash & Rinse",
        shortLabel = "Dishwash",
        description = "Washing-up liquid, detergent & salt",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.WaterDrop,
        accentColor = CatDairyAccent,
        tintLight = CatDairyTintLight,
        tintDark = CatDairyTintDark,
    ),
    PAPER_GOODS(
        key = "paper_goods",
        label = "Blue Roll & Paper",
        shortLabel = "Paper",
        description = "Centrefeed roll, kitchen & toilet roll",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.Layers,
        accentColor = CatBakeryAccent,
        tintLight = CatBakeryTintLight,
        tintDark = CatBakeryTintDark,
    ),
    PPE(
        key = "ppe",
        label = "Gloves & PPE",
        shortLabel = "PPE",
        description = "Nitrile gloves, aprons & hairnets",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.HealthAndSafety,
        accentColor = CatCareAccent,
        tintLight = CatCareTintLight,
        tintDark = CatCareTintDark,
    ),
    WASTE(
        key = "waste",
        label = "Bin Liners & Cloths",
        shortLabel = "Waste",
        description = "Refuse sacks, mops & colour cloths",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.DeleteOutline,
        accentColor = CatHouseholdAccent,
        tintLight = CatHouseholdTintLight,
        tintDark = CatHouseholdTintDark,
    ),
    HAND_CARE(
        key = "hand_care",
        label = "Hand Wash & Hygiene",
        shortLabel = "Hygiene",
        description = "Antibac soap & barrier cream",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.Soap,
        accentColor = CatSnacksAccent,
        tintLight = CatSnacksTintLight,
        tintDark = CatSnacksTintDark,
    ),
    HOUSEHOLD(
        key = "household",
        label = "General Cleaning",
        shortLabel = "Cleaning",
        description = "Floor cleaner, glass & polish",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.CleaningServices,
        accentColor = CatProduceAccent,
        tintLight = CatProduceTintLight,
        tintDark = CatProduceTintDark,
    ),
    CARE(
        key = "care",
        label = "First Aid & Care",
        shortLabel = "First Aid",
        description = "Blue plasters, wipes & dressings",
        shoppingType = ShoppingType.COSHH,
        icon = Icons.Rounded.Spa,
        accentColor = CatPantryAccent,
        tintLight = CatPantryTintLight,
        tintDark = CatPantryTintDark,
    );

    fun tint(isDark: Boolean): Color = if (isDark) tintDark else tintLight

    companion object {
        fun fromKey(key: String): ShoppingCategory =
            entries.firstOrNull { it.key == key } ?: PRODUCE

        fun forType(type: ShoppingType): List<ShoppingCategory> =
            entries.filter { it.shoppingType == type }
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

// UK metric & kitchen units (no lb)
val CommonUnits = listOf("pcs", "kg", "g", "L", "ml", "pack", "box", "bag", "bunch", "bottle", "tin", "tub", "case")

val MenuDayPresets = listOf(
    "Monday Menu",
    "Tuesday Menu",
    "Wednesday Menu",
    "Thursday Menu",
    "Friday Menu",
    "Saturday Menu",
    "Sunday Roast Menu",
)

data class StaplePreset(
    val name: String,
    val category: ShoppingCategory,
    val quantity: Int = 1,
    val unit: String = "pcs",
)

val FoodQuickStaples: List<StaplePreset> = listOf(
    StaplePreset("Maris Piper Potatoes", ShoppingCategory.PRODUCE, 2, "kg"),
    StaplePreset("Onions", ShoppingCategory.PRODUCE, 1, "kg"),
    StaplePreset("Carrots", ShoppingCategory.PRODUCE, 1, "kg"),
    StaplePreset("Coriander", ShoppingCategory.PRODUCE, 1, "bunch"),
    StaplePreset("Courgettes", ShoppingCategory.PRODUCE, 3, "pcs"),
    StaplePreset("Spring Onions", ShoppingCategory.PRODUCE, 1, "bunch"),
    StaplePreset("Cherry Tomatoes", ShoppingCategory.PRODUCE, 2, "pack"),
    StaplePreset("Baby Spinach", ShoppingCategory.PRODUCE, 1, "bag"),
    StaplePreset("Semi-Skimmed Milk", ShoppingCategory.DAIRY, 2, "L"),
    StaplePreset("Free-Range Eggs", ShoppingCategory.DAIRY, 1, "box"),
    StaplePreset("Unsalted Butter", ShoppingCategory.DAIRY, 1, "pack"),
    StaplePreset("Mature Cheddar", ShoppingCategory.DAIRY, 1, "pack"),
    StaplePreset("Double Cream", ShoppingCategory.DAIRY, 1, "tub"),
    StaplePreset("Sourdough Loaf", ShoppingCategory.BAKERY, 1, "pcs"),
    StaplePreset("Burger Buns", ShoppingCategory.BAKERY, 1, "pack"),
    StaplePreset("Chicken Breasts", ShoppingCategory.MEAT_FISH, 1, "kg"),
    StaplePreset("Lamb Mince", ShoppingCategory.MEAT_FISH, 1, "kg"),
    StaplePreset("Cod Fillets", ShoppingCategory.MEAT_FISH, 4, "pcs"),
    StaplePreset("Chopped Tomatoes", ShoppingCategory.PANTRY, 4, "tin"),
    StaplePreset("Extra Virgin Olive Oil", ShoppingCategory.PANTRY, 1, "bottle"),
    StaplePreset("Plain Flour", ShoppingCategory.PANTRY, 1, "bag"),
    StaplePreset("Basmati Rice", ShoppingCategory.PANTRY, 1, "kg"),
    StaplePreset("Yorkshire Tea Bags", ShoppingCategory.BEVERAGES, 1, "box"),
    StaplePreset("Ground Coffee", ShoppingCategory.BEVERAGES, 1, "bag"),
    StaplePreset("Garden Peas", ShoppingCategory.FROZEN, 1, "bag"),
    StaplePreset("Digestive Biscuits", ShoppingCategory.SNACKS, 1, "pack"),
)

val CoshhQuickStaples: List<StaplePreset> = listOf(
    StaplePreset("Food-Safe Sanitiser", ShoppingCategory.SANITISER, 2, "bottle"),
    StaplePreset("Thick Bleach", ShoppingCategory.SANITISER, 1, "bottle"),
    StaplePreset("Heavy-Duty Degreaser", ShoppingCategory.CHEMICALS, 1, "bottle"),
    StaplePreset("Oven Cleaner", ShoppingCategory.CHEMICALS, 1, "bottle"),
    StaplePreset("Washing-Up Liquid", ShoppingCategory.DISHWASH, 2, "bottle"),
    StaplePreset("Dishwasher Detergent", ShoppingCategory.DISHWASH, 1, "bottle"),
    StaplePreset("Rinse Aid", ShoppingCategory.DISHWASH, 1, "bottle"),
    StaplePreset("Blue Centrefeed Roll", ShoppingCategory.PAPER_GOODS, 6, "pcs"),
    StaplePreset("Kitchen Roll", ShoppingCategory.PAPER_GOODS, 1, "pack"),
    StaplePreset("Nitrile Gloves (M)", ShoppingCategory.PPE, 1, "box"),
    StaplePreset("Disposable Aprons", ShoppingCategory.PPE, 1, "pack"),
    StaplePreset("Black Bin Liners", ShoppingCategory.WASTE, 2, "pack"),
    StaplePreset("Microfibre Cloths", ShoppingCategory.WASTE, 1, "pack"),
    StaplePreset("Antibac Hand Wash", ShoppingCategory.HAND_CARE, 2, "bottle"),
    StaplePreset("Floor Cleaner", ShoppingCategory.HOUSEHOLD, 1, "bottle"),
    StaplePreset("Glass Cleaner", ShoppingCategory.HOUSEHOLD, 1, "bottle"),
    StaplePreset("Blue Plasters", ShoppingCategory.CARE, 1, "box"),
)

fun quickStaplesForType(type: ShoppingType): List<StaplePreset> =
    if (type == ShoppingType.COSHH) CoshhQuickStaples else FoodQuickStaples
