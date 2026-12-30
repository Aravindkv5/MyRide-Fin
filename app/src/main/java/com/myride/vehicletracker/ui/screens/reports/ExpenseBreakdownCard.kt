package com.myride.vehicletracker.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.InvoiceStorage
import com.myride.vehicletracker.domain.CategorySpend
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryColor
import com.myride.vehicletracker.ui.theme.categoryIcon
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun ExpenseBreakdownCard(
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
                            val hasLocalInvoice = InvoiceStorage.exists(record.invoicePath)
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
                                        if (record.invoicePath.isNotBlank() || record.invoiceName.isNotBlank()) {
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
                                                    Icon(
                                                        imageVector = statusIcon,
                                                        contentDescription = if (record.syncPending) "Sync pending" else "Invoice status",
                                                        tint = statusTint,
                                                        modifier = Modifier.size(11.dp)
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
