package com.myride.vehicletracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleType
import com.myride.vehicletracker.ui.theme.MyRideColors
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleEditorDialog(
    initialVehicle: VehicleEntity?,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity) -> Unit
) {
    val vehicleId = remember(initialVehicle) { initialVehicle?.id ?: UUID.randomUUID().toString() }

    var name by remember { mutableStateOf(initialVehicle?.name ?: "") }
    var makeModel by remember { mutableStateOf(initialVehicle?.makeModel ?: "") }
    var year by remember { mutableStateOf((initialVehicle?.year ?: LocalDate.now().year).toString()) }
    var vehicleType by remember {
        mutableStateOf(initialVehicle?.resolvedVehicleType() ?: VehicleType.CAR)
    }
    var fuelType by remember {
        mutableStateOf(initialVehicle?.resolvedFuelType() ?: FuelType.PETROL)
    }
    var capacity by remember {
        mutableStateOf(
            initialVehicle?.tankOrBatteryCapacity?.takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var plate by remember { mutableStateOf(initialVehicle?.licensePlate ?: "") }
    var initialOdo by remember {
        mutableStateOf(
            initialVehicle?.initialOdometerKm?.takeIf { it > 0 }?.toString() ?: ""
        )
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fieldShape = RoundedCornerShape(14.dp)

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
                    text = if (initialVehicle == null) "Add Your Vehicle" else "Edit Vehicle",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose Car or Bike and enter your vehicle details.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MyRideColors.HeroNavy)
            ) {
                VehicleArtworkImage(
                    vehicleType = vehicleType,
                    contentDescription = vehicleType.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Text(
                text = "Vehicle Type",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VehicleType.entries.forEach { vt ->
                    val icon = when (vt) {
                        VehicleType.CAR -> Icons.Rounded.DirectionsCar
                        VehicleType.BIKE -> Icons.AutoMirrored.Rounded.DirectionsBike
                    }
                    FilterChip(
                        selected = vehicleType == vt,
                        onClick = { vehicleType = vt },
                        leadingIcon = {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        label = { Text(vt.displayName) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = {
                    Text(
                        if (vehicleType.isTwoWheeler) "Nickname (e.g. City Bike)"
                        else "Nickname (e.g. Family Car)"
                    )
                },
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = makeModel,
                onValueChange = { makeModel = it },
                label = {
                    Text(
                        if (vehicleType.isTwoWheeler) "Make & Model (e.g. Honda CB350 / Ather 450X)"
                        else "Make & Model (e.g. Hyundai Creta / Honda City)"
                    )
                },
                singleLine = true,
                shape = fieldShape,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = { Text("Year") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = plate,
                    onValueChange = { plate = it.uppercase() },
                    label = { Text("Plate (optional)") },
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.weight(1.3f)
                )
            }

            Text(
                text = "Fuel / Powertrain",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FuelType.entries.forEach { ft ->
                    FilterChip(
                        selected = fuelType == ft,
                        onClick = { fuelType = ft },
                        label = { Text(ft.displayName) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it },
                    label = {
                        Text(if (fuelType == FuelType.ELECTRIC) "Battery (kWh)" else "Tank (${fuelType.shortUnit})")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = initialOdo,
                    onValueChange = { initialOdo = it },
                    label = { Text("Current Odo (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = fieldShape,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val base = initialVehicle ?: VehicleEntity(id = vehicleId)
                        onSave(
                            base.copy(
                                id = vehicleId,
                                name = name.trim(),
                                makeModel = makeModel.trim().ifBlank { name.trim() },
                                year = year.toIntOrNull() ?: LocalDate.now().year,
                                vehicleType = vehicleType.name,
                                fuelType = fuelType.name,
                                tankOrBatteryCapacity = capacity.toDoubleOrNull() ?: 0.0,
                                licensePlate = plate.trim(),
                                initialOdometerKm = initialOdo.toDoubleOrNull() ?: 0.0,
                                imagePath = ""
                            )
                        )
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                ) {
                    Text(if (initialVehicle == null) "Save Vehicle" else "Update Vehicle")
                }
            }
        }
    }
}
