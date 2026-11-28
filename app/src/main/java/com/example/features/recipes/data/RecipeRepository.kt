package com.example.features.recipes.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.errors.AppException
import com.example.core.storage.SessionPreferences
import com.example.features.recipes.domain.Recipe
import com.example.features.recipes.domain.RecipeSuggestResponse
import com.example.features.recipes.domain.SaveRecipeRequest
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

interface RecipeRepository {
    suspend fun suggestRecipes(): RecipeSuggestResponse
    suspend fun getSavedRecipes(): List<Recipe>
    suspend fun saveRecipe(recipeId: String)
    suspend fun unsaveRecipe(recipeId: String)
    suspend fun getCachedRecipes(): List<Recipe>
    suspend fun getRecipeById(recipeId: String): Recipe?
}

class MockRecipeRepository(
    private val store: MockSessionStore,
    private val preferences: SessionPreferences,
    private val moshi: Moshi
) : RecipeRepository {

    override suspend fun suggestRecipes(): RecipeSuggestResponse {
        delay(800)
        val currentUsage = store.usage.value
        if (!currentUsage.isPremium && currentUsage.used >= currentUsage.limit) {
            throw AppException.QuotaExceeded()
        }
        val nextUsage = currentUsage.copy(
            used = if (currentUsage.isPremium) currentUsage.used else currentUsage.used + 1
        )
        store.usage.value = nextUsage
        val list = store.recipes.value
        cacheRecipes(list.take(3))
        return RecipeSuggestResponse(recipes = list, usage = nextUsage)
    }

    override suspend fun getSavedRecipes(): List<Recipe> {
        delay(150)
        val savedIds = store.savedRecipeIds.value
        return store.recipes.value.filter { it.id in savedIds }
    }

    override suspend fun saveRecipe(recipeId: String) {
        delay(100)
        store.savedRecipeIds.value = store.savedRecipeIds.value + recipeId
    }

    override suspend fun unsaveRecipe(recipeId: String) {
        delay(100)
        store.savedRecipeIds.value = store.savedRecipeIds.value - recipeId
    }

    override suspend fun getCachedRecipes(): List<Recipe> {
        val raw = preferences.cachedRecipesFlow.first()
        if (raw.isNullOrBlank()) {
            val initial = store.recipes.value.take(3)
            cacheRecipes(initial)
            return initial
        }
        return parseRecipeList(raw).ifEmpty { store.recipes.value.take(3) }
    }

    override suspend fun getRecipeById(recipeId: String): Recipe? {
        return store.recipes.value.firstOrNull { it.id == recipeId }
            ?: getCachedRecipes().firstOrNull { it.id == recipeId }
    }

    private suspend fun cacheRecipes(recipes: List<Recipe>) {
        val type = Types.newParameterizedType(List::class.java, Recipe::class.java)
        val json = moshi.adapter<List<Recipe>>(type).toJson(recipes)
        preferences.saveCachedRecipesJson(json)
    }

    private fun parseRecipeList(json: String): List<Recipe> {
        return try {
            val type = Types.newParameterizedType(List::class.java, Recipe::class.java)
            moshi.adapter<List<Recipe>>(type).fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }
}

class ApiRecipeRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences,
    private val moshi: Moshi
) : RecipeRepository {

    private var memoryRecipes: List<Recipe> = emptyList()

    private suspend fun api() = apiClient.service(preferences.baseUrlFlow.first())

    override suspend fun suggestRecipes(): RecipeSuggestResponse = try {
        val response = api().suggestRecipes()
        memoryRecipes = response.recipes
        val type = Types.newParameterizedType(List::class.java, Recipe::class.java)
        preferences.saveCachedRecipesJson(
            moshi.adapter<List<Recipe>>(type).toJson(response.recipes.take(3))
        )
        response
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun getSavedRecipes(): List<Recipe> = try {
        val saved = api().getSavedRecipes()
        if (memoryRecipes.isEmpty()) memoryRecipes = saved
        saved
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun saveRecipe(recipeId: String) = try {
        api().saveRecipe(SaveRecipeRequest(recipeId))
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun unsaveRecipe(recipeId: String) = try {
        api().unsaveRecipe(recipeId)
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun getCachedRecipes(): List<Recipe> {
        val raw = preferences.cachedRecipesFlow.first() ?: return emptyList()
        return try {
            val type = Types.newParameterizedType(List::class.java, Recipe::class.java)
            moshi.adapter<List<Recipe>>(type).fromJson(raw).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun getRecipeById(recipeId: String): Recipe? {
        return memoryRecipes.firstOrNull { it.id == recipeId }
            ?: getCachedRecipes().firstOrNull { it.id == recipeId }
            ?: getSavedRecipes().firstOrNull { it.id == recipeId }
    }
}
