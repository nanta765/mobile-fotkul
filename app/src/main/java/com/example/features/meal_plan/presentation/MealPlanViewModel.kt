package com.example.features.meal_plan.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.features.auth.data.AuthRepository
import com.example.features.meal_plan.data.MealPlanRepository
import com.example.features.meal_plan.domain.GenerateMealPlanRequest
import com.example.features.meal_plan.domain.WeeklyMealPlan
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MealPlanUiState(
    val isLoading: Boolean = true,
    val isGenerating: Boolean = false,
    val isRegeneratingSlotId: String? = null,
    val isPremium: Boolean = false,
    val plan: WeeklyMealPlan? = null,
    val selectedDayIndex: Int = 0,
    val budgetInput: String = "150000",
    val servings: Int = 1,
    val vegetarian: Boolean = false,
    val halal: Boolean = true,
    val allergies: List<String> = emptyList(),
    val allergyDraft: String = "",
    val error: String? = null
)

class MealPlanViewModel(
    private val mealPlanRepository: MealPlanRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MealPlanUiState())
    val uiState: StateFlow<MealPlanUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val user = authRepository.getMe()
                if (!user.isPremium) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isPremium = false,
                            budgetInput = user.defaultBudget.toString(),
                            servings = user.defaultServings,
                            allergies = user.allergies
                        )
                    }
                    return@launch
                }
                val existingPlan = mealPlanRepository.getMealPlan()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isPremium = true,
                        plan = existingPlan,
                        budgetInput = (existingPlan?.weeklyBudget ?: user.defaultBudget).toString(),
                        servings = existingPlan?.servings ?: user.defaultServings,
                        vegetarian = existingPlan?.vegetarian ?: false,
                        halal = existingPlan?.halal ?: true,
                        allergies = existingPlan?.allergies ?: user.allergies
                    )
                }
            } catch (_: AppException.PremiumRequired) {
                _uiState.update { it.copy(isLoading = false, isPremium = false) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Gagal memuat Menu Mingguan.")
                }
            }
        }
    }

    fun onBudgetChanged(value: String) {
        _uiState.update { it.copy(budgetInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun onServingsDelta(delta: Int) {
        _uiState.update { it.copy(servings = (it.servings + delta).coerceIn(1, 6)) }
    }

    fun onVegetarianChanged(enabled: Boolean) {
        _uiState.update { it.copy(vegetarian = enabled) }
    }

    fun onHalalChanged(enabled: Boolean) {
        _uiState.update { it.copy(halal = enabled) }
    }

    fun onAllergyDraftChanged(value: String) {
        _uiState.update { it.copy(allergyDraft = value) }
    }

    fun addAllergyChip() {
        val clean = _uiState.value.allergyDraft.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            if (clean in state.allergies) {
                state.copy(allergyDraft = "")
            } else {
                state.copy(allergies = state.allergies + clean, allergyDraft = "")
            }
        }
    }

    fun removeAllergyChip(item: String) {
        _uiState.update { state ->
            state.copy(allergies = state.allergies.filterNot { it == item })
        }
    }

    fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDayIndex = index) }
    }

    fun generatePlan() {
        val current = _uiState.value
        val budget = current.budgetInput.toIntOrNull()?.coerceAtLeast(30000) ?: 150000
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, error = null) }
            try {
                val created = mealPlanRepository.generateMealPlan(
                    GenerateMealPlanRequest(
                        weeklyBudget = budget,
                        servings = current.servings,
                        vegetarian = current.vegetarian,
                        halal = current.halal,
                        allergies = current.allergies
                    )
                )
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        plan = created,
                        selectedDayIndex = 0
                    )
                }
            } catch (e: AppException) {
                _uiState.update { it.copy(isGenerating = false, error = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isGenerating = false, error = e.message ?: "Gagal menyusun menu.")
                }
            }
        }
    }

    fun regenerateSlot(slotId: String) {
        val planId = _uiState.value.plan?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isRegeneratingSlotId = slotId, error = null) }
            try {
                val updated = mealPlanRepository.regenerateSlot(planId, slotId)
                _uiState.update { it.copy(isRegeneratingSlotId = null, plan = updated) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isRegeneratingSlotId = null,
                        error = e.message ?: "Gagal mengganti slot menu."
                    )
                }
            }
        }
    }

    class Factory(
        private val mealPlanRepository: MealPlanRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            MealPlanViewModel(mealPlanRepository, authRepository) as T
    }
}
