package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DraftIngredient
import com.example.data.ListIcon
import com.example.data.ListTheme
import com.example.data.MenuDayPresets
import com.example.data.MenuWithIngredients
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingType
import com.example.data.UkSupermarket
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditItemSheet(
    editingItem: ShoppingItemEntity?,
    shoppingType: ShoppingType,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: Int) -> Unit,
    onDelete: ((ShoppingItemEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(editingItem) { mutableStateOf(editingItem?.name ?: "") }
    var quantity by remember(editingItem) { mutableIntStateOf(editingItem?.quantity ?: 1) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text(
                        text = if (editingItem == null) {
                            stringResource(R.string.action_add_item)
                        } else {
                            stringResource(R.string.action_edit_item)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = shoppingType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = shoppingType.accentColor,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_item_sheet"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.label_item_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = shoppingType.accentColor,
                    focusedLabelColor = shoppingType.accentColor,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_name_input"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.label_quantity),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity-- },
                            modifier = Modifier.testTag("sheet_dec_qty"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.action_decrease_qty))
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        IconButton(
                            onClick = { if (quantity < 99) quantity++ },
                            modifier = Modifier.testTag("sheet_inc_qty"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_increase_qty))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (editingItem != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(editingItem)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("delete_item_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        onSave(name.trim(), quantity)
                        onDismiss()
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = shoppingType.accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_item_button"),
                ) {
                    Icon(
                        imageVector = if (editingItem == null) Icons.Rounded.Add else Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (editingItem == null) {
                            stringResource(R.string.action_add_to_list)
                        } else {
                            stringResource(R.string.action_save)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceCompareSheet(
    item: ShoppingItemEntity,
    onDismiss: () -> Unit,
    onSavePrices: (tesco: Double?, asda: Double?, lidl: Double?, morrisons: Double?, aldi: Double?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    fun Double?.toInput(): String = if (this != null && this > 0.0) String.format(Locale.UK, "%.2f", this) else ""

    var tesco by remember(item) { mutableStateOf(item.priceTesco.toInput()) }
    var asda by remember(item) { mutableStateOf(item.priceAsda.toInput()) }
    var lidl by remember(item) { mutableStateOf(item.priceLidl.toInput()) }
    var morrisons by remember(item) { mutableStateOf(item.priceMorrisons.toInput()) }
    var aldi by remember(item) { mutableStateOf(item.priceAldi.toInput()) }

    val parsedPrices = mapOf(
        UkSupermarket.TESCO to tesco.toDoubleOrNull()?.takeIf { it > 0.0 },
        UkSupermarket.ASDA to asda.toDoubleOrNull()?.takeIf { it > 0.0 },
        UkSupermarket.LIDL to lidl.toDoubleOrNull()?.takeIf { it > 0.0 },
        UkSupermarket.MORRISONS to morrisons.toDoubleOrNull()?.takeIf { it > 0.0 },
        UkSupermarket.ALDI to aldi.toDoubleOrNull()?.takeIf { it > 0.0 },
    )
    val cheapestStore = parsedPrices.entries
        .mapNotNull { (store, price) -> price?.let { store to it } }
        .minByOrNull { it.second }?.first

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_supermarket_prices),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap any store to open its live UK search, then record the £ price you find to highlight the cheapest option.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(14.dp))

            val rows = listOf(
                Triple(UkSupermarket.TESCO, tesco) { v: String -> tesco = v },
                Triple(UkSupermarket.ASDA, asda) { v: String -> asda = v },
                Triple(UkSupermarket.LIDL, lidl) { v: String -> lidl = v },
                Triple(UkSupermarket.MORRISONS, morrisons) { v: String -> morrisons = v },
                Triple(UkSupermarket.ALDI, aldi) { v: String -> aldi = v },
            )

            rows.forEach { (store, value, onChange) ->
                val isCheapest = store == cheapestStore
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = store.brandColor.copy(alpha = if (isDark) 0.16f else 0.08f),
                    border = BorderStroke(
                        width = if (isCheapest) 2.dp else 1.dp,
                        color = if (isCheapest) store.brandColor else store.brandColor.copy(alpha = 0.25f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = store.displayName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = store.brandColor,
                                )
                                if (isCheapest) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = store.brandColor,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.label_cheapest),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(store.searchUrlFor(item.name)))
                                        context.startActivity(intent)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("open_store_${store.key}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    tint = store.brandColor,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Check live price",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = store.brandColor,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = value,
                            onValueChange = { input ->
                                if (input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                    onChange(input)
                                }
                            },
                            prefix = { Text("£") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = store.brandColor,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier
                                .width(112.dp)
                                .testTag("price_input_${store.key}"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    onSavePrices(
                        parsedPrices[UkSupermarket.TESCO],
                        parsedPrices[UkSupermarket.ASDA],
                        parsedPrices[UkSupermarket.LIDL],
                        parsedPrices[UkSupermarket.MORRISONS],
                        parsedPrices[UkSupermarket.ALDI],
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_prices_button"),
            ) {
                Text(
                    text = "Save Prices",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListEditorSheet(
    editingList: ShoppingListEntity?,
    onDismiss: () -> Unit,
    onSave: (name: String, themeKey: String, iconKey: String, shoppingTypeKey: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    var shoppingType by remember(editingList) {
        mutableStateOf(
            if (editingList != null) ShoppingType.fromKey(editingList.shoppingTypeKey) else ShoppingType.FOOD,
        )
    }
    var name by remember(editingList) { mutableStateOf(editingList?.name ?: "") }
    var theme by remember(editingList) {
        mutableStateOf(
            if (editingList != null) ListTheme.fromKey(editingList.themeKey) else ListTheme.EMERALD,
        )
    }
    var icon by remember(editingList) {
        mutableStateOf(
            if (editingList != null) ListIcon.fromKey(editingList.iconKey) else ListIcon.BASKET,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (editingList == null) {
                        stringResource(R.string.action_new_list)
                    } else {
                        stringResource(R.string.action_rename_list)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.label_shopping_type),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ShoppingType.entries.forEach { st ->
                    val selected = st == shoppingType
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) st.accentColor else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 0.dp else 1.dp,
                            color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                shoppingType = st
                                if (editingList == null) {
                                    theme = ListTheme.fromKey(st.defaultTheme)
                                    icon = if (st == ShoppingType.COSHH) ListIcon.COSHH else ListIcon.BASKET
                                }
                            }
                            .testTag("pick_type_${st.key}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = st.icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else st.accentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = theme.container(isDark),
                border = BorderStroke(1.5.dp, theme.accent.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(theme.accent),
                    ) {
                        Icon(
                            imageVector = icon.icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = name.ifBlank {
                                if (shoppingType == ShoppingType.COSHH) "Weekly COSHH Order" else "Weekly Food Order"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${shoppingType.label} · ${theme.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.accent,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.label_list_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    focusedLabelColor = theme.accent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("list_name_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_list_theme),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ListTheme.entries, key = { it.key }) { t ->
                    val selected = t == theme
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(t.accent)
                            .clickable { theme = t }
                            .testTag("theme_${t.key}"),
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = t.label,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_list_icon),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ListIcon.entries.forEach { li ->
                    val selected = li == icon
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) theme.accent else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) theme.accent else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { icon = li },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = li.icon,
                                contentDescription = li.label,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    onSave(name.trim(), theme.key, icon.key, shoppingType.key)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_list_button"),
            ) {
                Text(
                    text = if (editingList == null) {
                        stringResource(R.string.action_new_list)
                    } else {
                        stringResource(R.string.action_save)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuEditorSheet(
    editingMenu: MenuWithIngredients?,
    onDismiss: () -> Unit,
    onSave: (name: String, dishesNote: String, themeKey: String, ingredients: List<DraftIngredient>, syncToList: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    var name by remember(editingMenu) { mutableStateOf(editingMenu?.menu?.name ?: "") }
    var dishesNote by remember(editingMenu) { mutableStateOf(editingMenu?.menu?.dishesNote ?: "") }
    var theme by remember(editingMenu) {
        mutableStateOf(
            if (editingMenu != null) ListTheme.fromKey(editingMenu.menu.themeKey) else ListTheme.AMBER,
        )
    }

    val ingredients = remember(editingMenu) {
        mutableStateListOf<DraftIngredient>().apply {
            editingMenu?.ingredients?.forEach { ing ->
                add(DraftIngredient(name = ing.name, quantity = ing.quantity))
            }
        }
    }

    var newIngName by remember { mutableStateOf("") }
    var newIngQty by remember { mutableIntStateOf(1) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(theme.accent),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestaurantMenu,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (editingMenu == null) {
                            stringResource(R.string.action_new_menu)
                        } else {
                            stringResource(R.string.action_edit_menu)
                        },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                }
            }

            if (editingMenu == null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "A Food shopping list with the same name will be created automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.accent,
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MenuDayPresets) { day ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (name == day) theme.accent else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (name == day) theme.accent else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { name = day },
                        ) {
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (name == day) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.label_menu_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    focusedLabelColor = theme.accent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_name_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = dishesNote,
                onValueChange = { dishesNote = it },
                label = { Text(stringResource(R.string.label_menu_dishes)) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    focusedLabelColor = theme.accent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("menu_dishes_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.label_list_theme),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ListTheme.entries, key = { it.key }) { t ->
                    val selected = t == theme
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(t.accent)
                            .clickable { theme = t },
                    ) {
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = t.label, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${stringResource(R.string.label_menu_ingredients)} (${ingredients.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )

            if (ingredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ingredients.forEachIndexed { idx, ing ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = theme.container(isDark),
                            border = BorderStroke(1.dp, theme.accent.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Text(
                                    text = "${ing.name} ×${ing.quantity}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { ingredients.removeAt(idx) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove ${ing.name}",
                                        tint = theme.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = newIngName,
                    onValueChange = { newIngName = it },
                    placeholder = { Text("Add ingredient") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("menu_ingredient_input"),
                )
                Button(
                    onClick = {
                        if (newIngName.isNotBlank()) {
                            ingredients.add(
                                DraftIngredient(
                                    name = newIngName.trim(),
                                    quantity = newIngQty,
                                ),
                            )
                            newIngName = ""
                            newIngQty = 1
                        }
                    },
                    enabled = newIngName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("menu_add_ingredient_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_add_ingredient))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.label_quantity),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (newIngQty > 1) newIngQty-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.action_decrease_qty))
                        }
                        Text(newIngQty.toString(), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        IconButton(onClick = { if (newIngQty < 99) newIngQty++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_increase_qty))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    val finalIngredients = ingredients.toMutableList()
                    if (newIngName.isNotBlank()) {
                        finalIngredients.add(
                            DraftIngredient(
                                name = newIngName.trim(),
                                quantity = newIngQty,
                            ),
                        )
                    }
                    onSave(name.trim(), dishesNote.trim(), theme.key, finalIngredients, true)
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_menu_button"),
            ) {
                Text(
                    text = if (editingMenu == null) {
                        "Create Menu & Shopping List"
                    } else {
                        "Save Menu & Update List"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
