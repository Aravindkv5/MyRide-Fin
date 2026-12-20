package com.myride.vehicletracker.domain

import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class TimeRangeFilter(val label: String) {
    LAST_30_DAYS("1M"),
    LAST_90_DAYS("3M"),
    LAST_YEAR("1Y"),
    ALL_TIME("All")
}

data class EfficiencyPoint(
    val recordId: String,
    val date: String,
    val odometerKm: Double,
    val distanceKm: Double,
    val quantity: Double,
    val cost: Double,
    val efficiencyKmPerUnit: Double,
    val costPerKm: Double
)

data class MonthlyExpenseBucket(
    val yearMonth: YearMonth,
    val label: String,
    val byCategory: Map<String, Double>
) {
    val total: Double get() = byCategory.values.sum()
}

data class CategorySpend(
    val category: String,
    val amount: Double,
    val percentage: Double,
    val count: Int
)

data class VehicleDashboardStats(
    val currentOdometerKm: Double,
    val trackedDistanceKm: Double,
    val lifetimeSpend: Double,
    val thisYearSpend: Double,
    val totalSpend: Double,
    val fuelOrChargingSpend: Double,
    val maintenanceSpend: Double,
    val otherSpend: Double,
    val totalQuantity: Double,
    val avgEfficiency: Double?,
    val lastEfficiency: Double?,
    val bestEfficiency: Double?,
    val costPerKm: Double?,
    val avgMonthlySpend: Double,
    val efficiencyPoints: List<EfficiencyPoint>,
    val efficiencyByRecordId: Map<String, EfficiencyPoint>,
    val odometerDeltaByRecordId: Map<String, Double>,
    val monthlyBuckets: List<MonthlyExpenseBucket>,
    val categoryBreakdown: List<CategorySpend>,
    val scopedRecords: List<VehicleRecord>
)

enum class ReminderUrgency {
    COMPLETED,
    OVERDUE,
    DUE_SOON,
    ON_TRACK
}

data class ReminderEvaluation(
    val reminder: ReminderEntity,
    val urgency: ReminderUrgency,
    val kmRemaining: Double?,
    val daysRemaining: Long?,
    val progressFraction: Float
)

object VehicleAnalytics {

    fun parseLocalDateOrNull(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        return try {
            LocalDate.parse(value.trim())
        } catch (_: Exception) {
            null
        }
    }

    fun filterByTimeRange(
        records: List<VehicleRecord>,
        range: TimeRangeFilter,
        today: LocalDate = LocalDate.now()
    ): List<VehicleRecord> {
        val cutoff = when (range) {
            TimeRangeFilter.LAST_30_DAYS -> today.minusDays(30)
            TimeRangeFilter.LAST_90_DAYS -> today.minusDays(90)
            TimeRangeFilter.LAST_YEAR -> today.minusYears(1)
            TimeRangeFilter.ALL_TIME -> return records
        }
        return records.filter { record ->
            val parsed = parseLocalDateOrNull(record.date) ?: return@filter true
            !parsed.isBefore(cutoff)
        }
    }

    /**
     * Drivvo-style tank-to-tank / charge-to-charge efficiency computation.
     * Accumulates partial fill-ups until the next full fill-up, resetting if missedPrevious is flagged.
     */
    fun computeEfficiencyPoints(records: List<VehicleRecord>): List<EfficiencyPoint> {
        val energyRecords = records
            .filter { RecordCategories.isEnergyKind(it.kind) && it.odometerKm > 0.0 }
            .sortedWith(
                compareBy<VehicleRecord> { it.date }
                    .thenBy { it.odometerKm }
                    .thenBy { it.updatedAt }
            )

        val result = mutableListOf<EfficiencyPoint>()
        var anchorOdometer: Double? = null
        var pendingQuantity = 0.0
        var pendingCost = 0.0

        for (record in energyRecords) {
            if (record.missedPrevious) {
                anchorOdometer = if (record.isFullTank) record.odometerKm else null
                pendingQuantity = 0.0
                pendingCost = 0.0
                continue
            }

            if (anchorOdometer == null) {
                if (record.isFullTank) {
                    anchorOdometer = record.odometerKm
                    pendingQuantity = 0.0
                    pendingCost = 0.0
                }
                continue
            }

            if (record.odometerKm <= anchorOdometer) {
                if (record.isFullTank) {
                    anchorOdometer = record.odometerKm
                    pendingQuantity = 0.0
                    pendingCost = 0.0
                }
                continue
            }

            pendingQuantity += record.quantity
            pendingCost += record.amount

            if (record.isFullTank) {
                val distance = record.odometerKm - anchorOdometer
                if (distance > 0.0 && pendingQuantity > 0.0) {
                    result.add(
                        EfficiencyPoint(
                            recordId = record.id,
                            date = record.date,
                            odometerKm = record.odometerKm,
                            distanceKm = distance,
                            quantity = pendingQuantity,
                            cost = pendingCost,
                            efficiencyKmPerUnit = distance / pendingQuantity,
                            costPerKm = pendingCost / distance
                        )
                    )
                }
                anchorOdometer = record.odometerKm
                pendingQuantity = 0.0
                pendingCost = 0.0
            }
        }
        return result
    }

