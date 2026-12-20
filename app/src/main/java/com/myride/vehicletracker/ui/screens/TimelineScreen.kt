package com.myride.vehicletracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.InvoiceStorage
import com.myride.vehicletracker.domain.EfficiencyPoint
import com.myride.vehicletracker.domain.ReminderEvaluation
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.components.VehicleArtworkImage
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryColor
import com.myride.vehicletracker.ui.theme.categoryIcon

@Composable
fun TimelineScreen(
    vehicle: VehicleEntity?,
    records: List<VehicleRecord>,
    stats: VehicleDashboardStats,
    reminders: List<ReminderEvaluation>,
    searchQuery: String,
    categoryFilter: String,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onRecordClick: (VehicleRecord) -> Unit,
    onReminderBannerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fuelType = vehicle?.resolvedFuelType() ?: FuelType.PETROL
    val categories = remember(fuelType) {
        listOf("All") + RecordCategories.allForVehicle(fuelType)
    }

    val groupedByMonth = remember(records) {
        records.groupBy { Formatters.monthHeader(it.date) }
    }

    val urgentReminder = remember(reminders) {
        reminders.firstOrNull {
            it.urgency == ReminderUrgency.OVERDUE || it.urgency == ReminderUrgency.DUE_SOON
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VehicleHeroSummaryCard(
                vehicle = vehicle,
                stats = stats
            )
        }

        if (urgentReminder != null) {
            item {
                UrgentReminderBanner(
                    evaluation = urgentReminder,
                    onClick = onReminderBannerClick
                )
            }
        }

        item {
            TextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search station, service, or notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                )
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }

        if (records.isEmpty()) {
            item {
                EmptyTimelineCard(
                    hasVehicle = vehicle != null,
                    isFiltered = searchQuery.isNotBlank() || categoryFilter != "All"
                )
            }
        } else {
            groupedByMonth.forEach { (monthLabel, monthRecords) ->
                val monthTotal = monthRecords.sumOf { it.amount }
                item(key = "header_$monthLabel") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = monthLabel.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = Formatters.inr(monthTotal),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                itemsIndexed(
                    items = monthRecords,
                    key = { _, item -> item.id }
                ) { index, record ->
                    TimelineRecordRow(
                        record = record,
                        fuelType = fuelType,
                        efficiency = stats.efficiencyByRecordId[record.id],
                        odometerDelta = stats.odometerDeltaByRecordId[record.id],
                        showConnector = index < monthRecords.lastIndex,
                        onClick = { onRecordClick(record) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VehicleHeroSummaryCard(
    vehicle: VehicleEntity?,
    stats: VehicleDashboardStats
) {
    val fuelType = vehicle?.resolvedFuelType() ?: FuelType.PETROL
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MyRideColors.HeroNavy),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                VehicleArtworkImage(
                    vehicle = vehicle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xD60A1424),
                                    Color(0x4D0A1424),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x400A1424),
                                    MyRideColors.HeroNavy
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (fuelType.isElectric) MyRideColors.EvCyan else MyRideColors.FuelAmber
                        ) {
                            Text(
                                text = fuelType.displayName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        val plate = vehicle?.licensePlate
                        if (!plate.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = plate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = vehicle?.let { "${it.makeModel} · ${it.year}" } ?: "Select or add a vehicle",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                val currentYear = remember { java.time.LocalDate.now().year }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroMetric(
                            label = "Lifetime Spend",
                            value = formatHeroAmount(stats.lifetimeSpend),
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "This Year ($currentYear)",
                            value = formatHeroAmount(stats.thisYearSpend),
                            accent = MyRideColors.FuelAmber,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "Odometer",
                            value = if (stats.currentOdometerKm > 0) Formatters.km(stats.currentOdometerKm) else "--",
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HeroMetric(
                            label = "Avg Efficiency",
                            value = stats.avgEfficiency?.let { "${Formatters.decimal(it, 1)} ${fuelType.efficiencyUnit}" } ?: "--",
                            accent = MyRideColors.TealAccent,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "Cost / km",
                            value = stats.costPerKm?.let { "₹${Formatters.decimal(it, 2)}" } ?: "--",
                            accent = Color(0xFF93C5FD),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "Total Entries",
                            value = "${stats.scopedRecords.size}",
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatHeroAmount(amount: Double): String =
    if (amount >= 100_000.0) Formatters.inrCompact(amount) else Formatters.inr(amount, decimals = 0)

@Composable
private fun HeroMetric(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF94A3B8),
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
    }
}

@Composable
private fun UrgentReminderBanner(
    evaluation: ReminderEvaluation,
    onClick: () -> Unit
) {
    val isOverdue = evaluation.urgency == ReminderUrgency.OVERDUE
    val accent = if (isOverdue) MyRideColors.OverdueRed else MyRideColors.DueSoonAmber
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = accent
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${if (isOverdue) "Overdue" else "Due soon"}: ${evaluation.reminder.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                val subtitle = buildString {
                    evaluation.kmRemaining?.let { km ->
                        append(
                            if (km <= 0) "${Formatters.km(-km)} overdue"
                            else "${Formatters.km(km)} left"
                        )
                    }
                    evaluation.daysRemaining?.let { days ->
                        if (isNotEmpty()) append(" · ")
                        append(
                            if (days < 0) "${-days}d overdue"
                            else if (days == 0L) "Due today"
                            else "in ${days}d"
                        )
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = "View",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun TimelineRecordRow(
    record: VehicleRecord,
    fuelType: FuelType,
    efficiency: EfficiencyPoint?,
    odometerDelta: Double?,
    showConnector: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val accent = categoryColor(record.kind)
    val icon = categoryIcon(record.kind)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            modifier = Modifier.width(38.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = record.kind,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .padding(vertical = 3.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Card(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = record.title.ifBlank { record.kind },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            append(Formatters.displayDate(record.date))
                            if (record.place.isNotBlank()) {
                                append(" · ")
                                append(record.place)
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = Formatters.inr(record.amount),
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (record.syncPending) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = "Pending sync",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (record.odometerKm > 0) {
                        MiniPill(
                            text = Formatters.km(record.odometerKm) +
                                (odometerDelta?.let { " (+${Formatters.decimal(it, 0)})" } ?: "")
                        )
                    }
                    if (record.quantity > 0) {
                        MiniPill(
                            text = "${Formatters.decimal(record.quantity, 2)} ${fuelType.shortUnit}" +
                                if (record.unitPrice > 0) " @ ₹${Formatters.decimal(record.unitPrice, 1)}" else ""
                        )
                    }
                    if (efficiency != null) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = MyRideColors.Emerald.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = MyRideColors.Emerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${Formatters.decimal(efficiency.efficiencyKmPerUnit, 1)} ${fuelType.efficiencyUnit}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MyRideColors.Emerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else if (RecordCategories.isEnergyKind(record.kind) && !record.isFullTank) {
                        MiniPill(
                            text = "Partial",
                            containerColor = MyRideColors.FuelAmber.copy(alpha = 0.16f),
                            contentColor = MyRideColors.FuelAmber
                        )
                    }
                    if (record.invoicePath.isNotBlank()) {
                        Surface(
                            onClick = { InvoiceStorage.openInvoice(context, record.invoicePath) },
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = "Open invoice",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Invoice",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (record.notes.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun EmptyTimelineCard(hasVehicle: Boolean, isFiltered: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    !hasVehicle -> "No vehicles yet"
                    isFiltered -> "No matching records"
                    else -> "Ready to log your first entry"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    !hasVehicle -> "Add your bike, scooter, or car to get started."
                    isFiltered -> "Try clearing your search or category filter."
                    else -> "Tap the + button below to log fuel, EV charging, service, or expenses."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
