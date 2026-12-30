package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommonUnits
import com.example.data.DraftIngredient
import com.example.data.FoodQuickStaples
import com.example.data.ListIcon
import com.example.data.ListTheme
import com.example.data.MenuDayPresets
import com.example.data.MenuWithIngredients
import com.example.data.ShoppingCategory
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingType
import com.example.data.StaplePreset
import com.example.data.quickStaplesForType
import com.example.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddOrEditItemSheet(
    editingItem: ShoppingItemEntity?,
    initialCategory: ShoppingCategory,
    shoppingType: ShoppingType,
    onDismiss: () -> Unit,
    onSave: (name: String, category: ShoppingCategory, quantity: Int, unit: String, note: String) -> Unit,
    onQuickAddStaple: (StaplePreset) -> Unit,
    onDelete: ((ShoppingItemEntity) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    val availableCategories = remember(shoppingType) { ShoppingCategory.forType(shoppingType) }
    val defaultCat = remember(initialCategory, shoppingType) {
        if (initialCategory.shoppingType == shoppingType) initialCategory else availableCategories.first()
    }

    var name by remember(editingItem) { mutableStateOf(editingItem?.name ?: "") }
    var note by remember(editingItem) { mutableStateOf(editingItem?.note ?: "") }
    var category by remember(editingItem, defaultCat) {
        mutableStateOf(
            if (editingItem != null) ShoppingCategory.fromKey(editingItem.categoryKey) else defaultCat,
        )
    }
    var quantity by remember(editingItem) { mutableIntStateOf(editingItem?.quantity ?: 1) }
    var unit by remember(editingItem) { mutableStateOf(editingItem?.unit ?: "pcs") }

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

            if (editingItem == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${shoppingType.shortLabel} ${stringResource(R.string.label_quick_staples)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))

                val filteredStaples = remember(category, shoppingType) {
                    val pool = quickStaplesForType(shoppingType)
                    val primary = pool.filter { it.category == category }
                    val others = pool.filter { it.category != category }
                    primary + others
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 176.dp),
                ) {
                    items(filteredStaples.take(6), key = { "${it.category.key}_${it.name}" }) { preset ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = preset.category.tint(isDark),
                            border = BorderStroke(1.dp, preset.category.accentColor.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onQuickAddStaple(preset) }
                                .testTag("staple_${preset.name.lowercase().replace(" ", "_")}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                CategoryIconBadge(
                                    category = preset.category,
                                    size = 32.dp,
                                    iconSize = 17.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${preset.quantity} ${preset.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = preset.category.accentColor,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = preset.category.accentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.label_custom_item),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.label_item_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = category.accentColor,
                    focusedLabelColor = category.accentColor,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_name_input"),
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.label_item_note)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = category.accentColor,
                    focusedLabelColor = category.accentColor,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_note_input"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.label_category),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp),
            ) {
                items(availableCategories, key = { it.key }) { cat ->
                    val isSelected = cat == category
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) cat.accentColor else cat.tint(isDark),
                        border = BorderStroke(
                            width = if (isSelected) 0.dp else 1.dp,
                            color = if (isSelected) Color.Transparent else cat.accentColor.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { category = cat }
                            .testTag("pick_category_${cat.key}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else cat.accentColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cat.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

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
                            modifier = Modifier.padding(horizontal = 10.dp),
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

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.label_unit),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CommonUnits.forEach { u ->
                    val selected = u == unit
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) category.accentColor else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) category.accentColor else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { unit = u },
                    ) {
                        Text(
                            text = u,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        )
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
                        onSave(name.trim(), category, quantity, unit, note.trim())
                        onDismiss()
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = category.accentColor),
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

            // Food vs COSHH Selector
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

            // Live visual card preview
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

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                add(
                    DraftIngredient(
                        name = ing.name,
                        category = ShoppingCategory.fromKey(ing.categoryKey),
                        quantity = ing.quantity,
                        unit = ing.unit,
                    ),
                )
            }
        }
    }

    var newIngName by remember { mutableStateOf("") }
    var newIngQty by remember { mutableIntStateOf(1) }
    var newIngUnit by remember { mutableStateOf("kg") }
    var newIngCategory by remember { mutableStateOf(ShoppingCategory.PRODUCE) }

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
                            color = ing.category.tint(isDark),
                            border = BorderStroke(1.dp, ing.category.accentColor.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Text(
                                    text = "${ing.name} · ${ing.quantity} ${ing.unit}",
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
                                        tint = ing.category.accentColor,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick tap UK food staples to populate menu ingredients super fast
            Text(
                text = "Tap to add common ingredients",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FoodQuickStaples.take(14), key = { it.name }) { preset ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = preset.category.tint(isDark),
                        border = BorderStroke(1.dp, preset.category.accentColor.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (ingredients.none { it.name.equals(preset.name, ignoreCase = true) }) {
                                    ingredients.add(
                                        DraftIngredient(
                                            name = preset.name,
                                            category = preset.category,
                                            quantity = preset.quantity,
                                            unit = preset.unit,
                                        ),
                                    )
                                }
                            },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = preset.category.accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Add custom ingredient inline
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = newIngName,
                    onValueChange = { newIngName = it },
                    placeholder = { Text("Add custom ingredient") },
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
                                    category = newIngCategory,
                                    quantity = newIngQty,
                                    unit = newIngUnit,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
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

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CommonUnits) { u ->
                        val selected = u == newIngUnit
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) theme.accent else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (selected) theme.accent else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { newIngUnit = u },
                        ) {
                            Text(
                                text = u,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(ShoppingCategory.forType(ShoppingType.FOOD), key = { it.key }) { cat ->
                    val selected = cat == newIngCategory
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) cat.accentColor else cat.tint(isDark),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { newIngCategory = cat },
                    ) {
                        Text(
                            text = cat.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Color.White else cat.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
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
                                category = newIngCategory,
                                quantity = newIngQty,
                                unit = newIngUnit,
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
