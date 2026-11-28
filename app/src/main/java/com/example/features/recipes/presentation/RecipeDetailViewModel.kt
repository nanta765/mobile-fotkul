package com.example.features.recipes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.recipes.data.RecipeRepository
import com.example.features.recipes.domain.Recipe
import com.example.features.shopping.data.ShoppingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val isLoading: Boolean = true,
    val recipe: Recipe? = null,
    val isSaved: Boolean = false,
    val isAddingShopping: Boolean = false,
    val snackbarMessage: String? = null,
    val error: String? = null
)

class RecipeDetailViewModel(
    private val recipeId: String,
    private val recipeRepository: RecipeRepository,
    private val shoppingRepository: ShoppingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeDetailUiState())
    val uiState: StateFlow<RecipeDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val recipe = recipeRepository.getRecipeById(recipeId)
                val savedIds = recipeRepository.getSavedRecipes().map { it.id }.toSet()
                if (recipe == null) {
                    _uiState.update { it.copy(isLoading = false, error = "Resep tidak ditemukan.") }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            recipe = recipe,
                            isSaved = recipe.id in savedIds
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Gagal memuat detail resep.")
                }
            }
        }
    }

    fun toggleFavorite() {
        val current = _uiState.value.recipe ?: return
        viewModelScope.launch {
            val wasSaved = _uiState.value.isSaved
            _uiState.update { it.copy(isSaved = !wasSaved) }
            try {
                if (wasSaved) {
                    recipeRepository.unsaveRecipe(current.id)
                    _uiState.update { it.copy(snackbarMessage = "Dihapus dari favorit") }
                } else {
                    recipeRepository.saveRecipe(current.id)
                    _uiState.update { it.copy(snackbarMessage = "Disimpan ke favorit") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaved = wasSaved) }
            }
        }
    }

    fun addMissingToShopping() {
        val current = _uiState.value.recipe ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAddingShopping = true) }
            try {
                shoppingRepository.addMissingFromRecipe(current.id)
                _uiState.update {
                    it.copy(
                        isAddingShopping = false,
                        snackbarMessage = "Bahan yang kurang ditambahkan ke Daftar Belanja!"
                    )
                }
            } catch (e: AppException.PremiumRequired) {
                _uiState.update {
                    it.copy(
                        isAddingShopping = false,
                        snackbarMessage = "Daftar Belanja adalah fitur Premium. Aktifkan Premium Demo di Profil!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAddingShopping = false,
                        snackbarMessage = e.message ?: "Gagal menambahkan ke daftar belanja."
                    )
                }
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(
        private val recipeId: String,
        private val recipeRepository: RecipeRepository,
        private val shoppingRepository: ShoppingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecipeDetailViewModel(recipeId, recipeRepository, shoppingRepository) as T
    }
}
