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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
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
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingViewMode
import com.example.ui.BasketUiState
import com.example.ui.components.LocalArtImage
import com.example.ui.components.ShoppingItemCard
import com.example.ui.components.ShoppingItemListRow
import com.example.ui.components.ShoppingItemTile
import com.example.ui.components.ViewModeSwitcher
import com.example.ui.theme.LocalIsDarkTheme
import java.util.Locale

@Composable
fun ShopScreen(
    uiState: BasketUiState,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleCheckedExpanded: () -> Unit,
    onToggleItemChecked: (ShoppingItemEntity) -> Unit,
    onIncrementQty: (ShoppingItemEntity) -> Unit,
    onDecrementQty: (ShoppingItemEntity) -> Unit,
    onEditItem: (ShoppingItemEntity) -> Unit,
    onComparePrices: (ShoppingItemEntity) -> Unit,
    onOpenAddItem: () -> Unit,
    onOpenLists: () -> Unit,
    onEditCurrentList: () -> Unit,
    onPrintList: () -> Unit,
    onSwitchMode: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onRequestClearChecked: () -> Unit,
    onUncheckAll: () -> Unit,
    onSelectViewMode: (ShoppingViewMode) -> Unit,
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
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

                                    // Mode switcher chip
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onSwitchMode)
                                            .testTag("mode_status_chip"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (uiState.isOnlineMode) Icons.Rounded.Public else Icons.Rounded.CloudOff,
                                                contentDescription = stringResource(R.string.action_switch_mode),
                                                tint = if (uiState.isOnlineMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(
                                                    if (uiState.isOnlineMode) R.string.label_online_badge else R.string.label_offline_badge,
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (uiState.isOnlineMode) {
                                        IconButton(
                                            onClick = onCheckForUpdates,
                                            modifier = Modifier.testTag("shop_check_updates_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SystemUpdate,
                                                contentDescription = stringResource(R.string.action_check_updates),
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (activeSummary != null) {
                                        IconButton(
                                            onClick = onPrintList,
                                            modifier = Modifier.testTag("print_list_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Print,
                                                contentDescription = stringResource(R.string.action_print_list),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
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
                                            if (uiState.isOnlineMode) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Text("${stringResource(R.string.action_check_updates)} (v${com.example.update.AppUpdater.currentVersionName})")
                                                    },
                                                    leadingIcon = { Icon(Icons.Rounded.SystemUpdate, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onCheckForUpdates()
                                                    },
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.action_switch_mode)) },
                                                leadingIcon = {
                                                    Icon(
                                                        if (uiState.isOnlineMode) Icons.Rounded.CloudOff else Icons.Rounded.Public,
                                                        null,
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onSwitchMode()
                                                },
                                            )
                                            if (activeSummary != null) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_print_list)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Print, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onPrintList()
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.action_rename_list)) },
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        onEditCurrentList()
                                                    },
                                                )
                                            }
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
                                    text = activeSummary?.list?.name ?: "Shopping List",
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(0.84f),
                            ) {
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

                                if (uiState.isOnlineMode && (activeSummary?.estimatedBestTotal ?: 0.0) > 0.0) {
                                    Text(
                                        text = String.format(Locale.UK, "Est. £%.2f", activeSummary!!.estimatedBestTotal),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = listTheme.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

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

            if (uiState.activeItems.isEmpty()) {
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
                        actionLabel = stringResource(R.string.action_clear_search),
                        onAction = { onSearchQueryChange("") },
                    )
                }
            } else {
                if (uiState.filteredPendingItems.isEmpty() && uiState.pendingCount == 0) {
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
                            ViewModeSwitcher(
                                currentMode = uiState.shoppingViewMode,
                                accentColor = listTheme.accent,
                                onSelectMode = onSelectViewMode,
                            )
                        }
                    }
                    items(
                        items = uiState.filteredPendingItems,
                        key = { "pending_${uiState.shoppingViewMode.key}_${it.id}" },
                        span = {
                            if (uiState.shoppingViewMode == ShoppingViewMode.GRID) {
                                GridItemSpan(1)
                            } else {
                                GridItemSpan(maxLineSpan)
                            }
                        },
                    ) { item ->
                        when (uiState.shoppingViewMode) {
                            ShoppingViewMode.LIST -> ShoppingItemListRow(
                                item = item,
                                shoppingType = activeType,
                                isOnlineMode = uiState.isOnlineMode,
                                onToggleChecked = { onToggleItemChecked(item) },
                                onIncrement = { onIncrementQty(item) },
                                onDecrement = { onDecrementQty(item) },
                                onEdit = { onEditItem(item) },
                                onComparePrices = { onComparePrices(item) },
                            )
                            ShoppingViewMode.TILE -> ShoppingItemTile(
                                item = item,
                                shoppingType = activeType,
                                isOnlineMode = uiState.isOnlineMode,
                                onToggleChecked = { onToggleItemChecked(item) },
                                onIncrement = { onIncrementQty(item) },
                                onDecrement = { onDecrementQty(item) },
                                onEdit = { onEditItem(item) },
                                onComparePrices = { onComparePrices(item) },
                            )
                            ShoppingViewMode.GRID -> ShoppingItemCard(
                                item = item,
                                shoppingType = activeType,
                                isOnlineMode = uiState.isOnlineMode,
                                onToggleChecked = { onToggleItemChecked(item) },
                                onIncrement = { onIncrementQty(item) },
                                onDecrement = { onDecrementQty(item) },
                                onEdit = { onEditItem(item) },
                                onComparePrices = { onComparePrices(item) },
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
                        items(
                            items = uiState.filteredCheckedItems,
                            key = { "checked_${uiState.shoppingViewMode.key}_${it.id}" },
                            span = {
                                if (uiState.shoppingViewMode == ShoppingViewMode.GRID) {
                                    GridItemSpan(1)
                                } else {
                                    GridItemSpan(maxLineSpan)
                                }
                            },
                        ) { item ->
                            when (uiState.shoppingViewMode) {
                                ShoppingViewMode.LIST -> ShoppingItemListRow(
                                    item = item,
                                    shoppingType = activeType,
                                    isOnlineMode = uiState.isOnlineMode,
                                    onToggleChecked = { onToggleItemChecked(item) },
                                    onIncrement = { onIncrementQty(item) },
                                    onDecrement = { onDecrementQty(item) },
                                    onEdit = { onEditItem(item) },
                                    onComparePrices = { onComparePrices(item) },
                                )
                                ShoppingViewMode.TILE -> ShoppingItemTile(
                                    item = item,
                                    shoppingType = activeType,
                                    isOnlineMode = uiState.isOnlineMode,
                                    onToggleChecked = { onToggleItemChecked(item) },
                                    onIncrement = { onIncrementQty(item) },
                                    onDecrement = { onDecrementQty(item) },
                                    onEdit = { onEditItem(item) },
                                    onComparePrices = { onComparePrices(item) },
                                )
                                ShoppingViewMode.GRID -> ShoppingItemCard(
                                    item = item,
                                    shoppingType = activeType,
                                    isOnlineMode = uiState.isOnlineMode,
                                    onToggleChecked = { onToggleItemChecked(item) },
                                    onIncrement = { onIncrementQty(item) },
                                    onDecrement = { onDecrementQty(item) },
                                    onEdit = { onEditItem(item) },
                                    onComparePrices = { onComparePrices(item) },
                                )
                            }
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
