package com.example

import com.example.core.errors.AppException
import com.example.core.utils.Formatters
import com.example.features.auth.domain.AuthResponse
import com.example.features.meal_plan.domain.WeeklyMealPlan
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.pantry.domain.PantryItem
import com.example.features.recipes.domain.IngredientStockStatus
import com.example.features.recipes.domain.RecipeSuggestResponse
import com.example.features.scan.domain.ScanPantryResponse
import com.example.features.shopping.domain.ShoppingListResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import com.example.core.api.ApiErrorMapper

class FotkulModelParsingTest {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun `parse AuthResponse JSON`() {
        val json = """
            {
              "token": "jwt-123",
              "user": {
                "id": "u1",
                "name": "Budi Kos",
                "email": "budi@kos.id",
                "defaultBudget": 120000,
                "defaultServings": 2,
                "allergies": ["Udang"],
                "isPremium": false,
                "premiumExpiresAt": null
              }
            }
        """.trimIndent()
        val parsed = moshi.adapter(AuthResponse::class.java).fromJson(json)
        assertNotNull(parsed)
        assertEquals("jwt-123", parsed!!.token)
        assertEquals("Budi Kos", parsed.user.name)
        assertEquals(120000, parsed.user.defaultBudget)
        assertFalse(parsed.user.isPremium)
    }

    @Test
    fun `parse PantryItem list JSON`() {
        val json = """
            [
              {"id":"p1","name":"Telur Ayam","category":"MAIN","amount":6.0,"unit":"butir","available":true,"bulkLevel":null},
              {"id":"p2","name":"Kecap Manis","category":"STAPLE","amount":null,"unit":null,"available":true,"bulkLevel":null},
              {"id":"p3","name":"Beras Putih","category":"BULK","amount":null,"unit":null,"available":true,"bulkLevel":"BANYAK"}
            ]
        """.trimIndent()
        val type = Types.newParameterizedType(List::class.java, PantryItem::class.java)
        val parsed = moshi.adapter<List<PantryItem>>(type).fromJson(json)
        assertEquals(3, parsed?.size)
        assertEquals(IngredientCategory.MAIN, parsed!![0].categoryEnum)
        assertEquals(IngredientCategory.STAPLE, parsed[1].categoryEnum)
        assertEquals(IngredientCategory.BULK, parsed[2].categoryEnum)
    }

    @Test
    fun `parse ScanPantryResponse JSON with low confidence`() {
        val json = """
            {
              "detected": [
                {"name":"Telur Ayam","category":"MAIN","estimatedCount":4.0,"unit":"butir","confidence":"high"},
                {"name":"Daun Bawang","category":"MAIN","estimatedCount":2.0,"unit":"batang","confidence":"low"}
              ]
            }
        """.trimIndent()
        val parsed = moshi.adapter(ScanPantryResponse::class.java).fromJson(json)
        assertEquals(2, parsed?.detected?.size)
        assertEquals("low", parsed!!.detected[1].confidence)
    }

    @Test
    fun `parse RecipeSuggestResponse JSON`() {
        val json = """
            {
              "recipes": [
                {
                  "id": "r1",
                  "title": "Tumis Ayam",
                  "cookTimeMinutes": 20,
                  "servings": 2,
                  "ingredients": [
                    {"name":"Ayam","amount":250,"unit":"gram","isStaple":false,"status":"AVAILABLE"},
                    {"name":"Bawang Bombay","amount":1,"unit":"buah","isStaple":false,"status":"MISSING"}
                  ],
                  "steps": ["Tumis ayam."],
                  "missingCount": 1,
                  "estimatedExtraCost": 8500,
                  "priceUnknownCount": 0,
                  "badge": "Kurang 1 bahan"
                }
              ],
              "usage": {"used": 1, "limit": 3, "isPremium": false}
            }
        """.trimIndent()
        val parsed = moshi.adapter(RecipeSuggestResponse::class.java).fromJson(json)
        assertEquals(1, parsed?.recipes?.size)
        assertEquals(IngredientStockStatus.AVAILABLE, parsed!!.recipes[0].ingredients[0].statusEnum)
        assertEquals(IngredientStockStatus.MISSING, parsed.recipes[0].ingredients[1].statusEnum)
        assertEquals("Rp 8.500", Formatters.formatRupiah(parsed.recipes[0].estimatedExtraCost))
    }

    @Test
    fun `parse WeeklyMealPlan and ShoppingListResponse JSON`() {
        val mealJson = """
            {
              "id": "mp1",
              "weeklyBudget": 150000,
              "estimatedTotalCost": 160000,
              "servings": 1,
              "vegetarian": false,
              "halal": true,
              "allergies": [],
              "days": [
                {"dayName": "Senin", "slots": [{"slotId": "s1", "period": "Siang", "recipeTitle": "Orak Arik", "estimatedCost": 7000, "cookTimeMinutes": 15}]}
              ]
            }
        """.trimIndent()
        val mealPlan = moshi.adapter(WeeklyMealPlan::class.java).fromJson(mealJson)
        assertTrue(mealPlan!!.isOverBudget)

        val shopJson = """
            {
              "items": [{"id":"sh1","name":"Tauge","amount":1,"unit":"bungkus","estimatedPrice":null,"purchased":false}],
              "summary": {"totalEstimatedCost": 0, "unknownPriceCount": 1}
            }
        """.trimIndent()
        val shopping = moshi.adapter(ShoppingListResponse::class.java).fromJson(shopJson)
        assertNull(shopping!!.items[0].estimatedPrice)
        assertEquals("Harga belum diketahui", Formatters.formatRupiah(null))
    }

    @Test
    fun `parse IngredientCatalogItem and map 429 error`() {
        val catJson = """[{"name":"Telur Ayam","category":"MAIN","baseUnit":"butir"}]"""
        val type = Types.newParameterizedType(List::class.java, IngredientCatalogItem::class.java)
        val items = moshi.adapter<List<IngredientCatalogItem>>(type).fromJson(catJson)
        assertEquals(1, items?.size)

        val errBody = """{"error":{"code":"QUOTA_EXCEEDED","message":"Kuota habis"}}"""
            .toResponseBody("application/json".toMediaType())
        val httpEx = HttpException(Response.error<Any>(429, errBody))
        val mapped = ApiErrorMapper.map(httpEx)
        assertTrue(mapped is AppException.QuotaExceeded)
        assertEquals("Kuota habis", mapped.message)
    }
}
