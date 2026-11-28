package com.example.features.meal_plan.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.errors.AppException
import com.example.core.storage.SessionPreferences
import com.example.features.meal_plan.domain.GenerateMealPlanRequest
import com.example.features.meal_plan.domain.MealSlot
import com.example.features.meal_plan.domain.RegenerateSlotRequest
import com.example.features.meal_plan.domain.WeeklyMealPlan
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

interface MealPlanRepository {
    suspend fun getMealPlan(): WeeklyMealPlan?
    suspend fun generateMealPlan(request: GenerateMealPlanRequest): WeeklyMealPlan
    suspend fun regenerateSlot(planId: String, slotId: String): WeeklyMealPlan
}

class MockMealPlanRepository(
    private val store: MockSessionStore
) : MealPlanRepository {

    private val alternativeMeals = listOf(
        MealSlot("alt-1", "Siang", "Omelet Sayur Sosis Hemat", 8500, 12),
        MealSlot("alt-2", "Malam", "Soto Ayam Bening Anak Kos", 13000, 25),
        MealSlot("alt-3", "Siang", "Sayur Bening Bayam Jagung", 6500, 15),
        MealSlot("alt-4", "Malam", "Nasi Bakar Tongkol Suwir", 12500, 20),
        MealSlot("alt-5", "Siang", "Tahu Crispy Sambal Kecap", 7000, 15)
    )
    private var altIndex = 0

    override suspend fun getMealPlan(): WeeklyMealPlan? {
        delay(200)
        if (!store.user.value.isPremium) {
            throw AppException.PremiumRequired()
        }
        return store.mealPlan.value
    }

    override suspend fun generateMealPlan(request: GenerateMealPlanRequest): WeeklyMealPlan {
        if (!store.user.value.isPremium) {
            throw AppException.PremiumRequired()
        }
        // Simulasi proses AI menyusun menu 7 hari (dipercepat untuk demo responsif namun tetap terasa)
        delay(3200)
        val basePlan = store.mealPlan.value
        val updatedDays = basePlan?.days?.map { day ->
            if (request.vegetarian) {
                day.copy(
                    slots = day.slots.map { slot ->
                        if (slot.recipeTitle.contains("Ayam", ignoreCase = true) ||
                            slot.recipeTitle.contains("Sosis", ignoreCase = true)
                        ) {
                            slot.copy(
                                recipeTitle = "Tumis Tahu Tempe Brokoli",
                                estimatedCost = (slot.estimatedCost - 2500).coerceAtLeast(5000)
                            )
                        } else {
                            slot
                        }
                    }
                )
            } else {
                day
            }
        }.orEmpty()

        val totalCost = updatedDays.sumOf { d -> d.slots.sumOf { it.estimatedCost } }
        val created = WeeklyMealPlan(
            id = "mp-week-${System.currentTimeMillis()}",
            weeklyBudget = request.weeklyBudget,
            estimatedTotalCost = totalCost * request.servings.coerceAtLeast(1),
            servings = request.servings,
            vegetarian = request.vegetarian,
            halal = request.halal,
            allergies = request.allergies,
            days = updatedDays
        )
        store.mealPlan.value = created
        return created
    }

    override suspend fun regenerateSlot(planId: String, slotId: String): WeeklyMealPlan {
        delay(700)
        val current = store.mealPlan.value ?: throw AppException.ServerError("Menu belum dibuat.")
        val replacement = alternativeMeals[altIndex % alternativeMeals.size]
        altIndex++

        val updatedDays = current.days.map { day ->
            day.copy(
                slots = day.slots.map { slot ->
                    if (slot.slotId == slotId) {
                        slot.copy(
                            recipeTitle = replacement.recipeTitle,
                            estimatedCost = replacement.estimatedCost,
                            cookTimeMinutes = replacement.cookTimeMinutes
                        )
                    } else {
                        slot
                    }
                }
            )
        }
        val total = updatedDays.sumOf { d -> d.slots.sumOf { it.estimatedCost } } * current.servings.coerceAtLeast(1)
        val next = current.copy(days = updatedDays, estimatedTotalCost = total)
        store.mealPlan.value = next
        return next
    }
}

class ApiMealPlanRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences
) : MealPlanRepository {

    private suspend fun api() = apiClient.service(preferences.baseUrlFlow.first())

    override suspend fun getMealPlan(): WeeklyMealPlan? = try {
        api().getMealPlan()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun generateMealPlan(request: GenerateMealPlanRequest): WeeklyMealPlan = try {
        api().generateMealPlan(request)
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun regenerateSlot(planId: String, slotId: String): WeeklyMealPlan = try {
        api().regenerateMealSlot(planId, RegenerateSlotRequest(slotId))
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }
}
