package com.example.features.meal_plan.domain

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MealSlot(
    val slotId: String,
    val period: String,
    val recipeTitle: String,
    val estimatedCost: Int,
    val cookTimeMinutes: Int
)

@JsonClass(generateAdapter = true)
data class MealDay(
    val dayName: String,
    val slots: List<MealSlot>
)

@JsonClass(generateAdapter = true)
data class WeeklyMealPlan(
    val id: String,
    val weeklyBudget: Int,
    val estimatedTotalCost: Int,
    val servings: Int,
    val vegetarian: Boolean,
    val halal: Boolean,
    val allergies: List<String> = emptyList(),
    val days: List<MealDay>
) {
    val isOverBudget: Boolean
        get() = estimatedTotalCost > weeklyBudget
}

@JsonClass(generateAdapter = true)
data class GenerateMealPlanRequest(
    val weeklyBudget: Int,
    val servings: Int,
    val vegetarian: Boolean,
    val halal: Boolean,
    val allergies: List<String>
)

@JsonClass(generateAdapter = true)
data class RegenerateSlotRequest(
    val slotId: String
)
