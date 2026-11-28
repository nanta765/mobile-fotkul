package com.example.core.utils

import java.text.NumberFormat
import java.util.Locale

object Formatters {
    private val indonesiaLocale = Locale("id", "ID")

    fun formatRupiah(amount: Int?): String {
        if (amount == null) return "Harga belum diketahui"
        if (amount == 0) return "Rp 0"
        val formatter = NumberFormat.getNumberInstance(indonesiaLocale)
        return "Rp ${formatter.format(amount)}"
    }

    fun formatQuantity(amount: Double?, unit: String?): String {
        if (amount == null) return unit.orEmpty()
        val formattedNumber = if (amount % 1.0 == 0.0) {
            amount.toInt().toString()
        } else {
            String.format(indonesiaLocale, "%.1f", amount)
        }
        return if (unit.isNullOrBlank()) formattedNumber else "$formattedNumber $unit"
    }
}
