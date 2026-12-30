package com.myride.vehicletracker.data.workers

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.myride.vehicletracker.MainActivity
import com.myride.vehicletracker.R
import com.myride.vehicletracker.data.local.MyRideDatabase
import com.myride.vehicletracker.data.repository.SyncRepository
import com.myride.vehicletracker.domain.ReminderUrgency
import com.myride.vehicletracker.domain.VehicleAnalytics
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_REMINDERS = "myride_reminders"
    private const val NOTIFICATION_ID_REMINDERS = 1001

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Maintenance Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts for upcoming and overdue vehicle service or insurance reminders"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postReminderSummary(context: Context, title: String, message: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REMINDERS, notification)
        } catch (_: SecurityException) {
            // Permission may be revoked between check and notify
        }
    }
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        FirebaseApp.initializeApp(applicationContext)
        if (FirebaseAuth.getInstance().currentUser == null) {
            return Result.success()
        }
        val db = MyRideDatabase.get(applicationContext)
        val repo = SyncRepository(
            vehicleDao = db.vehicles(),
            recordDao = db.records(),
            reminderDao = db.reminders(),
            invoiceDir = File(applicationContext.filesDir, "invoices")
        )
        val res = repo.syncAll()
        return if (res.success) Result.success() else Result.retry()
    }
}

class ReminderCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = MyRideDatabase.get(applicationContext)
        val vehicles = db.vehicles().allActive().associateBy { it.id }
        val records = db.records().all().groupBy { it.vehicleId }
        val reminders = db.reminders().observeAll().first()

        val dueItems = mutableListOf<String>()
        var overdueCount = 0

        for (reminder in reminders) {
            if (reminder.isCompleted || reminder.isDeleted) continue
            val vehicle = vehicles[reminder.vehicleId] ?: continue
            val maxRecordOdo = records[vehicle.id]?.maxOfOrNull { it.odometerKm } ?: 0.0
            val currentOdo = maxOf(vehicle.initialOdometerKm, maxRecordOdo)
            val eval = VehicleAnalytics.evaluateReminder(reminder, currentOdo)
            when (eval.urgency) {
                ReminderUrgency.OVERDUE -> {
                    overdueCount++
                    dueItems.add("${vehicle.name}: ${reminder.title} (Overdue)")
                }
                ReminderUrgency.DUE_SOON -> {
                    dueItems.add("${vehicle.name}: ${reminder.title} (Due soon)")
                }
                else -> Unit
            }
        }

        if (dueItems.isNotEmpty()) {
            val title = if (overdueCount > 0) {
                "$overdueCount overdue reminder${if (overdueCount == 1) "" else "s"}"
            } else {
                "${dueItems.size} reminder${if (dueItems.size == 1) "" else "s"} due soon"
            }
            val body = dueItems.take(3).joinToString("\n") +
                if (dueItems.size > 3) "\n+${dueItems.size - 3} more in MyRide" else ""
            NotificationHelper.postReminderSummary(applicationContext, title, body)
        }
        return Result.success()
    }
}

object MyRideWorkScheduler {
    private const val PERIODIC_SYNC_WORK = "myride_periodic_sync"
    private const val ONE_TIME_SYNC_WORK = "myride_onetime_sync"
    private const val REMINDER_CHECK_WORK = "myride_reminder_check"

    fun schedulePeriodicWork(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)

        val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicSync = PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(networkConstraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicSync
        )

        val dailyReminderCheck = PeriodicWorkRequestBuilder<ReminderCheckWorker>(24, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            REMINDER_CHECK_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            dailyReminderCheck
        )
    }

    fun enqueueOneTimeSync(context: Context) {
        val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(networkConstraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            ONE_TIME_SYNC_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
