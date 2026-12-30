package com.myride.vehicletracker.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.InvoiceStorage
import com.myride.vehicletracker.domain.EfficiencyPoint
import com.myride.vehicletracker.domain.MonthlyTimelineSummary
import com.myride.vehicletracker.domain.ReminderEvaluation
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.domain.VehicleDashboardStats
import java.time.YearMonth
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
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search records...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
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
            val isFiltered = searchQuery.isNotBlank() || categoryFilter != "All"
            groupedByMonth.forEach { (monthLabel, monthRecords) ->
                val monthTotal = monthRecords.sumOf { it.amount }
                val monthKey = monthRecords.firstNotNullOfOrNull { r ->
                    VehicleAnalytics.parseLocalDateOrNull(r.date)?.let { YearMonth.from(it) }
                }
                val summary = if (!isFiltered && monthKey != null) stats.monthlySummaries[monthKey] else null

                item(key = "header_$monthLabel") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = monthLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (summary != null && summary.isCompleted) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MyRideColors.Emerald.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "CLOSED",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MyRideColors.Emerald,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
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

                if (summary != null && summary.isCompleted) {
                    item(key = "summary_$monthLabel") {
                        CompletedMonthSummaryCard(
                            summary = summary,
                            fuelType = fuelType
                        )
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
                        isEfficiencyOutlier = record.id in stats.outlierRecordIds,
                        odometerDelta = stats.odometerDeltaByRecordId[record.id],
                        showConnector = index < monthRecords.lastIndex,
                        onClick = { onRecordClick(record) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompletedMonthSummaryCard(
    summary: MonthlyTimelineSummary,
    fuelType: FuelType
) {
    var expanded by remember(summary.yearMonth) { mutableStateOf(true) }
    val prevMonthShort = summary.yearMonth.minusMonths(1).month.name.take(3)
        .lowercase().replaceFirstChar { it.uppercase() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Monthly Summary · ${summary.recordCount} ${if (summary.recordCount == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        summary.spendDeltaPercent?.let { delta ->
                            val isHigher = delta > 0.0
                            val deltaColor = if (isHigher) MyRideColors.DueSoonAmber else MyRideColors.Emerald
                            val arrow = if (isHigher) "↑" else "↓"
                            Text(
                                text = "$arrow ${Formatters.decimal(kotlin.math.abs(delta), 0)}% vs $prevMonthShort",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = deltaColor
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse summary" else "Expand summary",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMetricBox(
                            label = "Spent",
                            value = Formatters.inr(summary.totalSpend, 0),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (summary.distanceKm > 0.0) {
                            SummaryMetricBox(
                                label = "Distance",
                                value = Formatters.km(summary.distanceKm),
                                accent = MyRideColors.EvCyan,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (summary.avgEfficiency != null) {
                            SummaryMetricBox(
                                label = "Efficiency",
                                value = "${Formatters.decimal(summary.avgEfficiency, 1)} ${fuelType.efficiencyUnit}",
                                accent = MyRideColors.Emerald,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (summary.totalQuantity > 0.0) {
                            SummaryMetricBox(
                                label = if (fuelType.isElectric) "Energy" else "Fuel",
                                value = "${Formatters.decimal(summary.totalQuantity, 1)} ${fuelType.shortUnit}",
                                accent = if (fuelType.isElectric) MyRideColors.EvCyan else MyRideColors.FuelAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (summary.costPerKm != null) {
                            SummaryMetricBox(
                                label = "Cost / km",
                                value = "₹${Formatters.decimal(summary.costPerKm, 2)}",
                                accent = MyRideColors.ServiceIndigo,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (summary.byCategory.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            summary.byCategory.forEach { cat ->
                                val cColor = categoryColor(cat.category)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = cColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, cColor.copy(alpha = 0.3f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(cColor)
                                        )
                                        Text(
                                            text = "${cat.category} · ${Formatters.inr(cat.amount, 0)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetric(
                            label = "Lifetime Spend",
                            value = formatHeroAmount(stats.lifetimeSpend),
                            accent = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "This Year",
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetric(
                            label = "Avg Efficiency",
                            value = stats.avgEfficiency?.let { Formatters.efficiency(it, fuelType.shortUnit) } ?: "--",
                            accent = MyRideColors.TealAccent,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetric(
                            label = "Cost / ${Formatters.distanceLabel}",
                            value = stats.costPerKm?.let { Formatters.costPerDistance(it) } ?: "--",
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
    isEfficiencyOutlier: Boolean,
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
                        val pillColor = if (isEfficiencyOutlier) MyRideColors.FuelAmber else MyRideColors.Emerald
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = pillColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEfficiencyOutlier) Icons.Rounded.WarningAmber else Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = if (isEfficiencyOutlier) "Check odometer" else null,
                                    tint = pillColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isEfficiencyOutlier) {
                                        "Check? ${Formatters.decimal(efficiency.efficiencyKmPerUnit, 1)} ${fuelType.efficiencyUnit}"
                                    } else {
                                        "${Formatters.decimal(efficiency.efficiencyKmPerUnit, 1)} ${fuelType.efficiencyUnit}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = pillColor,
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
                    if (record.invoicePath.isNotBlank() || record.invoiceName.isNotBlank()) {
                        val hasLocalInvoice = InvoiceStorage.exists(record.invoicePath)
                        val statusIcon = when {
                            !hasLocalInvoice -> Icons.Rounded.CloudQueue
                            record.syncPending -> Icons.Rounded.CloudOff
                            else -> Icons.Rounded.CloudDone
                        }
                        val statusTint = when {
                            !hasLocalInvoice -> MyRideColors.FuelAmber
                            record.syncPending -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MyRideColors.Emerald
                        }
                        Surface(
                            onClick = {
                                if (hasLocalInvoice) InvoiceStorage.openInvoice(context, record.invoicePath)
                            },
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
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = when {
                                        !hasLocalInvoice -> "Invoice pending download"
                                        record.syncPending -> "Invoice sync pending"
                                        else -> "Invoice synced"
                                    },
                                    tint = statusTint,
                                    modifier = Modifier.size(12.dp)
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
                    !hasVehicle -> "Add your bike or car to get started."
                    isFiltered -> "Try clearing your search or category filter."
                    else -> "Tap the + button below to log fuel, EV charging, service, or expenses."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
