package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.data.storage.DeviceStorageProvider
import com.example.diagnostics.DeviceHealthProvider
import com.example.navigation.CleanerRoutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Aurora Liquid Glass Home Screen Widget #3 — Ai Cleaner Quick Hub.
 * Compact frosted command deck showing live Storage % + Battery % telemetry
 * and four 1-tap glass tiles: Clean, Charging, Battery, and Photo Triage.
 */
class QuickHubWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetSuiteManager.ACTION_REFRESH_ALL_WIDGETS) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            widgetScope.launch {
                try {
                    WidgetSuiteManager.updateAllWidgetsSuspend(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val idsCopy = appWidgetIds.copyOf()
        widgetScope.launch {
            try {
                updateIdsSuspend(appContext, appWidgetManager, idsCopy)
            } catch (_: Exception) {
                // Never crash broadcast receiver
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        internal suspend fun updateIdsSuspend(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val storage = DeviceStorageProvider(context).getDeviceStorageSummary()
            val health = DeviceHealthProvider(context).collectSnapshot()
            val isCharging = health.batteryStatusLabel.equals("Charging", ignoreCase = true)
            val bolt = if (isCharging) "⚡" else ""
            val metricsLabel = "${storage.usedPercent}% Disk · ${health.batteryLevelPercent}%$bolt"

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_quick_hub_glass)
                views.setTextViewText(R.id.widget_hub_metrics, metricsLabel)

                val cleanIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 5000 + appWidgetId * 10 + 1,
                    route = CleanerRoutes.CLEAN,
                    startScan = true
                )
                val chargingIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 5000 + appWidgetId * 10 + 2,
                    route = CleanerRoutes.CHARGING_STUDIO
                )
                val batteryIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 5000 + appWidgetId * 10 + 3,
                    route = CleanerRoutes.DEVICE_HEALTH
                )
                val triageIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 5000 + appWidgetId * 10 + 4,
                    route = CleanerRoutes.SWIPE_REVIEW
                )
                val refreshIntent = WidgetSuiteManager.buildRefreshBroadcastPendingIntent(
                    context = context,
                    providerClass = QuickHubWidgetProvider::class.java,
                    requestCode = 5000 + appWidgetId * 10 + 5
                )

                views.setOnClickPendingIntent(R.id.widget_hub_clean_tile, cleanIntent)
                views.setOnClickPendingIntent(R.id.widget_hub_charging_tile, chargingIntent)
                views.setOnClickPendingIntent(R.id.widget_hub_battery_tile, batteryIntent)
                views.setOnClickPendingIntent(R.id.widget_hub_triage_tile, triageIntent)
                views.setOnClickPendingIntent(R.id.widget_hub_refresh_btn, refreshIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