    fun computeOdometerDeltas(records: List<VehicleRecord>): Map<String, Double> {
        val sorted = records
            .filter { it.odometerKm > 0.0 }
            .sortedWith(
                compareBy<VehicleRecord> { it.odometerKm }
                    .thenBy { it.date }
                    .thenBy { it.updatedAt }
            )
        val deltas = mutableMapOf<String, Double>()
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            val diff = curr.odometerKm - prev.odometerKm
            if (diff > 0.0) {
                deltas[curr.id] = diff
            }
        }
        return deltas
    }

    fun computeStats(
        vehicle: VehicleEntity?,
        allVehicleRecords: List<VehicleRecord>,
        range: TimeRangeFilter = TimeRangeFilter.ALL_TIME,
        today: LocalDate = LocalDate.now()
    ): VehicleDashboardStats {
        val scopedRecords = filterByTimeRange(allVehicleRecords, range, today)
        val allEfficiency = computeEfficiencyPoints(allVehicleRecords)
        val scopedIds = scopedRecords.mapTo(mutableSetOf()) { it.id }
        val scopedEfficiency = allEfficiency.filter { it.recordId in scopedIds }

        val maxRecordOdo = allVehicleRecords.maxOfOrNull { it.odometerKm } ?: 0.0
        val currentOdo = maxOf(vehicle?.initialOdometerKm ?: 0.0, maxRecordOdo)

        val scopedOdos = scopedRecords.map { it.odometerKm }.filter { it > 0.0 }
        val minScopedOdo = scopedOdos.minOrNull()
        val maxScopedOdo = scopedOdos.maxOrNull()
        val trackedDistance = when {
            range == TimeRangeFilter.ALL_TIME && vehicle != null && vehicle.initialOdometerKm > 0.0 && currentOdo > vehicle.initialOdometerKm ->
                currentOdo - vehicle.initialOdometerKm
            minScopedOdo != null && maxScopedOdo != null && maxScopedOdo > minScopedOdo ->
                maxScopedOdo - minScopedOdo
            else -> 0.0
        }

        val fuelSpend = scopedRecords.filter { RecordCategories.isEnergyKind(it.kind) }.sumOf { it.amount }
        val maintenanceSpend = scopedRecords.filter { RecordCategories.isMaintenanceKind(it.kind) }.sumOf { it.amount }
        val otherSpend = scopedRecords.filter {
            !RecordCategories.isEnergyKind(it.kind) && !RecordCategories.isMaintenanceKind(it.kind)
        }.sumOf { it.amount }
        val totalSpend = fuelSpend + maintenanceSpend + otherSpend
        val totalQuantity = scopedRecords.filter { RecordCategories.isEnergyKind(it.kind) }.sumOf { it.quantity }

        val totalEffDistance = scopedEfficiency.sumOf { it.distanceKm }
        val totalEffQty = scopedEfficiency.sumOf { it.quantity }
        val avgEff = if (totalEffDistance > 0.0 && totalEffQty > 0.0) totalEffDistance / totalEffQty else null
        val lastEff = scopedEfficiency.lastOrNull()?.efficiencyKmPerUnit
        val bestEff = scopedEfficiency.maxOfOrNull { it.efficiencyKmPerUnit }

        val costPerKm = if (trackedDistance > 0.0 && totalSpend > 0.0) totalSpend / trackedDistance else null

        val monthMap = mutableMapOf<YearMonth, MutableList<VehicleRecord>>()
        for (record in scopedRecords) {
            val d = parseLocalDateOrNull(record.date) ?: continue
            val ym = YearMonth.from(d)
            monthMap.getOrPut(ym) { mutableListOf() }.add(record)
        }
        val monthlyBuckets = monthMap.entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { (ym, list) ->
                val byCategory = list
                    .groupBy { it.kind.ifBlank { RecordCategories.OTHER } }
                    .mapValues { (_, items) -> items.sumOf { it.amount } }
                MonthlyExpenseBucket(
                    yearMonth = ym,
                    label = ym.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                    byCategory = byCategory
                )
            }

        val activeMonthCount = monthMap.size.coerceAtLeast(1)
        val avgMonthlySpend = totalSpend / activeMonthCount

        val categoryBreakdown = scopedRecords
            .groupBy { it.kind.ifBlank { RecordCategories.OTHER } }
            .map { (cat, list) ->
                val amt = list.sumOf { it.amount }
                CategorySpend(
                    category = cat,
                    amount = amt,
                    percentage = if (totalSpend > 0.0) (amt / totalSpend) * 100.0 else 0.0,
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }

        val sortedScopedRecords = scopedRecords.sortedWith(
            compareByDescending<VehicleRecord> { it.date }
                .thenByDescending { it.odometerKm }
                .thenByDescending { it.updatedAt }
        )

        val lifetimeSpend = allVehicleRecords.sumOf { it.amount }
        val thisYearSpend = allVehicleRecords
            .filter { parseLocalDateOrNull(it.date)?.year == today.year }
            .sumOf { it.amount }

        return VehicleDashboardStats(
            currentOdometerKm = currentOdo,
            trackedDistanceKm = trackedDistance,
            lifetimeSpend = lifetimeSpend,
            thisYearSpend = thisYearSpend,
            totalSpend = totalSpend,
            fuelOrChargingSpend = fuelSpend,
            maintenanceSpend = maintenanceSpend,
            otherSpend = otherSpend,
            totalQuantity = totalQuantity,
            avgEfficiency = avgEff,
            lastEfficiency = lastEff,
            bestEfficiency = bestEff,
            costPerKm = costPerKm,
            avgMonthlySpend = avgMonthlySpend,
            efficiencyPoints = scopedEfficiency,
            efficiencyByRecordId = allEfficiency.associateBy { it.recordId },
            odometerDeltaByRecordId = computeOdometerDeltas(allVehicleRecords),
            monthlyBuckets = monthlyBuckets,
            categoryBreakdown = categoryBreakdown,
            scopedRecords = sortedScopedRecords
        )
    }

    fun evaluateReminder(
        reminder: ReminderEntity,
        currentOdometerKm: Double,
        today: LocalDate = LocalDate.now()
    ): ReminderEvaluation {
        if (reminder.isCompleted) {
            return ReminderEvaluation(
                reminder = reminder,
                urgency = ReminderUrgency.COMPLETED,
                kmRemaining = null,
                daysRemaining = null,
                progressFraction = 1f
            )
        }

        val kmRemaining = reminder.dueOdometerKm?.let { it - currentOdometerKm }
        val dueLocalDate = parseLocalDateOrNull(reminder.dueDate)
        val daysRemaining = dueLocalDate?.let { ChronoUnit.DAYS.between(today, it) }

        val isOverdue = (kmRemaining != null && kmRemaining <= 0.0) || (daysRemaining != null && daysRemaining < 0L)
        val isDueSoon = !isOverdue && (
            (kmRemaining != null && kmRemaining <= 500.0) ||
                (daysRemaining != null && daysRemaining <= 14L)
            )

        val urgency = when {
            isOverdue -> ReminderUrgency.OVERDUE
            isDueSoon -> ReminderUrgency.DUE_SOON
            else -> ReminderUrgency.ON_TRACK
        }

        val kmProgress = if (reminder.dueOdometerKm != null && reminder.intervalKm != null && reminder.intervalKm > 0.0) {
            val startOdo = reminder.lastCompletedOdometerKm ?: (reminder.dueOdometerKm - reminder.intervalKm)
            val covered = (currentOdometerKm - startOdo).coerceAtLeast(0.0)
            (covered / reminder.intervalKm).toFloat().coerceIn(0f, 1f)
        } else if (kmRemaining != null && kmRemaining <= 0.0) {
            1f
        } else {
            null
        }

        val dateProgress = if (dueLocalDate != null && reminder.intervalMonths != null && reminder.intervalMonths > 0) {
            val startDate = parseLocalDateOrNull(reminder.lastCompletedDate)
                ?: dueLocalDate.minusMonths(reminder.intervalMonths.toLong())
            val totalDays = ChronoUnit.DAYS.between(startDate, dueLocalDate).coerceAtLeast(1L)
            val elapsedDays = ChronoUnit.DAYS.between(startDate, today).coerceAtLeast(0L)
            (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
        } else if (daysRemaining != null && daysRemaining < 0L) {
            1f
        } else {
            null
        }

        val progress = listOfNotNull(kmProgress, dateProgress).maxOrNull() ?: 0f

        return ReminderEvaluation(
            reminder = reminder,
            urgency = urgency,
            kmRemaining = kmRemaining,
            daysRemaining = daysRemaining,
            progressFraction = progress
        )
    }

    fun nextReminderAfterCompletion(
        reminder: ReminderEntity,
        completedOdometerKm: Double,
        completedDate: LocalDate = LocalDate.now()
    ): ReminderEntity? {
        val intervalKm = reminder.intervalKm?.takeIf { it > 0.0 }
        val intervalMonths = reminder.intervalMonths?.takeIf { it > 0 }
        if (intervalKm == null && intervalMonths == null) return null

        val nextDueOdo = intervalKm?.let { completedOdometerKm + it }
        val nextDueDate = intervalMonths?.let { completedDate.plusMonths(it.toLong()).toString() }

        return reminder.copy(
            id = java.util.UUID.randomUUID().toString(),
            dueOdometerKm = nextDueOdo,
            dueDate = nextDueDate,
            isCompleted = false,
            lastCompletedDate = completedDate.toString(),
            lastCompletedOdometerKm = completedOdometerKm,
            syncPending = true,
            updatedAt = System.currentTimeMillis()
        )
    }
}
