package com.myride.vehicletracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.domain.ReminderEvaluation
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.screens.timeline.CompletedMonthSummaryCard
import com.myride.vehicletracker.ui.screens.timeline.TimelineRecordRow
import com.myride.vehicletracker.ui.screens.timeline.VehicleHeroSummaryCard
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import java.time.YearMonth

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "Search records" }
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
