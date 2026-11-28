package com.example.core.api

import com.example.core.errors.AppException
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import retrofit2.HttpException
import java.io.IOException

@JsonClass(generateAdapter = true)
data class ApiErrorDetail(
    val code: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class ApiErrorEnvelope(
    val error: ApiErrorDetail? = null
)

object ApiErrorMapper {
    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(ApiErrorEnvelope::class.java)

    fun map(throwable: Throwable): AppException {
        if (throwable is AppException) return throwable
        if (throwable is IOException) return AppException.NetworkError()
        if (throwable is HttpException) {
            val rawBody = try {
                throwable.response()?.errorBody()?.string()
            } catch (_: Exception) {
                null
            }
            val parsed = rawBody?.let {
                try {
                    adapter.fromJson(it)?.error
                } catch (_: Exception) {
                    null
                }
            }
            val code = parsed?.code.orEmpty()
            val serverMsg = parsed?.message
            return when {
                throwable.code() == 401 -> AppException.Unauthorized(
                    serverMsg ?: "Sesi kamu sudah berakhir. Silakan masuk lagi ya."
                )
                throwable.code() == 403 || code == "PREMIUM_REQUIRED" -> AppException.PremiumRequired(
                    serverMsg ?: "Fitur ini khusus pengguna Fotkul Premium."
                )
                throwable.code() == 429 || code == "QUOTA_EXCEEDED" -> AppException.QuotaExceeded(
                    serverMsg ?: "Kuota pencarian resep harianmu sudah habis."
                )
                throwable.code() == 502 -> AppException.AiFailed(
                    serverMsg ?: "AI gagal memproses permintaan. Coba lagi ya."
                )
                else -> AppException.ServerError(
                    message = serverMsg ?: "Terjadi kesalahan server (${throwable.code()}).",
                    code = code.ifBlank { "HTTP_${throwable.code()}" }
                )
            }
        }
        return AppException.ServerError(
            message = throwable.message ?: "Terjadi kesalahan yang tidak diketahui."
        )
    }
}
