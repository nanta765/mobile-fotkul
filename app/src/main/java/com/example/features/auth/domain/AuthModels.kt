package com.example.features.auth.domain

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val defaultBudget: Int = 150000,
    val defaultServings: Int = 1,
    val allergies: List<String> = emptyList(),
    val isPremium: Boolean = false,
    val premiumExpiresAt: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String,
    val user: UserProfile
)

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class UpdateProfileRequest(
    val name: String? = null,
    val defaultBudget: Int? = null,
    val defaultServings: Int? = null,
    val allergies: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class QuotaUsage(
    val used: Int,
    val limit: Int,
    val isPremium: Boolean
)
