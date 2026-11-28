package com.example.core.errors

sealed class AppException(
    override val message: String,
    val code: String = "UNKNOWN"
) : Exception(message) {

    class Unauthorized(
        message: String = "Sesi kamu sudah berakhir. Silakan masuk lagi ya."
    ) : AppException(message, "UNAUTHORIZED")

    class PremiumRequired(
        message: String = "Fitur ini khusus pengguna Fotkul Premium."
    ) : AppException(message, "PREMIUM_REQUIRED")

    class QuotaExceeded(
        message: String = "Kuota pencarian resep harianmu sudah habis."
    ) : AppException(message, "QUOTA_EXCEEDED")

    class AiFailed(
        message: String = "AI sedang sibuk mengenali foto. Coba beberapa saat lagi."
    ) : AppException(message, "AI_FAILED")

    class NetworkError(
        message: String = "Koneksi internet terputus. Periksa Wi-Fi atau datamu lalu coba lagi."
    ) : AppException(message, "NETWORK_ERROR")

    class ServerError(
        message: String,
        code: String = "SERVER_ERROR"
    ) : AppException(message, code)
}
