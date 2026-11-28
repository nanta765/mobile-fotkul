package com.example.features.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.auth.data.AuthRepository
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.UserProfile
import com.example.features.pantry.data.PantryRepository
import com.example.features.pantry.domain.PantryItem
import com.example.features.recipes.data.RecipeRepository
import com.example.features.recipes.domain.Recipe
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val user: UserProfile? = null,
    val usage: QuotaUsage = QuotaUsage(used = 0, limit = 3, isPremium = false),
    val pantryCount: Int = 0,
    val mostAbundantIngredient: String? = null,
    val latestIngredients: List<PantryItem> = emptyList(),
    val cachedRecipes: List<Recipe> = emptyList(),
    val error: String? = null
)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val pantryRepository: PantryRepository,
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = _uiState.value.user == null, error = null) }
            try {
                val userDef = async { authRepository.getMe() }
                val usageDef = async { authRepository.getUsageToday() }
                val pantryDef = async { pantryRepository.getPantry() }
                val cachedDef = async { recipeRepository.getCachedRecipes() }

                val user = userDef.await()
                val usage = usageDef.await()
                val pantry = pantryDef.await()
                val cached = cachedDef.await()

                val topItem = pantry
                    .filter { it.available }
                    .maxByOrNull { it.amount ?: 0.0 }
                    ?.name

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        user = user,
                        usage = usage,
                        pantryCount = pantry.count { item -> item.available },
                        mostAbundantIngredient = topItem,
                        latestIngredients = pantry.take(6),
                        cachedRecipes = cached.take(3),
                        error = null
                    )
                }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Gagal memuat Beranda.")
                }
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val pantryRepository: PantryRepository,
        private val recipeRepository: RecipeRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(authRepository, pantryRepository, recipeRepository) as T
    }
}
