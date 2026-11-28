package com.example.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConfig
import com.example.core.storage.SessionPreferences
import com.example.features.auth.data.AuthRepository
import com.example.features.auth.domain.UpdateProfileRequest
import com.example.features.auth.domain.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = true,
    val user: UserProfile? = null,
    val budgetInput: String = "150000",
    val servings: Int = 1,
    val allergies: List<String> = emptyList(),
    val allergyDraft: String = "",
    val isDarkMode: Boolean = false,
    val useMock: Boolean = AppConfig.DEFAULT_USE_MOCK,
    val baseUrl: String = AppConfig.DEFAULT_BASE_URL,
    val isSaving: Boolean = false,
    val isUpgrading: Boolean = false,
    val snackbarMessage: String? = null,
    val loggedOut: Boolean = false,
    val error: String? = null
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val preferences: SessionPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            preferences.isDarkModeFlow.collect { dark ->
                _uiState.update { it.copy(isDarkMode = dark) }
            }
        }
        viewModelScope.launch {
            preferences.useMockFlow.collect { mock ->
                _uiState.update { it.copy(useMock = mock) }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val user = authRepository.getMe()
                val baseUrl = preferences.baseUrlFlow.first()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        user = user,
                        budgetInput = user.defaultBudget.toString(),
                        servings = user.defaultServings,
                        allergies = user.allergies,
                        baseUrl = baseUrl
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Gagal memuat profil.")
                }
            }
        }
    }

    fun onBudgetChanged(value: String) {
        _uiState.update { it.copy(budgetInput = value.filter { ch -> ch.isDigit() }) }
    }

    fun onServingsDelta(delta: Int) {
        _uiState.update { it.copy(servings = (it.servings + delta).coerceIn(1, 6)) }
    }

    fun onAllergyDraftChanged(value: String) {
        _uiState.update { it.copy(allergyDraft = value) }
    }

    fun addAllergy() {
        val clean = _uiState.value.allergyDraft.trim()
        if (clean.isEmpty()) return
        _uiState.update {
            it.copy(
                allergies = if (clean in it.allergies) it.allergies else it.allergies + clean,
                allergyDraft = ""
            )
        }
    }

    fun removeAllergy(item: String) {
        _uiState.update { it.copy(allergies = it.allergies.filterNot { a -> a == item }) }
    }

    fun savePreferences() {
        val current = _uiState.value
        val budget = current.budgetInput.toIntOrNull()?.coerceAtLeast(30000) ?: 150000
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val updated = authRepository.updateMe(
                    UpdateProfileRequest(
                        defaultBudget = budget,
                        defaultServings = current.servings,
                        allergies = current.allergies
                    )
                )
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        user = updated,
                        snackbarMessage = "Preferensi berhasil disimpan"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        snackbarMessage = e.message ?: "Gagal menyimpan preferensi."
                    )
                }
            }
        }
    }

    fun activateDemoPremium() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpgrading = true) }
            try {
                // Produksi: gunakan Google Play Billing (in_app_purchase) sebelum verifikasi server.
                val upgraded = authRepository.upgradePremiumDemo()
                _uiState.update {
                    it.copy(
                        isUpgrading = false,
                        user = upgraded,
                        snackbarMessage = "Fotkul Premium (Demo) aktif! Semua fitur terbuka."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpgrading = false,
                        snackbarMessage = e.message ?: "Gagal mengaktifkan premium."
                    )
                }
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDarkMode(enabled)
        }
    }

    fun toggleUseMock(useMock: Boolean) {
        viewModelScope.launch {
            preferences.setUseMock(useMock)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (useMock) {
                        "Mode Demo (Mock) diaktifkan"
                    } else {
                        "Mode Backend API aktif (${it.baseUrl})"
                    }
                )
            }
        }
    }

    fun onBaseUrlChanged(url: String) {
        _uiState.update { it.copy(baseUrl = url) }
    }

    fun saveBaseUrl() {
        viewModelScope.launch {
            preferences.setBaseUrl(_uiState.value.baseUrl.trim())
            _uiState.update { it.copy(snackbarMessage = "URL server diperbarui") }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(loggedOut = true) }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val preferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProfileViewModel(authRepository, preferences) as T
    }
}
