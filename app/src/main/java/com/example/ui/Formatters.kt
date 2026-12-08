package com.example.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

object Formatters {
    fun formatCurrency(amount: Double, symbol: String = "₹", decimals: Int = 0): String {
        val locale = if (symbol == "₹") Locale("en", "IN") else Locale.US
        val nf = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${nf.format(kotlin.math.abs(amount))}"
    }

    fun formatCompactCurrency(amount: Double, symbol: String = "₹"): String {
        val abs = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            symbol == "₹" && abs >= 10_000_000 -> "$sign$symbol${String.format(Locale.US, "%.2fCr", abs / 10_000_000)}"
            symbol == "₹" && abs >= 100_000 -> "$sign$symbol${String.format(Locale.US, "%.2fL", abs / 100_000)}"
            abs >= 1_000_000 -> "$sign$symbol${String.format(Locale.US, "%.1fM", abs / 1_000_000)}"
            abs >= 1_000 -> "$sign$symbol${String.format(Locale.US, "%.1fK", abs / 1_000)}"
            else -> "$sign$symbol${abs.toInt()}"
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_048_576 -> String.format(Locale.US, "%.2f MB", bytes / 1_048_576.0)
            bytes >= 1_024 -> String.format(Locale.US, "%.1f KB", bytes / 1_024.0)
            else -> "$bytes B"
        }
    }

    fun formatMonthLabel(ym: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM", Locale.US)
            val formatter = SimpleDateFormat("MMM yyyy", Locale.US)
            val d = parser.parse(ym)
            if (d != null) formatter.format(d) else ym
        } catch (_: Exception) {
            ym
        }
    }

    fun todayIso(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun currentMonthIso(): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
    }

    fun currentFiscalYear(): String {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0 = Jan, 3 = Apr
        val startYear = if (month >= Calendar.APRIL) year else year - 1
        val endYearShort = (startYear + 1) % 100
        return String.format(Locale.US, "FY %d-%02d", startYear, endYearShort)
    }

    fun nowIso(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    }

    fun newId(prefix: String): String {
        return "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }
}
