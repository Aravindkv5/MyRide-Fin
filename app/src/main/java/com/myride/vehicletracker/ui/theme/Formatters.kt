package com.myride.vehicletracker.ui.theme

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    fun inr(amount: Double, decimals: Int = 2): String {
        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return "₹${formatter.format(amount)}"
    }

    fun inrCompact(amount: Double): String {
        return when {
            amount >= 100_000 -> "₹${"%.1f".format(amount / 100_000)}L"
            amount >= 10_000 -> "₹${"%.1f".format(amount / 1_000)}k"
            else -> inr(amount, decimals = 0)
        }
    }

    fun km(value: Double): String {
        val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = if (value % 1.0 == 0.0) 0 else 1
        }
        return "${formatter.format(value)} km"
    }

    fun decimal(value: Double, decimals: Int = 2): String =
        "%.${decimals}f".format(Locale.ENGLISH, value)

    fun displayDate(isoDate: String): String {
        return try {
            LocalDate.parse(isoDate).format(displayDateFormatter)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun monthHeader(isoDate: String): String {
        return try {
            YearMonth.from(LocalDate.parse(isoDate)).format(monthYearFormatter)
        } catch (_: Exception) {
            "Other"
        }
    }
}
