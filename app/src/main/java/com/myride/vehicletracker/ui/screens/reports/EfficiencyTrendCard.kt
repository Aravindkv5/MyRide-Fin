package com.myride.vehicletracker.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.domain.EfficiencyPoint
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import kotlin.math.roundToInt

@Composable
fun EfficiencyTrendCard(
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
                Column(modifier = Modifier.weight(1f)) {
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
                    Spacer(Modifier.height(0.dp).padding(start = 10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MyRideColors.Emerald.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Avg ${Formatters.decimal(avgEfficiency * Formatters.distanceUnit.factorFromKm, 1)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = MyRideColors.Emerald,
                            maxLines = 1,
                            softWrap = false,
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
                                    text = Formatters.efficiency(selectedPoint.efficiencyKmPerUnit, fuelType.shortUnit),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = lineColor
                                )
                                Text(
                                    text = Formatters.costPerDistance(selectedPoint.costPerKm),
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
                        text = Formatters.displayDate(recent.last().date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
