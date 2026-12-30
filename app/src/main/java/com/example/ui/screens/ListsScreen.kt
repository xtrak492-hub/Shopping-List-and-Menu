package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ListIcon
import com.example.data.ListTheme
import com.example.data.ShoppingCategory
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingListSummary
import com.example.data.ShoppingType
import com.example.ui.BasketUiState
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.LocalArtImage
import com.example.ui.components.ProgressRing
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun ListsScreen(
    uiState: BasketUiState,
    onSelectTypeFilter: (ShoppingType?) -> Unit,
    onSelectList: (Long) -> Unit,
    onCreateList: () -> Unit,
    onEditList: (ShoppingListEntity) -> Unit,
    onDuplicateList: (ShoppingListEntity) -> Unit,
    onRequestDeleteList: (ShoppingListEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val foodCount = remember(uiState.listSummaries) { uiState.listSummaries.count { it.shoppingType == ShoppingType.FOOD } }
    val coshhCount = remember(uiState.listSummaries) { uiState.listSummaries.count { it.shoppingType == ShoppingType.COSHH } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 104.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Illustrated Header Banner
            item(span = { GridItemSpan(maxLineSpan) }, key = "lists_banner") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                    ) {
                        LocalArtImage(
                            resId = R.drawable.img_pantry_banner_1798643766202,
                            contentDescription = stringResource(R.string.cd_pantry_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.58f),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.label_my_lists),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "$foodCount Food · $coshhCount COSHH · Saved offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                    }
                }
            }

            // Food vs COSHH Filter Bar
            item(span = { GridItemSpan(maxLineSpan) }, key = "type_filter_bar") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CategoryFilterPill(
                        label = stringResource(R.string.label_all),
                        count = uiState.listSummaries.size,
                        selected = uiState.listsTypeFilter == null,
                        accentColor = MaterialTheme.colorScheme.primary,
                        icon = null,
                        onClick = { onSelectTypeFilter(null) },
                        modifier = Modifier.testTag("lists_filter_all"),
                    )
                    CategoryFilterPill(
                        label = stringResource(R.string.label_food),
                        count = foodCount,
                        selected = uiState.listsTypeFilter == ShoppingType.FOOD,
                        accentColor = ShoppingType.FOOD.accentColor,
                        icon = ShoppingType.FOOD.icon,
                        onClick = { onSelectTypeFilter(ShoppingType.FOOD) },
                        modifier = Modifier.testTag("lists_filter_food"),
                    )
                    CategoryFilterPill(
                        label = stringResource(R.string.label_coshh),
                        count = coshhCount,
                        selected = uiState.listsTypeFilter == ShoppingType.COSHH,
                        accentColor = ShoppingType.COSHH.accentColor,
                        icon = ShoppingType.COSHH.icon,
                        onClick = { onSelectTypeFilter(ShoppingType.COSHH) },
                        modifier = Modifier.testTag("lists_filter_coshh"),
                    )
                }
            }

            if (uiState.filteredListSummaries.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_lists") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.empty_lists_title),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.empty_lists_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onCreateList,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(48.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.action_new_list))
                            }
                        }
                    }
                }
            } else {
                items(uiState.filteredListSummaries, key = { it.list.id }) { summary ->
                    ShoppingListCard(
                        summary = summary,
                        isActive = summary.list.id == uiState.activeListId,
                        isDark = isDark,
                        onOpen = { onSelectList(summary.list.id) },
                        onEdit = { onEditList(summary.list) },
                        onDuplicate = { onDuplicateList(summary.list) },
                        onDelete = { onRequestDeleteList(summary.list) },
                    )
                }

                item(key = "create_list_tile") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onCreateList)
                            .testTag("create_new_list_card"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.action_new_list),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingListCard(
    summary: ShoppingListSummary,
    isActive: Boolean,
    isDark: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = remember(summary.list.themeKey) { ListTheme.fromKey(summary.list.themeKey) }
    val icon = remember(summary.list.iconKey) { ListIcon.fromKey(summary.list.iconKey) }
    val type = summary.shoppingType
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = theme.container(isDark),
        border = BorderStroke(
            width = if (isActive) 2.2.dp else 1.2.dp,
            color = if (isActive) theme.accent else theme.accent.copy(alpha = if (isDark) 0.35f else 0.22f),
        ),
        tonalElevation = if (isActive) 2.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("list_card_${summary.list.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(theme.accent),
                ) {
                    Icon(
                        imageVector = icon.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = summary.list.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active list",
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = type.accentColor.copy(alpha = if (isDark) 0.28f else 0.16f),
                        ) {
                            Text(
                                text = type.shortLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = type.accentColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }

                        if (summary.list.linkedMenuId != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestaurantMenu,
                                        contentDescription = null,
                                        tint = theme.accent,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(R.string.label_linked_to_menu),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_rename_list)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_duplicate_list)) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete_list)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (summary.categoryKeys.isEmpty()) {
                        Text(
                            text = "Tap to start adding cards",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.accent,
                        )
                    } else {
                        summary.categoryKeys.forEach { key ->
                            val cat = remember(key) { ShoppingCategory.fromKey(key) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.label,
                                    tint = cat.accentColor,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when {
                                summary.totalCount == 0 -> "Empty"
                                summary.remainingCount == 0 -> "Done!"
                                else -> "${summary.remainingCount} left"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                ProgressRing(
                    progress = summary.progress,
                    color = theme.accent,
                    trackColor = theme.accent.copy(alpha = 0.18f),
                    size = 48.dp,
                    strokeWidth = 5.dp,
                    centerText = "${(summary.progress * 100).toInt()}%",
                )
            }
        }
    }
}
