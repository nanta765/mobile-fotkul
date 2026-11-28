package com.example.features.pantry.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.storage.SessionPreferences
import com.example.features.pantry.domain.IngredientCatalogItem
import com.example.features.pantry.domain.PantryBatchCreateRequest
import com.example.features.pantry.domain.PantryItem
import com.example.features.pantry.domain.PantryUpsertItemRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.util.UUID

interface PantryRepository {
    suspend fun getPantry(): List<PantryItem>
    suspend fun addPantryItems(items: List<PantryUpsertItemRequest>): List<PantryItem>
    suspend fun updatePantryItem(id: String, request: PantryUpsertItemRequest): PantryItem
    suspend fun deletePantryItem(id: String)
    suspend fun searchIngredients(query: String): List<IngredientCatalogItem>
}

class MockPantryRepository(
    private val store: MockSessionStore
) : PantryRepository {

    override suspend fun getPantry(): List<PantryItem> {
        delay(200)
        return store.pantry.value
    }

    override suspend fun addPantryItems(items: List<PantryUpsertItemRequest>): List<PantryItem> {
        delay(250)
        val created = items.map { req ->
            PantryItem(
                id = "p-${UUID.randomUUID().toString().take(8)}",
                name = req.name,
                category = req.category,
                amount = req.amount,
                unit = req.unit,
                available = req.available,
                bulkLevel = req.bulkLevel,
                updatedAt = "Baru saja"
            )
        }
        store.pantry.value = created + store.pantry.value
        return created
    }

    override suspend fun updatePantryItem(id: String, request: PantryUpsertItemRequest): PantryItem {
        delay(150)
        var updatedItem: PantryItem? = null
        store.pantry.value = store.pantry.value.map { item ->
            if (item.id == id) {
                val next = item.copy(
                    name = request.name,
                    category = request.category,
                    amount = request.amount,
                    unit = request.unit,
                    available = request.available,
                    bulkLevel = request.bulkLevel,
                    updatedAt = "Baru saja"
                )
                updatedItem = next
                next
            } else {
                item
            }
        }
        return updatedItem ?: PantryItem(
            id = id,
            name = request.name,
            category = request.category,
            amount = request.amount,
            unit = request.unit,
            available = request.available,
            bulkLevel = request.bulkLevel
        )
    }

    override suspend fun deletePantryItem(id: String) {
        delay(120)
        store.pantry.value = store.pantry.value.filterNot { it.id == id }
    }

    override suspend fun searchIngredients(query: String): List<IngredientCatalogItem> {
        delay(150)
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        return store.catalog.filter {
            it.name.contains(clean, ignoreCase = true)
        }.take(6)
    }
}

class ApiPantryRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences
) : PantryRepository {

    private suspend fun api() = apiClient.service(preferences.baseUrlFlow.first())

    override suspend fun getPantry(): List<PantryItem> = try {
        api().getPantry()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun addPantryItems(items: List<PantryUpsertItemRequest>): List<PantryItem> = try {
        api().addPantryItems(PantryBatchCreateRequest(items))
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun updatePantryItem(id: String, request: PantryUpsertItemRequest): PantryItem = try {
        api().updatePantryItem(id, request)
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun deletePantryItem(id: String) = try {
        api().deletePantryItem(id)
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun searchIngredients(query: String): List<IngredientCatalogItem> = try {
        api().searchIngredients(query)
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }
}
