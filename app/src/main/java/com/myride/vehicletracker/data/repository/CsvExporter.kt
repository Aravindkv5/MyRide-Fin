package com.myride.vehicletracker.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.domain.VehicleDashboardStats
import java.io.File
import java.time.LocalDate
import java.util.Locale

object CsvExporter {
    fun buildCsvContent(
        vehicles: List<VehicleEntity>,
        records: List<VehicleRecord>
    ): String {
        val vehicleNames = vehicles.associateBy({ it.id }, { it.name })
        val sb = StringBuilder()
        sb.appendLine("Date,Vehicle,Category,Title,OdometerKm,Quantity,UnitPrice,TotalAmountINR,FullTank,MissedPrevious,Place,PaymentMethod,InvoiceName,Notes")
        records.sortedWith(compareByDescending<VehicleRecord> { it.date }.thenByDescending { it.odometerKm }).forEach { r ->
            val vName = vehicleNames[r.vehicleId] ?: r.vehicleId
            sb.appendLine(
                listOf(
                    r.date,
                    vName,
                    r.kind,
                    r.title,
                    r.odometerKm.toString(),
                    r.quantity.toString(),
                    r.unitPrice.toString(),
                    r.amount.toString(),
                    r.isFullTank.toString(),
                    r.missedPrevious.toString(),
                    r.place,
                    r.paymentMethod,
                    r.invoiceName,
                    r.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun buildImportTemplateCsv(defaultVehicleName: String? = null): String {
        val vName = defaultVehicleName?.takeIf { it.isNotBlank() } ?: "My Car"
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Date,Vehicle,Category,Title,OdometerKm,Quantity,UnitPrice,TotalAmountINR,FullTank,MissedPrevious,Place,PaymentMethod,InvoiceName,Notes")
        sb.appendLine(
            listOf(
                LocalDate.now().toString(),
                vName,
                "Fuel",
                "Petrol Refuel",
                "15200",
                "12.50",
                "104.50",
                "1306.25",
                "true",
                "false",
                "Shell",
                "UPI",
                "",
                DataImporter.SAMPLE_NOTE_MARKER
            ).joinToString(",") { escapeCsv(it) }
        )
        return sb.toString()
    }

    fun buildVehicleReportCsv(
        vehicle: VehicleEntity,
        vehicleRecords: List<VehicleRecord>,
        stats: VehicleDashboardStats,
        timeRange: TimeRangeFilter,
        today: LocalDate = LocalDate.now()
    ): String {
        val fuelType = vehicle.resolvedFuelType()
        val scopedRecords = VehicleAnalytics.filterByTimeRange(vehicleRecords, timeRange, today)
            .sortedWith(compareByDescending<VehicleRecord> { it.date }.thenByDescending { it.odometerKm })

        val sb = StringBuilder()
        sb.appendLine("MyRide Vehicle Report")
        sb.appendLine(listOf("Vehicle", "${vehicle.name} (${vehicle.makeModel})").joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Type", vehicle.resolvedVehicleType().displayName).joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Fuel", fuelType.displayName).joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Plate", vehicle.licensePlate.ifBlank { "-" }).joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Period", timeRange.label).joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Total Spend (INR)", formatTwoDecimals(stats.totalSpend)).joinToString(",") { escapeCsv(it) })
        sb.appendLine(listOf("Distance Tracked (km)", formatTwoDecimals(stats.trackedDistanceKm)).joinToString(",") { escapeCsv(it) })
        sb.appendLine(
            listOf(
                "Cost per km (INR)",
                stats.costPerKm?.let { formatTwoDecimals(it) } ?: "N/A"
            ).joinToString(",") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf(
                "Average Efficiency (${fuelType.efficiencyUnit})",
                stats.avgEfficiency?.let { formatTwoDecimals(it) } ?: "N/A"
            ).joinToString(",") { escapeCsv(it) }
        )
        sb.appendLine(
            listOf(
                "Total ${fuelType.unitLabel} (${fuelType.shortUnit})",
                formatTwoDecimals(stats.totalQuantity)
            ).joinToString(",") { escapeCsv(it) }
        )
        sb.appendLine()
        sb.appendLine(
            "Date,Category,Title,OdometerKm,Quantity (${fuelType.shortUnit}),UnitPriceINR,TotalAmountINR,Efficiency (${fuelType.efficiencyUnit}),FullTankOrCharge,MissedPrevious,Place,PaymentMethod,InvoiceName,Notes"
        )
        scopedRecords.forEach { r ->
            val eff = stats.efficiencyByRecordId[r.id]?.let { formatTwoDecimals(it.efficiencyKmPerUnit) } ?: ""
            sb.appendLine(
                listOf(
                    r.date,
                    r.kind,
                    r.title,
                    formatTwoDecimals(r.odometerKm),
                    formatTwoDecimals(r.quantity),
                    formatTwoDecimals(r.unitPrice),
                    formatTwoDecimals(r.amount),
                    eff,
                    r.isFullTank.toString(),
                    r.missedPrevious.toString(),
                    r.place,
                    r.paymentMethod,
                    r.invoiceName,
                    r.notes
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun suggestedReportFileName(
        vehicle: VehicleEntity?,
        timeRange: TimeRangeFilter,
        today: LocalDate = LocalDate.now()
    ): String {
        val safeName = (vehicle?.name ?: "Vehicle")
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "Vehicle" }
        return "MyRide_Report_${safeName}_${timeRange.label}_$today.csv"
    }

    fun writeCsvToUri(context: Context, uri: Uri, csvContent: String): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(csvContent.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shareCsv(context: Context, vehicles: List<VehicleEntity>, records: List<VehicleRecord>): Boolean {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "myride_records_export.csv")
            file.writeText(buildCsvContent(vehicles, records))
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "MyRide Vehicle Records Export")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export MyRide CSV"))
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun formatTwoDecimals(value: Double): String =
        "%.2f".format(Locale.ENGLISH, value)

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
