package com.myride.vehicletracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.myride.vehicletracker.data.local.CurrencyOption
import com.myride.vehicletracker.data.local.DistanceUnit
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.ThemeMode
import com.myride.vehicletracker.data.local.ThemePreferences
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.ImportParseResult
import com.myride.vehicletracker.data.repository.SyncRepository
import com.myride.vehicletracker.domain.ReminderEvaluation
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.theme.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class AppTab(val label: String) {
    TIMELINE("Timeline"),
    REPORTS("Reports"),
    REMINDERS("Reminders"),
    GARAGE("Garage")
}

data class UndoEvent(
    val id: String,
    val message: String,
    val isReminder: Boolean,
    val nonce: Long = System.nanoTime()
)

data class MyRideUiState(
    val isLoading: Boolean = true,
    val vehicles: List<VehicleEntity> = emptyList(),
    val selectedVehicle: VehicleEntity? = null,
    val allRecords: List<VehicleRecord> = emptyList(),
    val vehicleRecords: List<VehicleRecord> = emptyList(),
    val filteredRecords: List<VehicleRecord> = emptyList(),
    val homeStats: VehicleDashboardStats = VehicleAnalytics.computeStats(null, emptyList(), TimeRangeFilter.ALL_TIME),
    val dashboardStats: VehicleDashboardStats = VehicleAnalytics.computeStats(null, emptyList()),
    val reminderEvaluations: List<ReminderEvaluation> = emptyList(),
    val dueReminderCount: Int = 0,
    val selectedTab: AppTab = AppTab.TIMELINE,
    val searchQuery: String = "",
    val categoryFilter: String = "All",
    val timeRange: TimeRangeFilter = TimeRangeFilter.ALL_TIME,
    val userEmail: String? = null,
    val isSyncing: Boolean = false,
    val statusMessage: String = "Stored offline · Sign in on Garage tab for cloud sync",
    val pendingSyncCount: Int = 0,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val currency: CurrencyOption = CurrencyOption.INR,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val biometricLockEnabled: Boolean = false,
    val undoEvent: UndoEvent? = null,
    val recentPlaces: List<String> = emptyList(),
    val lastUnitPrice: Double? = null
)

