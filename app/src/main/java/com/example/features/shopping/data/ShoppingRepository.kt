package com.example.features.shopping.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.errors.AppException
import com.example.core.storage.SessionPreferences
import com.example.features.shopping.domain.AddMissingToShoppingRequest
import com.example.features.shopping.domain.ShoppingItem
import com.example.features.shopping.domain.ShoppingListResponse
import com.example.features.shopping.domain.UpdateShoppingItemRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.util.UUID

interface ShoppingRepository {
    suspend fun getShoppingList(): ShoppingListResponse
    suspend fun addMissingFromRecipe(recipeId: String): ShoppingListResponse
    suspend fun togglePurchased(itemId: String, purchased: Boolean): ShoppingListResponse
    suspend fun deleteItem(itemId: String): ShoppingListResponse
}

class MockShoppingRepository(
    private val store: MockSessionStore
) : ShoppingRepository {

    override suspend fun getShoppingList(): ShoppingListResponse {
        delay(200)
        if (!store.user.value.isPremium) {
            throw AppException.PremiumRequired()
        }
        val items = store.shoppingItems.value
        return ShoppingListResponse(items = items, summary = store.computeShoppingSummary(items))
    }

    override suspend fun addMissingFromRecipe(recipeId: String): ShoppingListResponse {
        delay(250)
        val recipe = store.recipes.value.firstOrNull { it.id == recipeId }
        val existingNames = store.shoppingItems.value.map { it.name.lowercase() }.toSet()
        val missingIngredients = recipe?.ingredients
            ?.filter { it.status.equals("MISSING", ignoreCase = true) }
            ?.filterNot { it.name.lowercase() in existingNames }
            .orEmpty()

        val added = missingIngredients.map { ing ->
            ShoppingItem(
                id = "s-${UUID.randomUUID().toString().take(6)}",
                name = ing.name,
                amount = ing.amount,
                unit = ing.unit,
                estimatedPrice = if (recipe?.estimatedExtraCost != null && missingIngredients.isNotEmpty()) {
                    (recipe.estimatedExtraCost / missingIngredients.size).coerceAtLeast(2500)
                } else {
                    null
                },
                purchased = false
            )
        }
        val updated = added + store.shoppingItems.value
        store.shoppingItems.value = updated
        return ShoppingListResponse(items = updated, summary = store.computeShoppingSummary(updated))
    }

    override suspend fun togglePurchased(itemId: String, purchased: Boolean): ShoppingListResponse {
        delay(100)
        val updated = store.shoppingItems.value.map {
            if (it.id == itemId) it.copy(purchased = purchased) else it
        }
        store.shoppingItems.value = updated
        return ShoppingListResponse(items = updated, summary = store.computeShoppingSummary(updated))
    }

    override suspend fun deleteItem(itemId: String): ShoppingListResponse {
        delay(100)
        val updated = store.shoppingItems.value.filterNot { it.id == itemId }
        store.shoppingItems.value = updated
        return ShoppingListResponse(items = updated, summary = store.computeShoppingSummary(updated))
    }
}

class ApiShoppingRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences
) : ShoppingRepository {

    private suspend fun api() = apiClient.service(preferences.baseUrlFlow.first())

    override suspend fun getShoppingList(): ShoppingListResponse = try {
        api().getShoppingList()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun addMissingFromRecipe(recipeId: String): ShoppingListResponse = try {
        api().addMissingToShopping(AddMissingToShoppingRequest(recipeId))
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun togglePurchased(itemId: String, purchased: Boolean): ShoppingListResponse = try {
        api().updateShoppingItem(itemId, UpdateShoppingItemRequest(purchased = purchased))
        api().getShoppingList()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun deleteItem(itemId: String): ShoppingListResponse = try {
        api().deleteShoppingItem(itemId)
        api().getShoppingList()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }
}
