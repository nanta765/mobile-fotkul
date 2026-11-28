package com.example.core.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.config.AppConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.fotkulDataStore: DataStore<Preferences> by preferencesDataStore(name = "fotkul_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val USE_MOCK = booleanPreferencesKey("use_mock")
        val BASE_URL = stringPreferencesKey("base_url")
        val CACHED_RECIPES = stringPreferencesKey("cached_recipes_json")
        val CACHED_USER = stringPreferencesKey("cached_user_json")
    }

    val authTokenFlow: Flow<String?> = context.fotkulDataStore.data.map { it[Keys.AUTH_TOKEN] }
    val onboardingDoneFlow: Flow<Boolean> = context.fotkulDataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val isDarkModeFlow: Flow<Boolean> = context.fotkulDataStore.data.map { it[Keys.DARK_MODE] ?: false }
    val useMockFlow: Flow<Boolean> = context.fotkulDataStore.data.map { it[Keys.USE_MOCK] ?: AppConfig.DEFAULT_USE_MOCK }
    val baseUrlFlow: Flow<String> = context.fotkulDataStore.data.map { it[Keys.BASE_URL] ?: AppConfig.DEFAULT_BASE_URL }
    val cachedRecipesFlow: Flow<String?> = context.fotkulDataStore.data.map { it[Keys.CACHED_RECIPES] }
    val cachedUserFlow: Flow<String?> = context.fotkulDataStore.data.map { it[Keys.CACHED_USER] }

    suspend fun getToken(): String? = authTokenFlow.first()

    suspend fun saveToken(token: String) {
        context.fotkulDataStore.edit { it[Keys.AUTH_TOKEN] = token }
    }

    suspend fun clearToken() {
        context.fotkulDataStore.edit {
            it.remove(Keys.AUTH_TOKEN)
            it.remove(Keys.CACHED_USER)
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.fotkulDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.fotkulDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setUseMock(useMock: Boolean) {
        context.fotkulDataStore.edit { it[Keys.USE_MOCK] = useMock }
    }

    suspend fun setBaseUrl(url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        context.fotkulDataStore.edit { it[Keys.BASE_URL] = normalized }
    }

    suspend fun saveCachedRecipesJson(json: String) {
        context.fotkulDataStore.edit { it[Keys.CACHED_RECIPES] = json }
    }

    suspend fun saveCachedUserJson(json: String) {
        context.fotkulDataStore.edit { it[Keys.CACHED_USER] = json }
    }
}
