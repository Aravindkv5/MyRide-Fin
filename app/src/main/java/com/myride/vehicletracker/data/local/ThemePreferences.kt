package com.myride.vehicletracker.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System default");

    companion object {
        fun fromStored(value: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DARK
    }
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    INR("INR", "₹", "INR (₹)"),
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    GBP("GBP", "£", "GBP (£)");

    companion object {
        fun fromStored(value: String?): CurrencyOption =
            entries.firstOrNull { it.code.equals(value, ignoreCase = true) } ?: INR
    }
}

enum class DistanceUnit(val shortLabel: String, val label: String, val factorFromKm: Double) {
    KM("km", "Kilometers (km)", 1.0),
    MI("mi", "Miles (mi)", 0.621371);

    companion object {
        fun fromStored(value: String?): DistanceUnit =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KM
    }
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _currency = MutableStateFlow(
        CurrencyOption.fromStored(prefs.getString(KEY_CURRENCY, CurrencyOption.INR.code))
    )
    val currency: StateFlow<CurrencyOption> = _currency.asStateFlow()

    private val _distanceUnit = MutableStateFlow(
        DistanceUnit.fromStored(prefs.getString(KEY_DISTANCE_UNIT, DistanceUnit.KM.name))
    )
    val distanceUnit: StateFlow<DistanceUnit> = _distanceUnit.asStateFlow()

    private val _biometricLockEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_BIOMETRIC_LOCK, false)
    )
    val biometricLockEnabled: StateFlow<Boolean> = _biometricLockEnabled.asStateFlow()

    private val _lastSelectedVehicleId = MutableStateFlow(
        prefs.getString(KEY_LAST_VEHICLE_ID, null)
    )
    val lastSelectedVehicleId: StateFlow<String?> = _lastSelectedVehicleId.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setCurrency(option: CurrencyOption) {
        prefs.edit().putString(KEY_CURRENCY, option.code).apply()
        _currency.value = option
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        prefs.edit().putString(KEY_DISTANCE_UNIT, unit.name).apply()
        _distanceUnit.value = unit
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
        _biometricLockEnabled.value = enabled
    }

    fun setLastSelectedVehicleId(vehicleId: String?) {
        prefs.edit().putString(KEY_LAST_VEHICLE_ID, vehicleId).apply()
        _lastSelectedVehicleId.value = vehicleId
    }

    companion object {
        private const val PREFS_NAME = "myride_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CURRENCY = "currency_code"
        private const val KEY_DISTANCE_UNIT = "distance_unit"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"
        private const val KEY_LAST_VEHICLE_ID = "last_selected_vehicle_id"
    }
}
