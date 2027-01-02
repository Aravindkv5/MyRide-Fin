package com.myride.vehicletracker.data.repository

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.theme.Formatters
import java.time.LocalDate

object PdfReportExporter {
    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun suggestedPdfFileName(
        vehicle: VehicleEntity?,
        timeRange: TimeRangeFilter,
        today: LocalDate = LocalDate.now()
    ): String {
        val safeName = (vehicle?.name ?: "Vehicle")
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .ifBlank { "Vehicle" }
        return "MyRide_Report_${safeName}_${timeRange.label}_$today.pdf"
    }

    fun writeVehicleReportPdf(
        context: Context,
        uri: Uri,
        vehicle: VehicleEntity,
        stats: VehicleDashboardStats,
        timeRange: TimeRangeFilter,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        val document = PdfDocument()
        return try {
            val fuelType = vehicle.resolvedFuelType()

            val headerBgPaint = Paint().apply { color = Color.rgb(11, 18, 32) }
            val accentPaint = Paint().apply { color = Color.rgb(16, 185, 129) }
            val cardBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
            val dividerPaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1f
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                textSize = 10.5f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 9f
            }
            val kpiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 41, 59)
                textSize = 9f
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(148, 163, 184)
                textSize = 8f
            }

            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            var canvas = page.canvas
            var y = 0f

            fun finishPageAndStartNext() {
                canvas.drawText(
                    "MyRide Vehicle Report · Generated $today · Page $pageNumber",
                    MARGIN,
                    PAGE_HEIGHT - 18f,
                    footerPaint
                )
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN + 12f
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_HEIGHT - 42f) {
                    finishPageAndStartNext()
                }
            }

            // Header banner
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, headerBgPaint)
            canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 96f, accentPaint)
            canvas.drawText("MyRide Vehicle Report", MARGIN, 38f, titlePaint)
            val meta = buildString {
                append("${vehicle.name} · ${vehicle.makeModel} (${vehicle.year})")
                if (vehicle.licensePlate.isNotBlank()) append(" · ${vehicle.licensePlate}")
            }
            canvas.drawText(meta, MARGIN, 58f, headerSubPaint)
            canvas.drawText(
                "${vehicle.resolvedVehicleType().displayName} · ${fuelType.displayName} · Period: ${timeRange.label} · Generated $today",
                MARGIN,
                75f,
                headerSubPaint
            )

            y = 118f

            // KPI Summary cards (4 boxes)
            val gap = 10f
            val cardW = (CONTENT_WIDTH - gap * 3) / 4f
            val cardH = 54f
            val kpis = listOf(
                "Total Spend" to Formatters.inr(stats.totalSpend, 0),
                "Avg Efficiency" to (stats.avgEfficiency?.let { Formatters.efficiency(it, fuelType.shortUnit) } ?: "--"),
                "Cost / ${Formatters.distanceLabel}" to (stats.costPerKm?.let { Formatters.costPerDistance(it) } ?: "--"),
                "Distance Tracked" to if (stats.trackedDistanceKm > 0) Formatters.km(stats.trackedDistanceKm) else "--"
            )
            kpis.forEachIndexed { idx, (label, value) ->
                val left = MARGIN + idx * (cardW + gap)
                canvas.drawRoundRect(RectF(left, y, left + cardW, y + cardH), 8f, 8f, cardBgPaint)
                canvas.drawText(label, left + 10f, y + 20f, labelPaint)
                canvas.drawText(value, left + 10f, y + 40f, kpiPaint)
            }
            y += cardH + 22f

            // Category Breakdown
            if (stats.categoryBreakdown.isNotEmpty()) {
                canvas.drawText("CATEGORY BREAKDOWN", MARGIN, y, sectionPaint)
                y += 14f
                stats.categoryBreakdown.forEach { cat ->
                    ensureSpace(18f)
                    canvas.drawText("${cat.category} (${cat.count} entries)", MARGIN, y, bodyPaint)
                    canvas.drawText(
                        "${Formatters.inr(cat.amount, 2)} (${Formatters.decimal(cat.percentage, 1)}%)",
                        PAGE_WIDTH - MARGIN - 135f,
                        y,
                        bodyBoldPaint
                    )
                    y += 14f
                }
                y += 8f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                y += 18f
            }

            // Monthly Summary
            if (stats.monthlyBuckets.isNotEmpty()) {
                ensureSpace(36f)
                canvas.drawText("MONTHLY EXPENSES", MARGIN, y, sectionPaint)
                y += 14f
                stats.monthlyBuckets.forEach { bucket ->
                    ensureSpace(16f)
                    val monthTitle = "${bucket.yearMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${bucket.yearMonth.year}"
                    canvas.drawText(monthTitle, MARGIN, y, bodyPaint)
                    canvas.drawText(Formatters.inr(bucket.total, 2), PAGE_WIDTH - MARGIN - 100f, y, bodyBoldPaint)
                    y += 14f
                }
                y += 8f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
                y += 18f
            }

            // Itemized records table
            ensureSpace(40f)
            canvas.drawText("ITEMIZED RECORDS (${stats.scopedRecords.size})", MARGIN, y, sectionPaint)
            y += 14f
            canvas.drawRect(MARGIN, y - 10f, PAGE_WIDTH - MARGIN, y + 8f, cardBgPaint)
            canvas.drawText("Date", MARGIN + 4f, y + 2f, bodyBoldPaint)
            canvas.drawText("Category", MARGIN + 74f, y + 2f, bodyBoldPaint)
            canvas.drawText("Title / Place", MARGIN + 148f, y + 2f, bodyBoldPaint)
            canvas.drawText("Odo", MARGIN + 332f, y + 2f, bodyBoldPaint)
            canvas.drawText("Qty", MARGIN + 394f, y + 2f, bodyBoldPaint)
            canvas.drawText("Amount", PAGE_WIDTH - MARGIN - 64f, y + 2f, bodyBoldPaint)
            y += 18f

            stats.scopedRecords.forEach { record ->
                ensureSpace(18f)
                val titlePlace = buildString {
                    append(record.title.ifBlank { record.kind })
                    if (record.place.isNotBlank()) append(" · ${record.place}")
                }.take(34)

                canvas.drawText(record.date, MARGIN + 4f, y, bodyPaint)
                canvas.drawText(record.kind.take(12), MARGIN + 74f, y, bodyPaint)
                canvas.drawText(titlePlace, MARGIN + 148f, y, bodyPaint)
                canvas.drawText(
                    if (record.odometerKm > 0) Formatters.km(record.odometerKm) else "-",
                    MARGIN + 332f,
                    y,
                    bodyPaint
                )
                canvas.drawText(
                    if (record.quantity > 0) "${Formatters.decimal(record.quantity, 1)} ${fuelType.shortUnit}" else "-",
                    MARGIN + 394f,
                    y,
                    bodyPaint
                )
                canvas.drawText(
                    Formatters.inr(record.amount, 2),
                    PAGE_WIDTH - MARGIN - 64f,
                    y,
                    bodyBoldPaint
                )
                y += 15f
                canvas.drawLine(MARGIN, y - 4f, PAGE_WIDTH - MARGIN, y - 4f, dividerPaint)
            }

            canvas.drawText(
                "MyRide Vehicle Report · Generated $today · Page $pageNumber",
                MARGIN,
                PAGE_HEIGHT - 18f,
                footerPaint
            )
            document.finishPage(page)

            context.contentResolver.openOutputStream(uri)?.use { stream ->
                document.writeTo(stream)
                stream.flush()
            } ?: return false
            true
        } catch (_: Exception) {
            false
        } finally {
            document.close()
        }
    }
}
