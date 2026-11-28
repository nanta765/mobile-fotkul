package com.example.features.shopping.domain

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ShoppingItem(
    val id: String,
    val name: String,
    val amount: Double? = null,
    val unit: String? = null,
    val estimatedPrice: Int? = null,
    val purchased: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ShoppingSummary(
    val totalEstimatedCost: Int,
    val unknownPriceCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class ShoppingListResponse(
    val items: List<ShoppingItem>,
    val summary: ShoppingSummary
)

@JsonClass(generateAdapter = true)
data class AddMissingToShoppingRequest(
    val recipeId: String
)

@JsonClass(generateAdapter = true)
data class UpdateShoppingItemRequest(
    val purchased: Boolean? = null,
    val amount: Double? = null
)
