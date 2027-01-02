package com.myride.vehicletracker.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.myride.vehicletracker.data.local.ReminderEntity
import com.myride.vehicletracker.data.workers.NotificationHelper
import com.myride.vehicletracker.domain.ReminderEvaluation
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.ui.theme.Formatters
import com.myride.vehicletracker.ui.theme.MyRideColors
import com.myride.vehicletracker.ui.theme.categoryIcon

@Composable
fun RemindersScreen(
    evaluations: List<ReminderEvaluation>,
    currentOdometerKm: Double,
    onAddReminder: () -> Unit,
    onEditReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCompleteReminder: (ReminderEntity, Double, Boolean, Double) -> Unit,
    modifier: Modifier = Modifier,
    permissionCheckTick: Int = 0,
    onRequestNotificationPermission: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showCompleted by remember { mutableStateOf(false) }
    var completingReminder by remember { mutableStateOf<ReminderEntity?>(null) }
    var hasNotificationPerm by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var dismissPermBanner by remember { mutableStateOf(false) }

    LaunchedEffect(permissionCheckTick) {
        hasNotificationPerm = NotificationHelper.hasNotificationPermission(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPerm = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleList = remember(evaluations, showCompleted) {
        evaluations.filter {
            if (showCompleted) it.urgency == ReminderUrgency.COMPLETED
            else it.urgency != ReminderUrgency.COMPLETED
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPerm && !dismissPermBanner) {
            item(key = "notif_banner") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable reminder alerts",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Get daily notifications for due or overdue services, insurance renewals, and PUC checks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { dismissPermBanner = true }) {
                                Text("Later")
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = onRequestNotificationPermission,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text("Enable")
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showCompleted,
                        onClick = { showCompleted = false },
                        label = { Text("Active") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    FilterChip(
                        selected = showCompleted,
                        onClick = { showCompleted = true },
                        label = { Text("Completed") },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasNotificationPerm) {
                        TextButton(
                            onClick = {
                                NotificationHelper.postReminderSummary(
                                    context,
                                    "MyRide Reminder Alert Test",
                                    "Notifications are enabled and ready for upcoming service & renewal alerts."
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("Test", maxLines = 1, softWrap = false)
                        }
                    }
                    OutlinedButton(
                        onClick = onAddReminder,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reminder", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (visibleList.isEmpty()) {
            item {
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
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (showCompleted) "No completed reminders" else "No active reminders",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Schedule oil changes, periodic service, insurance renewals, or PUC checks by km or date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(visibleList, key = { it.reminder.id }) { eval ->
                ReminderCard(
                    evaluation = eval,
                    onEdit = { onEditReminder(eval.reminder) },
                    onDelete = { onDeleteReminder(eval.reminder.id) },
                    onComplete = { completingReminder = eval.reminder }
                )
            }
        }
    }

    completingReminder?.let { target ->
        CompleteReminderDialog(
            reminder = target,
            currentOdometerKm = currentOdometerKm,
            onDismiss = { completingReminder = null },
            onConfirm = { odo, logExpense, cost ->
                onCompleteReminder(target, odo, logExpense, cost)
                completingReminder = null
            }
        )
    }
}

@Composable
private fun ReminderCard(
    evaluation: ReminderEvaluation,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onComplete: () -> Unit
) {
    val rem = evaluation.reminder
    val badgeColor = when (evaluation.urgency) {
        ReminderUrgency.OVERDUE -> MyRideColors.OverdueRed
        ReminderUrgency.DUE_SOON -> MyRideColors.DueSoonAmber
        ReminderUrgency.ON_TRACK -> MyRideColors.OnTrackGreen
        ReminderUrgency.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val badgeLabel = when (evaluation.urgency) {
        ReminderUrgency.OVERDUE -> "OVERDUE"
        ReminderUrgency.DUE_SOON -> "DUE SOON"
        ReminderUrgency.ON_TRACK -> "ON TRACK"
        ReminderUrgency.COMPLETED -> "DONE"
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = categoryIcon(rem.category),
                        contentDescription = null,
                        tint = badgeColor
                    )
                    Column {
                        Text(
                            text = rem.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = rem.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (evaluation.urgency != ReminderUrgency.COMPLETED) {
                LinearProgressIndicator(
                    progress = { evaluation.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    color = badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    evaluation.kmRemaining?.let { kmLeft ->
                        Text(
                            text = if (kmLeft <= 0) "${Formatters.km(-kmLeft)} overdue"
                            else "${Formatters.km(kmLeft)} left (at ${Formatters.km(rem.dueOdometerKm ?: 0.0)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (kmLeft <= 0) MyRideColors.OverdueRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    evaluation.daysRemaining?.let { days ->
                        Text(
                            text = when {
                                days < 0 -> "${-days} days overdue"
                                days == 0L -> "Due today"
                                else -> "In $days days (${Formatters.displayDate(rem.dueDate ?: "")})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (days < 0) MyRideColors.OverdueRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "Completed ${rem.lastCompletedDate?.let { Formatters.displayDate(it) } ?: ""}" +
                        (rem.lastCompletedOdometerKm?.let { " at ${Formatters.km(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (rem.estimatedCost > 0) {
                Text(
                    text = "Estimated cost: ${Formatters.inr(rem.estimatedCost, 0)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit reminder")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete reminder",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                if (evaluation.urgency != ReminderUrgency.COMPLETED) {
                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = onComplete,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Complete")
                    }
                }
            }
        }
    }
}

@Composable
private fun CompleteReminderDialog(
    reminder: ReminderEntity,
    currentOdometerKm: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, Boolean, Double) -> Unit
) {
    var odoText by remember {
        mutableStateOf(if (currentOdometerKm > 0) currentOdometerKm.toLong().toString() else "")
    }
    var logExpense by remember { mutableStateOf(true) }
    var costText by remember {
        mutableStateOf(if (reminder.estimatedCost > 0) reminder.estimatedCost.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Complete ${reminder.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = odoText,
                    onValueChange = { odoText = it },
                    label = { Text("Current Odometer (${Formatters.distanceLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Also log expense in Timeline",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = logExpense, onCheckedChange = { logExpense = it })
                }
                if (logExpense) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("Actual Amount (${Formatters.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if ((reminder.intervalKm ?: 0.0) > 0.0 || (reminder.intervalMonths ?: 0) > 0) {
                    Text(
                        text = "Next recurring reminder will be scheduled automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MyRideColors.Emerald
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val odo = odoText.toDoubleOrNull() ?: currentOdometerKm
                    val cost = costText.toDoubleOrNull() ?: 0.0
                    onConfirm(odo, logExpense, cost)
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
