package com.example.features.recipes.domain

import com.example.features.auth.domain.QuotaUsage
import com.squareup.moshi.JsonClass

enum class IngredientStockStatus {
    AVAILABLE,
    MISSING,
    UNKNOWN;

    companion object {
        fun fromApi(value: String?): IngredientStockStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

@JsonClass(generateAdapter = true)
data class RecipeIngredient(
    val name: String,
    val amount: Double? = null,
    val unit: String? = null,
    val isStaple: Boolean = false,
    val status: String = "UNKNOWN"
) {
    val statusEnum: IngredientStockStatus
        get() = IngredientStockStatus.fromApi(status)
}

@JsonClass(generateAdapter = true)
data class Recipe(
    val id: String,
    val title: String,
    val cookTimeMinutes: Int,
    val servings: Int,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val missingCount: Int = 0,
    val estimatedExtraCost: Int? = null,
    val priceUnknownCount: Int = 0,
    val badge: String = "Lengkap"
) {
    val isComplete: Boolean
        get() = missingCount == 0
}

@JsonClass(generateAdapter = true)
data class RecipeSuggestResponse(
    val recipes: List<Recipe>,
    val usage: QuotaUsage
)

@JsonClass(generateAdapter = true)
data class SaveRecipeRequest(
    val recipeId: String
)
