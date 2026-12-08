package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import com.example.diagnostics.DeviceHealthProvider
import com.example.navigation.CleanerRoutes
import com.example.notifications.StorageNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Aurora Liquid Glass Home Screen Widget #2 — Battery & Charging Monitor.
 * Displays live battery %, charging / discharging pill, temperature, wattage/voltage,
 * target charge progress, manual refresh button, and 1-tap Charging Studio + Battery Health actions.
 */
class BatteryChargingWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == WidgetSuiteManager.ACTION_REFRESH_ALL_WIDGETS ||
            action == Intent.ACTION_POWER_CONNECTED ||
            action == Intent.ACTION_POWER_DISCONNECTED
        ) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            widgetScope.launch {
                try {
                    WidgetSuiteManager.updateAllWidgetsSuspend(appContext)
                    if (action == Intent.ACTION_POWER_CONNECTED || action == Intent.ACTION_POWER_DISCONNECTED) {
                        val prefs = withTimeoutOrNull(500L) {
                            UserPreferencesRepository(appContext).preferencesFlow.first()
                        }
                        if (prefs != null) {
                            val health = DeviceHealthProvider(appContext).collectSnapshot()
                            StorageNotificationHelper(appContext).evaluateBatteryAlerts(
                                report = health,
                                prefs = prefs,
                                bypassCooldown = false
                            )
                        }
                    }
                } catch (_: Exception) {
                    // Never crash broadcast receiver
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
            val health = DeviceHealthProvider(context).collectSnapshot()
            val prefs = try {
                withTimeoutOrNull(400L) {
                    UserPreferencesRepository(context).preferencesFlow.first()
                }
            } catch (_: Exception) {
                null
            }

            val isCharging = health.batteryStatusLabel.equals("Charging", ignoreCase = true)
            val isFull = health.batteryStatusLabel.equals("Full", ignoreCase = true)
            val targetPct = prefs?.batteryChargeTargetPercent ?: 80

            val stateLabel = when {
                isFull -> "Full • ${health.batteryPlugTypeLabel}"
                isCharging -> "Charging • ${health.batteryPlugTypeLabel}"
                health.batteryLevelPercent <= (prefs?.batteryLowThresholdPercent ?: 20) -> "Low Battery"
                else -> "On Battery"
            }

            val stateColor = when {
                health.batteryTempCelsius >= (prefs?.batteryHighTempThresholdC ?: 42) -> Color.parseColor("#F87171")
                isCharging || isFull -> Color.parseColor("#34D399")
                health.batteryLevelPercent <= (prefs?.batteryLowThresholdPercent ?: 20) -> Color.parseColor("#FBBF24")
                else -> Color.parseColor("#B4C5FF")
            }

            val tempText = if (health.batteryTempCelsius > 0f) {
                "${"%.1f".format(health.batteryTempCelsius)}°C"
            } else "--°C"
            val powerText = when {
                health.batteryWattageWatts != null && health.batteryWattageWatts > 0.1f ->
                    " · ${"%.1f".format(health.batteryWattageWatts)}W"
                health.batteryVoltageMv > 0 ->
                    " · ${"%.2f".format(health.batteryVoltageMv / 1000f)}V"
                else -> ""
            }

            val subtitleText = when {
                isCharging && health.estimatedMinutesToFull != null && health.estimatedMinutesToFull > 0 ->
                    "${health.chargingSpeedLabel} · ~${health.estimatedMinutesToFull}m to full · Target $targetPct%"
                isCharging ->
                    "${health.chargingSpeedLabel} · Target $targetPct% · ${health.batteryHealthLabel}"
                else ->
                    "${health.batteryHealthLabel} · ${health.thermalStatusLabel} · Target $targetPct%"
            }

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_battery_glass)
                views.setTextViewText(R.id.widget_battery_percent, "${health.batteryLevelPercent}%")
                views.setTextViewText(R.id.widget_battery_state_badge, stateLabel)
                views.setTextColor(R.id.widget_battery_state_badge, stateColor)
                views.setTextViewText(R.id.widget_battery_temp_power, "$tempText$powerText")
                views.setTextViewText(R.id.widget_battery_subtitle, subtitleText)
                views.setProgressBar(
                    R.id.widget_battery_progress,
                    100,
                    health.batteryLevelPercent.coerceIn(0, 100),
                    false
                )

                val chargingPendingIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 3000 + appWidgetId * 10 + 1,
                    route = CleanerRoutes.CHARGING_STUDIO
                )
                val healthPendingIntent = WidgetSuiteManager.buildRoutePendingIntent(
                    context = context,
                    requestCode = 3000 + appWidgetId * 10 + 2,
                    route = CleanerRoutes.DEVICE_HEALTH
                )
                val refreshPendingIntent = WidgetSuiteManager.buildRefreshBroadcastPendingIntent(
                    context = context,
                    providerClass = BatteryChargingWidgetProvider::class.java,
                    requestCode = 3000 + appWidgetId * 10 + 3
                )

                views.setOnClickPendingIntent(R.id.widget_battery_root, chargingPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_battery_charging_btn, chargingPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_battery_health_btn, healthPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_battery_refresh_btn, refreshPendingIntent)

                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
