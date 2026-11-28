package com.example.core.data

import android.content.Context
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.UserProfile
import com.example.features.meal_plan.domain.WeeklyMealPlan
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.PantryItem
import com.example.features.recipes.domain.Recipe
import com.example.features.recipes.domain.RecipeSuggestResponse
import com.example.features.scan.domain.ScanPantryResponse
import com.example.features.shopping.domain.ShoppingItem
import com.example.features.shopping.domain.ShoppingListResponse
import com.example.features.shopping.domain.ShoppingSummary
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.MutableStateFlow

class MockAssetLoader(
    private val context: Context,
    private val moshi: Moshi
) {
    fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    fun loadPantry(): List<PantryItem> {
        val type = Types.newParameterizedType(List::class.java, PantryItem::class.java)
        val adapter = moshi.adapter<List<PantryItem>>(type)
        return adapter.fromJson(readAsset("mock/pantry_mock.json")).orEmpty()
    }

    fun loadScan(): ScanPantryResponse {
        val adapter = moshi.adapter(ScanPantryResponse::class.java)
        return adapter.fromJson(readAsset("mock/scan_mock.json")) ?: ScanPantryResponse(emptyList())
    }

    fun loadRecipes(): RecipeSuggestResponse {
        val adapter = moshi.adapter(RecipeSuggestResponse::class.java)
        return adapter.fromJson(readAsset("mock/recipes_mock.json"))
            ?: RecipeSuggestResponse(emptyList(), QuotaUsage(0, 3, false))
    }

    fun loadMealPlan(): WeeklyMealPlan? {
        val adapter = moshi.adapter(WeeklyMealPlan::class.java)
        return adapter.fromJson(readAsset("mock/meal_plan_mock.json"))
    }

    fun loadShopping(): ShoppingListResponse {
        val adapter = moshi.adapter(ShoppingListResponse::class.java)
        return adapter.fromJson(readAsset("mock/shopping_mock.json"))
            ?: ShoppingListResponse(emptyList(), ShoppingSummary(0, 0))
    }

    fun loadCatalog(): List<IngredientCatalogItem> {
        val type = Types.newParameterizedType(List::class.java, IngredientCatalogItem::class.java)
        val adapter = moshi.adapter<List<IngredientCatalogItem>>(type)
        return adapter.fromJson(readAsset("mock/ingredients_catalog_mock.json")).orEmpty()
    }
}

/**
 * Shared stateful mock store so changes in Scan, Pantry, Recipes, Shopping, and Profile
 * immediately reflect across all screens in Demo Mode.
 */
class MockSessionStore(loader: MockAssetLoader) {
    val user = MutableStateFlow(
        UserProfile(
            id = "usr-demo-01",
            name = "Raka Mahasiswa",
            email = "raka@kosan.id",
            defaultBudget = 150000,
            defaultServings = 1,
            allergies = listOf("Kacang"),
            isPremium = false,
            premiumExpiresAt = null
        )
    )
    val usage = MutableStateFlow(QuotaUsage(used = 1, limit = 3, isPremium = false))
    val pantry = MutableStateFlow(loader.loadPantry())
    val scanTemplate = loader.loadScan()
    val recipesResponse = loader.loadRecipes()
    val recipes = MutableStateFlow(recipesResponse.recipes)
    val savedRecipeIds = MutableStateFlow(setOf("r-01"))
    val mealPlan = MutableStateFlow(loader.loadMealPlan())
    val shoppingItems = MutableStateFlow(loader.loadShopping().items)
    val catalog: List<IngredientCatalogItem> = loader.loadCatalog()

    fun computeShoppingSummary(items: List<ShoppingItem> = shoppingItems.value): ShoppingSummary {
        val unbought = items.filter { !it.purchased }
        val total = unbought.sumOf { it.estimatedPrice ?: 0 }
        val unknownCount = unbought.count { it.estimatedPrice == null }
        return ShoppingSummary(totalEstimatedCost = total, unknownPriceCount = unknownCount)
    }
}
