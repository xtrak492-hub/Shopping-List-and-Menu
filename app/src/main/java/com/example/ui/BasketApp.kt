package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.print.printShoppingList
import com.example.data.MenuEntity
import com.example.data.MenuWithIngredients
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.ui.components.AddOrEditItemSheet
import com.example.ui.components.ListEditorSheet
import com.example.ui.components.MenuEditorSheet
import com.example.ui.components.PriceCompareSheet
import com.example.ui.components.UpdateDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.MenusScreen
import com.example.ui.screens.ModeChooserScreen
import com.example.ui.screens.ShopScreen
import com.example.update.AppUpdater
import com.example.update.UpdateState
import kotlinx.coroutines.launch

private data class NavEntry(
    val destination: BasketDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NavEntries = listOf(
    NavEntry(
        destination = BasketDestination.SHOP,
        labelRes = R.string.nav_shop,
        selectedIcon = Icons.Rounded.ShoppingBasket,
        unselectedIcon = Icons.Outlined.ShoppingBasket,
        testTag = "nav_shop",
    ),
    NavEntry(
        destination = BasketDestination.MENUS,
        labelRes = R.string.nav_menus,
        selectedIcon = Icons.Rounded.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu,
        testTag = "nav_menus",
    ),
    NavEntry(
        destination = BasketDestination.LISTS,
        labelRes = R.string.nav_lists,
        selectedIcon = Icons.Rounded.FolderCopy,
        unselectedIcon = Icons.Outlined.FolderCopy,
        testTag = "nav_lists",
    ),
)

private val ChatNavEntry = NavEntry(
    destination = BasketDestination.CHAT,
    labelRes = R.string.nav_chat,
    selectedIcon = Icons.Rounded.AutoAwesome,
    unselectedIcon = Icons.Outlined.AutoAwesome,
    testTag = "nav_chat",
)

@Composable
fun BasketApp(
    viewModel: BasketViewModel,
    chatViewModel: ChatViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val chatUiState by chatViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isOnlineMode, uiState.destination) {
        if (!uiState.isOnlineMode && uiState.destination == BasketDestination.CHAT) {
            viewModel.selectDestination(BasketDestination.SHOP)
        }
    }

    val visibleNavEntries = remember(uiState.isOnlineMode) {
        if (uiState.isOnlineMode) NavEntries + ChatNavEntry else NavEntries
    }

    if (!uiState.hasChosenMode) {
        ModeChooserScreen(
            onChooseOffline = { viewModel.chooseMode(online = false) },
            onChooseOnline = { viewModel.chooseMode(online = true) },
        )
        return
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showItemSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }
    var comparingItem by remember { mutableStateOf<ShoppingItemEntity?>(null) }

    var showListSheet by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<ShoppingListEntity?>(null) }

    var showMenuSheet by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<MenuWithIngredients?>(null) }

    var pendingDeleteList by remember { mutableStateOf<ShoppingListEntity?>(null) }
    var pendingDeleteMenu by remember { mutableStateOf<MenuEntity?>(null) }
    var showClearCheckedConfirm by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var hasAutoCheckedUpdate by remember { mutableStateOf(false) }
    val upToDateLabel = stringResource(R.string.update_up_to_date)

    fun runUpdateCheck(manual: Boolean) {
        if (updateState is UpdateState.Checking || updateState is UpdateState.Downloading) return
        updateState = UpdateState.Checking
        coroutineScope.launch {
            AppUpdater.checkForUpdate()
                .onSuccess { release ->
                    if (release != null) {
                        updateState = UpdateState.Available(release)
                    } else {
                        updateState = UpdateState.Idle
                        if (manual) {
                            snackbarHostState.showSnackbar(
                                message = "$upToDateLabel (v${AppUpdater.currentVersionName})",
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                }
                .onFailure { err ->
                    updateState = UpdateState.Idle
                    if (manual) {
                        snackbarHostState.showSnackbar(
                            message = err.localizedMessage ?: "Could not check for updates right now.",
                            duration = SnackbarDuration.Short,
                        )
                    }
                }
        }
    }

    LaunchedEffect(uiState.hasChosenMode, uiState.isOnlineMode) {
        if (uiState.hasChosenMode && uiState.isOnlineMode && !hasAutoCheckedUpdate) {
            hasAutoCheckedUpdate = true
            runUpdateCheck(manual = false)
        }
    }

    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            when (event) {
                is SnackbarMessage.Info -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short,
                    )
                }

                is SnackbarMessage.ItemDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Removed ${event.item.name}",
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteItem(event.item)
                    }
                }

                is SnackbarMessage.CheckedCleared -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Cleared ${event.items.size} ticked cards",
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoClearChecked(event.items)
                    }
                }
            }
        }
    }

    BackHandler(
        enabled = uiState.destination != BasketDestination.SHOP || uiState.isSearchActive,
    ) {
        when {
            uiState.isSearchActive -> viewModel.toggleSearch()
            uiState.destination != BasketDestination.SHOP -> viewModel.selectDestination(BasketDestination.SHOP)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        visibleNavEntries.forEach { entry ->
                            val selected = uiState.destination == entry.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(entry.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.testTag(entry.testTag),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (uiState.destination != BasketDestination.CHAT) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            when (uiState.destination) {
                                BasketDestination.LISTS -> {
                                    editingList = null
                                    showListSheet = true
                                }
                                BasketDestination.MENUS -> {
                                    editingMenu = null
                                    showMenuSheet = true
                                }
                                BasketDestination.SHOP -> {
                                    editingItem = null
                                    showItemSheet = true
                                }
                                BasketDestination.CHAT -> Unit
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = {
                            Text(
                                text = when (uiState.destination) {
                                    BasketDestination.LISTS -> stringResource(R.string.action_new_list)
                                    BasketDestination.MENUS -> stringResource(R.string.action_new_menu)
                                    BasketDestination.SHOP -> stringResource(R.string.action_add_item)
                                    BasketDestination.CHAT -> ""
                                },
                            )
                        },
                        modifier = Modifier.testTag("primary_fab"),
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        visibleNavEntries.forEach { entry ->
                            val selected = uiState.destination == entry.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectDestination(entry.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                        contentDescription = null,
                                    )
                                },
                                label = { Text(stringResource(entry.labelRes)) },
                                modifier = Modifier.testTag(entry.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.destination) {
                        BasketDestination.SHOP -> ShopScreen(
                            uiState = uiState,
                            onToggleSearch = viewModel::toggleSearch,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onToggleCheckedExpanded = viewModel::toggleCheckedExpanded,
                            onToggleItemChecked = viewModel::toggleItemChecked,
                            onIncrementQty = { viewModel.adjustItemQuantity(it, 1) },
                            onDecrementQty = { viewModel.adjustItemQuantity(it, -1) },
                            onEditItem = { item ->
                                editingItem = item
                                showItemSheet = true
                            },
                            onComparePrices = { item ->
                                comparingItem = item
                            },
                            onOpenAddItem = {
                                editingItem = null
                                showItemSheet = true
                            },
                            onOpenLists = { viewModel.selectDestination(BasketDestination.LISTS) },
                            onEditCurrentList = {
                                uiState.activeList?.list?.let {
                                    editingList = it
                                    showListSheet = true
                                }
                            },
                            onPrintList = {
                                uiState.activeList?.list?.let { active ->
                                    printShoppingList(
                                        context = context,
                                        list = active,
                                        items = uiState.activeItems,
                                        includePrices = uiState.isOnlineMode,
                                    )
                                }
                            },
                            onSwitchMode = viewModel::reopenModeChooser,
                            onCheckForUpdates = { runUpdateCheck(manual = true) },
                            onRequestClearChecked = { showClearCheckedConfirm = true },
                            onUncheckAll = viewModel::uncheckAllItems,
                            onSelectViewMode = viewModel::setShoppingViewMode,
                        )

                        BasketDestination.MENUS -> MenusScreen(
                            uiState = uiState,
                            onCreateMenu = {
                                editingMenu = null
                                showMenuSheet = true
                            },
                            onEditMenu = { menu ->
                                editingMenu = menu
                                showMenuSheet = true
                            },
                            onAddIngredientsToList = { menu ->
                                viewModel.addMenuIngredientsToList(menu, openListAfter = true)
                            },
                            onOpenLinkedList = viewModel::openMenuLinkedList,
                            onRequestDeleteMenu = { pendingDeleteMenu = it },
                        )

                        BasketDestination.LISTS -> ListsScreen(
                            uiState = uiState,
                            onSelectTypeFilter = viewModel::selectListsTypeFilter,
                            onSelectList = { viewModel.selectList(it) },
                            onCreateList = {
                                editingList = null
                                showListSheet = true
                            },
                            onEditList = { list ->
                                editingList = list
                                showListSheet = true
                            },
                            onPrintList = { list ->
                                viewModel.loadItemsForPrint(list.id) { items ->
                                    printShoppingList(
                                        context = context,
                                        list = list,
                                        items = items,
                                        includePrices = uiState.isOnlineMode,
                                    )
                                }
                            },
                            onDuplicateList = viewModel::duplicateList,
                            onRequestDeleteList = { pendingDeleteList = it },
                        )

                        BasketDestination.CHAT -> ChatScreen(
                            uiState = chatUiState,
                            activeListName = uiState.activeList?.list?.name,
                            voiceReplyEnabled = uiState.voiceReplyEnabled,
                            onToggleVoiceReply = viewModel::toggleVoiceReplyEnabled,
                            onSendMessage = { text ->
                                chatViewModel.sendMessage(
                                    rawText = text,
                                    activeListId = uiState.activeList?.list?.id,
                                    onActiveListSuggested = { newListId ->
                                        viewModel.selectList(newListId, switchToShop = false)
                                    },
                                )
                            },
                            onClearChat = chatViewModel::clearChat,
                            onDismissError = chatViewModel::dismissError,
                            onViewShop = { viewModel.selectDestination(BasketDestination.SHOP) },
                            onCheckForUpdates = { runUpdateCheck(manual = true) },
                        )
                    }
                }
            }
        }
    }

    if (showItemSheet) {
        AddOrEditItemSheet(
            editingItem = editingItem,
            shoppingType = uiState.activeShoppingType,
            onDismiss = { showItemSheet = false },
            onSave = { name, quantity ->
                val target = editingItem
                if (target == null) {
                    viewModel.addOrEnsureListAndAddItem(name, quantity)
                } else {
                    viewModel.updateItem(target, name, quantity)
                }
            },
            onDelete = viewModel::deleteItem,
        )
    }

    comparingItem?.let { item ->
        PriceCompareSheet(
            item = item,
            onDismiss = { comparingItem = null },
            onSavePrices = { tesco, asda, lidl, morrisons, aldi ->
                viewModel.updateItemPrices(item, tesco, asda, lidl, morrisons, aldi)
            },
        )
    }

    if (showListSheet) {
        ListEditorSheet(
            editingList = editingList,
            onDismiss = { showListSheet = false },
            onSave = { name, themeKey, iconKey, shoppingTypeKey ->
                val target = editingList
                if (target == null) {
                    viewModel.createList(name, themeKey, iconKey, shoppingTypeKey)
                } else {
                    viewModel.updateList(target, name, themeKey, iconKey, shoppingTypeKey)
                }
            },
        )
    }

    if (showMenuSheet) {
        MenuEditorSheet(
            editingMenu = editingMenu,
            onDismiss = { showMenuSheet = false },
            onSave = { name, dishesNote, themeKey, ingredients, syncToList ->
                val target = editingMenu
                if (target == null) {
                    viewModel.createMenu(name, dishesNote, themeKey, ingredients)
                } else {
                    viewModel.updateMenu(target.menu, name, dishesNote, themeKey, ingredients, syncToList)
                }
            },
        )
    }

    pendingDeleteList?.let { listToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteList = null },
            title = { Text(stringResource(R.string.confirm_delete_list_title)) },
            text = { Text(stringResource(R.string.confirm_delete_list_body)) },
            dismissButton = {
                TextButton(onClick = { pendingDeleteList = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteList(listToDelete)
                        pendingDeleteList = null
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
        )
    }

    pendingDeleteMenu?.let { menuToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMenu = null },
            title = { Text(stringResource(R.string.confirm_delete_menu_title)) },
            text = { Text(stringResource(R.string.confirm_delete_menu_body)) },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMenu = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.deleteMenu(menuToDelete)
                        pendingDeleteMenu = null
                    },
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
        )
    }

    if (showClearCheckedConfirm) {
        AlertDialog(
            onDismissRequest = { showClearCheckedConfirm = false },
            title = { Text(stringResource(R.string.confirm_clear_checked_title)) },
            text = { Text(stringResource(R.string.confirm_clear_checked_body)) },
            dismissButton = {
                TextButton(onClick = { showClearCheckedConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.clearCheckedItems()
                        showClearCheckedConfirm = false
                    },
                ) {
                    Text(stringResource(R.string.action_clear_checked))
                }
            },
        )
    }

    if (updateState != UpdateState.Idle && updateState != UpdateState.Checking) {
        UpdateDialog(
            state = updateState,
            onDismiss = { updateState = UpdateState.Idle },
            onStartDownload = {
                val available = updateState as? UpdateState.Available ?: return@UpdateDialog
                val release = available.release
                updateState = UpdateState.Downloading(release, 0L, release.apkSizeBytes)
                coroutineScope.launch {
                    AppUpdater.downloadApk(
                        context = context,
                        release = release,
                        onProgress = { dl, total ->
                            updateState = UpdateState.Downloading(release, dl, total)
                        },
                    ).onSuccess { apkFile ->
                        if (AppUpdater.canInstallPackages(context)) {
                            val launched = AppUpdater.launchApkInstaller(context, apkFile)
                            updateState = if (launched) {
                                UpdateState.Idle
                            } else {
                                UpdateState.ReadyToInstall(release, apkFile)
                            }
                        } else {
                            updateState = UpdateState.NeedsInstallPermission(release, apkFile)
                        }
                    }.onFailure { err ->
                        updateState = UpdateState.Idle
                        snackbarHostState.showSnackbar(
                            message = err.localizedMessage ?: "Update download failed.",
                            duration = SnackbarDuration.Short,
                        )
                    }
                }
            },
            onOpenPermissionSettings = {
                AppUpdater.openInstallPermissionSettings(context)
            },
            onInstallNow = {
                val apkFile = when (val s = updateState) {
                    is UpdateState.NeedsInstallPermission -> s.apkFile
                    is UpdateState.ReadyToInstall -> s.apkFile
                    else -> null
                } ?: return@UpdateDialog
                if (AppUpdater.canInstallPackages(context)) {
                    if (AppUpdater.launchApkInstaller(context, apkFile)) {
                        updateState = UpdateState.Idle
                    }
                } else {
                    AppUpdater.openInstallPermissionSettings(context)
                }
            },
        )
    }
}
