package com.example.features.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.core.storage.SessionPreferences
import com.example.features.auth.data.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val showPassword: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val serverError: String? = null,
    val isLoading: Boolean = false,
    val useMock: Boolean = true,
    val isAuthenticated: Boolean = false
) {
    val isFormValid: Boolean
        get() {
            val emailOk = emailError == null && email.isNotBlank()
            val passwordOk = passwordError == null && password.length >= 8
            val nameOk = mode == AuthMode.LOGIN || (nameError == null && name.isNotBlank())
            return emailOk && passwordOk && nameOk
        }
}

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val preferences: SessionPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.useMockFlow.collect { mock ->
                _uiState.update { it.copy(useMock = mock) }
            }
        }
    }

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                serverError = null,
                nameError = if (mode == AuthMode.LOGIN) null else validateName(it.name, touched = false)
            )
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                nameError = validateName(value, touched = true),
                serverError = null
            )
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                emailError = validateEmail(value),
                serverError = null
            )
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = validatePassword(value),
                serverError = null
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(showPassword = !it.showPassword) }
    }

    fun submit() {
        val current = _uiState.value
        val emailErr = validateEmail(current.email)
        val passErr = validatePassword(current.password)
        val nameErr = if (current.mode == AuthMode.REGISTER) validateName(current.name, touched = true) else null

        if (emailErr != null || passErr != null || nameErr != null) {
            _uiState.update {
                it.copy(emailError = emailErr, passwordError = passErr, nameError = nameErr)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, serverError = null) }
            try {
                if (current.mode == AuthMode.LOGIN) {
                    authRepository.login(current.email.trim(), current.password)
                } else {
                    authRepository.register(current.name.trim(), current.email.trim(), current.password)
                }
                _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
            } catch (e: AppException) {
                _uiState.update { it.copy(isLoading = false, serverError = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, serverError = e.message ?: "Gagal masuk ke akun.")
                }
            }
        }
    }

    fun loginDemo() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, serverError = null) }
            try {
                authRepository.loginDemo()
                _uiState.update { it.copy(isLoading = false, isAuthenticated = true) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, serverError = e.message ?: "Gagal membuka mode demo.")
                }
            }
        }
    }

    private fun validateName(name: String, touched: Boolean): String? {
        if (!touched && name.isEmpty()) return null
        return if (name.trim().length < 2) "Nama minimal 2 karakter" else null
    }

    private fun validateEmail(email: String): String? {
        if (email.isBlank()) return "Email tidak boleh kosong"
        val pattern = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return if (!pattern.matches(email.trim())) "Format email belum valid" else null
    }

    private fun validatePassword(password: String): String? {
        return if (password.length < 8) "Kata sandi minimal 8 karakter" else null
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val preferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AuthViewModel(authRepository, preferences) as T
    }
}
