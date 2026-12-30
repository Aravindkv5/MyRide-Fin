package com.myride.vehicletracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.myride.vehicletracker.domain.CategorySpend
import com.myride.vehicletracker.domain.EfficiencyPoint
import com.myride.vehicletracker.domain.MonthlyExpenseBucket
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleDashboardStats
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryColor
import com.myride.vehicletracker.ui.theme.categoryIcon
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(
    vehicle: VehicleEntity?,
    stats: VehicleDashboardStats,
    timeRange: TimeRangeFilter,
    onTimeRangeChange: (TimeRangeFilter) -> Unit,
    onDownloadReportCsv: () -> Unit,
    onRecordClick: (VehicleRecord) -> Unit = {},
    modifier: Modifier = Modifier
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
                    Spacer(Modifier.width(12.dp))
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Download CSV",
                                tint = if (vehicle != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Download CSV",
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
                        title = "Cost per km",
                        value = stats.costPerKm?.let { "₹${Formatters.decimal(it, 2)}/km" } ?: "--",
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
                        value = stats.avgEfficiency?.let { "${Formatters.decimal(it, 1)} ${fuelType.efficiencyUnit}" } ?: "--",
                        subtitle = stats.bestEfficiency?.let { "Best ${Formatters.decimal(it, 1)} ${fuelType.efficiencyUnit}" }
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TimeRangeFilter.entries.forEach { range ->
                val isSelected = selected == range
                Surface(
                    onClick = { onSelect(range) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp
                ) {
                    Text(
                        text = range.label,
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EfficiencyTrendCard(
    points: List<EfficiencyPoint>,
    avgEfficiency: Double?,
    fuelType: FuelType,
    outlierRecordIds: Set<String> = emptySet()
) {
    val recent = remember(points) { points.takeLast(12) }
    val scopedOutlierCount = remember(points, outlierRecordIds) {
        points.count { it.recordId in outlierRecordIds }
    }
    var selectedIdx by remember(recent) { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (fuelType.isElectric) "EV Efficiency Trend" else "Fuel Economy Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (recent.size >= 2) "Tap or drag points to inspect" else "Tank-to-tank (${fuelType.efficiencyUnit})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (avgEfficiency != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MyRideColors.Emerald.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Avg ${Formatters.decimal(avgEfficiency, 1)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MyRideColors.Emerald,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (scopedOutlierCount > 0) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MyRideColors.FuelAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MyRideColors.FuelAmber.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MyRideColors.FuelAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$scopedOutlierCount possible efficiency outlier${if (scopedOutlierCount == 1) "" else "s"} — check odometer or mark Missed previous on Timeline.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MyRideColors.FuelAmber
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (recent.size < 2) {
                Text(
                    text = "Log at least 2 full ${if (fuelType.isElectric) "charges" else "refuels"} with odometer readings to plot your efficiency curve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val lineColor = if (fuelType.isElectric) MyRideColors.EvCyan else MyRideColors.Emerald
                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                val highlightRingColor = MaterialTheme.colorScheme.surface

                val selectedPoint = selectedIdx?.let { recent.getOrNull(it) }
                if (selectedPoint != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = lineColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = Formatters.displayDate(selectedPoint.date),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${Formatters.km(selectedPoint.distanceKm)} · ${Formatters.decimal(selectedPoint.quantity, 2)} ${fuelType.shortUnit}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${Formatters.decimal(selectedPoint.efficiencyKmPerUnit, 1)} ${fuelType.efficiencyUnit}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = lineColor
                                )
                                Text(
                                    text = "₹${Formatters.decimal(selectedPoint.costPerKm, 2)}/km",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                val minEff = recent.minOf { it.efficiencyKmPerUnit }
                val maxEff = recent.maxOf { it.efficiencyKmPerUnit }
                val range = (maxEff - minEff).coerceAtLeast(1.0)
                val paddedMin = (minEff - range * 0.15).coerceAtLeast(0.0)
                val paddedMax = maxEff + range * 0.15
                val span = (paddedMax - paddedMin).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .pointerInput(recent) {
                            detectTapGestures { offset ->
                                val stepX = size.width.toFloat() / (recent.size - 1).coerceAtLeast(1)
                                val idx = (offset.x / stepX).roundToInt().coerceIn(0, recent.lastIndex)
                                selectedIdx = if (selectedIdx == idx) null else idx
                            }
                        }
                        .pointerInput(recent) {
                            detectHorizontalDragGestures { change, _ ->
                                val stepX = size.width.toFloat() / (recent.size - 1).coerceAtLeast(1)
                                val idx = (change.position.x / stepX).roundToInt().coerceIn(0, recent.lastIndex)
                                selectedIdx = idx
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val padH = 12.dp.toPx()
                    val usableH = h - padH * 2

                    for (i in 0..2) {
                        val y = padH + (usableH * i / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    if (avgEfficiency != null) {
                        val avgRatio = ((avgEfficiency - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                        val avgY = padH + usableH * (1f - avgRatio)
                        drawLine(
                            color = lineColor.copy(alpha = 0.45f),
                            start = Offset(0f, avgY),
                            end = Offset(w, avgY),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    }

                    val stepX = w / (recent.size - 1).coerceAtLeast(1)
                    val coords = recent.mapIndexed { idx, pt ->
                        val ratio = ((pt.efficiencyKmPerUnit - paddedMin) / span).toFloat().coerceIn(0f, 1f)
                        Offset(idx * stepX, padH + usableH * (1f - ratio))
                    }

                    val linePath = Path().apply {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                moveTo(pt.x, pt.y)
                            } else {
                                val prev = coords[idx - 1]
                                val midX = (prev.x + pt.x) / 2f
                                cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            }
                        }
                    }

                    val areaPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, h)
                        lineTo(coords.first().x, h)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )

                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    selectedIdx?.let { sel ->
                        coords.getOrNull(sel)?.let { activePt ->
                            drawLine(
                                color = lineColor.copy(alpha = 0.55f),
                                start = Offset(activePt.x, 0f),
                                end = Offset(activePt.x, h),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )
                        }
                    }

                    coords.forEachIndexed { idx, pt ->
                        val isSelected = idx == selectedIdx
                        if (isSelected) {
                            drawCircle(color = lineColor.copy(alpha = 0.3f), radius = 11.dp.toPx(), center = pt)
                            drawCircle(color = highlightRingColor, radius = 6.5.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                        } else {
                            drawCircle(color = lineColor.copy(alpha = 0.24f), radius = 7.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 3.8.dp.toPx(), center = pt)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = Formatters.displayDate(recent.first().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Last: ${Formatters.decimal(recent.last().efficiencyKmPerUnit, 1)} ${fuelType.efficiencyUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = lineColor
                    )
                    Text(
                        text = Formatters.displayDate(recent.last().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyExpensesCard(
    buckets: List<MonthlyExpenseBucket>,
    categoryBreakdown: List<CategorySpend>,
    selectedCategory: String?,
    onSelectCategory: (String) -> Unit
) {
    var selectedMonthIdx by remember(buckets) { mutableStateOf<Int?>(null) }
    val orderedCategories = remember(categoryBreakdown) {
        categoryBreakdown.map { it.category }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Monthly Expenses",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (buckets.isNotEmpty()) "Tap any bar for month breakdown, or tap a category below" else "Last active months",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))

            if (buckets.isEmpty()) {
                Text(
                    text = "No expense records in this period yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxTotal = buckets.maxOf { it.total }.coerceAtLeast(1.0)
                val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                val isScrollable = buckets.size > 6
                val slotDp = 56.dp
                val scrollState = rememberScrollState()

                Column(
                    modifier = if (isScrollable) {
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(scrollState)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                ) {
                    val chartWidthModifier = if (isScrollable) {
                        Modifier.width(slotDp * buckets.size)
                    } else {
                        Modifier.fillMaxWidth()
                    }

                    Canvas(
                        modifier = chartWidthModifier
                            .height(150.dp)
                            .pointerInput(buckets) {
                                detectTapGestures { offset ->
                                    val slotWidth = size.width.toFloat() / buckets.size
                                    val idx = (offset.x / slotWidth).toInt().coerceIn(0, buckets.lastIndex)
                                    selectedMonthIdx = if (selectedMonthIdx == idx) null else idx
                                }
                            }
                    ) {
                        val slotWidth = size.width / buckets.size
                        val barWidth = (slotWidth * 0.44f).coerceAtMost(32.dp.toPx())
                        val maxH = size.height - 8.dp.toPx()

                        buckets.forEachIndexed { idx, bucket ->
                            val isMonthSelected = selectedMonthIdx == idx
                            val monthAlpha = if (selectedMonthIdx == null || isMonthSelected) 1f else 0.35f
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f

                            if (isMonthSelected) {
                                drawRoundRect(
                                    color = highlightBg,
                                    topLeft = Offset(left - 6.dp.toPx(), 0f),
                                    size = Size(barWidth + 12.dp.toPx(), size.height),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }

                            var currentBottom = size.height
                            val categoriesInBucket = orderedCategories.filter { (bucket.byCategory[it] ?: 0.0) >= 0.01 } +
                                bucket.byCategory.keys.filter { it !in orderedCategories && (bucket.byCategory[it] ?: 0.0) >= 0.01 }

                            categoriesInBucket.forEach { cat ->
                                val value = bucket.byCategory[cat] ?: 0.0
                                if (value >= 0.01) {
                                    val catAlpha = if (selectedCategory == null || selectedCategory == cat) monthAlpha else 0.22f
                                    val segH = ((value / maxTotal) * maxH).toFloat().coerceAtLeast(4.dp.toPx())
                                    drawRoundRect(
                                        color = categoryColor(cat).copy(alpha = catAlpha),
                                        topLeft = Offset(left, currentBottom - segH),
                                        size = Size(barWidth, segH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                    )
                                    currentBottom -= segH + 2.dp.toPx()
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = chartWidthModifier,
                        horizontalArrangement = if (isScrollable) Arrangement.Start else Arrangement.SpaceAround
                    ) {
                        buckets.forEachIndexed { idx, bucket ->
                            val isSelected = selectedMonthIdx == idx
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = (if (isScrollable) Modifier.width(slotDp) else Modifier.weight(1f))
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedMonthIdx = if (selectedMonthIdx == idx) null else idx
                                    }
                                    .padding(horizontal = 2.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = bucket.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = Formatters.inrCompact(bucket.total),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (isScrollable) {
                    Text(
                        text = "Swipe horizontally to see all ${buckets.size} months",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                selectedMonthIdx?.let { idx ->
                    buckets.getOrNull(idx)?.let { b ->
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${b.yearMonth.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${b.yearMonth.year}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = Formatters.inr(b.total),
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    b.byCategory.entries
                                        .filter { it.value >= 0.01 }
                                        .sortedByDescending { it.value }
                                        .forEach { (cat, amt) ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(categoryColor(cat))
                                                )
                                                Text(
                                                    text = "$cat: ${Formatters.inr(amt, 0)}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                }
                            }
                        }
                    }
                }

                if (categoryBreakdown.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoryBreakdown.forEach { item ->
                            val isSelected = selectedCategory == item.category
                            val color = categoryColor(item.category)
                            Surface(
                                onClick = { onSelectCategory(item.category) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) color else MaterialTheme.colorScheme.onSurface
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

@Composable
private fun ExpenseBreakdownCard(
    breakdown: List<CategorySpend>,
    scopedRecords: List<VehicleRecord>,
    totalSpend: Double,
    fuelType: FuelType,
    selectedCategory: String?,
    onSelectCategory: (String) -> Unit,
    onClearCategory: () -> Unit,
    onRecordClick: (VehicleRecord) -> Unit
) {
    val context = LocalContext.current
    val matchingRecords = remember(scopedRecords, selectedCategory) {
        if (selectedCategory == null) emptyList()
        else scopedRecords.filter {
            it.kind.ifBlank { RecordCategories.OTHER }.equals(selectedCategory, ignoreCase = true)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Expense Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (breakdown.isNotEmpty() && totalSpend > 0.0) {
                    Text(
                        text = if (selectedCategory == null) "Tap category to list spends" else "Showing $selectedCategory",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedCategory == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            categoryColor(selectedCategory)
                        }
                    )
                }
            }

            if (breakdown.isEmpty() || totalSpend <= 0.0) {
                Text(
                    text = "Add fuel, service, or other costs to see category shares.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val selectedItem = breakdown.firstOrNull { it.category == selectedCategory }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                                .pointerInput(breakdown, totalSpend) {
                                    detectTapGestures { offset ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val dx = offset.x - cx
                                        val dy = offset.y - cy
                                        val dist = hypot(dx, dy)
                                        if (dist < minOf(size.width, size.height) * 0.22f) {
                                            onClearCategory()
                                            return@detectTapGestures
                                        }
                                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                        if (angle < 0f) angle += 360f

                                        var acc = 0f
                                        var matchedCategory: String? = null
                                        breakdown.forEach { item ->
                                            val sweep = ((item.amount / totalSpend) * 360.0).toFloat()
                                            if (angle >= acc && angle <= acc + sweep) {
                                                matchedCategory = item.category
                                                return@forEach
                                            }
                                            acc += sweep
                                        }
                                        matchedCategory?.let(onSelectCategory)
                                    }
                                }
                        ) {
                            var startAngle = -90f
                            breakdown.forEach { item ->
                                val isSelected = selectedCategory == item.category
                                val alphaScale = if (selectedCategory == null || isSelected) 1f else 0.3f
                                val strokeWidth = if (isSelected) 22.dp.toPx() else 16.dp.toPx()
                                val sweep = ((item.amount / totalSpend) * 360.0).toFloat()
                                drawArc(
                                    color = categoryColor(item.category).copy(alpha = alphaScale),
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(2f),
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = selectedItem?.category ?: "Total",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            Text(
                                text = Formatters.inrCompact(selectedItem?.amount ?: totalSpend),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = selectedItem?.let { categoryColor(it.category) }
                                    ?: MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedItem != null) {
                                Text(
                                    text = "${Formatters.decimal(selectedItem.percentage, 1)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        breakdown.forEach { item ->
                            val isSelected = selectedCategory == item.category
                            val catColor = categoryColor(item.category)
                            Surface(
                                onClick = { onSelectCategory(item.category) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) catColor.copy(alpha = 0.16f) else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, catColor.copy(alpha = 0.4f)) else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(catColor)
                                        )
                                        Text(
                                            text = "${item.category} (${item.count})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${Formatters.inr(item.amount, 0)} · ${Formatters.decimal(item.percentage, 0)}%",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedCategory != null) {
                    val catColor = categoryColor(selectedCategory)
                    HorizontalDivider(
                        modifier = Modifier.padding(top = 4.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$selectedCategory spends (${matchingRecords.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = catColor
                        )
                        TextButton(onClick = onClearCategory) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear selection",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("Clear")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        matchingRecords.forEach { record ->
                            Surface(
                                onClick = { onRecordClick(record) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(catColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(record.kind),
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = record.title.ifBlank { record.kind },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val details = buildString {
                                            append(Formatters.displayDate(record.date))
                                            if (record.place.isNotBlank()) append(" · ${record.place}")
                                            if (record.odometerKm > 0) append(" · ${Formatters.km(record.odometerKm)}")
                                            if (record.quantity > 0) {
                                                append(" · ${Formatters.decimal(record.quantity, 2)} ${fuelType.shortUnit}")
                                            }
                                        }
                                        Text(
                                            text = details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.inr(record.amount),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (record.invoicePath.isNotBlank()) {
                                            Surface(
                                                onClick = { InvoiceStorage.openInvoice(context, record.invoicePath) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Description,
                                                        contentDescription = "Open invoice",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = "Invoice",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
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
        }
    }
}