class MyRideViewModel(
    private val repository: SyncRepository,
    private val themePreferences: ThemePreferences? = null,
    private val onScheduleSync: (() -> Unit)? = null
) : ViewModel() {

    private val selectedTab = MutableStateFlow(AppTab.TIMELINE)
    private val selectedVehicleId = MutableStateFlow(themePreferences?.lastSelectedVehicleId?.value)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow("All")
    private val timeRange = MutableStateFlow(TimeRangeFilter.ALL_TIME)
    private val isSyncing = MutableStateFlow(false)
    private val statusMessage = MutableStateFlow("Stored offline · Sign in on Garage tab for cloud sync")
    private val undoEvent = MutableStateFlow<UndoEvent?>(null)

    private val filterParamsFlow = combine(
        selectedTab,
        selectedVehicleId,
        searchQuery,
        categoryFilter,
        timeRange
    ) { tab, vehicleId, query, cat, range ->
        FilterParams(tab, vehicleId, query, cat, range)
    }

    private val themeModeFlow = themePreferences?.themeMode ?: MutableStateFlow(ThemeMode.DARK)
    private val currencyFlow = themePreferences?.currency ?: MutableStateFlow(CurrencyOption.INR)
    private val distanceUnitFlow = themePreferences?.distanceUnit ?: MutableStateFlow(DistanceUnit.KM)
    private val biometricLockFlow = themePreferences?.biometricLockEnabled ?: MutableStateFlow(false)

    private val prefsParamsFlow = combine(
        themeModeFlow,
        currencyFlow,
        distanceUnitFlow,
        biometricLockFlow,
        undoEvent
    ) { themeMode, currency, distanceUnit, biometricLock, undo ->
        Formatters.configure(currency, distanceUnit)
        PrefsParams(themeMode, currency, distanceUnit, biometricLock, undo)
    }

    private val syncParamsFlow = combine(
        repository.currentUserEmail,
        isSyncing,
        statusMessage,
        prefsParamsFlow
    ) { email, syncing, status, prefs ->
        SyncParams(email, syncing, status, prefs)
    }

    val uiState: StateFlow<MyRideUiState> = combine(
        repository.observeVehicles(),
        repository.observeRecords(),
        repository.observeReminders(),
        filterParamsFlow,
        syncParamsFlow
    ) { vehicles, records, reminders, filters, sync ->
        val activeVehicle = vehicles.firstOrNull { it.id == filters.vehicleId }
            ?: vehicles.firstOrNull()

        val vehicleRecords = if (activeVehicle != null) {
            records.filter { it.vehicleId == activeVehicle.id }
        } else {
            emptyList()
        }

        val query = filters.query.trim().lowercase()
        val filteredRecords = vehicleRecords.filter { r ->
            val matchesCategory = filters.category == "All" || r.kind.equals(filters.category, ignoreCase = true)
            val matchesQuery = query.isEmpty() ||
                r.kind.lowercase().contains(query) ||
                r.title.lowercase().contains(query) ||
                r.place.lowercase().contains(query) ||
                r.notes.lowercase().contains(query) ||
                r.date.lowercase().contains(query)
            matchesCategory && matchesQuery
        }

        val homeStats = VehicleAnalytics.computeStats(
            vehicle = activeVehicle,
            allVehicleRecords = vehicleRecords,
            range = TimeRangeFilter.ALL_TIME
        )

        val stats = VehicleAnalytics.computeStats(
            vehicle = activeVehicle,
            allVehicleRecords = vehicleRecords,
            range = filters.range
        )

        val vehicleReminders = if (activeVehicle != null) {
            reminders.filter { it.vehicleId == activeVehicle.id }
        } else {
            emptyList()
        }

        val reminderEvaluations = vehicleReminders
            .map { VehicleAnalytics.evaluateReminder(it, homeStats.currentOdometerKm) }
            .sortedWith(
                compareBy<ReminderEvaluation> {
                    when (it.urgency) {
                        ReminderUrgency.OVERDUE -> 0
                        ReminderUrgency.DUE_SOON -> 1
                        ReminderUrgency.ON_TRACK -> 2
                        ReminderUrgency.COMPLETED -> 3
                    }
                }.thenBy { it.kmRemaining ?: Double.MAX_VALUE }
                    .thenBy { it.daysRemaining ?: Long.MAX_VALUE }
            )

        val dueCount = reminderEvaluations.count {
            it.urgency == ReminderUrgency.OVERDUE || it.urgency == ReminderUrgency.DUE_SOON
        }

        val pendingCount = vehicles.count { it.syncPending } +
            records.count { it.syncPending } +
            reminders.count { it.syncPending }

        val sortedVehicleRecords = vehicleRecords.sortedWith(
            compareByDescending<VehicleRecord> { it.date }
                .thenByDescending { it.updatedAt }
        )
        val recentPlaces = sortedVehicleRecords
            .map { it.place.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
        val lastUnitPrice = sortedVehicleRecords
            .firstOrNull { RecordCategories.isEnergyKind(it.kind) && it.unitPrice > 0.0 }
            ?.unitPrice

        MyRideUiState(
            isLoading = false,
            vehicles = vehicles,
            selectedVehicle = activeVehicle,
            allRecords = records,
            vehicleRecords = vehicleRecords,
            filteredRecords = filteredRecords,
            homeStats = homeStats,
            dashboardStats = stats,
            reminderEvaluations = reminderEvaluations,
            dueReminderCount = dueCount,
            selectedTab = filters.tab,
            searchQuery = filters.query,
            categoryFilter = filters.category,
            timeRange = filters.range,
            userEmail = sync.email,
            isSyncing = sync.syncing,
            statusMessage = sync.status,
            pendingSyncCount = pendingCount,
            themeMode = sync.prefs.themeMode,
            currency = sync.prefs.currency,
            distanceUnit = sync.prefs.distanceUnit,
            biometricLockEnabled = sync.prefs.biometricLockEnabled,
            undoEvent = sync.prefs.undoEvent,
            recentPlaces = recentPlaces,
            lastUnitPrice = lastUnitPrice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MyRideUiState()
    )

    fun selectTab(tab: AppTab) {
        selectedTab.value = tab
    }

    fun selectVehicle(vehicleId: String) {
        selectedVehicleId.value = vehicleId
        themePreferences?.setLastSelectedVehicleId(vehicleId)
        categoryFilter.value = "All"
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectCategoryFilter(category: String) {
        categoryFilter.value = category
    }

    fun selectTimeRange(range: TimeRangeFilter) {
        timeRange.value = range
    }

    fun saveRecord(record: VehicleRecord) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.saveRecord(record) }
            statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun deleteRecord(recordId: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.deleteRecord(recordId) }
            undoEvent.value = UndoEvent(id = recordId, message = "Record deleted", isReminder = false)
            if (result.success.not()) statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun saveVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.saveVehicle(vehicle) }
            selectedVehicleId.value = vehicle.id
            themePreferences?.setLastSelectedVehicleId(vehicle.id)
            statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.deleteVehicle(vehicleId) }
            if (selectedVehicleId.value == vehicleId) {
                selectedVehicleId.value = null
                themePreferences?.setLastSelectedVehicleId(null)
            }
            statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.saveReminder(reminder) }
            statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { repository.deleteReminder(reminderId) }
            undoEvent.value = UndoEvent(id = reminderId, message = "Reminder deleted", isReminder = true)
            if (result.success.not()) statusMessage.value = result.message
            onScheduleSync?.invoke()
        }
    }

    fun undoDelete(event: UndoEvent) {
        undoEvent.value = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                if (event.isReminder) repository.restoreReminder(event.id)
                else repository.restoreRecord(event.id)
            }
            statusMessage.value = if (result.success) "Restored." else result.message
            onScheduleSync?.invoke()
        }
    }

    fun clearUndoEvent() {
        undoEvent.value = null
    }

    fun completeReminder(
        reminder: ReminderEntity,
        odometerKm: Double,
        logExpenseRecord: Boolean,
        actualCost: Double
    ) {
        viewModelScope.launch {
            val today = LocalDate.now()
            withContext(Dispatchers.IO) {
                val completed = reminder.copy(
                    isCompleted = true,
                    lastCompletedDate = today.toString(),
                    lastCompletedOdometerKm = odometerKm,
                    syncPending = true,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveReminder(completed)

                val next = VehicleAnalytics.nextReminderAfterCompletion(reminder, odometerKm, today)
                if (next != null) {
                    repository.saveReminder(next)
                }

                if (logExpenseRecord) {
                    repository.saveRecord(
                        VehicleRecord(
                            vehicleId = reminder.vehicleId,
                            kind = reminder.category,
                            title = reminder.title,
                            date = today.toString(),
                            odometerKm = odometerKm,
                            amount = actualCost,
                            notes = "Completed scheduled reminder"
                        )
                    )
                }
            }
            statusMessage.value = if (logExpenseRecord) {
                "Reminder completed & logged to timeline."
            } else {
                "Reminder marked complete."
            }
            onScheduleSync?.invoke()
        }
    }

    fun syncNow() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val result = withContext(Dispatchers.IO) { repository.syncAll() }
            statusMessage.value = result.message
            isSyncing.value = false
        }
    }

    fun signIn(email: String, password: String) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val result = withContext(Dispatchers.IO) { repository.signIn(email, password) }
            statusMessage.value = result.message
            isSyncing.value = false
        }
    }

    fun createAccount(email: String, password: String) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val result = withContext(Dispatchers.IO) { repository.createAccount(email, password) }
            statusMessage.value = result.message
            isSyncing.value = false
        }
    }

    fun forgotPassword(email: String) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val result = withContext(Dispatchers.IO) { repository.sendPasswordReset(email) }
            statusMessage.value = result.message
            isSyncing.value = false
        }
    }

    fun signOut() {
        repository.signOut()
        statusMessage.value = "Signed out · Records remain stored offline"
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferences?.setThemeMode(mode)
    }

    fun setCurrency(option: CurrencyOption) {
        Formatters.configure(option, distanceUnitFlow.value)
        themePreferences?.setCurrency(option)
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        Formatters.configure(currencyFlow.value, unit)
        themePreferences?.setDistanceUnit(unit)
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        themePreferences?.setBiometricLockEnabled(enabled)
    }

    fun importParsedData(result: ImportParseResult) {
        if (result.errorMessage != null) {
            statusMessage.value = result.errorMessage
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                repository.importData(result.newVehicles, result.records)
            }
            if (result.newVehicles.isNotEmpty() && selectedVehicleId.value == null) {
                val id = result.newVehicles.first().id
                selectedVehicleId.value = id
                themePreferences?.setLastSelectedVehicleId(id)
            }
            val notes = buildList {
                if (result.duplicateRows > 0) add("${result.duplicateRows} duplicate${if (result.duplicateRows == 1) "" else "s"} skipped")
                if (result.skippedRows > 0) add("${result.skippedRows} invalid skipped")
            }
            val suffix = if (notes.isNotEmpty()) " (${notes.joinToString(", ")})" else ""
            statusMessage.value = "${res.message}$suffix"
            onScheduleSync?.invoke()
        }
    }

    private data class FilterParams(
        val tab: AppTab,
        val vehicleId: String?,
        val query: String,
        val category: String,
        val range: TimeRangeFilter
    )

    private data class PrefsParams(
        val themeMode: ThemeMode,
        val currency: CurrencyOption,
        val distanceUnit: DistanceUnit,
        val biometricLockEnabled: Boolean,
        val undoEvent: UndoEvent?
    )

    private data class SyncParams(
        val email: String?,
        val syncing: Boolean,
        val status: String,
        val prefs: PrefsParams
    )

    class Factory(
        private val repository: SyncRepository,
        private val themePreferences: ThemePreferences,
        private val onScheduleSync: (() -> Unit)? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MyRideViewModel(repository, themePreferences, onScheduleSync) as T
        }
    }
}
