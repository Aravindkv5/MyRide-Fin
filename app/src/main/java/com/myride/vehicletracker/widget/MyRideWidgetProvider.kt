package com.myride.vehicletracker.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.myride.vehicletracker.MainActivity
import com.myride.vehicletracker.R
import com.myride.vehicletracker.data.local.MyRideDatabase
import com.myride.vehicletracker.data.local.ThemePreferences
import com.myride.vehicletracker.domain.TimeRangeFilter
import com.myride.vehicletracker.domain.VehicleAnalytics
import com.myride.vehicletracker.ui.theme.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyRideWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_QUICK_ADD_FUEL = "extra_quick_add_fuel"

        fun requestRefresh(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, MyRideWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateAllWidgets(appContext, manager, ids)
            }
        }

        private suspend fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val prefs = ThemePreferences(context)
            Formatters.configure(prefs.currency.value, prefs.distanceUnit.value)

            val db = MyRideDatabase.get(context)
            val vehicles = db.vehicles().allActive()
            val lastId = prefs.lastSelectedVehicleId.value
            val active = vehicles.firstOrNull { it.id == lastId } ?: vehicles.firstOrNull()

            val title: String
            val subtitle: String
            val quickLabel: String

            if (active == null) {
                title = "MyRide"
                subtitle = "Tap to add your vehicle"
                quickLabel = "+ Add"
            } else {
                val fuelType = active.resolvedFuelType()
                val records = db.records().all().filter { it.vehicleId == active.id }
                val stats = VehicleAnalytics.computeStats(active, records, TimeRangeFilter.ALL_TIME)
                title = active.name
                subtitle = buildString {
                    if (stats.currentOdometerKm > 0.0) {
                        append(Formatters.km(stats.currentOdometerKm))
                    } else {
                        append(fuelType.displayName)
                    }
                    stats.avgEfficiency?.let { eff ->
                        append(" · ")
                        append(Formatters.efficiency(eff, fuelType.shortUnit))
                    }
                }
                quickLabel = if (fuelType.isElectric) "+ Charge" else "+ Fuel"
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                2001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val quickAddIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_QUICK_ADD_FUEL, true)
            }
            val quickAddPending = PendingIntent.getActivity(
                context,
                2002,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_myride).apply {
                    setTextViewText(R.id.widget_vehicle_name, title)
                    setTextViewText(R.id.widget_stats, subtitle)
                    setTextViewText(R.id.widget_quick_add, quickLabel)
                    setOnClickPendingIntent(R.id.widget_root, openPending)
                    setOnClickPendingIntent(R.id.widget_quick_add, quickAddPending)
                }
                manager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
