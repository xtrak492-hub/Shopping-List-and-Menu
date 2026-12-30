package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ListIcon
import com.example.data.ListTheme
import com.example.data.ShoppingCategory
import com.example.data.ShoppingItemEntity
import com.example.ui.BasketUiState
import com.example.ui.components.CategoryFilterPill
import com.example.ui.components.LocalArtImage
import com.example.ui.components.ShoppingItemCard
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun ShopScreen(
    uiState: BasketUiState,
    onSelectCategory: (ShoppingCategory?) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleGroupedView: () -> Unit,
    onToggleCheckedExpanded: () -> Unit,
    onToggleItemChecked: (ShoppingItemEntity) -> Unit,
    onIncrementQty: (ShoppingItemEntity) -> Unit,
    onDecrementQty: (ShoppingItemEntity) -> Unit,
    onEditItem: (ShoppingItemEntity) -> Unit,
    onOpenAddItem: () -> Unit,
    onOpenLists: () -> Unit,
    onEditCurrentList: () -> Unit,
    onRequestClearChecked: () -> Unit,
    onUncheckAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val activeSummary = uiState.activeList
    val activeType = uiState.activeShoppingType
    val listTheme = remember(activeSummary?.list?.themeKey) {
        ListTheme.fromKey(activeSummary?.list?.themeKey ?: ListTheme.EMERALD.key)
    }
    val listIcon = remember(activeSummary?.list?.iconKey) {
        ListIcon.fromKey(activeSummary?.list?.iconKey ?: ListIcon.BASKET.key)
    }
    val typeCategories = remember(activeType) { ShoppingCategory.forType(activeType) }
    val animatedProgress by animateFloatAsState(
        targetValue = activeSummary?.progress ?: 0f,
        animationSpec = spring(stiffness = 220f),
        label = "heroProgress",
    )
    var menuExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columnCount = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 104.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Illustrated Hero Header Card
            item(span = { GridItemSpan(maxLineSpan) }, key = "hero_header") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDark) listTheme.containerDark else Color(0xFFFAF8F3),
                    border = BorderStroke(1.2.dp, listTheme.accent.copy(alpha = if (isDark) 0.38f else 0.22f)),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (!isDark) {
                            LocalArtImage(
                                resId = R.drawable.img_market_banner_1798643766359,
                                contentDescription = stringResource(R.string.cd_market_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(26.dp)),
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color(0xFFFAF8F3).copy(alpha = 0.96f),
                                                0.55f to Color(0xFFFAF8F3).copy(alpha = 0.86f),
                                                1.0f to Color(0xFFFAF8F3).copy(alpha = 0.14f),
                                            ),
                                        ),
                                    ),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                listTheme.accent.copy(alpha = 0.28f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                        ) {
                            // Top row: Food/COSHH pill + Offline icon + actions
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = activeType.accentColor.copy(alpha = if (isDark) 0.30f else 0.16f),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = activeType.icon,
                                                contentDescription = null,
                                                tint = activeType.accentColor,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = activeType.shortLabel.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = activeType.accentColor,
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OfflinePin,
                                                contentDescription = stringResource(R.string.label_offline_badge),
                                                tint = listTheme.accent,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Offline",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = onToggleSearch,
                                        modifier = Modifier.testTag("toggle_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                                            contentDescription = stringResource(R.string.action_search),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    IconButton(
                                        onClick = onToggleGroupedView,
                                        modifier = Modifier.testTag("toggle_view_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isGroupedByCategory) {
                                                Icons.Rounded.GridView
                                            } else {
                                                Icons.Rounded.ViewAgenda
                                            },
                                            contentDescription = if (uiState.isGroupedByCategory) {
                                                stringResource(R.string.label_grid_view)
                                            } else {
                                                stringResource(R.string.label_grouped_view)
                                            },
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            modifier = Modifier.testTag("list_more_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.action_more_options),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                        ) {
                                            if (activeSummary != null) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_rename_list)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onEditCurrentList()
                                                    },
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        if (uiState.isGroupedByCategory) {
                                                            stringResource(R.string.label_grid_view)
                                                        } else {
                                                            stringResource(R.string.label_grouped_view)
                                                        },
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        if (uiState.isGroupedByCategory) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                                        null,
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onToggleGroupedView()
                                                },
                                            )
                                            if (uiState.checkedCount > 0) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_uncheck_all)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onUncheckAll()
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_clear_checked)) },
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onRequestClearChecked()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onOpenLists)
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("switch_list_header"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(listTheme.accent),
                                ) {
                                    Icon(
                                        imageVector = listIcon.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = activeSummary?.list?.name ?: "Daily Food Order",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.nav_lists),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp),
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(0.76f),
                            ) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    color = listTheme.accent,
                                    trackColor = listTheme.accent.copy(alpha = if (isDark) 0.25f else 0.16f),
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                )
                                Text(
                                    text = "${uiState.checkedCount}/${uiState.activeItems.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    uiState.activeItems.isEmpty() -> "Ready to add your first card"
                                    uiState.pendingCount == 0 -> "All picked up!"
                                    uiState.pendingCount == 1 -> "1 card left to buy"
                                    else -> "${uiState.pendingCount} cards left to buy"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Expandable Search Field
            item(span = { GridItemSpan(maxLineSpan) }, key = "search_bar") {
                AnimatedVisibility(
                    visible = uiState.isSearchActive,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.action_search)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = listTheme.accent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                    )
                }
            }

            // Colourful Category Filter Strip (Food OR COSHH categories matching the active list)
            item(span = { GridItemSpan(maxLineSpan) }, key = "category_strip") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    item(key = "all_chip") {
                        CategoryFilterPill(
                            label = stringResource(R.string.label_all),
                            count = uiState.pendingCount,
                            selected = uiState.selectedCategory == null,
                            accentColor = listTheme.accent,
                            icon = null,
                            onClick = { onSelectCategory(null) },
                            modifier = Modifier.testTag("filter_all"),
                        )
                    }
                    items(
                        items = typeCategories.sortedByDescending { uiState.categoryCounts[it] ?: 0 },
                        key = { it.key },
                    ) { category ->
                        CategoryFilterPill(
                            label = category.shortLabel,
                            count = uiState.categoryCounts[category] ?: 0,
                            selected = uiState.selectedCategory == category,
                            accentColor = category.accentColor,
                            icon = category.icon,
                            onClick = {
                                onSelectCategory(if (uiState.selectedCategory == category) null else category)
                            },
                            modifier = Modifier.testTag("filter_${category.key}"),
                        )
                    }
                }
            }

            if (uiState.activeItems.isEmpty() && !uiState.isLoading) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_list") {
                    EmptyStateCard(
                        imageRes = R.drawable.img_empty_basket_1798643766042,
                        imageCd = stringResource(R.string.cd_empty_basket),
                        title = stringResource(R.string.empty_list_title),
                        subtitle = stringResource(R.string.empty_list_subtitle),
                        actionLabel = stringResource(R.string.action_add_item),
                        onAction = onOpenAddItem,
                    )
                }
            } else if (uiState.filteredPendingItems.isEmpty() && uiState.filteredCheckedItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_search") {
                    EmptyStateCard(
                        imageRes = R.drawable.img_empty_basket_1798643766042,
                        imageCd = stringResource(R.string.cd_empty_basket),
                        title = stringResource(R.string.empty_search_title),
                        subtitle = stringResource(R.string.empty_search_subtitle),
                        actionLabel = stringResource(R.string.label_all),
                        onAction = {
                            onSelectCategory(null)
                            onSearchQueryChange("")
                        },
                    )
                }
            } else {
                if (uiState.filteredPendingItems.isEmpty() && uiState.pendingCount == 0 && uiState.selectedCategory == null) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "all_done_banner") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.all_checked_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = stringResource(R.string.all_checked_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }
                } else if (uiState.filteredPendingItems.isNotEmpty()) {
                    if (uiState.isGroupedByCategory) {
                        val grouped = uiState.filteredPendingItems.groupBy { ShoppingCategory.fromKey(it.categoryKey) }
                        ShoppingCategory.entries.filter { grouped.containsKey(it) }.forEach { cat ->
                            val catItems = grouped[cat].orEmpty()
                            item(span = { GridItemSpan(maxLineSpan) }, key = "group_header_${cat.key}") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(cat.accentColor),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${catItems.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cat.accentColor,
                                    )
                                }
                            }
                            items(catItems, key = { "pending_${it.id}" }) { item ->
                                ShoppingItemCard(
                                    item = item,
                                    onToggleChecked = { onToggleItemChecked(item) },
                                    onIncrement = { onIncrementQty(item) },
                                    onDecrement = { onDecrementQty(item) },
                                    onEdit = { onEditItem(item) },
                                )
                            }
                        }
                    } else {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "to_grab_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.label_to_grab)} · ${uiState.filteredPendingItems.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                        items(uiState.filteredPendingItems, key = { "pending_${it.id}" }) { item ->
                            ShoppingItemCard(
                                item = item,
                                onToggleChecked = { onToggleItemChecked(item) },
                                onIncrement = { onIncrementQty(item) },
                                onDecrement = { onDecrementQty(item) },
                                onEdit = { onEditItem(item) },
                            )
                        }
                    }
                }

                if (uiState.filteredCheckedItems.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "in_basket_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onToggleCheckedExpanded)
                                .padding(vertical = 4.dp)
                                .testTag("toggle_in_basket_section"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (uiState.isCheckedExpanded) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${stringResource(R.string.label_in_basket)} · ${uiState.filteredCheckedItems.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = onRequestClearChecked,
                                modifier = Modifier.testTag("clear_checked_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }

                    if (uiState.isCheckedExpanded) {
                        items(uiState.filteredCheckedItems, key = { "checked_${it.id}" }) { item ->
                            ShoppingItemCard(
                                item = item,
                                onToggleChecked = { onToggleItemChecked(item) },
                                onIncrement = { onIncrementQty(item) },
                                onDecrement = { onDecrementQty(item) },
                                onEdit = { onEditItem(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    imageRes: Int,
    imageCd: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            LocalArtImage(
                resId = imageRes,
                contentDescription = imageCd,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(170.dp)
                    .clip(RoundedCornerShape(20.dp)),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_action"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}
