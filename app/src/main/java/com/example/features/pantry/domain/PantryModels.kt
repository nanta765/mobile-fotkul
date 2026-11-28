package com.example.features.pantry.domain

import com.squareup.moshi.JsonClass

enum class IngredientCategory(val apiValue: String, val label: String) {
    MAIN("MAIN", "Bahan Utama"),
    STAPLE("STAPLE", "Bumbu Dapur"),
    BULK("BULK", "Bahan Besar");

    companion object {
        fun fromApi(value: String?): IngredientCategory =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: MAIN
    }
}

enum class BulkLevel(val apiValue: String, val label: String) {
    BANYAK("BANYAK", "Banyak"),
    SEDANG("SEDANG", "Sedang"),
    SEDIKIT("SEDIKIT", "Sedikit");

    companion object {
        fun fromApi(value: String?): BulkLevel =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: SEDANG
    }
}

@JsonClass(generateAdapter = true)
data class PantryItem(
    val id: String,
    val name: String,
    val category: String,
    val amount: Double? = null,
    val unit: String? = null,
    val available: Boolean = true,
    val bulkLevel: String? = null,
    val updatedAt: String? = null
) {
    val categoryEnum: IngredientCategory
        get() = IngredientCategory.fromApi(category)

    val bulkLevelEnum: BulkLevel
        get() = BulkLevel.fromApi(bulkLevel)
}

@JsonClass(generateAdapter = true)
data class IngredientCatalogItem(
    val name: String,
    val category: String,
    val baseUnit: String
)

@JsonClass(generateAdapter = true)
data class PantryUpsertItemRequest(
    val name: String,
    val category: String,
    val amount: Double? = null,
    val unit: String? = null,
    val available: Boolean = true,
    val bulkLevel: String? = null
)

@JsonClass(generateAdapter = true)
data class PantryBatchCreateRequest(
    val items: List<PantryUpsertItemRequest>
)
