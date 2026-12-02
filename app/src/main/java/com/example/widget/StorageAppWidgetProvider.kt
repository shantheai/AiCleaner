package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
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
 * Android 17 Liquid Glass Home Screen Widget showing live device storage usage, free space,
 * battery temperature, weekly cleanup streak milestone, and dual 1-tap actions:
 * Quick Scan & Swipe Clean Studio.
 */
class StorageAppWidgetProvider : AppWidgetProvider() {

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
                for (appWidgetId in idsCopy) {
                    updateSingleWidgetSuspend(appContext, appWidgetManager, appWidgetId)
                }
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

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            widgetScope.launch {
                try {
                    val manager = AppWidgetManager.getInstance(appContext)
                    val component = ComponentName(appContext, StorageAppWidgetProvider::class.java)
                    val ids = manager.getAppWidgetIds(component)
                    for (id in ids) {
                        updateSingleWidgetSuspend(appContext, manager, id)
                    }
                } catch (_: Exception) {
                    // Ignore if widget manager unavailable
                }
            }
        }

        private suspend fun updateSingleWidgetSuspend(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val summary = DeviceStorageProvider(context).getDeviceStorageSummary()
            val health = DeviceHealthProvider(context).collectSnapshot()
            val retention = try {
                withTimeoutOrNull(400L) {
                    UserPreferencesRepository(context).getRetentionSnapshotOnce()
                }
            } catch (_: Exception) {
                null
            }

            val views = RemoteViews(context.packageName, R.layout.widget_storage_glass)

            views.setTextViewText(R.id.widget_percent_text, "${summary.usedPercent}% Used")
            views.setTextViewText(
                R.id.widget_storage_detail,
                "${FormatUtils.formatBytes(summary.freeBytes)} free of ${FormatUtils.formatBytes(summary.totalBytes)}"
            )
            val tempPart = if (health.batteryTempCelsius > 0f) {
                " • ${"%.0f".format(health.batteryTempCelsius)}°C"
            } else ""
            views.setTextViewText(
                R.id.widget_health_badge,
                "${summary.health.labelEn} • ${health.batteryLevelPercent}%$tempPart"
            )
            val streakText = when {
                retention != null && retention.currentWeeklyStreak > 0 ->
                    "${retention.currentWeeklyStreak}w streak • ${retention.currentMilestone.badgeLabel}"
                retention != null && retention.lifetimeBytesReclaimed > 0L ->
                    "${FormatUtils.formatBytes(retention.lifetimeBytesReclaimed)} freed"
                else -> "Offline • Safe"
            }
            views.setTextViewText(R.id.widget_streak_badge, streakText)
            views.setProgressBar(R.id.widget_storage_progress, 100, summary.usedPercent, false)

            val scanIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_START_SCAN, true)
            }
            val scanPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 1,
                scanIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val swipeIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(MainActivity.EXTRA_SHORTCUT_ROUTE, CleanerRoutes.SWIPE_REVIEW)
            }
            val swipePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 2,
                swipeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_root_container, scanPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_scan_button, scanPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_swipe_button, swipePendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
