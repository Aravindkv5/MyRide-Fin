package com.myride.vehicletracker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Garage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleType
import com.myride.vehicletracker.ui.AppTab
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyRideTopBar(
    vehicles: List<VehicleEntity>,
    selectedVehicle: VehicleEntity?,
    currentOdometerKm: Double,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onSelectVehicle: (String) -> Unit,
    onSyncClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onSettingsClick: () -> Unit,
    isSignedIn: Boolean = false
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            title = {
                Box {
                    Surface(
                        onClick = {
                            if (vehicles.isEmpty()) onAddVehicleClick()
                            else menuExpanded = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (vehicles.isEmpty()) Icons.Rounded.Add else vehicleIcon(selectedVehicle),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = selectedVehicle?.name ?: "MyRide",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (selectedVehicle == null) {
                                        "Tap to add your vehicle"
                                    } else {
                                        buildString {
                                            append(selectedVehicle.resolvedFuelType().displayName)
                                            if (currentOdometerKm > 0) {
                                                append(" · ")
                                                append(Formatters.km(currentOdometerKm))
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (vehicles.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = "Switch vehicle",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        vehicles.forEach { vehicle ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = vehicleIcon(vehicle),
                                        contentDescription = null,
                                        tint = if (vehicle.id == selectedVehicle?.id) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            text = vehicle.name,
                                            fontWeight = if (vehicle.id == selectedVehicle?.id) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = "${vehicle.makeModel} · ${vehicle.resolvedFuelType().displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    menuExpanded = false
                                    onSelectVehicle(vehicle.id)
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("Add new vehicle", fontWeight = FontWeight.SemiBold) },
                            onClick = {
                                menuExpanded = false
                                onAddVehicleClick()
                            }
                        )
                    }
                }
            },
            actions = {
                Surface(
                    onClick = onSyncClick,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSignedIn) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
                    },
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = if (isSignedIn) 0.3f else 0.18f)
                    ),
                    modifier = Modifier.padding(end = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.Sync else Icons.Rounded.CloudOff,
                                contentDescription = if (isSignedIn) "Cloud sync" else "Offline mode",
                                modifier = Modifier.size(16.dp),
                                tint = if (isSignedIn) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Text(
                            text = when {
                                isSyncing -> "Syncing"
                                isSignedIn -> "Sync"
                                else -> "Offline"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSignedIn || isSyncing) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                        if (isSignedIn && !isSyncing && pendingSyncCount > 0) {
                            Badge {
                                Text(
                                    text = pendingSyncCount.toString(),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings"
                    )
                }
            }
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun MyRideBottomBar(
    selectedTab: AppTab,
    dueReminderCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            AppTab.entries.forEach { tab ->
                val icon = when (tab) {
                    AppTab.TIMELINE -> Icons.Rounded.History
                    AppTab.REPORTS -> Icons.Rounded.BarChart
                    AppTab.REMINDERS -> Icons.Rounded.NotificationsActive
                    AppTab.GARAGE -> Icons.Rounded.Garage
                }
                NavigationBarItem(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        if (tab == AppTab.REMINDERS && dueReminderCount > 0) {
                            BadgedBox(badge = { Badge { Text(dueReminderCount.toString()) } }) {
                                Icon(icon, contentDescription = tab.label)
                            }
                        } else {
                            Icon(icon, contentDescription = tab.label)
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            fontWeight = if (selectedTab == tab) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun DrivvoSpeedDialFab(
    isEv: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onQuickAddRecord: (String) -> Unit,
    onQuickAddReminder: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpeedDialItem(
                    label = "Reminder",
                    icon = Icons.Rounded.NotificationsActive,
                    containerColor = MyRideColors.DueSoonAmber,
                    onClick = onQuickAddReminder
                )
                SpeedDialItem(
                    label = "Service / Repair",
                    icon = Icons.Rounded.Build,
                    containerColor = MyRideColors.ServiceIndigo,
                    onClick = { onQuickAddRecord(RecordCategories.SERVICE) }
                )
                SpeedDialItem(
                    label = "Other Expense",
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    containerColor = MyRideColors.OtherTeal,
                    onClick = { onQuickAddRecord(RecordCategories.OTHER) }
                )
                SpeedDialItem(
                    label = if (isEv) "EV Charge" else "Refuel",
                    icon = if (isEv) Icons.Rounded.ElectricBolt else Icons.Rounded.LocalGasStation,
                    containerColor = if (isEv) MyRideColors.EvCyan else MyRideColors.FuelAmber,
                    onClick = {
                        onQuickAddRecord(
                            if (isEv) RecordCategories.CHARGING else RecordCategories.FUEL
                        )
                    }
                )
            }
        }

        FloatingActionButton(
            onClick = onToggle,
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Add,
                contentDescription = if (expanded) "Close actions" else "Add entry"
            )
        }
    }
}

@Composable
private fun SpeedDialItem(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            containerColor = containerColor,
            contentColor = Color.White
        ) {
            Icon(icon, contentDescription = label)
        }
    }
}

fun vehicleIcon(vehicle: VehicleEntity?): ImageVector {
    if (vehicle == null) return Icons.Rounded.DirectionsCar
    return when (vehicle.resolvedVehicleType()) {
        VehicleType.CAR -> Icons.Rounded.DirectionsCar
        VehicleType.BIKE -> Icons.AutoMirrored.Rounded.DirectionsBike
    }
}
