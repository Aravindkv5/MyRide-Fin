package com.myride.vehicletracker.ui.screens.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.domain.MonthlyTimelineSummary
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryColor
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompletedMonthSummaryCard(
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
                                text = "$arrow ${Formatters.decimal(abs(delta), 0)}% vs $prevMonthShort",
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
                                value = Formatters.efficiency(summary.avgEfficiency, fuelType.shortUnit),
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
                                label = "Cost / ${Formatters.distanceLabel}",
                                value = Formatters.costPerDistance(summary.costPerKm),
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
