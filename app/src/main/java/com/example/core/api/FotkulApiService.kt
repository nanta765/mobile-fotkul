package com.example.core.api

import com.example.features.auth.domain.AuthResponse
import com.example.features.auth.domain.LoginRequest
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.RegisterRequest
import com.example.features.auth.domain.UpdateProfileRequest
import com.example.features.auth.domain.UserProfile
import com.example.features.meal_plan.domain.GenerateMealPlanRequest
import com.example.features.meal_plan.domain.RegenerateSlotRequest
import com.example.features.meal_plan.domain.WeeklyMealPlan
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.PantryBatchCreateRequest
import com.example.features.pantry.domain.PantryItem
import com.example.features.pantry.domain.PantryUpsertItemRequest
import com.example.features.recipes.domain.Recipe
import com.example.features.recipes.domain.RecipeSuggestResponse
import com.example.features.recipes.domain.SaveRecipeRequest
import com.example.features.scan.domain.ScanPantryRequest
import com.example.features.scan.domain.ScanPantryResponse
import com.example.features.shopping.domain.AddMissingToShoppingRequest
import com.example.features.shopping.domain.ShoppingItem
import com.example.features.shopping.domain.ShoppingListResponse
import com.example.features.shopping.domain.ShoppingSummary
import com.example.features.shopping.domain.UpdateShoppingItemRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface FotkulApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @GET("me")
    suspend fun getMe(): UserProfile

    @PATCH("me")
    suspend fun updateMe(@Body request: UpdateProfileRequest): UserProfile

    @GET("usage/today")
    suspend fun getUsageToday(): QuotaUsage

    @POST("premium/mock-upgrade")
    suspend fun mockUpgradePremium(): UserProfile

    @GET("ingredients")
    suspend fun searchIngredients(@Query("q") query: String): List<IngredientCatalogItem>

    @GET("pantry")
    suspend fun getPantry(): List<PantryItem>

    @POST("pantry")
    suspend fun addPantryItems(@Body request: PantryBatchCreateRequest): List<PantryItem>

    @PATCH("pantry/{id}")
    suspend fun updatePantryItem(
        @Path("id") id: String,
        @Body request: PantryUpsertItemRequest
    ): PantryItem

    @DELETE("pantry/{id}")
    suspend fun deletePantryItem(@Path("id") id: String)

    @POST("pantry/scan")
    suspend fun scanPantry(@Body request: ScanPantryRequest): ScanPantryResponse

    @POST("recipes/suggest")
    suspend fun suggestRecipes(): RecipeSuggestResponse

    @GET("recipes/saved")
    suspend fun getSavedRecipes(): List<Recipe>

    @POST("recipes/saved")
    suspend fun saveRecipe(@Body request: SaveRecipeRequest)

    @DELETE("recipes/saved/{id}")
    suspend fun unsaveRecipe(@Path("id") id: String)

    @GET("meal-plans")
    suspend fun getMealPlan(): WeeklyMealPlan?

    @POST("meal-plans/generate")
    suspend fun generateMealPlan(@Body request: GenerateMealPlanRequest): WeeklyMealPlan

    @POST("meal-plans/{id}/regenerate-slot")
    suspend fun regenerateMealSlot(
        @Path("id") planId: String,
        @Body request: RegenerateSlotRequest
    ): WeeklyMealPlan

    @GET("shopping")
    suspend fun getShoppingList(): ShoppingListResponse

    @POST("shopping/from-missing")
    suspend fun addMissingToShopping(@Body request: AddMissingToShoppingRequest): ShoppingListResponse

    @PATCH("shopping/{id}")
    suspend fun updateShoppingItem(
        @Path("id") id: String,
        @Body request: UpdateShoppingItemRequest
    ): ShoppingItem

    @DELETE("shopping/{id}")
    suspend fun deleteShoppingItem(@Path("id") id: String)

    @GET("shopping/summary")
    suspend fun getShoppingSummary(): ShoppingSummary
}
