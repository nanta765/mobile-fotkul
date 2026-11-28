package com.example.features.scan.domain

import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCategory
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ScanPantryRequest(
    val imageBase64: String,
    val mimeType: String = "image/jpeg"
)

@JsonClass(generateAdapter = true)
data class ScanDetectedDto(
    val name: String,
    val category: String,
    val estimatedCount: Double? = null,
    val unit: String? = null,
    val confidence: String = "high",
    val bulkLevel: String? = null
)

@JsonClass(generateAdapter = true)
data class ScanPantryResponse(
    val detected: List<ScanDetectedDto>
)

data class EditableScanIngredient(
    val localId: String,
    val name: String,
    val category: IngredientCategory,
    val amountText: String,
    val unit: String,
    val confidence: String,
    val bulkLevel: BulkLevel = BulkLevel.SEDANG
) {
    val isLowConfidence: Boolean
        get() = confidence.equals("low", ignoreCase = true)
}
