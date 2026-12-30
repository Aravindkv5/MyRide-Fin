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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.domain.FuelPricePoint
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import kotlin.math.roundToInt

@Composable
fun FuelPriceTrendCard(
    points: List<FuelPricePoint>,
    fuelType: FuelType
) {
    val recent = remember(points) { points.takeLast(14) }
    var selectedIdx by remember(recent) { mutableStateOf<Int?>(null) }
    val avgPrice = remember(recent) {
        if (recent.isNotEmpty()) recent.map { it.unitPrice }.average() else null
    }
    val lineColor = if (fuelType.isElectric) MyRideColors.EvCyan else MyRideColors.FuelAmber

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
                        text = "Price per ${fuelType.shortUnit} Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (recent.size >= 2) "Tap or drag points to compare rates" else "Unit rate across fill-ups",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (avgPrice != null) {
                    Spacer(Modifier.height(0.dp).padding(start = 10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = lineColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Avg ${Formatters.inr(avgPrice, 2)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = lineColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (recent.size < 2) {
                Text(
                    text = "Log at least 2 ${if (fuelType.isElectric) "charging" else "fuel"} entries with unit price to track rate changes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val selected = selectedIdx?.let { recent.getOrNull(it) }
                if (selected != null) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Formatters.displayDate(selected.date),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = buildString {
                                        if (selected.place.isNotBlank()) append("${selected.place} · ")
                                        append("${Formatters.decimal(selected.quantity, 2)} ${fuelType.shortUnit}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${Formatters.inr(selected.unitPrice, 2)}/${fuelType.shortUnit}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = lineColor
                            )
                        }
                    }
                }

                val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                val highlightRingColor = MaterialTheme.colorScheme.surface
                val minP = recent.minOf { it.unitPrice }
                val maxP = recent.maxOf { it.unitPrice }
                val spread = (maxP - minP).coerceAtLeast(1.0)
                val padMin = (minP - spread * 0.2).coerceAtLeast(0.0)
                val padMax = maxP + spread * 0.2
                val span = (padMax - padMin).coerceAtLeast(1.0)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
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

                    val stepX = w / (recent.size - 1).coerceAtLeast(1)
                    val coords = recent.mapIndexed { idx, pt ->
                        val ratio = ((pt.unitPrice - padMin) / span).toFloat().coerceIn(0f, 1f)
                        Offset(idx * stepX, padH + usableH * (1f - ratio))
                    }

                    val path = Path().apply {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) moveTo(pt.x, pt.y)
                            else {
                                val prev = coords[idx - 1]
                                val midX = (prev.x + pt.x) / 2f
                                cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            }
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(path)
                        lineTo(coords.last().x, h)
                        lineTo(coords.first().x, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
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
                        if (idx == selectedIdx) {
                            drawCircle(color = lineColor.copy(alpha = 0.3f), radius = 10.dp.toPx(), center = pt)
                            drawCircle(color = highlightRingColor, radius = 6.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt)
                        } else {
                            drawCircle(color = lineColor.copy(alpha = 0.24f), radius = 6.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Low ${Formatters.inr(minP, 2)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MyRideColors.Emerald
                    )
                    Text(
                        text = "High ${Formatters.inr(maxP, 2)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
