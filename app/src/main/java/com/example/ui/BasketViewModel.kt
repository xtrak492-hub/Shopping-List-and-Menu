package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DraftIngredient
import com.example.data.MenuEntity
import com.example.data.MenuWithIngredients
import com.example.data.ShoppingCategory
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingListSummary
import com.example.data.ShoppingRepository
import com.example.data.ShoppingType
import com.example.data.StaplePreset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class BasketDestination {
    SHOP,
    MENUS,
    LISTS,
}

sealed interface SnackbarMessage {
    data class Info(val text: String) : SnackbarMessage
    data class ItemDeleted(val item: ShoppingItemEntity) : SnackbarMessage
    data class CheckedCleared(val items: List<ShoppingItemEntity>) : SnackbarMessage
}

data class BasketUiState(
    val isLoading: Boolean = true,
    val destination: BasketDestination = BasketDestination.SHOP,
    val listSummaries: List<ShoppingListSummary> = emptyList(),
    val filteredListSummaries: List<ShoppingListSummary> = emptyList(),
    val listsTypeFilter: ShoppingType? = null,
    val menus: List<MenuWithIngredients> = emptyList(),
    val activeList: ShoppingListSummary? = null,
    val activeItems: List<ShoppingItemEntity> = emptyList(),
    val filteredPendingItems: List<ShoppingItemEntity> = emptyList(),
    val filteredCheckedItems: List<ShoppingItemEntity> = emptyList(),
    val categoryCounts: Map<ShoppingCategory, Int> = emptyMap(),
    val selectedCategory: ShoppingCategory? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isGroupedByCategory: Boolean = false,
    val isCheckedExpanded: Boolean = true,
) {
    val activeListId: Long? get() = activeList?.list?.id
    val activeShoppingType: ShoppingType get() = activeList?.shoppingType ?: ShoppingType.FOOD
    val pendingCount: Int get() = activeItems.count { !it.isChecked }
    val checkedCount: Int get() = activeItems.count { it.isChecked }
}

