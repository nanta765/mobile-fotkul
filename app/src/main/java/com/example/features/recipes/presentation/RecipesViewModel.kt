package com.example.features.recipes.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.auth.data.AuthRepository
import com.example.features.auth.domain.QuotaUsage
import com.example.features.recipes.data.RecipeRepository
import com.example.features.recipes.domain.Recipe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RecipeTab {
    SUGGESTED,
    FAVORITES
}

data class RecipesUiState(
    val selectedTab: RecipeTab = RecipeTab.SUGGESTED,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val recipes: List<Recipe> = emptyList(),
    val savedRecipes: List<Recipe> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val usage: QuotaUsage = QuotaUsage(used = 0, limit = 3, isPremium = false),
    val error: String? = null,
    val showQuotaPaywall: Boolean = false
)

class RecipesViewModel(
    private val recipeRepository: RecipeRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipesUiState())
    val uiState: StateFlow<RecipesUiState> = _uiState.asStateFlow()

    init {
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            try {
                val cached = recipeRepository.getCachedRecipes()
                val saved = recipeRepository.getSavedRecipes()
                val usage = authRepository.getUsageToday()
                _uiState.update {
                    it.copy(
                        recipes = if (it.recipes.isEmpty()) cached else it.recipes,
                        savedRecipes = saved,
                        savedIds = saved.map { r -> r.id }.toSet(),
                        usage = usage
                    )
                }
            } catch (_: Exception) {
                // Keep quiet on initial passive load
            }
        }
    }

    fun selectTab(tab: RecipeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == RecipeTab.FAVORITES) {
            refreshSaved()
        }
    }

    fun searchRecipes(isRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = !isRefresh,
                    isRefreshing = isRefresh,
                    error = null
                )
            }
            try {
                val response = recipeRepository.suggestRecipes()
                val saved = recipeRepository.getSavedRecipes()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        recipes = response.recipes,
                        usage = response.usage,
                        savedRecipes = saved,
                        savedIds = saved.map { r -> r.id }.toSet(),
                        error = null
                    )
                }
            } catch (_: AppException.QuotaExceeded) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        showQuotaPaywall = true
                    )
                }
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(isLoading = false, isRefreshing = false, error = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = e.message ?: "Gagal mencari resep."
                    )
                }
            }
        }
    }

    fun refreshSaved() {
        viewModelScope.launch {
            try {
                val saved = recipeRepository.getSavedRecipes()
                _uiState.update {
                    it.copy(savedRecipes = saved, savedIds = saved.map { r -> r.id }.toSet())
                }
            } catch (_: Exception) {
            }
        }
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            val currentlySaved = recipe.id in _uiState.value.savedIds
            try {
                if (currentlySaved) {
                    recipeRepository.unsaveRecipe(recipe.id)
                } else {
                    recipeRepository.saveRecipe(recipe.id)
                }
                refreshSaved()
            } catch (_: Exception) {
            }
        }
    }

    fun dismissPaywall() {
        _uiState.update { it.copy(showQuotaPaywall = false) }
    }

    class Factory(
        private val recipeRepository: RecipeRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RecipesViewModel(recipeRepository, authRepository) as T
    }
}
