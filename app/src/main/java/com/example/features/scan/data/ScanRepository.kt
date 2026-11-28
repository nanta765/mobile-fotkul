package com.example.features.scan.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.storage.SessionPreferences
import com.example.features.scan.domain.ScanPantryRequest
import com.example.features.scan.domain.ScanPantryResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

interface ScanRepository {
    suspend fun scanPantry(imageBase64: String, mimeType: String): ScanPantryResponse
}

class MockScanRepository(
    private val store: MockSessionStore
) : ScanRepository {
    override suspend fun scanPantry(imageBase64: String, mimeType: String): ScanPantryResponse {
        delay(2400)
        return store.scanTemplate
    }
}

class ApiScanRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences
) : ScanRepository {
    override suspend fun scanPantry(imageBase64: String, mimeType: String): ScanPantryResponse = try {
        val service = apiClient.service(preferences.baseUrlFlow.first())
        service.scanPantry(ScanPantryRequest(imageBase64 = imageBase64, mimeType = mimeType))
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }
}
