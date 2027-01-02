package com.myride.vehicletracker.ui.screens.timeline

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myride.vehicletracker.data.local.FuelType
import com.myride.vehicletracker.data.local.RecordCategories
import com.myride.vehicletracker.data.local.VehicleRecord
import com.myride.vehicletracker.data.repository.InvoiceStorage
import com.myride.vehicletracker.domain.EfficiencyPoint
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryColor
import com.myride.vehicletracker.ui.theme.categoryIcon

@Composable
fun TimelineRecordRow(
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
                                (odometerDelta?.let {
                                    " (+${Formatters.decimal(it * Formatters.distanceUnit.factorFromKm, 0)})"
                                } ?: "")
                        )
                    }
                    if (record.quantity > 0) {
                        MiniPill(
                            text = "${Formatters.decimal(record.quantity, 2)} ${fuelType.shortUnit}" +
                                if (record.unitPrice > 0) " @ ${Formatters.inr(record.unitPrice, 1)}" else ""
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
                                        "Check? ${Formatters.efficiency(efficiency.efficiencyKmPerUnit, fuelType.shortUnit)}"
                                    } else {
                                        Formatters.efficiency(efficiency.efficiencyKmPerUnit, fuelType.shortUnit)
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
