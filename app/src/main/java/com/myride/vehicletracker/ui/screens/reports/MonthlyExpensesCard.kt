package com.myride.vehicletracker.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.domain.CategorySpend
import com.myride.vehicletracker.domain.MonthlyExpenseBucket
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.categoryColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonthlyExpensesCard(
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
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categoryBreakdown.forEach { item ->
                            val isSelected = selectedCategory == item.category
                            val color = categoryColor(item.category)
                            Surface(
                                onClick = { onSelectCategory(item.category) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) color.copy(alpha = 0.16f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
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
