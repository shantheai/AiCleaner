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
import com.example.data.storage.DeviceStorageProvider
import com.example.utils.FormatUtils

/**
 * Liquid Glass Home Screen Widget showing real live device storage usage, free space,
 * storage health badge, and a 1-tap Smart Scan launcher button.
 */
class StorageAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val EXTRA_START_SCAN = "extra_widget_start_scan"

        fun updateAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, StorageAppWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                for (id in ids) {
                    updateSingleWidget(context, manager, id)
                }
            } catch (_: Exception) {
                // Ignore if widget manager unavailable
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val summary = DeviceStorageProvider(context).getDeviceStorageSummary()
            val health = com.example.diagnostics.DeviceHealthProvider(context).collectSnapshot()
            val views = RemoteViews(context.packageName, R.layout.widget_storage_glass)

            views.setTextViewText(R.id.widget_percent_text, "${summary.usedPercent}% Used")
            views.setTextViewText(
                R.id.widget_storage_detail,
                "${FormatUtils.formatBytes(summary.freeBytes)} free of ${FormatUtils.formatBytes(summary.totalBytes)}"
            )
            views.setTextViewText(
                R.id.widget_health_badge,
                "${summary.health.labelEn} • Batt ${health.batteryLevelPercent}% (${"%.0f".format(health.batteryTempCelsius)}°C)"
            )
            views.setProgressBar(R.id.widget_storage_progress, 100, summary.usedPercent, false)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_START_SCAN, true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root_container, pendingIntent)
            views.setOnClickPendingIntent(R.id.widget_scan_button, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
