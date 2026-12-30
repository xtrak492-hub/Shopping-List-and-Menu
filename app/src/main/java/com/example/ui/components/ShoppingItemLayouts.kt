package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingType
import com.example.data.ShoppingViewMode
import com.example.data.cardPaletteFor
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@Composable
fun ViewModeSwitcher(
    currentMode: ShoppingViewMode,
    accentColor: Color,
    onSelectMode: (ShoppingViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
        ) {
            ViewModeOptionButton(
                icon = Icons.AutoMirrored.Rounded.ViewList,
                contentDesc = stringResource(R.string.view_mode_list),
                isSelected = currentMode == ShoppingViewMode.LIST,
                accentColor = accentColor,
                onClick = { onSelectMode(ShoppingViewMode.LIST) },
                testTag = "view_mode_list",
            )
            ViewModeOptionButton(
                icon = Icons.Rounded.ViewAgenda,
                contentDesc = stringResource(R.string.view_mode_tile),
                isSelected = currentMode == ShoppingViewMode.TILE,
                accentColor = accentColor,
                onClick = { onSelectMode(ShoppingViewMode.TILE) },
                testTag = "view_mode_tile",
            )
            ViewModeOptionButton(
                icon = Icons.Rounded.GridView,
                contentDesc = stringResource(R.string.view_mode_grid),
                isSelected = currentMode == ShoppingViewMode.GRID,
                accentColor = accentColor,
                onClick = { onSelectMode(ShoppingViewMode.GRID) },
                testTag = "view_mode_grid",
            )
        }
    }
}

@Composable
private fun ViewModeOptionButton(
    icon: ImageVector,
    contentDesc: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) accentColor else Color.Transparent,
        label = "viewModeBg",
    )
    val tint by animateColorAsState(
        targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "viewModeTint",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = contentDesc
                selected = isSelected
            }
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun ShoppingItemListRow(
    item: ShoppingItemEntity,
    shoppingType: ShoppingType,
    isOnlineMode: Boolean,
    onToggleChecked: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onComparePrices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = remember(item.id, shoppingType) { cardPaletteFor(item.id, shoppingType) }
    val cheapest = remember(item) { item.cheapestStorePrice() }
    val toggleLabel = stringResource(R.string.action_toggle_item)
    val decLabel = stringResource(R.string.action_decrease_qty)
    val incLabel = stringResource(R.string.action_increase_qty)
    val editLabel = stringResource(R.string.action_edit_item)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (item.isChecked) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (item.isChecked) MaterialTheme.colorScheme.outlineVariant else palette.accent.copy(alpha = if (isDark) 0.35f else 0.22f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = palette.accent),
                role = Role.Checkbox,
                onClick = onToggleChecked,
            )
            .semantics { contentDescription = "${item.name}, qty ${item.quantity}, $toggleLabel" }
            .testTag("item_list_${item.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (item.isChecked) 0.68f else 1f)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(if (item.isChecked) palette.accent else palette.accent.copy(alpha = if (isDark) 0.24f else 0.14f)),
            ) {
                Icon(
                    imageVector = if (item.isChecked) Icons.Rounded.Check else shoppingType.icon,
                    contentDescription = null,
                    tint = if (item.isChecked) Color.White else palette.accent,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isOnlineMode && cheapest != null) {
                    Text(
                        text = String.format(Locale.UK, "£%.2f · %s", cheapest.second, cheapest.first.displayName),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cheapest.first.brandColor,
                        maxLines = 1,
                        modifier = Modifier.clickable(onClick = onComparePrices),
                    )
                }
            }

            // Compact inline qty stepper
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !item.isChecked && item.quantity > 1, onClick = onDecrement)
                        .semantics { contentDescription = decLabel },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = if (!item.isChecked && item.quantity > 1) palette.accent else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = "×${item.quantity}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !item.isChecked && item.quantity < 99, onClick = onIncrement)
                        .semantics { contentDescription = incLabel },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (!item.isChecked && item.quantity < 99) palette.accent else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onEdit)
                    .semantics { contentDescription = editLabel },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun ShoppingItemTile(
    item: ShoppingItemEntity,
    shoppingType: ShoppingType,
    isOnlineMode: Boolean,
    onToggleChecked: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    onComparePrices: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = remember(item.id, shoppingType) { cardPaletteFor(item.id, shoppingType) }
    val cheapest = remember(item) { item.cheapestStorePrice() }
    val toggleLabel = stringResource(R.string.action_toggle_item)
    val decLabel = stringResource(R.string.action_decrease_qty)
    val incLabel = stringResource(R.string.action_increase_qty)
    val editLabel = stringResource(R.string.action_edit_item)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (item.isChecked) MaterialTheme.colorScheme.surfaceContainerLow else palette.tint(isDark),
        border = BorderStroke(
            1.2.dp,
            if (item.isChecked) MaterialTheme.colorScheme.outlineVariant else palette.accent.copy(alpha = if (isDark) 0.38f else 0.24f),
        ),
        tonalElevation = if (item.isChecked) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = palette.accent),
                role = Role.Checkbox,
                onClick = onToggleChecked,
            )
            .semantics { contentDescription = "${item.name}, qty ${item.quantity}, $toggleLabel" }
            .testTag("item_tile_${item.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (item.isChecked) 0.7f else 1f),
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(84.dp)
                    .background(if (item.isChecked) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else palette.accent),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (item.isChecked) palette.accent else palette.accent.copy(alpha = if (isDark) 0.3f else 0.18f),
                        ),
                ) {
                    Icon(
                        imageVector = if (item.isChecked) Icons.Rounded.Check else shoppingType.icon,
                        contentDescription = null,
                        tint = if (item.isChecked) Color.White else palette.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isOnlineMode) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (cheapest != null) {
                                        cheapest.first.brandColor.copy(alpha = if (isDark) 0.28f else 0.14f)
                                    } else {
                                        Color.White.copy(alpha = if (isDark) 0.08f else 0.72f)
                                    },
                                )
                                .clickable(onClick = onComparePrices)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CompareArrows,
                                contentDescription = null,
                                tint = cheapest?.first?.brandColor ?: palette.accent,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = cheapest?.let {
                                    String.format(Locale.UK, "£%.2f · %s", it.second, it.first.displayName)
                                } ?: stringResource(R.string.action_compare_prices),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = cheapest?.first?.brandColor ?: palette.accent,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEdit)
                            .semantics { contentDescription = editLabel },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDark) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.9f),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !item.isChecked && item.quantity > 1, onClick = onDecrement)
                                    .semantics { contentDescription = decLabel },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = null,
                                    tint = if (!item.isChecked && item.quantity > 1) palette.accent else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = "×${item.quantity}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !item.isChecked && item.quantity < 99, onClick = onIncrement)
                                    .semantics { contentDescription = incLabel },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = if (!item.isChecked && item.quantity < 99) palette.accent else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
