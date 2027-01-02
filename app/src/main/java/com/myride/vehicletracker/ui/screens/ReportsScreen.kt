package com.myride.vehicletracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.VehicleEntity
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.screens.reports.EfficiencyTrendCard
import com.myride.vehicletracker.ui.screens.reports.ExpenseBreakdownCard
import com.myride.vehicletracker.ui.screens.reports.FuelPriceTrendCard
import com.myride.vehicletracker.ui.screens.reports.MonthlyExpensesCard
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors

@Composable
fun ReportsScreen(
    vehicle: VehicleEntity?,
    stats: VehicleDashboardStats,
    timeRange: TimeRangeFilter,
    onTimeRangeChange: (TimeRangeFilter) -> Unit,
    onDownloadReportCsv: () -> Unit,
    modifier: Modifier = Modifier,
    onRecordClick: (VehicleRecord) -> Unit = {},
    onDownloadReportPdf: () -> Unit = {}
) {
    val fuelType = vehicle?.resolvedFuelType() ?: FuelType.PETROL
    var selectedCategory by remember(stats.categoryBreakdown) { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentedTimeRangeBar(
                    selected = timeRange,
                    onSelect = onTimeRangeChange
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${vehicle?.name ?: "Vehicle"} · ${timeRange.label} report",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onDownloadReportPdf,
                            enabled = vehicle != null,
                            shape = RoundedCornerShape(999.dp),
                            color = if (vehicle != null) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (vehicle != null) {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Download PDF",
                                    tint = if (vehicle != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "PDF",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (vehicle != null) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            onClick = onDownloadReportCsv,
                            enabled = vehicle != null,
                            shape = RoundedCornerShape(999.dp),
                            color = if (vehicle != null) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (vehicle != null) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download CSV",
                                    tint = if (vehicle != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "CSV",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (vehicle != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportKpiCard(
                        title = "Total Spend",
                        value = Formatters.inr(stats.totalSpend, decimals = 0),
                        subtitle = "Avg ${Formatters.inr(stats.avgMonthlySpend, 0)} / mo",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = "Cost per ${Formatters.distanceLabel}",
                        value = stats.costPerKm?.let { Formatters.costPerDistance(it) } ?: "--",
                        subtitle = if (stats.trackedDistanceKm > 0) "${Formatters.km(stats.trackedDistanceKm)} tracked" else "Log 2+ odometer entries",
                        accent = MyRideColors.EvCyan,
                        icon = Icons.Rounded.Route,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportKpiCard(
                        title = "Avg Efficiency",
                        value = stats.avgEfficiency?.let { Formatters.efficiency(it, fuelType.shortUnit) } ?: "--",
                        subtitle = stats.bestEfficiency?.let { "Best ${Formatters.efficiency(it, fuelType.shortUnit)}" }
                            ?: "Needs 2 full ${if (fuelType.isElectric) "charges" else "tanks"}",
                        accent = MyRideColors.Emerald,
                        icon = Icons.Rounded.Speed,
                        modifier = Modifier.weight(1f)
                    )
                    ReportKpiCard(
                        title = if (fuelType.isElectric) "Total Energy" else "Total Fuel",
                        value = if (stats.totalQuantity > 0) "${Formatters.decimal(stats.totalQuantity, 1)} ${fuelType.shortUnit}" else "--",
                        subtitle = "Spend ${Formatters.inr(stats.fuelOrChargingSpend, 0)}",
                        accent = if (fuelType.isElectric) MyRideColors.EvCyan else MyRideColors.FuelAmber,
                        icon = if (fuelType.isElectric) Icons.Rounded.ElectricBolt else Icons.Rounded.LocalGasStation,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            EfficiencyTrendCard(
                points = stats.efficiencyPoints,
                avgEfficiency = stats.avgEfficiency,
                fuelType = fuelType,
                outlierRecordIds = stats.outlierRecordIds
            )
        }

        item {
            FuelPriceTrendCard(
                points = stats.fuelPricePoints,
                fuelType = fuelType
            )
        }

        item {
            MonthlyExpensesCard(
                buckets = stats.monthlyBuckets,
                categoryBreakdown = stats.categoryBreakdown,
                selectedCategory = selectedCategory,
                onSelectCategory = { cat ->
                    selectedCategory = if (selectedCategory == cat) null else cat
                }
            )
        }

        item {
            ExpenseBreakdownCard(
                breakdown = stats.categoryBreakdown,
                scopedRecords = stats.scopedRecords,
                totalSpend = stats.totalSpend,
                fuelType = fuelType,
                selectedCategory = selectedCategory,
                onSelectCategory = { cat ->
                    selectedCategory = if (selectedCategory == cat) null else cat
                },
                onClearCategory = { selectedCategory = null },
                onRecordClick = onRecordClick
            )
        }
    }
}

@Composable
private fun SegmentedTimeRangeBar(
    selected: TimeRangeFilter,
    onSelect: (TimeRangeFilter) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeRangeFilter.entries.forEach { filter ->
                val isSelected = selected == filter
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(filter) }
                ) {
                    Text(
                        text = filter.label,
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
