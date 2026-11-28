package com.example.features.auth.data

import com.example.core.api.ApiClient
import com.example.core.api.ApiErrorMapper
import com.example.core.data.MockSessionStore
import com.example.core.storage.SessionPreferences
import com.example.features.auth.domain.AuthResponse
import com.example.features.auth.domain.LoginRequest
import com.example.features.auth.domain.QuotaUsage
import com.example.features.auth.domain.RegisterRequest
import com.example.features.auth.domain.UpdateProfileRequest
import com.example.features.auth.domain.UserProfile
import com.squareup.moshi.Moshi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

interface AuthRepository {
    suspend fun login(email: String, password: String): AuthResponse
    suspend fun register(name: String, email: String, password: String): AuthResponse
    suspend fun loginDemo(): AuthResponse
    suspend fun getMe(): UserProfile
    suspend fun updateMe(request: UpdateProfileRequest): UserProfile
    suspend fun getUsageToday(): QuotaUsage
    suspend fun upgradePremiumDemo(): UserProfile
    suspend fun logout()
}

class MockAuthRepository(
    private val store: MockSessionStore,
    private val preferences: SessionPreferences,
    private val moshi: Moshi
) : AuthRepository {

    override suspend fun login(email: String, password: String): AuthResponse {
        delay(450)
        val current = store.user.value.copy(email = email)
        store.user.value = current
        val token = "mock-jwt-token-${System.currentTimeMillis()}"
        preferences.saveToken(token)
        cacheUser(current)
        return AuthResponse(token = token, user = current)
    }

    override suspend fun register(name: String, email: String, password: String): AuthResponse {
        delay(450)
        val created = store.user.value.copy(name = name, email = email)
        store.user.value = created
        val token = "mock-jwt-token-${System.currentTimeMillis()}"
        preferences.saveToken(token)
        cacheUser(created)
        return AuthResponse(token = token, user = created)
    }

    override suspend fun loginDemo(): AuthResponse {
        delay(250)
        val user = store.user.value
        val token = "mock-demo-token"
        preferences.saveToken(token)
        cacheUser(user)
        return AuthResponse(token = token, user = user)
    }

    override suspend fun getMe(): UserProfile {
        delay(150)
        return store.user.value
    }

    override suspend fun updateMe(request: UpdateProfileRequest): UserProfile {
        delay(250)
        val updated = store.user.value.copy(
            name = request.name ?: store.user.value.name,
            defaultBudget = request.defaultBudget ?: store.user.value.defaultBudget,
            defaultServings = request.defaultServings ?: store.user.value.defaultServings,
            allergies = request.allergies ?: store.user.value.allergies
        )
        store.user.value = updated
        cacheUser(updated)
        return updated
    }

    override suspend fun getUsageToday(): QuotaUsage {
        return store.usage.value
    }

    override suspend fun upgradePremiumDemo(): UserProfile {
        delay(350)
        // Catatan Produksi: Pada rilis produksi, alur ini diganti dengan Google Play Billing Library
        // (in-app purchase) dan verifikasi receipt ke backend sebelum mengaktifkan status premium.
        val upgraded = store.user.value.copy(
            isPremium = true,
            premiumExpiresAt = "27 Des 2026"
        )
        store.user.value = upgraded
        store.usage.value = store.usage.value.copy(isPremium = true)
        cacheUser(upgraded)
        return upgraded
    }

    override suspend fun logout() {
        preferences.clearToken()
    }

    private suspend fun cacheUser(user: UserProfile) {
        val json = moshi.adapter(UserProfile::class.java).toJson(user)
        preferences.saveCachedUserJson(json)
    }
}

class ApiAuthRepository(
    private val apiClient: ApiClient,
    private val preferences: SessionPreferences,
    private val moshi: Moshi
) : AuthRepository {

    private suspend fun api() = apiClient.service(preferences.baseUrlFlow.first())

    override suspend fun login(email: String, password: String): AuthResponse = try {
        val res = api().login(LoginRequest(email, password))
        preferences.saveToken(res.token)
        preferences.saveCachedUserJson(moshi.adapter(UserProfile::class.java).toJson(res.user))
        res
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun register(name: String, email: String, password: String): AuthResponse = try {
        val res = api().register(RegisterRequest(name, email, password))
        preferences.saveToken(res.token)
        preferences.saveCachedUserJson(moshi.adapter(UserProfile::class.java).toJson(res.user))
        res
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun loginDemo(): AuthResponse {
        throw IllegalStateException("Mode demo hanya tersedia saat useMock aktif.")
    }

    override suspend fun getMe(): UserProfile = try {
        val user = api().getMe()
        preferences.saveCachedUserJson(moshi.adapter(UserProfile::class.java).toJson(user))
        user
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun updateMe(request: UpdateProfileRequest): UserProfile = try {
        val user = api().updateMe(request)
        preferences.saveCachedUserJson(moshi.adapter(UserProfile::class.java).toJson(user))
        user
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun getUsageToday(): QuotaUsage = try {
        api().getUsageToday()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun upgradePremiumDemo(): UserProfile = try {
        // Catatan Produksi: Pada rilis produksi, ganti endpoint ini dengan alur Play Billing.
        api().mockUpgradePremium()
    } catch (t: Throwable) {
        throw ApiErrorMapper.map(t)
    }

    override suspend fun logout() {
        preferences.clearToken()
    }
}
