package com.example.core.di

import android.content.Context
import com.example.core.api.ApiClient
import com.example.core.data.MockAssetLoader
import com.example.core.data.MockSessionStore
import com.example.core.storage.SessionPreferences
import com.example.features.auth.data.ApiAuthRepository
import com.example.features.auth.data.AuthRepository
import com.example.features.auth.data.MockAuthRepository
import com.example.features.auth.domain.AuthResponse
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.UpdateProfileRequest
import com.example.features.auth.domain.UserProfile
import com.example.features.meal_plan.data.ApiMealPlanRepository
import com.example.features.meal_plan.data.MealPlanRepository
import com.example.features.meal_plan.data.MockMealPlanRepository
import com.example.features.meal_plan.domain.GenerateMealPlanRequest
import com.example.features.meal_plan.domain.WeeklyMealPlan
import com.example.features.pantry.data.ApiPantryRepository
import com.example.features.pantry.data.MockPantryRepository
import com.example.features.pantry.data.PantryRepository
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.PantryItem
import com.example.features.pantry.domain.PantryUpsertItemRequest
import com.example.features.recipes.data.ApiRecipeRepository
import com.example.features.recipes.data.MockRecipeRepository
import com.example.features.recipes.data.RecipeRepository
import com.example.features.recipes.domain.Recipe
import com.example.features.recipes.domain.RecipeSuggestResponse
import com.example.features.scan.data.ApiScanRepository
import com.example.features.scan.data.MockScanRepository
import com.example.features.scan.data.ScanRepository
import com.example.features.scan.domain.ScanPantryResponse
import com.example.features.shopping.data.ApiShoppingRepository
import com.example.features.shopping.data.MockShoppingRepository
import com.example.features.shopping.data.ShoppingRepository
import com.example.features.shopping.domain.ShoppingListResponse
import kotlinx.coroutines.flow.first

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val preferences = SessionPreferences(appContext)
    val apiClient = ApiClient(preferences)
    val mockAssetLoader = MockAssetLoader(appContext, apiClient.moshi)
    val mockStore = MockSessionStore(mockAssetLoader)

    private val mockAuthRepo = MockAuthRepository(mockStore, preferences, apiClient.moshi)
    private val apiAuthRepo = ApiAuthRepository(apiClient, preferences, apiClient.moshi)

    private val mockPantryRepo = MockPantryRepository(mockStore)
    private val apiPantryRepo = ApiPantryRepository(apiClient, preferences)

    private val mockScanRepo = MockScanRepository(mockStore)
    private val apiScanRepo = ApiScanRepository(apiClient, preferences)

    private val mockRecipeRepo = MockRecipeRepository(mockStore, preferences, apiClient.moshi)
    private val apiRecipeRepo = ApiRecipeRepository(apiClient, preferences, apiClient.moshi)

    private val mockMealPlanRepo = MockMealPlanRepository(mockStore)
    private val apiMealPlanRepo = ApiMealPlanRepository(apiClient, preferences)

    private val mockShoppingRepo = MockShoppingRepository(mockStore)
    private val apiShoppingRepo = ApiShoppingRepository(apiClient, preferences)

    private suspend fun isMock(): Boolean = preferences.useMockFlow.first()

    val authRepository: AuthRepository = object : AuthRepository {
        private suspend fun impl() = if (isMock()) mockAuthRepo else apiAuthRepo
        override suspend fun login(email: String, password: String): AuthResponse = impl().login(email, password)
        override suspend fun register(name: String, email: String, password: String): AuthResponse = impl().register(name, email, password)
        override suspend fun loginDemo(): AuthResponse = mockAuthRepo.loginDemo()
        override suspend fun getMe(): UserProfile = impl().getMe()
        override suspend fun updateMe(request: UpdateProfileRequest): UserProfile = impl().updateMe(request)
        override suspend fun getUsageToday(): QuotaUsage = impl().getUsageToday()
        override suspend fun upgradePremiumDemo(): UserProfile = impl().upgradePremiumDemo()
        override suspend fun logout() = impl().logout()
    }

    val pantryRepository: PantryRepository = object : PantryRepository {
        private suspend fun impl() = if (isMock()) mockPantryRepo else apiPantryRepo
        override suspend fun getPantry(): List<PantryItem> = impl().getPantry()
        override suspend fun addPantryItems(items: List<PantryUpsertItemRequest>): List<PantryItem> = impl().addPantryItems(items)
        override suspend fun updatePantryItem(id: String, request: PantryUpsertItemRequest): PantryItem = impl().updatePantryItem(id, request)
        override suspend fun deletePantryItem(id: String) = impl().deletePantryItem(id)
        override suspend fun searchIngredients(query: String): List<IngredientCatalogItem> = impl().searchIngredients(query)
    }

    val scanRepository: ScanRepository = object : ScanRepository {
        private suspend fun impl() = if (isMock()) mockScanRepo else apiScanRepo
        override suspend fun scanPantry(imageBase64: String, mimeType: String): ScanPantryResponse =
            impl().scanPantry(imageBase64, mimeType)
    }

    val recipeRepository: RecipeRepository = object : RecipeRepository {
        private suspend fun impl() = if (isMock()) mockRecipeRepo else apiRecipeRepo
        override suspend fun suggestRecipes(): RecipeSuggestResponse = impl().suggestRecipes()
        override suspend fun getSavedRecipes(): List<Recipe> = impl().getSavedRecipes()
        override suspend fun saveRecipe(recipeId: String) = impl().saveRecipe(recipeId)
        override suspend fun unsaveRecipe(recipeId: String) = impl().unsaveRecipe(recipeId)
        override suspend fun getCachedRecipes(): List<Recipe> = impl().getCachedRecipes()
        override suspend fun getRecipeById(recipeId: String): Recipe? = impl().getRecipeById(recipeId)
    }

    val mealPlanRepository: MealPlanRepository = object : MealPlanRepository {
        private suspend fun impl() = if (isMock()) mockMealPlanRepo else apiMealPlanRepo
        override suspend fun getMealPlan(): WeeklyMealPlan? = impl().getMealPlan()
        override suspend fun generateMealPlan(request: GenerateMealPlanRequest): WeeklyMealPlan = impl().generateMealPlan(request)
        override suspend fun regenerateSlot(planId: String, slotId: String): WeeklyMealPlan = impl().regenerateSlot(planId, slotId)
    }

    val shoppingRepository: ShoppingRepository = object : ShoppingRepository {
        private suspend fun impl() = if (isMock()) mockShoppingRepo else apiShoppingRepo
        override suspend fun getShoppingList(): ShoppingListResponse = impl().getShoppingList()
        override suspend fun addMissingFromRecipe(recipeId: String): ShoppingListResponse = impl().addMissingFromRecipe(recipeId)
        override suspend fun togglePurchased(itemId: String, purchased: Boolean): ShoppingListResponse = impl().togglePurchased(itemId, purchased)
        override suspend fun deleteItem(itemId: String): ShoppingListResponse = impl().deleteItem(itemId)
    }
}
