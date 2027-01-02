package com.myride.vehicletracker

import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.CsvExporter
import com.myride.vehicletracker.data.repository.DataImporter
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.ui.components.FuelInputField
import com.myride.vehicletracker.ui.components.recalculateFuelFields
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class VehicleAnalyticsTest {

    private val gixxer = VehicleEntity(
        id = "gixxer",
        name = "Gixxer SF FI",
        makeModel = "Suzuki Gixxer SF FI",
        year = 2018,
        fuelType = FuelType.PETROL.name,
        tankOrBatteryCapacity = 12.0,
        initialOdometerKm = 10000.0
    )

    @Test
    fun tankToTankEfficiency_accumulatesPartialFillupsAndResetsOnMissedPrevious() {
        val records = listOf(
            // Initial full tank anchor at 10,000 km
            VehicleRecord(
                id = "r1",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-01-01",
                odometerKm = 10000.0,
                quantity = 8.0,
                unitPrice = 105.0,
                amount = 840.0,
                isFullTank = true
            ),
            // Partial fill-up at 10,200 km (5 L)
            VehicleRecord(
                id = "r2",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-01-10",
                odometerKm = 10200.0,
                quantity = 5.0,
                unitPrice = 105.0,
                amount = 525.0,
                isFullTank = false
            ),
            // Full tank at 10,450 km (5 L) -> total distance = 450 km, total fuel = 10 L => 45.0 km/L
            VehicleRecord(
                id = "r3",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-01-20",
                odometerKm = 10450.0,
                quantity = 5.0,
                unitPrice = 106.0,
                amount = 530.0,
                isFullTank = true
            ),
            // Missed previous fill-up at 11,200 km -> should NOT produce efficiency point, becomes new anchor
            VehicleRecord(
                id = "r4",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-02-01",
                odometerKm = 11200.0,
                quantity = 9.0,
                unitPrice = 105.0,
                amount = 945.0,
                isFullTank = true,
                missedPrevious = true
            ),
            // Next full tank at 11,600 km (10 L) -> 400 km / 10 L => 40.0 km/L
            VehicleRecord(
                id = "r5",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-02-15",
                odometerKm = 11600.0,
                quantity = 10.0,
                unitPrice = 105.0,
                amount = 1050.0,
                isFullTank = true
            )
        )

        val points = VehicleAnalytics.computeEfficiencyPoints(records)
        assertEquals(2, points.size)
        assertEquals("r3", points[0].recordId)
        assertEquals(45.0, points[0].efficiencyKmPerUnit, 0.01)
        assertEquals("r5", points[1].recordId)
        assertEquals(40.0, points[1].efficiencyKmPerUnit, 0.01)
    }

    @Test
    fun dashboardStats_computesSpendCostPerKmAndCategoryShare() {
        val records = listOf(
            VehicleRecord(
                id = "1",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-12-01",
                odometerKm = 10000.0,
                quantity = 10.0,
                amount = 1000.0,
                isFullTank = true
            ),
            VehicleRecord(
                id = "2",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-12-10",
                odometerKm = 10500.0,
                quantity = 10.0,
                amount = 1000.0,
                isFullTank = true
            ),
            VehicleRecord(
                id = "3",
                vehicleId = "gixxer",
                kind = RecordCategories.SERVICE,
                date = "2026-12-12",
                odometerKm = 10500.0,
                amount = 500.0
            )
        )

        val stats = VehicleAnalytics.computeStats(
            vehicle = gixxer,
            allVehicleRecords = records,
            range = TimeRangeFilter.ALL_TIME,
            today = LocalDate.of(2026, 12, 18)
        )

        assertEquals(10500.0, stats.currentOdometerKm, 0.01)
        assertEquals(500.0, stats.trackedDistanceKm, 0.01)
        assertEquals(2500.0, stats.totalSpend, 0.01)
        assertEquals(2000.0, stats.fuelOrChargingSpend, 0.01)
        assertEquals(500.0, stats.maintenanceSpend, 0.01)
        assertEquals(5.0, stats.costPerKm ?: 0.0, 0.01)
        assertEquals(50.0, stats.avgEfficiency ?: 0.0, 0.01)
        assertEquals(2, stats.categoryBreakdown.size)
    }

    @Test
    fun reminderEvaluation_detectsOverdueDueSoonAndRecurringSchedule() {
        val today = LocalDate.of(2026, 12, 18)

        val overdue = ReminderEntity(
            id = "rem1",
            vehicleId = "gixxer",
            title = "Oil Change",
            dueOdometerKm = 12000.0,
            intervalKm = 3000.0,
            dueDate = "2026-12-25",
            intervalMonths = 6
        )
        val evalOverdue = VehicleAnalytics.evaluateReminder(overdue, currentOdometerKm = 12100.0, today = today)
        assertEquals(ReminderUrgency.OVERDUE, evalOverdue.urgency)

        val dueSoon = ReminderEntity(
            id = "rem2",
            vehicleId = "gixxer",
            title = "Insurance",
            dueDate = "2026-12-28",
            intervalMonths = 12
        )
        val evalSoon = VehicleAnalytics.evaluateReminder(dueSoon, currentOdometerKm = 11000.0, today = today)
        assertEquals(ReminderUrgency.DUE_SOON, evalSoon.urgency)
        assertEquals(10L, evalSoon.daysRemaining)

        val next = VehicleAnalytics.nextReminderAfterCompletion(overdue, completedOdometerKm = 12100.0, completedDate = today)
        assertNotNull(next)
        assertEquals(15100.0, next?.dueOdometerKm ?: 0.0, 0.01)
        assertEquals("2027-06-18", next?.dueDate)

        val oneShot = overdue.copy(intervalKm = null, intervalMonths = null)
        assertNull(VehicleAnalytics.nextReminderAfterCompletion(oneShot, completedOdometerKm = 12100.0, completedDate = today))
    }

    @Test
    fun csvExporter_escapesCommasAndQuotes() {
        val records = listOf(
            VehicleRecord(
                id = "c1",
                vehicleId = "gixxer",
                kind = RecordCategories.SERVICE,
                title = "Chain, Sprocket & Oil",
                date = "2026-12-18",
                odometerKm = 14200.0,
                amount = 1850.0,
                notes = "Said \"all good\""
            )
        )
        val csv = CsvExporter.buildCsvContent(listOf(gixxer), records)
        assertTrue(csv.contains("\"Chain, Sprocket & Oil\""))
        assertTrue(csv.contains("\"Said \"\"all good\"\"\""))
    }

    @Test
    fun vehicleReportCsv_includesSummaryMetricsAndRecords() {
        val records = listOf(
            VehicleRecord(
                id = "1",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-12-01",
                odometerKm = 10000.0,
                quantity = 10.0,
                unitPrice = 100.0,
                amount = 1000.0,
                isFullTank = true
            ),
            VehicleRecord(
                id = "2",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = "2026-12-10",
                odometerKm = 10500.0,
                quantity = 10.0,
                unitPrice = 100.0,
                amount = 1000.0,
                isFullTank = true
            )
        )
        val today = LocalDate.of(2026, 12, 18)
        val stats = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.ALL_TIME, today)
        val reportCsv = CsvExporter.buildVehicleReportCsv(
            vehicle = gixxer,
            vehicleRecords = records,
            stats = stats,
            timeRange = TimeRangeFilter.ALL_TIME,
            today = today
        )
        assertTrue(reportCsv.contains("MyRide Vehicle Report"))
        assertTrue(reportCsv.contains("Total Spend (INR),2000.00"))
        assertTrue(reportCsv.contains("Average Efficiency (km/L),50.00"))
        assertTrue(reportCsv.contains("10500.00,10.00,100.00,1000.00,50.00"))
    }

    @Test
    fun dataImporter_parsesCsvTemplateSkipsSampleAndCreatesVehicles() {
        val template = CsvExporter.buildImportTemplateCsv("Gixxer SF FI")
        val csvWithUserRows = template + "\n" +
            "15/12/2026,Hyundai Verna,Fuel,Full Tank,12400,32.5,104.2,3386.5,true,HPCL,Card,\"Highway trip\"\n" +
            "2026-12-16,Gixxer SF FI,Service,Oil Change,14900,,,1450,true,Suzuki,UPI,Regular service\n" +
            "invalid-date,Gixxer SF FI,Fuel,Bad Row,100,,,100,true,,UPI,\n"

        val rows = DataImporter.parseCsvRows(csvWithUserRows)
        val result = DataImporter.parseRowsToEntities(rows, listOf(gixxer), gixxer.id)

        assertNull(result.errorMessage)
        assertEquals(1, result.newVehicles.size)
        assertEquals("Hyundai Verna", result.newVehicles.first().name)
        assertEquals(2, result.records.size)
        assertEquals(1, result.skippedRows)
        assertEquals("2026-12-15", result.records[0].date)
        assertEquals(3386.5, result.records[0].amount, 0.01)
        assertEquals("gixxer", result.records[1].vehicleId)
        assertEquals(RecordCategories.SERVICE, result.records[1].kind)
    }

    @Test
    fun dataImporter_parsesXlsxZipWorksheet() {
        val sharedStringsXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="4" uniqueCount="4">
                <si><t>Date</t></si>
                <si><t>Vehicle</t></si>
                <si><t>Category</t></si>
                <si><t>TotalAmountINR</t></si>
            </sst>
        """.trimIndent()

        // Serial 46374 = 2026-12-18 (from 1899-12-30)
        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                <sheetData>
                    <row r="1">
                        <c r="A1" t="s"><v>0</v></c>
                        <c r="B1" t="s"><v>1</v></c>
                        <c r="C1" t="s"><v>2</v></c>
                        <c r="D1" t="s"><v>3</v></c>
                    </row>
                    <row r="2">
                        <c r="A2"><v>46374</v></c>
                        <c r="B2" t="inlineStr"><is><t>Gixxer SF FI</t></is></c>
                        <c r="C2" t="inlineStr"><is><t>Fuel</t></is></c>
                        <c r="D2"><v>750</v></c>
                    </row>
                </sheetData>
            </worksheet>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putNextEntry(ZipEntry("xl/sharedStrings.xml"))
            zip.write(sharedStringsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
            zip.write(sheetXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val rows = DataImporter.parseXlsxRows(ByteArrayInputStream(baos.toByteArray()))
        val result = DataImporter.parseRowsToEntities(rows, listOf(gixxer), gixxer.id)

        assertNull(result.errorMessage)
        assertEquals(1, result.records.size)
        assertEquals("2026-12-18", result.records.first().date)
        assertEquals(750.0, result.records.first().amount, 0.01)
    }

    @Test
    fun dashboardStats_preservesEveryCategoryAcrossTimeRanges() {
        val today = LocalDate.of(2026, 12, 20)
        val records = listOf(
            VehicleRecord(id = "f1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-12-10", odometerKm = 10500.0, quantity = 10.0, amount = 1000.0),
            VehicleRecord(id = "a1", vehicleId = "gixxer", kind = RecordCategories.ACCESSORIES, date = "2026-11-15", odometerKm = 10400.0, amount = 800.0),
            VehicleRecord(id = "s1", vehicleId = "gixxer", kind = RecordCategories.SERVICE, date = "2026-10-20", odometerKm = 10300.0, amount = 1450.0),
            VehicleRecord(id = "t1", vehicleId = "gixxer", kind = RecordCategories.TOLL_PARKING, date = "2026-06-05", odometerKm = 10100.0, amount = 250.0),
            VehicleRecord(id = "i1", vehicleId = "gixxer", kind = RecordCategories.INSURANCE, date = "2026-03-01", odometerKm = 10000.0, amount = 2400.0)
        )

        val stats3M = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.LAST_90_DAYS, today)
        assertEquals(
            setOf(RecordCategories.FUEL, RecordCategories.ACCESSORIES, RecordCategories.SERVICE),
            stats3M.categoryBreakdown.map { it.category }.toSet()
        )
        assertEquals(3, stats3M.scopedRecords.size)
        assertEquals(800.0, stats3M.monthlyBuckets.first { it.label == "Nov" }.byCategory[RecordCategories.ACCESSORIES] ?: 0.0, 0.01)

        val stats1Y = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.LAST_YEAR, today)
        assertEquals(
            setOf(
                RecordCategories.FUEL,
                RecordCategories.ACCESSORIES,
                RecordCategories.SERVICE,
                RecordCategories.TOLL_PARKING,
                RecordCategories.INSURANCE
            ),
            stats1Y.categoryBreakdown.map { it.category }.toSet()
        )
        assertEquals(5, stats1Y.scopedRecords.size)
        assertEquals(5900.0, stats3M.lifetimeSpend, 0.01)
        assertEquals(5900.0, stats3M.thisYearSpend, 0.01)

        val crossYearRecords = records + VehicleRecord(
            id = "old1",
            vehicleId = "gixxer",
            kind = RecordCategories.FUEL,
            date = "2025-05-10",
            odometerKm = 9000.0,
            quantity = 10.0,
            amount = 1100.0
        )
        val statsCrossYear = VehicleAnalytics.computeStats(gixxer, crossYearRecords, TimeRangeFilter.LAST_30_DAYS, today)
        assertEquals(1000.0, statsCrossYear.totalSpend, 0.01)
        assertEquals(7000.0, statsCrossYear.lifetimeSpend, 0.01)
        assertEquals(5900.0, statsCrossYear.thisYearSpend, 0.01)
    }

    @Test
    fun recordCategories_supportsInvoiceOnlyForServiceAndAccessories() {
        assertTrue(RecordCategories.supportsInvoice(RecordCategories.SERVICE))
        assertTrue(RecordCategories.supportsInvoice(RecordCategories.ACCESSORIES))
        assertTrue(!RecordCategories.supportsInvoice(RecordCategories.FUEL))
        assertTrue(!RecordCategories.supportsInvoice(RecordCategories.CHARGING))

        val serviceRecord = VehicleRecord(
            vehicleId = "gixxer",
            kind = RecordCategories.SERVICE,
            amount = 1450.0,
            invoicePath = "/data/user/0/com.myride.vehicletracker/files/invoices/bill.pdf",
            invoiceName = "service_bill.pdf"
        )
        assertEquals("service_bill.pdf", serviceRecord.invoiceName)
    }

    @Test
    fun recalculateFuelFields_computesAnyMissingThirdValue() {
        // 1. Quantity + Price -> Total
        val fromQtyAndPrice = recalculateFuelFields(
            edited = FuelInputField.UNIT_PRICE,
            newValue = "100",
            currentQty = "10",
            currentPrice = "",
            currentTotal = "",
            currentAutoField = null
        )
        assertEquals("1000.00", fromQtyAndPrice.total)
        assertEquals(FuelInputField.TOTAL, fromQtyAndPrice.autoField)

        // 2. Price + Total -> Quantity
        val fromPriceAndTotal = recalculateFuelFields(
            edited = FuelInputField.TOTAL,
            newValue = "1050",
            currentQty = "",
            currentPrice = "105",
            currentTotal = "",
            currentAutoField = null
        )
        assertEquals("10.00", fromPriceAndTotal.quantity)
        assertEquals(FuelInputField.QUANTITY, fromPriceAndTotal.autoField)

        // 3. Quantity + Total -> Unit Price
        val fromQtyAndTotal = recalculateFuelFields(
            edited = FuelInputField.QUANTITY,
            newValue = "10",
            currentQty = "",
            currentPrice = "",
            currentTotal = "1025",
            currentAutoField = null
        )
        assertEquals("102.50", fromQtyAndTotal.unitPrice)
        assertEquals(FuelInputField.UNIT_PRICE, fromQtyAndTotal.autoField)

        // 4. Editing Quantity when Unit Price was auto-calculated updates Unit Price (keeps manual Total)
        val updateManualQty = recalculateFuelFields(
            edited = FuelInputField.QUANTITY,
            newValue = "20",
            currentQty = "10",
            currentPrice = "102.50",
            currentTotal = "1025",
            currentAutoField = FuelInputField.UNIT_PRICE
        )
        assertEquals("51.25", updateManualQty.unitPrice)
        assertEquals("1025", updateManualQty.total)

        // 5. Full interactive sequence with manualOrder: Qty -> Total -> Price auto -> Clear Qty clears Price
        val s1 = recalculateFuelFields(FuelInputField.QUANTITY, "10", "", "", "", null, emptyList())
        val s2 = recalculateFuelFields(FuelInputField.TOTAL, "1050", s1.quantity, s1.unitPrice, s1.total, s1.autoField, s1.manualOrder)
        assertEquals("105.00", s2.unitPrice)
        assertEquals(FuelInputField.UNIT_PRICE, s2.autoField)

        val s3 = recalculateFuelFields(FuelInputField.QUANTITY, "12", s2.quantity, s2.unitPrice, s2.total, s2.autoField, s2.manualOrder)
        assertEquals("87.50", s3.unitPrice)
        assertEquals("1050", s3.total)

        val s4 = recalculateFuelFields(FuelInputField.QUANTITY, "", s3.quantity, s3.unitPrice, s3.total, s3.autoField, s3.manualOrder)
        assertEquals("", s4.unitPrice)
        assertNull(s4.autoField)

        // 6. Now enter Unit Price (100) with Total (1050) still present -> computes Quantity (10.50)
        val s5 = recalculateFuelFields(FuelInputField.UNIT_PRICE, "100", s4.quantity, s4.unitPrice, s4.total, s4.autoField, s4.manualOrder)
        assertEquals("10.50", s5.quantity)
        assertEquals(FuelInputField.QUANTITY, s5.autoField)
    }

    @Test
    fun monthlySummaries_marksPastMonthsCompletedWithStatsAndDelta() {
        val today = LocalDate.of(2026, 12, 31)
        val records = listOf(
            // Oct 2026 (completed)
            VehicleRecord(id = "oct1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-10-05", odometerKm = 10000.0, quantity = 10.0, amount = 1000.0, isFullTank = true),
            // Nov 2026 (completed)
            VehicleRecord(id = "nov1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-11-10", odometerKm = 10400.0, quantity = 10.0, amount = 1000.0, isFullTank = true),
            VehicleRecord(id = "nov2", vehicleId = "gixxer", kind = RecordCategories.SERVICE, date = "2026-11-20", odometerKm = 10500.0, amount = 500.0),
            // Dec 2026 (current/ongoing)
            VehicleRecord(id = "dec1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-12-15", odometerKm = 10800.0, quantity = 8.0, amount = 840.0, isFullTank = true)
        )

        val stats = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.ALL_TIME, today)
        val oct = stats.monthlySummaries[YearMonth.of(2026, 10)]
        val nov = stats.monthlySummaries[YearMonth.of(2026, 11)]
        val dec = stats.monthlySummaries[YearMonth.of(2026, 12)]

        assertNotNull(oct)
        assertNotNull(nov)
        assertNotNull(dec)

        assertTrue(oct!!.isCompleted)
        assertTrue(nov!!.isCompleted)
        assertTrue(!dec!!.isCompleted)

        assertEquals(1500.0, nov.totalSpend, 0.01)
        assertEquals(2, nov.recordCount)
        assertEquals(500.0, nov.distanceKm, 0.01)
        assertEquals(40.0, nov.avgEfficiency ?: 0.0, 0.01)
        assertEquals(3.0, nov.costPerKm ?: 0.0, 0.01)
        assertEquals(50.0, nov.spendDeltaPercent ?: 0.0, 0.01)
        assertEquals(2, nov.byCategory.size)
    }

    @Test
    fun detectEfficiencyOutliers_flagsSpikesLike173KmPerLiter() {
        val records = listOf(
            VehicleRecord(id = "e1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-01-01", odometerKm = 10000.0, quantity = 5.0, amount = 500.0, isFullTank = true),
            VehicleRecord(id = "e2", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-01-10", odometerKm = 10220.0, quantity = 5.0, amount = 500.0, isFullTank = true), // 44 km/L
            VehicleRecord(id = "e3", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-01-20", odometerKm = 10450.0, quantity = 5.0, amount = 500.0, isFullTank = true), // 46 km/L
            VehicleRecord(id = "e4", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-02-01", odometerKm = 10675.0, quantity = 5.0, amount = 500.0, isFullTank = true), // 45 km/L
            VehicleRecord(id = "e5", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-02-15", odometerKm = 11542.5, quantity = 5.0, amount = 500.0, isFullTank = true) // 173.5 km/L spike!
        )

        val stats = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.ALL_TIME, LocalDate.of(2026, 3, 1))
        assertTrue(stats.outlierRecordIds.contains("e5"))
        assertTrue(!stats.outlierRecordIds.contains("e2"))
        assertEquals(1, stats.outlierRecordIds.size)
    }

    @Test
    fun monthlyBuckets_lastYearReturnsUpTo12Months() {
        val today = LocalDate.of(2026, 12, 31)
        val records = (1..12).map { month ->
            VehicleRecord(
                id = "m$month",
                vehicleId = "gixxer",
                kind = RecordCategories.FUEL,
                date = LocalDate.of(2026, month, 10).toString(),
                odometerKm = 10000.0 + month * 300.0,
                quantity = 5.0,
                amount = 500.0,
                isFullTank = true
            )
        }

        val stats1Y = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.LAST_YEAR, today)
        assertEquals(12, stats1Y.monthlyBuckets.size)

        val stats3M = VehicleAnalytics.computeStats(gixxer, records, TimeRangeFilter.LAST_90_DAYS, today)
        assertTrue(stats3M.monthlyBuckets.size <= 6)
    }

    @Test
    fun fuelPricePoints_extractsSortedEnergyUnitRates() {
        val records = listOf(
            VehicleRecord(id = "p2", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-02-10", quantity = 5.0, unitPrice = 106.5, amount = 532.5, place = "Shell"),
            VehicleRecord(id = "p1", vehicleId = "gixxer", kind = RecordCategories.FUEL, date = "2026-01-10", quantity = 6.0, unitPrice = 102.0, amount = 612.0, place = "HP"),
            VehicleRecord(id = "s1", vehicleId = "gixxer", kind = RecordCategories.SERVICE, date = "2026-01-15", unitPrice = 0.0, amount = 1200.0)
        )
        val pts = VehicleAnalytics.computeFuelPricePoints(records)
        assertEquals(2, pts.size)
        assertEquals("p1", pts[0].recordId)
        assertEquals(102.0, pts[0].unitPrice, 0.01)
        assertEquals("HP", pts[0].place)
        assertEquals("p2", pts[1].recordId)
        assertEquals(106.5, pts[1].unitPrice, 0.01)
    }

    @Test
    fun csvExportAndImport_preservesMissedPreviousAndInvoiceName() {
        val rec = VehicleRecord(
            id = "c1",
            vehicleId = "gixxer",
            kind = RecordCategories.FUEL,
            date = "2026-03-05",
            odometerKm = 12000.0,
            quantity = 8.0,
            unitPrice = 104.0,
            amount = 832.0,
            isFullTank = true,
            missedPrevious = true,
            place = "IOCL",
            paymentMethod = "UPI",
            invoiceName = "receipt_mar.pdf",
            notes = "Trip refill"
        )
        val csv = CsvExporter.buildCsvContent(listOf(gixxer), listOf(rec))
        assertTrue(csv.contains("MissedPrevious"))
        assertTrue(csv.contains("InvoiceName"))

        val parsed = DataImporter.parseRowsToEntities(
            rows = DataImporter.parseCsvRows(csv),
            existingVehicles = listOf(gixxer),
            defaultVehicleId = gixxer.id
        )
        assertNull(parsed.errorMessage)
        assertEquals(1, parsed.records.size)
        assertTrue(parsed.records[0].missedPrevious)
        assertEquals("receipt_mar.pdf", parsed.records[0].invoiceName)
    }

    @Test
    fun formatters_respectsCurrencyAndDistanceUnitsAndRestoresDefaults() {
        val prevCurrency = com.myride.vehicletracker.ui.theme.Formatters.currency
        val prevUnit = com.myride.vehicletracker.ui.theme.Formatters.distanceUnit
        try {
            com.myride.vehicletracker.ui.theme.Formatters.configure(
                com.myride.vehicletracker.data.local.CurrencyOption.USD,
                com.myride.vehicletracker.data.local.DistanceUnit.MI
            )
            assertEquals("$1,234.50", com.myride.vehicletracker.ui.theme.Formatters.inr(1234.5, 2))
            assertTrue(com.myride.vehicletracker.ui.theme.Formatters.km(100.0).endsWith("mi"))
            assertTrue(com.myride.vehicletracker.ui.theme.Formatters.efficiency(40.0, "L").endsWith("mi/L"))
        } finally {
            com.myride.vehicletracker.ui.theme.Formatters.configure(prevCurrency, prevUnit)
        }
    }

    @Test
    fun dataImporter_skipsDuplicateRecordsAgainstExistingAndWithinFile() {
        val existing = listOf(
            VehicleRecord(
                id = "ex1",
                vehicleId = gixxer.id,
                kind = RecordCategories.FUEL,
                date = "2026-04-01",
                odometerKm = 13000.0,
                quantity = 5.0,
                unitPrice = 105.0,
                amount = 525.0
            )
        )
        val csv = """
            Date,Vehicle,Category,Title,OdometerKm,Quantity,UnitPrice,TotalAmountINR,FullTank,Place,PaymentMethod,Notes
            2026-04-01,Gixxer SF FI,Fuel,Petrol Refuel,13000,5.0,105.0,525.0,true,Shell,UPI,Duplicate of existing
            2026-04-05,Gixxer SF FI,Fuel,Petrol Refuel,13250,6.0,105.0,630.0,true,HP,UPI,Fresh row
            2026-04-05,Gixxer SF FI,Fuel,Petrol Refuel,13250,6.0,105.0,630.0,true,HP,UPI,Duplicate within file
        """.trimIndent()

        val parsed = DataImporter.parseRowsToEntities(
            rows = DataImporter.parseCsvRows(csv),
            existingVehicles = listOf(gixxer),
            defaultVehicleId = gixxer.id,
            existingRecords = existing
        )
        assertNull(parsed.errorMessage)
        assertEquals(1, parsed.records.size)
        assertEquals(2, parsed.duplicateRows)
        assertEquals("2026-04-05", parsed.records[0].date)
    }
}
