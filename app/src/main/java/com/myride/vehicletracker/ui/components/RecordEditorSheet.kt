package com.myride.vehicletracker.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.InvoiceStorage
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordEditorSheet(
    vehicle: VehicleEntity,
    initialRecord: VehicleRecord?,
    initialCategory: String,
    lastKnownOdometerKm: Double,
    onDismiss: () -> Unit,
    onSave: (VehicleRecord) -> Unit,
    onDelete: ((String) -> Unit)? = null,
    recentPlaces: List<String> = emptyList(),
    lastUnitPrice: Double? = null
) {
    val fuelType = vehicle.resolvedFuelType()
    val categories = remember(fuelType) { RecordCategories.allForVehicle(fuelType) }
    val paymentMethods = remember { listOf("UPI", "Cash", "Card", "FASTag", "Wallet") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recordId = remember(initialRecord) { initialRecord?.id ?: UUID.randomUUID().toString() }

    var kind by remember { mutableStateOf(initialRecord?.kind ?: initialCategory) }
    var date by remember { mutableStateOf(initialRecord?.date ?: LocalDate.now().toString()) }
    var odometer by remember {
        mutableStateOf(
            initialRecord?.odometerKm?.takeIf { it > 0 }?.let { formatNum(it) } ?: ""
        )
    }
    var quantity by remember {
        mutableStateOf(
            initialRecord?.quantity?.takeIf { it > 0 }?.let { formatNum(it) } ?: ""
        )
    }
    val isNewEnergyDefault = initialRecord == null && RecordCategories.isEnergyKind(initialCategory)
    var unitPrice by remember {
        mutableStateOf(
            initialRecord?.unitPrice?.takeIf { it > 0 }?.let { formatNum(it) }
                ?: if (isNewEnergyDefault && lastUnitPrice != null && lastUnitPrice > 0.0) {
                    formatNum(lastUnitPrice)
                } else ""
        )
    }
    var totalAmount by remember {
        mutableStateOf(
            initialRecord?.amount?.takeIf { it > 0 }?.let { formatNum(it) } ?: ""
        )
    }
    var title by remember { mutableStateOf(initialRecord?.title ?: "") }
    var place by remember { mutableStateOf(initialRecord?.place ?: "") }
    var paymentMethod by remember { mutableStateOf(initialRecord?.paymentMethod?.ifBlank { "UPI" } ?: "UPI") }
    var isFullTank by remember { mutableStateOf(initialRecord?.isFullTank ?: true) }
    var missedPrevious by remember { mutableStateOf(initialRecord?.missedPrevious ?: false) }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }
    var invoicePath by remember { mutableStateOf(initialRecord?.invoicePath ?: "") }
    var invoiceName by remember { mutableStateOf(initialRecord?.invoiceName ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val invoicePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    InvoiceStorage.saveInvoice(context, recordId, uri)
                }
                if (saved != null) {
                    if (invoicePath.isNotBlank() && invoicePath != initialRecord?.invoicePath) {
                        withContext(Dispatchers.IO) {
                            InvoiceStorage.deleteInvoiceIfOwned(context, invoicePath)
                        }
                    }
                    invoicePath = saved.path
                    invoiceName = saved.displayName
                }
            }
        }
    }

    val isEnergy = RecordCategories.isEnergyKind(kind)
    val supportsInvoice = RecordCategories.supportsInvoice(kind)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fieldShape = RoundedCornerShape(14.dp)

    var autoField by remember { mutableStateOf<FuelInputField?>(null) }
    var manualOrder by remember {
        mutableStateOf(
            if (isNewEnergyDefault && unitPrice.isNotBlank()) listOf(FuelInputField.UNIT_PRICE)
            else emptyList()
        )
    }

    fun applyFuelEdit(edited: FuelInputField, newValue: String) {
        val updated = recalculateFuelFields(
            edited = edited,
            newValue = newValue,
            currentQty = quantity,
            currentPrice = unitPrice,
            currentTotal = totalAmount,
            currentAutoField = autoField,
            currentManualOrder = manualOrder
        )
        quantity = updated.quantity
        unitPrice = updated.unitPrice
        totalAmount = updated.total
        autoField = updated.autoField
        manualOrder = updated.manualOrder
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = if (initialRecord == null) "Log ${vehicle.name} Entry" else "Edit Entry",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = vehicle.makeModel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = kind == cat,
                        onClick = { kind = cat },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = date,
                            onValueChange = { date = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            shape = fieldShape,
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            shape = fieldShape,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date")
                            Spacer(Modifier.width(4.dp))
                            Text("Pick")
                        }
                    }

                    val typedOdo = odometer.toDoubleOrNull()
                    val typedQty = quantity.toDoubleOrNull() ?: 0.0
                    val maxPlausibleEff = if (fuelType.isElectric) 25.0 else 110.0
                    val odoWarning = when {
                        initialRecord == null && typedOdo != null && typedOdo > 0.0 && lastKnownOdometerKm > 0.0 && typedOdo < lastKnownOdometerKm ->
                            "Lower than latest odometer (${Formatters.km(lastKnownOdometerKm)}) — OK if back-dating."
                        isEnergy && !missedPrevious && typedOdo != null && lastKnownOdometerKm > 0.0 && typedOdo > lastKnownOdometerKm && typedQty > 0.0 -> {
                            val estEff = (typedOdo - lastKnownOdometerKm) / typedQty
                            if (estEff > maxPlausibleEff) {
                                "Est. ${Formatters.decimal(estEff, 1)} ${fuelType.efficiencyUnit} looks very high — verify odometer or toggle Missed previous."
                            } else null
                        }
                        else -> null
                    }

                    OutlinedTextField(
                        value = odometer,
                        onValueChange = { odometer = it },
                        label = { Text("Odometer (km)") },
                        supportingText = if (odoWarning != null) {
                            {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MyRideColors.FuelAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(odoWarning, color = MyRideColors.FuelAmber)
                                }
                            }
                        } else if (lastKnownOdometerKm > 0) {
                            { Text("Last recorded: ${Formatters.km(lastKnownOdometerKm)}") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isEnergy) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = quantity,
                                onValueChange = { applyFuelEdit(FuelInputField.QUANTITY, it) },
                                label = { Text("${fuelType.unitLabel} (${fuelType.shortUnit})") },
                                supportingText = if (autoField == FuelInputField.QUANTITY) {
                                    { Text("Auto-calculated") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = unitPrice,
                                onValueChange = { applyFuelEdit(FuelInputField.UNIT_PRICE, it) },
                                label = { Text("Price / ${fuelType.shortUnit} (${Formatters.currencySymbol})") },
                                supportingText = if (autoField == FuelInputField.UNIT_PRICE) {
                                    { Text("Auto-calculated") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = fieldShape,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = totalAmount,
                        onValueChange = {
                            if (isEnergy) applyFuelEdit(FuelInputField.TOTAL, it)
                            else totalAmount = it
                        },
                        label = { Text("Total amount (${Formatters.currencySymbol})") },
                        supportingText = if (isEnergy && autoField == FuelInputField.TOTAL) {
                            { Text("Auto-calculated") }
                        } else if (isEnergy) {
                            { Text("Enter any 2 of ${fuelType.shortUnit}, Price, or Total") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = fieldShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (isEnergy) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (fuelType == FuelType.ELECTRIC) "Full charge (100%)" else "Full tank fill-up",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Enables accurate tank-to-tank efficiency (${fuelType.efficiencyUnit})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = isFullTank, onCheckedChange = { isFullTank = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Missed previous ${if (fuelType == FuelType.ELECTRIC) "charge" else "refuel"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Skips skewed efficiency when an earlier entry wasn't logged",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = missedPrevious, onCheckedChange = { missedPrevious = it })
                        }
                    }
                }
            }

            if (!isEnergy) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Engine Oil Change)") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text(if (isEnergy) "Station / Charger (optional)" else "Workshop / Place (optional)") },
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            if (recentPlaces.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recentPlaces.take(5).forEach { suggestion ->
                        FilterChip(
                            selected = place.equals(suggestion, ignoreCase = true),
                            onClick = { place = suggestion },
                            label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            if (supportsInvoice) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Invoice / Receipt",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (invoicePath.isBlank()) {
                            OutlinedButton(
                                onClick = {
                                    invoicePicker.launch(arrayOf("application/pdf", "image/*"))
                                },
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Invoice (PDF / Image)")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = invoiceName.ifBlank { "Attached invoice" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { InvoiceStorage.openInvoice(context, invoicePath) }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "View invoice",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("View")
                                }
                                IconButton(
                                    onClick = {
                                        val oldPath = invoicePath
                                        invoicePath = ""
                                        invoiceName = ""
                                        if (oldPath != initialRecord?.invoicePath) {
                                            scope.launch(Dispatchers.IO) {
                                                InvoiceStorage.deleteInvoiceIfOwned(context, oldPath)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove invoice",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    invoicePicker.launch(arrayOf("application/pdf", "image/*"))
                                },
                                shape = fieldShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Replace Invoice")
                            }
                        }
                    }
                }
            }

            val odoVal = odometer.toDoubleOrNull()
            val qtyVal = quantity.toDoubleOrNull() ?: 0.0
            val priceVal = unitPrice.toDoubleOrNull() ?: 0.0
            val totalVal = totalAmount.toDoubleOrNull() ?: (qtyVal * priceVal)
            val canSave = date.isNotBlank() && (odoVal == null || odoVal >= 0.0) && totalVal >= 0.0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialRecord != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(initialRecord.id) },
                        shape = fieldShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete")
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        val oldPath = initialRecord?.invoicePath.orEmpty()
                        if (oldPath.isNotBlank() && oldPath != invoicePath) {
                            scope.launch(Dispatchers.IO) {
                                InvoiceStorage.deleteInvoiceIfOwned(context, oldPath)
                            }
                        }
                        val finalRecord = (initialRecord ?: VehicleRecord(id = recordId, vehicleId = vehicle.id)).copy(
                            id = recordId,
                            vehicleId = vehicle.id,
                            kind = kind,
                            date = date.trim(),
                            odometerKm = odoVal ?: 0.0,
                            quantity = if (isEnergy) qtyVal else 0.0,
                            unitPrice = if (isEnergy) priceVal else 0.0,
                            amount = totalVal,
                            title = if (isEnergy) title.trim() else title.trim().ifBlank { kind },
                            place = place.trim(),
                            paymentMethod = paymentMethod,
                            isFullTank = if (isEnergy) isFullTank else true,
                            missedPrevious = if (isEnergy) missedPrevious else false,
                            invoicePath = if (supportsInvoice) invoicePath else "",
                            invoiceName = if (supportsInvoice) invoiceName else "",
                            notes = notes.trim()
                        )
                        onSave(finalRecord)
                    },
                    enabled = canSave,
                    shape = fieldShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = if (initialRecord == null) "Save Entry" else "Update Entry",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = remember(date) {
            try {
                LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatNum(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(Locale.ENGLISH, value)

enum class FuelInputField {
    QUANTITY,
    UNIT_PRICE,
    TOTAL
}

data class FuelCalculationState(
    val quantity: String,
    val unitPrice: String,
    val total: String,
    val autoField: FuelInputField?,
    val manualOrder: List<FuelInputField> = emptyList()
)

/**
 * Keeps Quantity, Unit Price, and Total Amount mutually dependent:
 * entering any 2 valid positive values automatically computes the third.
 * Clearing a manual input clears any stale auto-calculated field.
 */
fun recalculateFuelFields(
    edited: FuelInputField,
    newValue: String,
    currentQty: String,
    currentPrice: String,
    currentTotal: String,
    currentAutoField: FuelInputField?,
    currentManualOrder: List<FuelInputField> = emptyList()
): FuelCalculationState {
    var qty = if (edited == FuelInputField.QUANTITY) newValue else currentQty
    var price = if (edited == FuelInputField.UNIT_PRICE) newValue else currentPrice
    var total = if (edited == FuelInputField.TOTAL) newValue else currentTotal
    var nextAuto: FuelInputField? = if (currentAutoField == edited) null else currentAutoField

    val editedParsed = newValue.toDoubleOrNull()?.takeIf { it > 0.0 }
    val nextManualOrder = if (editedParsed != null) {
        currentManualOrder.filter { it != edited }.takeLast(1) + edited
    } else {
        currentManualOrder.filter { it != edited }
    }

    // If user cleared/invalidated one of the inputs, drop the stale auto-calculated value
    if (editedParsed == null && nextAuto != null) {
        when (nextAuto) {
            FuelInputField.QUANTITY -> qty = ""
            FuelInputField.UNIT_PRICE -> price = ""
            FuelInputField.TOTAL -> total = ""
        }
        nextAuto = null
    }

    val q = qty.toDoubleOrNull()?.takeIf { it > 0.0 }
    val p = price.toDoubleOrNull()?.takeIf { it > 0.0 }
    val t = total.toDoubleOrNull()?.takeIf { it > 0.0 }

    fun fmt(v: Double) = "%.2f".format(Locale.ENGLISH, v)

    val validCount = listOfNotNull(q, p, t).size
    when {
        validCount == 2 -> {
            when {
                q != null && p != null && t == null -> {
                    total = fmt(q * p)
                    nextAuto = FuelInputField.TOTAL
                }
                q != null && t != null && p == null -> {
                    price = fmt(t / q)
                    nextAuto = FuelInputField.UNIT_PRICE
                }
                p != null && t != null && q == null -> {
                    qty = fmt(t / p)
                    nextAuto = FuelInputField.QUANTITY
                }
            }
        }
        validCount == 3 && q != null && p != null && t != null -> {
            val target = when {
                nextManualOrder.size == 2 -> {
                    FuelInputField.entries.first { it !in nextManualOrder }
                }
                nextAuto != null && nextAuto != edited -> nextAuto
                edited == FuelInputField.QUANTITY -> FuelInputField.TOTAL
                edited == FuelInputField.UNIT_PRICE -> FuelInputField.TOTAL
                else -> FuelInputField.QUANTITY
            }
            when (target) {
                FuelInputField.TOTAL -> total = fmt(q * p)
                FuelInputField.UNIT_PRICE -> price = fmt(t / q)
                FuelInputField.QUANTITY -> qty = fmt(t / p)
            }
            nextAuto = target
        }
    }

    return FuelCalculationState(
        quantity = qty,
        unitPrice = price,
        total = total,
        autoField = nextAuto,
        manualOrder = nextManualOrder
    )
}
