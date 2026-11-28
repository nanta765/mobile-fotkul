package com.example.features.pantry.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.pantry.data.PantryRepository
import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.pantry.domain.PantryItem
import com.example.features.pantry.domain.PantryUpsertItemRequest
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PantryUiState(
    val isLoading: Boolean = true,
    val selectedTab: IngredientCategory = IngredientCategory.MAIN,
    val searchQuery: String = "",
    val items: List<PantryItem> = emptyList(),
    val autocompleteQuery: String = "",
    val autocompleteSuggestions: List<IngredientCatalogItem> = emptyList(),
    val isSearchingCatalog: Boolean = false,
    val error: String? = null,
    val snackbarMessage: String? = null,
    val lastDeletedItem: PantryItem? = null
) {
    val filteredItems: List<PantryItem>
        get() = items.filter { item ->
            item.categoryEnum == selectedTab &&
                (searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true))
        }
}

@OptIn(FlowPreview::class)
class PantryViewModel(
    private val pantryRepository: PantryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PantryUiState())
    val uiState: StateFlow<PantryUiState> = _uiState.asStateFlow()

    private val autocompleteQueryFlow = MutableStateFlow("")

    init {
        loadPantry()
        observeAutocomplete()
    }

    private fun observeAutocomplete() {
        viewModelScope.launch {
            autocompleteQueryFlow
                .debounce(300)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.trim().length < 2) {
                        _uiState.update { it.copy(autocompleteSuggestions = emptyList(), isSearchingCatalog = false) }
                    } else {
                        _uiState.update { it.copy(isSearchingCatalog = true) }
                        try {
                            val results = pantryRepository.searchIngredients(query)
                            _uiState.update {
                                it.copy(autocompleteSuggestions = results, isSearchingCatalog = false)
                            }
                        } catch (_: Exception) {
                            _uiState.update {
                                it.copy(autocompleteSuggestions = emptyList(), isSearchingCatalog = false)
                            }
                        }
                    }
                }
        }
    }

    fun loadPantry() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = _uiState.value.items.isEmpty(), error = null) }
            try {
                val list = pantryRepository.getPantry()
                _uiState.update { it.copy(isLoading = false, items = list, error = null) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Gagal memuat Kulkas.") }
            }
        }
    }

    fun selectTab(category: IngredientCategory) {
        _uiState.update { it.copy(selectedTab = category) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onAutocompleteQueryChanged(query: String) {
        _uiState.update { it.copy(autocompleteQuery = query) }
        autocompleteQueryFlow.value = query
    }

    fun clearAutocomplete() {
        _uiState.update { it.copy(autocompleteQuery = "", autocompleteSuggestions = emptyList()) }
        autocompleteQueryFlow.value = ""
    }

    fun toggleStapleAvailable(item: PantryItem, available: Boolean) {
        viewModelScope.launch {
            val optimistic = _uiState.value.items.map {
                if (it.id == item.id) it.copy(available = available) else it
            }
            _uiState.update { it.copy(items = optimistic) }
            try {
                pantryRepository.updatePantryItem(
                    item.id,
                    PantryUpsertItemRequest(
                        name = item.name,
                        category = item.category,
                        available = available
                    )
                )
            } catch (e: Exception) {
                loadPantry()
                _uiState.update { it.copy(snackbarMessage = e.message ?: "Gagal memperbarui bahan.") }
            }
        }
    }

    fun updateBulkLevel(item: PantryItem, level: BulkLevel) {
        viewModelScope.launch {
            val optimistic = _uiState.value.items.map {
                if (it.id == item.id) it.copy(bulkLevel = level.apiValue) else it
            }
            _uiState.update { it.copy(items = optimistic) }
            try {
                pantryRepository.updatePantryItem(
                    item.id,
                    PantryUpsertItemRequest(
                        name = item.name,
                        category = item.category,
                        available = level != BulkLevel.SEDIKIT || item.available,
                        bulkLevel = level.apiValue
                    )
                )
            } catch (e: Exception) {
                loadPantry()
                _uiState.update { it.copy(snackbarMessage = e.message ?: "Gagal memperbarui stok.") }
            }
        }
    }

    fun saveManualItem(
        editingId: String?,
        name: String,
        category: IngredientCategory,
        amount: Double?,
        unit: String?,
        bulkLevel: BulkLevel
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                val request = PantryUpsertItemRequest(
                    name = name.trim(),
                    category = category.apiValue,
                    amount = if (category == IngredientCategory.MAIN) amount else null,
                    unit = if (category == IngredientCategory.MAIN) unit?.trim()?.ifBlank { "buah" } else null,
                    available = true,
                    bulkLevel = if (category == IngredientCategory.BULK) bulkLevel.apiValue else null
                )
                if (editingId == null) {
                    pantryRepository.addPantryItems(listOf(request))
                    _uiState.update { it.copy(snackbarMessage = "${request.name} ditambahkan ke kulkas") }
                } else {
                    pantryRepository.updatePantryItem(editingId, request)
                    _uiState.update { it.copy(snackbarMessage = "${request.name} diperbarui") }
                }
                clearAutocomplete()
                loadPantry()
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = e.message ?: "Gagal menyimpan bahan.") }
            }
        }
    }

    fun deleteItem(item: PantryItem) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    items = it.items.filterNot { p -> p.id == item.id },
                    lastDeletedItem = item,
                    snackbarMessage = "${item.name} dihapus"
                )
            }
            try {
                pantryRepository.deletePantryItem(item.id)
            } catch (e: Exception) {
                loadPantry()
                _uiState.update { it.copy(snackbarMessage = e.message ?: "Gagal menghapus bahan.") }
            }
        }
    }

    fun undoDelete() {
        val deleted = _uiState.value.lastDeletedItem ?: return
        _uiState.update { it.copy(lastDeletedItem = null) }
        viewModelScope.launch {
            try {
                pantryRepository.addPantryItems(
                    listOf(
                        PantryUpsertItemRequest(
                            name = deleted.name,
                            category = deleted.category,
                            amount = deleted.amount,
                            unit = deleted.unit,
                            available = deleted.available,
                            bulkLevel = deleted.bulkLevel
                        )
                    )
                )
                loadPantry()
            } catch (_: Exception) {
                loadPantry()
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, lastDeletedItem = null) }
    }

    class Factory(
        private val pantryRepository: PantryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PantryViewModel(pantryRepository) as T
    }
}