private data class FilterState(
    val destination: BasketDestination = BasketDestination.SHOP,
    val selectedListId: Long? = null,
    val listsTypeFilter: ShoppingType? = null,
    val selectedCategory: ShoppingCategory? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val isGroupedByCategory: Boolean = false,
    val isCheckedExpanded: Boolean = true,
    val isSeeded: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class BasketViewModel(
    private val repository: ShoppingRepository,
) : ViewModel() {

    private val filters = MutableStateFlow(FilterState())

    private val _snackbarEvents = MutableSharedFlow<SnackbarMessage>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<SnackbarMessage> = _snackbarEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            filters.value = filters.value.copy(isSeeded = true)
        }
    }

    private val activeListIdFlow = combine(
        repository.listSummaries,
        filters,
    ) { summaries, filter ->
        val selected = filter.selectedListId
        when {
            selected != null && summaries.any { it.list.id == selected } -> selected
            summaries.isNotEmpty() -> summaries.first().list.id
            else -> null
        }
    }

    private val activeItemsFlow = activeListIdFlow.flatMapLatest { listId ->
        if (listId == null) flowOf(emptyList()) else repository.observeItems(listId)
    }

    val uiState: StateFlow<BasketUiState> = combine(
        repository.listSummaries,
        repository.menusWithIngredients,
        activeItemsFlow,
        filters,
    ) { summaries, menus, items, filter ->
        val activeSummary = when {
            filter.selectedListId != null ->
                summaries.firstOrNull { it.list.id == filter.selectedListId } ?: summaries.firstOrNull()
            else -> summaries.firstOrNull()
        }

        val activeType = activeSummary?.shoppingType ?: ShoppingType.FOOD
        val relevantCategories = ShoppingCategory.forType(activeType)
        val counts = relevantCategories.associateWith { category ->
            items.count { it.categoryKey == category.key && !it.isChecked }
        }

        val trimmedQuery = filter.searchQuery.trim()
        val matchingItems = items.filter { item ->
            val matchesCategory = filter.selectedCategory == null || item.categoryKey == filter.selectedCategory.key
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.name.contains(trimmedQuery, ignoreCase = true) ||
                item.note.contains(trimmedQuery, ignoreCase = true) ||
                ShoppingCategory.fromKey(item.categoryKey).label.contains(trimmedQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        val pending = matchingItems.filter { !it.isChecked }
        val checked = matchingItems.filter { it.isChecked }

        val filteredLists = if (filter.listsTypeFilter == null) {
            summaries
        } else {
            summaries.filter { it.shoppingType == filter.listsTypeFilter }
        }

        BasketUiState(
            isLoading = !filter.isSeeded && summaries.isEmpty(),
            destination = filter.destination,
            listSummaries = summaries,
            filteredListSummaries = filteredLists,
            listsTypeFilter = filter.listsTypeFilter,
            menus = menus,
            activeList = activeSummary,
            activeItems = items,
            filteredPendingItems = pending,
            filteredCheckedItems = checked,
            categoryCounts = counts,
            selectedCategory = filter.selectedCategory,
            searchQuery = filter.searchQuery,
            isSearchActive = filter.isSearchActive,
            isGroupedByCategory = filter.isGroupedByCategory,
            isCheckedExpanded = filter.isCheckedExpanded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BasketUiState(),
    )

    fun selectDestination(destination: BasketDestination) {
        filters.value = filters.value.copy(destination = destination)
    }

    fun selectListsTypeFilter(type: ShoppingType?) {
        filters.value = filters.value.copy(listsTypeFilter = type)
    }

    fun selectList(listId: Long, switchToShop: Boolean = true) {
        filters.value = filters.value.copy(
            selectedListId = listId,
            selectedCategory = null,
            searchQuery = "",
            isSearchActive = false,
            destination = if (switchToShop) BasketDestination.SHOP else filters.value.destination,
        )
    }

    fun selectCategory(category: ShoppingCategory?) {
        filters.value = filters.value.copy(selectedCategory = category)
    }

    fun toggleSearch() {
        val next = !filters.value.isSearchActive
        filters.value = filters.value.copy(
            isSearchActive = next,
            searchQuery = if (!next) "" else filters.value.searchQuery,
        )
    }

    fun updateSearchQuery(query: String) {
        filters.value = filters.value.copy(searchQuery = query)
    }

    fun toggleGroupedView() {
        filters.value = filters.value.copy(isGroupedByCategory = !filters.value.isGroupedByCategory)
    }

    fun toggleCheckedExpanded() {
        filters.value = filters.value.copy(isCheckedExpanded = !filters.value.isCheckedExpanded)
    }

    fun toggleItemChecked(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.toggleChecked(item)
        }
    }

    fun adjustItemQuantity(item: ShoppingItemEntity, delta: Int) {
        viewModelScope.launch {
            repository.adjustQuantity(item, delta)
        }
    }

    fun addOrEnsureListAndAddItem(
        name: String,
        category: ShoppingCategory,
        quantity: Int,
        unit: String,
        note: String,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val targetListId = ensureActiveListId()
            repository.addItem(
                listId = targetListId,
                name = name,
                categoryKey = category.key,
                quantity = quantity,
                unit = unit,
                note = note,
            )
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Added ${name.trim()}"))
        }
    }

    fun quickAddStaple(preset: StaplePreset) {
        viewModelScope.launch {
            val targetListId = ensureActiveListId()
            repository.addItem(
                listId = targetListId,
                name = preset.name,
                categoryKey = preset.category.key,
                quantity = preset.quantity,
                unit = preset.unit,
                note = "",
            )
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Added ${preset.name}"))
        }
    }

    fun updateItem(
        original: ShoppingItemEntity,
        name: String,
        category: ShoppingCategory,
        quantity: Int,
        unit: String,
        note: String,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateItem(
                original.copy(
                    name = name.trim(),
                    categoryKey = category.key,
                    quantity = quantity.coerceAtLeast(1),
                    unit = unit,
                    note = note.trim(),
                ),
            )
        }
    }

    fun deleteItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
            _snackbarEvents.tryEmit(SnackbarMessage.ItemDeleted(item))
        }
    }

    fun undoDeleteItem(item: ShoppingItemEntity) {
        viewModelScope.launch {
            repository.restoreItem(item)
        }
    }

    fun clearCheckedItems() {
        val listId = uiState.value.activeListId ?: return
        viewModelScope.launch {
            val removed = repository.clearChecked(listId)
            if (removed.isNotEmpty()) {
                _snackbarEvents.tryEmit(SnackbarMessage.CheckedCleared(removed))
            }
        }
    }

    fun undoClearChecked(items: List<ShoppingItemEntity>) {
        viewModelScope.launch {
            repository.restoreItems(items)
        }
    }

    fun uncheckAllItems() {
        val listId = uiState.value.activeListId ?: return
        viewModelScope.launch {
            repository.uncheckAll(listId)
            _snackbarEvents.tryEmit(SnackbarMessage.Info("All cards moved back to To Buy"))
        }
    }

    // Menu actions — creating a menu ALWAYS creates a matching shopping list with the same name
    fun createMenu(
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val (_, listId) = repository.createMenuWithLinkedList(
                name = name,
                dishesNote = dishesNote,
                themeKey = themeKey,
                ingredients = ingredients,
            )
            filters.value = filters.value.copy(selectedListId = listId)
            val suffix = if (ingredients.isNotEmpty()) " with ${ingredients.size} ingredients" else ""
            _snackbarEvents.tryEmit(
                SnackbarMessage.Info("Created \"${name.trim()}\" list$suffix"),
            )
        }
    }

    fun updateMenu(
        original: MenuEntity,
        name: String,
        dishesNote: String,
        themeKey: String,
        ingredients: List<DraftIngredient>,
        syncToList: Boolean,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateMenu(original, name, dishesNote, themeKey, ingredients)
            if (syncToList) {
                val updatedMenu = original.copy(
                    name = name.trim(),
                    dishesNote = dishesNote.trim(),
                    themeKey = themeKey,
                )
                val (_, added) = repository.syncMenuIngredientsToList(updatedMenu)
                _snackbarEvents.tryEmit(
                    SnackbarMessage.Info(
                        if (added > 0) "Synced $added new ingredients to \"${name.trim()}\""
                        else "Saved \"${name.trim()}\"",
                    ),
                )
            } else {
                _snackbarEvents.tryEmit(SnackbarMessage.Info("Updated \"${name.trim()}\""))
            }
        }
    }

    fun deleteMenu(menu: MenuEntity) {
        viewModelScope.launch {
            repository.deleteMenu(menu)
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Deleted menu \"${menu.name}\""))
        }
    }

    fun addMenuIngredientsToList(menu: MenuEntity, targetListId: Long? = null, openListAfter: Boolean = true) {
        viewModelScope.launch {
            val (resolvedListId, added) = repository.syncMenuIngredientsToList(menu, targetListId)
            val message = when {
                added > 0 -> "Added $added ingredients to \"${menu.name}\""
                else -> "All ingredients from \"${menu.name}\" are already on the list"
            }
            _snackbarEvents.tryEmit(SnackbarMessage.Info(message))
            if (openListAfter) {
                filters.value = filters.value.copy(
                    selectedListId = resolvedListId,
                    selectedCategory = null,
                    destination = BasketDestination.SHOP,
                )
            }
        }
    }

    fun openMenuLinkedList(menu: MenuEntity) {
        viewModelScope.launch {
            val linkedId = menu.linkedListId
            if (linkedId != null && uiState.value.listSummaries.any { it.list.id == linkedId }) {
                selectList(linkedId, switchToShop = true)
            } else {
                // Re-create the matching shopping list if the user previously deleted it
                addMenuIngredientsToList(menu, targetListId = null, openListAfter = true)
            }
        }
    }

    fun createList(
        name: String,
        themeKey: String,
        iconKey: String,
        shoppingTypeKey: String,
        openAfterCreate: Boolean = true,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createList(name, themeKey, iconKey, shoppingTypeKey)
            filters.value = filters.value.copy(
                selectedListId = newId,
                selectedCategory = null,
                destination = if (openAfterCreate) BasketDestination.SHOP else filters.value.destination,
            )
            val typeLabel = ShoppingType.fromKey(shoppingTypeKey).shortLabel
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Created $typeLabel list \"${name.trim()}\""))
        }
    }

    fun updateList(original: ShoppingListEntity, name: String, themeKey: String, iconKey: String, shoppingTypeKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateList(
                original.copy(
                    name = name.trim(),
                    themeKey = themeKey,
                    iconKey = iconKey,
                    shoppingTypeKey = shoppingTypeKey,
                ),
            )
        }
    }

    fun duplicateList(list: ShoppingListEntity) {
        viewModelScope.launch {
            val copyId = repository.duplicateList(list)
            filters.value = filters.value.copy(selectedListId = copyId)
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Duplicated ${list.name}"))
        }
    }

    fun deleteList(list: ShoppingListEntity) {
        viewModelScope.launch {
            repository.deleteList(list)
            if (filters.value.selectedListId == list.id) {
                filters.value = filters.value.copy(selectedListId = null, selectedCategory = null)
            }
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Deleted ${list.name}"))
        }
    }

    private suspend fun ensureActiveListId(): Long {
        val current = uiState.value.activeListId
        if (current != null) return current
        val newId = repository.createList("Daily Food Order", "emerald", "basket", ShoppingType.FOOD.key)
        filters.value = filters.value.copy(selectedListId = newId)
        return newId
    }
}
