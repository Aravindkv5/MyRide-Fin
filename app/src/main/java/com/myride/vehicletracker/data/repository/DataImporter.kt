package com.myride.vehicletracker.data.repository

import android.content.Context
import android.net.Uri
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.local.VehicleType
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.roundToLong
import javax.xml.parsers.DocumentBuilderFactory

data class ImportParseResult(
    val newVehicles: List<VehicleEntity>,
    val records: List<VehicleRecord>,
    val skippedRows: Int,
    val errorMessage: String? = null,
    val duplicateRows: Int = 0
)

object DataImporter {

    const val SAMPLE_NOTE_MARKER = "Sample row - replace or add your rows below"

    private fun dedupeKey(
        vehicleId: String,
        date: String,
        kind: String,
        odometerKm: Double,
        amount: Double
    ): String =
        "$vehicleId|${date.trim()}|${kind.trim().lowercase(Locale.ENGLISH)}|${odometerKm.roundToLong()}|${(amount * 100.0).roundToLong()}"

    fun importFromUri(
        context: Context,
        uri: Uri,
        existingVehicles: List<VehicleEntity>,
        defaultVehicleId: String?,
        existingRecords: List<VehicleRecord> = emptyList()
    ): ImportParseResult {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return ImportParseResult(emptyList(), emptyList(), 0, "Could not open the selected file.")
            if (bytes.isEmpty()) {
                return ImportParseResult(emptyList(), emptyList(), 0, "The selected file is empty.")
            }

            val rows = if (isZipArchive(bytes)) {
                parseXlsxRows(ByteArrayInputStream(bytes))
            } else {
                parseCsvRows(bytes.toString(Charsets.UTF_8))
            }

            parseRowsToEntities(rows, existingVehicles, defaultVehicleId, existingRecords)
        } catch (e: Exception) {
            ImportParseResult(
                emptyList(),
                emptyList(),
                0,
                "Import failed: ${e.localizedMessage ?: "unsupported file format"}"
            )
        }
    }

    fun parseCsvRows(rawText: String): List<List<String>> {
        val text = rawText.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                }
                ch == '\r' -> {
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString().trim())
                    cell.setLength(0)
                    if (currentRow.any { it.isNotEmpty() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }

        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    fun parseXlsxRows(inputStream: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null

        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.ENGLISH)
                when {
                    name == "xl/sharedstrings.xml" -> sharedStringsBytes = zip.readBytes()
                    name == "xl/worksheets/sheet1.xml" -> firstSheetBytes = zip.readBytes()
                    firstSheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                        firstSheetBytes = zip.readBytes()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sheetBytes = firstSheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    fun parseRowsToEntities(
        rows: List<List<String>>,
        existingVehicles: List<VehicleEntity>,
        defaultVehicleId: String?,
        existingRecords: List<VehicleRecord> = emptyList()
    ): ImportParseResult {
        if (rows.size < 2) {
            return ImportParseResult(
                emptyList(),
                emptyList(),
                0,
                "No data rows found. Download the template to see the expected columns."
            )
        }

        val headerIndexMap = rows.first()
            .mapIndexed { idx, col -> normalizeHeader(col) to idx }
            .toMap()

        val dateIdx = findColumn(headerIndexMap, "date", "entrydate")
        val amountIdx = findColumn(headerIndexMap, "totalamountinr", "totalamount", "amount", "total", "cost")
        if (dateIdx == null && amountIdx == null) {
            return ImportParseResult(
                emptyList(),
                emptyList(),
                0,
                "Missing Date or Amount columns. Please use the MyRide CSV template."
            )
        }

        val vehicleIdx = findColumn(headerIndexMap, "vehicle", "vehiclename", "car", "bike")
        val categoryIdx = findColumn(headerIndexMap, "category", "kind", "type")
        val titleIdx = findColumn(headerIndexMap, "title", "description", "item")
        val odoIdx = findColumn(headerIndexMap, "odometerkm", "odometer", "odo", "km")
        val qtyIdx = findColumn(headerIndexMap, "quantity", "qty", "litres", "liters", "kwh", "energy")
        val unitPriceIdx = findColumn(headerIndexMap, "unitprice", "unitpriceinr", "priceperunit", "price", "rate")
        val fullTankIdx = findColumn(headerIndexMap, "fulltank", "isfulltank", "fulltankorcharge", "fullcharge")
        val missedPrevIdx = findColumn(headerIndexMap, "missedprevious", "missedprev", "skippedprevious")
        val placeIdx = findColumn(headerIndexMap, "place", "station", "workshop", "location", "vendor")
        val paymentIdx = findColumn(headerIndexMap, "paymentmethod", "payment", "mode")
        val invoiceNameIdx = findColumn(headerIndexMap, "invoicename", "invoice", "receipt")
        val notesIdx = findColumn(headerIndexMap, "notes", "note", "remarks", "comment")

        val vehicleLookup = existingVehicles.associateBy { it.name.trim().lowercase(Locale.ENGLISH) }.toMutableMap()
        val seenKeys = existingRecords.mapTo(mutableSetOf()) {
            dedupeKey(it.vehicleId, it.date, it.kind, it.odometerKm, it.amount)
        }
        val createdVehicles = mutableListOf<VehicleEntity>()
        val importedRecords = mutableListOf<VehicleRecord>()
        var skipped = 0
        var duplicates = 0

        for (row in rows.drop(1)) {
            if (row.all { it.isBlank() }) continue

            val notes = notesIdx?.let { row.getOrNull(it).orEmpty() }.orEmpty()
            if (notes.contains(SAMPLE_NOTE_MARKER, ignoreCase = true)) {
                continue
            }

            val rawDate = dateIdx?.let { row.getOrNull(it) }.orEmpty()
            val normalizedDate = normalizeDate(rawDate)
            if (normalizedDate == null) {
                skipped++
                continue
            }

            val qty = parseNumber(qtyIdx?.let { row.getOrNull(it) }) ?: 0.0
            val unitPrice = parseNumber(unitPriceIdx?.let { row.getOrNull(it) }) ?: 0.0
            val parsedAmount = parseNumber(amountIdx?.let { row.getOrNull(it) })
            val amount = parsedAmount ?: (qty * unitPrice)
            val odo = parseNumber(odoIdx?.let { row.getOrNull(it) }) ?: 0.0

            val rawVehicle = vehicleIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val resolvedVehicleId = when {
                rawVehicle.isNotEmpty() -> {
                    val key = rawVehicle.lowercase(Locale.ENGLISH)
                    val match = vehicleLookup[key]
                    if (match != null) {
                        match.id
                    } else {
                        val rawCategory = categoryIdx?.let { row.getOrNull(it).orEmpty() }.orEmpty()
                        val inferredFuel = if (rawCategory.equals("Charging", ignoreCase = true)) {
                            FuelType.ELECTRIC.name
                        } else {
                            FuelType.PETROL.name
                        }
                        val inferredType = if (
                            rawVehicle.contains("bike", ignoreCase = true) ||
                            rawVehicle.contains("scooter", ignoreCase = true)
                        ) VehicleType.BIKE.name else VehicleType.CAR.name

                        val created = VehicleEntity(
                            name = rawVehicle,
                            makeModel = rawVehicle,
                            fuelType = inferredFuel,
                            vehicleType = inferredType
                        )
                        vehicleLookup[key] = created
                        createdVehicles.add(created)
                        created.id
                    }
                }
                !defaultVehicleId.isNullOrBlank() -> defaultVehicleId
                existingVehicles.isNotEmpty() -> existingVehicles.first().id
                else -> {
                    val fallback = VehicleEntity(name = "My Vehicle", makeModel = "My Vehicle")
                    vehicleLookup["my vehicle"] = fallback
                    createdVehicles.add(fallback)
                    fallback.id
                }
            }

            val rawCategory = categoryIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val kind = normalizeCategory(rawCategory)
            val title = titleIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val place = placeIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val payment = paymentIdx?.let { row.getOrNull(it)?.trim() }.orEmpty().ifBlank { "UPI" }
            val fullTankRaw = fullTankIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val isFullTank = parseBoolean(fullTankRaw, default = true)
            val missedPrevRaw = missedPrevIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            val missedPrevious = parseBoolean(missedPrevRaw, default = false)
            val invoiceName = invoiceNameIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()

            val key = dedupeKey(
                vehicleId = resolvedVehicleId,
                date = normalizedDate,
                kind = kind,
                odometerKm = odo.coerceAtLeast(0.0),
                amount = amount.coerceAtLeast(0.0)
            )
            if (!seenKeys.add(key)) {
                duplicates++
                continue
            }

            importedRecords.add(
                VehicleRecord(
                    vehicleId = resolvedVehicleId,
                    kind = kind,
                    date = normalizedDate,
                    odometerKm = odo.coerceAtLeast(0.0),
                    quantity = qty.coerceAtLeast(0.0),
                    unitPrice = unitPrice.coerceAtLeast(0.0),
                    amount = amount.coerceAtLeast(0.0),
                    title = title,
                    place = place,
                    paymentMethod = payment,
                    isFullTank = isFullTank,
                    missedPrevious = missedPrevious,
                    invoiceName = invoiceName,
                    notes = notes.trim()
                )
            )
        }

        return ImportParseResult(
            newVehicles = createdVehicles,
            records = importedRecords,
            skippedRows = skipped,
            errorMessage = if (importedRecords.isEmpty() && duplicates == 0) {
                "No valid rows could be imported. Check date format (YYYY-MM-DD) and column headers."
            } else if (importedRecords.isEmpty() && duplicates > 0) {
                "All $duplicates row${if (duplicates == 1) "" else "s"} already exist in MyRide."
            } else null,
            duplicateRows = duplicates
        )
    }

    private fun isZipArchive(bytes: ByteArray): Boolean =
        bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(bytes))
        val siNodes = doc.getElementsByTagName("si")
        val list = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val el = siNodes.item(i) as? Element ?: continue
            val tNodes = el.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            list.add(sb.toString())
        }
        return list
    }

    private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val doc = newSafeDocumentBuilder().parse(ByteArrayInputStream(bytes))
        val rowNodes = doc.getElementsByTagName("row")
        val result = mutableListOf<List<String>>()

        for (r in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(r) as? Element ?: continue
            val cellNodes = rowEl.getElementsByTagName("c")
            val indexedCells = mutableMapOf<Int, String>()
            var maxCol = -1

            for (c in 0 until cellNodes.length) {
                val cellEl = cellNodes.item(c) as? Element ?: continue
                val ref = cellEl.getAttribute("r")
                val colIdx = columnIndexFromCellRef(ref).takeIf { it >= 0 } ?: c
                maxCol = maxOf(maxCol, colIdx)

                val cellType = cellEl.getAttribute("t")
                val valueText = when (cellType) {
                    "s" -> {
                        val idx = cellEl.getElementsByTagName("v").item(0)?.textContent?.trim()?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        cellEl.getElementsByTagName("t").item(0)?.textContent.orEmpty()
                    }
                    "b" -> {
                        val v = cellEl.getElementsByTagName("v").item(0)?.textContent?.trim()
                        if (v == "1") "true" else "false"
                    }
                    else -> {
                        cellEl.getElementsByTagName("v").item(0)?.textContent.orEmpty()
                    }
                }
                indexedCells[colIdx] = valueText.trim()
            }

            if (maxCol >= 0) {
                val rowList = (0..maxCol).map { indexedCells[it].orEmpty() }
                if (rowList.any { it.isNotEmpty() }) {
                    result.add(rowList)
                }
            }
        }
        return result
    }

    private fun newSafeDocumentBuilder() = DocumentBuilderFactory.newInstance().apply {
        isNamespaceAware = false
        try {
            setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        } catch (_: Exception) {
        }
    }.newDocumentBuilder()

    private fun columnIndexFromCellRef(ref: String): Int {
        if (ref.isBlank()) return -1
        var col = 0
        var seenLetters = false
        for (ch in ref) {
            if (ch.isLetter()) {
                seenLetters = true
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return if (seenLetters) col - 1 else -1
    }

    private fun normalizeHeader(raw: String): String =
        raw.lowercase(Locale.ENGLISH).replace(Regex("[^a-z0-9]"), "")

    private fun findColumn(map: Map<String, Int>, vararg candidates: String): Int? {
        for (candidate in candidates) {
            map[candidate]?.let { return it }
        }
        return null
    }

    private fun normalizeDate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        // Handle Excel serial date numbers (e.g. 46011)
        trimmed.toDoubleOrNull()?.let { serial ->
            if (serial in 20000.0..80000.0) {
                return LocalDate.of(1899, 12, 30).plusDays(serial.toLong()).toString()
            }
        }

        val formatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/M/d", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH)
        )
        for (fmt in formatters) {
            try {
                return LocalDate.parse(trimmed, fmt).toString()
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun parseNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace("₹", "")
            .replace(",", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun parseBoolean(raw: String, default: Boolean): Boolean {
        if (raw.isBlank()) return default
        return when (raw.lowercase(Locale.ENGLISH)) {
            "true", "yes", "y", "1", "full" -> true
            "false", "no", "n", "0", "partial" -> false
            else -> default
        }
    }

    private fun normalizeCategory(raw: String): String {
        if (raw.isBlank()) return RecordCategories.FUEL
        val lower = raw.lowercase(Locale.ENGLISH)
        return when {
            lower.contains("charg") || lower == "ev" -> RecordCategories.CHARGING
            lower.contains("fuel") || lower.contains("petrol") || lower.contains("diesel") || lower.contains("cng") -> RecordCategories.FUEL
            lower.contains("serv") || lower.contains("maint") -> RecordCategories.SERVICE
            lower.contains("repair") -> RecordCategories.REPAIR
            lower.contains("insur") -> RecordCategories.INSURANCE
            lower.contains("tax") || lower.contains("puc") -> RecordCategories.TAX
            lower.contains("toll") || lower.contains("park") -> RecordCategories.TOLL_PARKING
            lower.contains("wash") || lower.contains("clean") -> RecordCategories.WASH
            lower.contains("access") -> RecordCategories.ACCESSORIES
            else -> RecordCategories.OTHER
        }
    }
}
