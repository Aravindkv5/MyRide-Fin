package com.myride.vehicletracker.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.ui.theme.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private data class ReminderPreset(
    val label: String,
    val category: String,
    val intervalKm: Double?,
    val intervalMonths: Int?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorDialog(
    vehicle: VehicleEntity,
    currentOdometerKm: Double,
    initialReminder: ReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    val presets = remember {
        listOf(
            ReminderPreset("Oil Change", RecordCategories.SERVICE, 3000.0, 6),
            ReminderPreset("Full Service", RecordCategories.SERVICE, 5000.0, 6),
            ReminderPreset("Insurance", RecordCategories.INSURANCE, null, 12),
            ReminderPreset("PUC / Tax", RecordCategories.TAX, null, 6),
            ReminderPreset("Tire Check", RecordCategories.REPAIR, 10000.0, 12)
        )
    }

    var title by remember { mutableStateOf(initialReminder?.title ?: "") }
    var category by remember { mutableStateOf(initialReminder?.category ?: RecordCategories.SERVICE) }
    var dueOdometer by remember {
        mutableStateOf(initialReminder?.dueOdometerKm?.toLong()?.toString() ?: "")
    }
    var intervalKm by remember {
        mutableStateOf(initialReminder?.intervalKm?.toLong()?.toString() ?: "")
    }
    var dueDate by remember { mutableStateOf(initialReminder?.dueDate ?: "") }
    var intervalMonths by remember {
        mutableStateOf(initialReminder?.intervalMonths?.toString() ?: "")
    }
    var estimatedCost by remember {
        mutableStateOf(initialReminder?.estimatedCost?.takeIf { it > 0 }?.toString() ?: "")
    }
    var notes by remember { mutableStateOf(initialReminder?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val categories = remember {
        listOf(
            RecordCategories.SERVICE,
            RecordCategories.INSURANCE,
            RecordCategories.TAX,
            RecordCategories.REPAIR,
            RecordCategories.OTHER
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialReminder == null) "New Reminder (${vehicle.name})" else "Edit Reminder") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialReminder == null) {
                    Text(
                        text = "Quick Templates",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = title == preset.label,
                                onClick = {
                                    title = preset.label
                                    category = preset.category
                                    preset.intervalKm?.let { km ->
                                        intervalKm = km.toLong().toString()
                                        dueOdometer = (currentOdometerKm + km).toLong().toString()
                                    } ?: run {
                                        intervalKm = ""
                                        dueOdometer = ""
                                    }
                                    preset.intervalMonths?.let { months ->
                                        intervalMonths = months.toString()
                                        dueDate = LocalDate.now().plusMonths(months.toLong()).toString()
                                    }
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueOdometer,
                        onValueChange = { dueOdometer = it },
                        label = { Text("Due Odo (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = intervalKm,
                        onValueChange = { intervalKm = it },
                        label = { Text("Repeat (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick date")
                        Spacer(Modifier.width(4.dp))
                        Text("Pick")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalMonths,
                        onValueChange = { intervalMonths = it },
                        label = { Text("Repeat (months)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = estimatedCost,
                        onValueChange = { estimatedCost = it },
                        label = { Text("Est. Cost (${Formatters.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initialReminder ?: ReminderEntity(vehicleId = vehicle.id)
                    onSave(
                        base.copy(
                            vehicleId = vehicle.id,
                            title = title.trim(),
                            category = category,
                            dueOdometerKm = dueOdometer.toDoubleOrNull(),
                            intervalKm = intervalKm.toDoubleOrNull(),
                            dueDate = dueDate.trim().ifBlank { null },
                            intervalMonths = intervalMonths.toIntOrNull(),
                            estimatedCost = estimatedCost.toDoubleOrNull() ?: 0.0,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = title.isNotBlank() && (dueOdometer.toDoubleOrNull() != null || dueDate.isNotBlank())
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        val initialMillis = remember(dueDate) {
            try {
                if (dueDate.isNotBlank()) {
                    LocalDate.parse(dueDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                } else {
                    System.currentTimeMillis()
                }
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
                        dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
