package com.example.features.shopping.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.auth.data.AuthRepository
import com.example.features.shopping.data.ShoppingRepository
import com.example.features.shopping.domain.ShoppingItem
import com.example.features.shopping.domain.ShoppingSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShoppingUiState(
    val isLoading: Boolean = true,
    val isPremium: Boolean = false,
    val items: List<ShoppingItem> = emptyList(),
    val summary: ShoppingSummary = ShoppingSummary(0, 0),
    val error: String? = null
) {
    val unboughtItems: List<ShoppingItem> get() = items.filter { !it.purchased }
    val boughtItems: List<ShoppingItem> get() = items.filter { it.purchased }
}

class ShoppingViewModel(
    private val shoppingRepository: ShoppingRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShoppingUiState())
    val uiState: StateFlow<ShoppingUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val user = authRepository.getMe()
                if (!user.isPremium) {
                    _uiState.update { it.copy(isLoading = false, isPremium = false) }
                    return@launch
                }
                val response = shoppingRepository.getShoppingList()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPremium = true,
                        items = response.items,
                        summary = response.summary
                    )
                }
            } catch (_: AppException.PremiumRequired) {
                _uiState.update { it.copy(isLoading = false, isPremium = false) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Gagal memuat Daftar Belanja.")
                }
            }
        }
    }

    fun togglePurchased(item: ShoppingItem, purchased: Boolean) {
        viewModelScope.launch {
            try {
                val response = shoppingRepository.togglePurchased(item.id, purchased)
                _uiState.update {
                    it.copy(items = response.items, summary = response.summary)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun deleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            try {
                val response = shoppingRepository.deleteItem(item.id)
                _uiState.update {
                    it.copy(items = response.items, summary = response.summary)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    class Factory(
        private val shoppingRepository: ShoppingRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ShoppingViewModel(shoppingRepository, authRepository) as T
    }
}
