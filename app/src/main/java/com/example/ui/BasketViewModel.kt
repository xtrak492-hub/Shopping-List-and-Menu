package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MealKit
import com.example.data.ShoppingCategory
import com.example.data.ShoppingItemEntity
import com.example.data.ShoppingListEntity
import com.example.data.ShoppingListSummary
import com.example.data.ShoppingRepository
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
    AISLES,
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
    val pendingCount: Int get() = activeItems.count { !it.isChecked }
    val checkedCount: Int get() = activeItems.count { it.isChecked }
}

private data class FilterState(
    val destination: BasketDestination = BasketDestination.SHOP,
    val selectedListId: Long? = null,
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
        activeItemsFlow,
        filters,
    ) { summaries, items, filter ->
        val activeSummary = when {
            filter.selectedListId != null ->
                summaries.firstOrNull { it.list.id == filter.selectedListId } ?: summaries.firstOrNull()
            else -> summaries.firstOrNull()
        }

        val counts = ShoppingCategory.entries.associateWith { category ->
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

        BasketUiState(
            isLoading = !filter.isSeeded && summaries.isEmpty(),
            destination = filter.destination,
            listSummaries = summaries,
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

    fun selectList(listId: Long, switchToShop: Boolean = true) {
        filters.value = filters.value.copy(
            selectedListId = listId,
            selectedCategory = null,
            searchQuery = "",
            isSearchActive = false,
            destination = if (switchToShop) BasketDestination.SHOP else filters.value.destination,
        )
    }

    fun openAisleInShop(category: ShoppingCategory) {
        filters.value = filters.value.copy(
            selectedCategory = category,
            destination = BasketDestination.SHOP,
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
            _snackbarEvents.tryEmit(SnackbarMessage.Info("All cards moved back to To Grab"))
        }
    }

    fun addMealKit(kit: MealKit) {
        viewModelScope.launch {
            val targetListId = ensureActiveListId()
            val addedCount = repository.addMealKit(targetListId, kit)
            val message = if (addedCount > 0) {
                "Added $addedCount cards from ${kit.title}"
            } else {
                "Everything from ${kit.title} is already on your list"
            }
            _snackbarEvents.tryEmit(SnackbarMessage.Info(message))
            filters.value = filters.value.copy(
                selectedListId = targetListId,
                destination = BasketDestination.SHOP,
            )
        }
    }

    fun createList(name: String, themeKey: String, iconKey: String, openAfterCreate: Boolean = true) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = repository.createList(name, themeKey, iconKey)
            filters.value = filters.value.copy(
                selectedListId = newId,
                selectedCategory = null,
                destination = if (openAfterCreate) BasketDestination.SHOP else filters.value.destination,
            )
            _snackbarEvents.tryEmit(SnackbarMessage.Info("Created ${name.trim()}"))
        }
    }

    fun updateList(original: ShoppingListEntity, name: String, themeKey: String, iconKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateList(
                original.copy(
                    name = name.trim(),
                    themeKey = themeKey,
                    iconKey = iconKey,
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
        val newId = repository.createList("My Market List", "emerald", "basket")
        filters.value = filters.value.copy(selectedListId = newId)
        return newId
    }
}
