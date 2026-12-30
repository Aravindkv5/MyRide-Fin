package com.myride.vehicletracker.ui.theme

import com.myride.vehicletracker.data.local.CurrencyOption
import com.myride.vehicletracker.data.local.DistanceUnit
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val indianLocale = Locale("en", "IN")
    private val usLocale = Locale.US
    private val displayDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    @Volatile
    var currency: CurrencyOption = CurrencyOption.INR

    @Volatile
    var distanceUnit: DistanceUnit = DistanceUnit.KM

    val currencySymbol: String get() = currency.symbol
    val distanceLabel: String get() = distanceUnit.shortLabel

    fun configure(currencyOption: CurrencyOption, unit: DistanceUnit) {
        currency = currencyOption
        distanceUnit = unit
    }

    fun inr(amount: Double, decimals: Int = 2): String {
        val locale = if (currency == CurrencyOption.INR) indianLocale else usLocale
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return "${currency.symbol}${formatter.format(amount)}"
    }

    fun inrCompact(amount: Double): String {
        val sym = currency.symbol
        return when {
            currency == CurrencyOption.INR && amount >= 100_000 -> "$sym${"%.1f".format(Locale.ENGLISH, amount / 100_000)}L"
            amount >= 1_000_000 -> "$sym${"%.1f".format(Locale.ENGLISH, amount / 1_000_000)}M"
            amount >= 10_000 -> "$sym${"%.1f".format(Locale.ENGLISH, amount / 1_000)}k"
            else -> inr(amount, decimals = 0)
        }
    }

    fun km(valueKm: Double): String {
        val converted = valueKm * distanceUnit.factorFromKm
        val locale = if (currency == CurrencyOption.INR) indianLocale else usLocale
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = if (converted % 1.0 == 0.0) 0 else 1
        }
        return "${formatter.format(converted)} ${distanceUnit.shortLabel}"
    }

    fun costPerDistance(costPerKm: Double): String {
        val converted = costPerKm / distanceUnit.factorFromKm
        return "${currency.symbol}${decimal(converted, 2)}/${distanceUnit.shortLabel}"
    }

    fun efficiency(kmPerUnit: Double, baseUnit: String): String {
        val converted = kmPerUnit * distanceUnit.factorFromKm
        val effUnit = if (distanceUnit == DistanceUnit.MI) "mi/$baseUnit" else "km/$baseUnit"
        return "${decimal(converted, 1)} $effUnit"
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
