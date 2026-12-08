package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.storage.DeviceStorageProvider
import com.example.diagnostics.DeviceHealthProvider
import com.example.navigation.CleanerRoutes
import com.example.utils.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Aurora Liquid Glass Home Screen Widget #1 — Storage & Quick Clean.
 * Shows live storage usage %, free/total breakdown, battery temp, weekly streak,
 * manual refresh trigger, and 1-tap Smart Clean + Photo Triage launchers.
 */
class StorageAppWidgetProvider : AppWidgetProvider() {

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
        const val EXTRA_START_SCAN = "extra_widget_start_scan"
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /**
         * Refreshes all pinned Ai Cleaner home screen widgets across the entire suite.
         */
        fun updateAllWidgets(context: Context) {
            WidgetSuiteManager.updateAllWidgets(context)
        }

        internal suspend fun updateIdsSuspend(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val summary = DeviceStorageProvider(context).getDeviceStorageSummary()
            val health = DeviceHealthProvider(context).collectSnapshot()
            val retention = try {
                withTimeoutOrNull(400L) {
                    UserPreferencesRepository(context).getRetentionSnapshotOnce()
                }
            } catch (_: Exception) {
                null
            }

            val tempPart = if (health.batteryTempCelsius > 0f) {
                " • ${"%.0f".format(health.batteryTempCelsius)}°C"
            } else ""
            val streakText = when {
                retention != null && retention.currentWeeklyStreak > 0 ->
                    "${retention.currentWeeklyStreak}w streak"
                retention != null && retention.lifetimeBytesReclaimed > 0L ->
                    "${FormatUtils.formatBytes(retention.lifetimeBytesReclaimed)} freed"
                else -> "Offline • Safe"
            }

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_storage_glass)
                views.setTextViewText(R.id.widget_percent_text, "${summary.usedPercent}% Used")
                views.setTextViewText(
                    R.id.widget_storage_detail,
                    "${FormatUtils.formatBytes(summary.freeBytes)} free of ${FormatUtils.formatBytes(summary.totalBytes)}"
                )
                views.setTextViewText(
                    R.id.widget_health_badge,
                    "${summary.health.labelEn} • ${health.batteryLevelPercent}%$tempPart"
                )
                views.setTextViewText(R.id.widget_streak_badge, streakText)
                views.setProgressBar(R.id.widget_storage_progress, 100, summary.usedPercent, false)

                val scanPendingIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = appWidgetId * 10 + 1,
                    route = CleanerRoutes.CLEAN,
                    startScan = true
                )
                val swipePendingIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = appWidgetId * 10 + 2,
                    route = CleanerRoutes.SWIPE_REVIEW,
                    startScan = false
                )
                val refreshPendingIntent = WidgetSuiteManager.buildRefreshBroadcastPendingIntent(
                    context = context,
                    providerClass = StorageAppWidgetProvider::class.java,
                    requestCode = appWidgetId * 10 + 3
                )

                views.setOnClickPendingIntent(R.id.widget_root_container, scanPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_scan_button, scanPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_swipe_button, swipePendingIntent)
                views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
