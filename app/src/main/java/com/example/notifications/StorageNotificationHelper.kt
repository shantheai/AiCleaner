package com.example.notifications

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
import com.example.MainActivity
import com.example.R
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.UserPreferences
import com.example.navigation.CleanerRoutes
import com.example.utils.FormatUtils
import com.example.widget.StorageAppWidgetProvider

/**
 * 100% offline local Android notification engine for Ai Cleaner.
 * Manages storage threshold alerts, weekly digests, Duplicate Watch notices,
 * battery charge-target reminders, thermal safety alerts, low battery notices,
 * and slow-charging warnings—with deep-link PendingIntents and cooldown guards.
 */
class StorageNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_INFO = "storage_alerts_info"
        const val CHANNEL_CRITICAL = "storage_alerts_critical"
        const val CHANNEL_WEEKLY = "storage_weekly_summary"
        const val CHANNEL_BATTERY = "battery_charging_alerts"
        const val CHANNEL_BATTERY_THERMAL = "battery_thermal_critical"

        private const val NOTIF_ID_THRESHOLD = 1001
        private const val NOTIF_ID_SUMMARY = 1002
        private const val NOTIF_ID_DUPLICATE_WATCH = 1003
        private const val NOTIF_ID_BATTERY_TARGET = 2001
        private const val NOTIF_ID_BATTERY_THERMAL = 2002
        private const val NOTIF_ID_BATTERY_LOW = 2003
        private const val NOTIF_ID_BATTERY_SLOW_CHARGE = 2004
        private const val NOTIF_ID_TEST = 2099

        private const val COOLDOWN_PREFS = "ai_cleaner_notif_cooldowns"
        private const val BATTERY_COOLDOWN_MS = 45L * 60L * 1000L // 45 minutes
        private const val STORAGE_COOLDOWN_MS = 6L * 60L * 60L * 1000L // 6 hours
    }

    fun ensureChannelsCreated() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_INFO,
                    context.getString(R.string.channel_storage_info_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.channel_storage_info_desc)
                },
                NotificationChannel(
                    CHANNEL_CRITICAL,
                    context.getString(R.string.channel_storage_critical_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_storage_critical_desc)
                },
                NotificationChannel(
                    CHANNEL_WEEKLY,
                    context.getString(R.string.channel_weekly_summary_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.channel_weekly_summary_desc)
                },
                NotificationChannel(
                    CHANNEL_BATTERY,
                    context.getString(R.string.channel_battery_charging_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.channel_battery_charging_desc)
                },
                NotificationChannel(
                    CHANNEL_BATTERY_THERMAL,
                    context.getString(R.string.channel_battery_thermal_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_battery_thermal_desc)
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun evaluateStorageAlert(
        summary: DeviceStorageSummary,
        prefs: UserPreferences,
        forcePreview: Boolean = false
    ): String {
        if (!hasNotificationPermission()) {
            return "Notification permission not granted yet."
        }
        ensureChannelsCreated()
        val percent = summary.usedPercent
        return when {
            percent >= 95 && prefs.alert95Enabled -> {
                if (forcePreview || canPostWithCooldown("storage_95", STORAGE_COOLDOWN_MS)) {
                    postNotification(
                        channelId = CHANNEL_CRITICAL,
                        id = NOTIF_ID_THRESHOLD,
                        title = "Storage critically full ($percent%)",
                        body = "Only ${FormatUtils.formatBytes(summary.freeBytes)} remaining. Review safe cleanup options in Ai Cleaner.",
                        route = CleanerRoutes.CLEAN,
                        triggerScan = true,
                        actionLabel = "Smart Clean"
                    )
                    "Critical 95%+ storage alert posted."
                } else {
                    "Critical storage alert already sent recently."
                }
            }
            percent >= 85 && prefs.alert85Enabled -> {
                if (forcePreview || canPostWithCooldown("storage_85", STORAGE_COOLDOWN_MS)) {
                    postNotification(
                        channelId = CHANNEL_INFO,
                        id = NOTIF_ID_THRESHOLD,
                        title = "Storage is getting full ($percent%)",
                        body = "${FormatUtils.formatBytes(summary.freeBytes)} free. Run Smart Scan to review recoverable clutter.",
                        route = CleanerRoutes.CLEAN,
                        triggerScan = true,
                        actionLabel = "Smart Clean"
                    )
                    "85%+ storage alert posted."
                } else {
                    "Storage alert already sent recently."
                }
            }
            forcePreview && prefs.weeklySummaryEnabled -> {
                postNotification(
                    channelId = CHANNEL_WEEKLY,
                    id = NOTIF_ID_SUMMARY,
                    title = "Ai Cleaner Storage Summary",
                    body = "${FormatUtils.formatBytes(summary.usedBytes)} used of ${FormatUtils.formatBytes(summary.totalBytes)} ($percent% • ${summary.health.labelEn}).",
                    route = CleanerRoutes.CLEAN,
                    actionLabel = "Open Clean"
                )
                "Storage summary notification posted."
            }
            forcePreview -> {
                postNotification(
                    channelId = CHANNEL_INFO,
                    id = NOTIF_ID_SUMMARY,
                    title = "Storage Health: ${summary.health.labelEn} ($percent%)",
                    body = "${FormatUtils.formatBytes(summary.freeBytes)} available. Offline alerts watch 85% / 95% storage and battery care.",
                    route = CleanerRoutes.CLEAN,
                    actionLabel = "Open Clean"
                )
                "Storage health check notification posted."
            }
            else -> "Storage is at $percent% — below alert threshold."
        }
    }

    /**
     * Evaluates local battery & charging alerts (thermal spike, charge target reached,
     * low battery, and slow charging) and posts actionable offline notifications
     * respecting per-alert cooldowns.
     */
    fun evaluateBatteryAlerts(
        report: DeviceHealthReport,
        prefs: UserPreferences,
        bypassCooldown: Boolean = false
    ): String? {
        if (!hasNotificationPermission()) return null
        ensureChannelsCreated()

        val isCharging = report.batteryStatusLabel.equals("Charging", ignoreCase = true)
        val isChargingOrFull = isCharging || report.batteryStatusLabel.equals("Full", ignoreCase = true)

        // 1. High Battery Temperature (Highest priority)
        if (prefs.batteryHighTempAlertEnabled &&
            report.batteryTempCelsius >= prefs.batteryHighTempThresholdC
        ) {
            if (bypassCooldown || canPostWithCooldown("battery_temp", BATTERY_COOLDOWN_MS)) {
                val tempText = "%.1f°C".format(report.batteryTempCelsius)
                postNotification(
                    channelId = CHANNEL_BATTERY_THERMAL,
                    id = NOTIF_ID_BATTERY_THERMAL,
                    title = "Battery warm ($tempText)",
                    body = if (isChargingOrFull) {
                        "Reached your ${prefs.batteryHighTempThresholdC}°C limit while charging (${report.batteryLevelPercent}%). Pause heavy use or check ventilation."
                    } else {
                        "Reached your ${prefs.batteryHighTempThresholdC}°C thermal limit at ${report.batteryLevelPercent}% charge."
                    },
                    route = CleanerRoutes.CHARGING_STUDIO,
                    actionLabel = "Charging Studio"
                )
                return "Battery thermal alert posted ($tempText)."
            }
        }

        // 2. Charge Target Reached Reminder (e.g. 80%)
        val targetPct = prefs.batteryChargeTargetPercent.coerceIn(80, 100)
        if (prefs.batteryChargeTargetReminderEnabled &&
            isCharging &&
            report.batteryLevelPercent >= targetPct
        ) {
            if (bypassCooldown || canPostWithCooldown("battery_target", BATTERY_COOLDOWN_MS)) {
                postNotification(
                    channelId = CHANNEL_BATTERY,
                    id = NOTIF_ID_BATTERY_TARGET,
                    title = "Charge target reached (${report.batteryLevelPercent}%)",
                    body = "Battery hit your $targetPct% target via ${report.batteryPlugTypeLabel}. Unplugging now helps preserve long-term cell health.",
                    route = CleanerRoutes.CHARGING_STUDIO,
                    actionLabel = "Charging Studio"
                )
                return "Charge target alert posted (${report.batteryLevelPercent}%)."
            }
        }

        // 3. Low Battery Alert
        if (prefs.batteryLowAlertEnabled &&
            !isChargingOrFull &&
            report.batteryLevelPercent in 1..prefs.batteryLowThresholdPercent
        ) {
            if (bypassCooldown || canPostWithCooldown("battery_low", BATTERY_COOLDOWN_MS)) {
                postNotification(
                    channelId = CHANNEL_BATTERY,
                    id = NOTIF_ID_BATTERY_LOW,
                    title = "Low battery (${report.batteryLevelPercent}%)",
                    body = "Battery is at or below your ${prefs.batteryLowThresholdPercent}% threshold. Plug in or open Battery & Charging.",
                    route = CleanerRoutes.CHARGING_STUDIO,
                    actionLabel = "Battery Hub"
                )
                return "Low battery alert posted (${report.batteryLevelPercent}%)."
            }
        }

        // 4. Slow Charging / Cable Check
        if (prefs.batterySlowChargingAlertEnabled &&
            isCharging &&
            report.isSlowOrBadCableSuspected
        ) {
            if (bypassCooldown || canPostWithCooldown("battery_slow_charge", BATTERY_COOLDOWN_MS)) {
                val watts = report.batteryWattageWatts?.let { " (${"%.1f".format(it)}W)" } ?: ""
                postNotification(
                    channelId = CHANNEL_BATTERY,
                    id = NOTIF_ID_BATTERY_SLOW_CHARGE,
                    title = "Slow charging detected$watts",
                    body = "Charging power is lower than expected on ${report.batteryPlugTypeLabel}. Inspect your cable or adapter in Charging Studio.",
                    route = CleanerRoutes.CHARGING_STUDIO,
                    actionLabel = "Inspect Charge"
                )
                return "Slow charging alert posted."
            }
        }

        return null
    }

    /**
     * Posts a live offline status notification combining current Storage & Battery telemetry
     * so users can verify notifications immediately after granting permission or tapping Test Alert.
     */
    fun postLiveStatusNotification(
        summary: DeviceStorageSummary,
        report: DeviceHealthReport
    ): String {
        if (!hasNotificationPermission()) {
            return "Notification permission not granted yet."
        }
        ensureChannelsCreated()
        val tempText = if (report.batteryTempCelsius > 0f) {
            " • ${"%.1f".format(report.batteryTempCelsius)}°C"
        } else ""
        val chargeState = if (report.batteryStatusLabel.equals("Charging", ignoreCase = true)) {
            "Charging (${report.batteryPlugTypeLabel})"
        } else {
            report.batteryStatusLabel
        }
        postNotification(
            channelId = CHANNEL_BATTERY,
            id = NOTIF_ID_TEST,
            title = "Ai Cleaner Alerts Active",
            body = "Storage ${summary.usedPercent}% (${FormatUtils.formatBytes(summary.freeBytes)} free) • Battery ${report.batteryLevelPercent}% $chargeState$tempText. 100% offline.",
            route = CleanerRoutes.CHARGING_STUDIO,
            actionLabel = "Open Dashboard"
        )
        return "Live offline notification sent."
    }

    fun postDuplicateWatchNotification(
        alert: com.example.domain.model.DuplicateWatchAlert,
        hindi: Boolean = false
    ): Boolean {
        if (!alert.hasNewDuplicates || !hasNotificationPermission()) return false
        ensureChannelsCreated()
        val formattedBytes = FormatUtils.formatBytes(alert.newDuplicateBytes)
        val title = if (hindi) "डुप्लीकेट वॉच अलर्ट" else "Duplicate Watch"
        val body = com.example.scanner.DuplicateWatchEvaluator.formatAlertMessage(
            alert = alert,
            formattedBytes = formattedBytes,
            hindi = hindi
        )
        val pendingIntent = buildLaunchPendingIntent(
            requestCode = NOTIF_ID_DUPLICATE_WATCH,
            route = CleanerRoutes.CLEAN,
            triggerScan = false
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_WEEKLY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_DUPLICATE_WATCH, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun canPostWithCooldown(key: String, cooldownMs: Long): Boolean {
        val prefs = context.getSharedPreferences(COOLDOWN_PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(key, 0L)
        if (now - last < cooldownMs) return false
        prefs.edit().putLong(key, now).apply()
        return true
    }

    private fun buildLaunchPendingIntent(
        requestCode: Int,
        route: String?,
        triggerScan: Boolean
    ): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (route != null) {
                putExtra(MainActivity.EXTRA_SHORTCUT_ROUTE, route)
            }
            if (triggerScan) {
                putExtra(StorageAppWidgetProvider.EXTRA_START_SCAN, true)
            }
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getActivity(context, requestCode, launchIntent, pendingFlags)
    }

    private fun postNotification(
        channelId: String,
        id: Int,
        title: String,
        body: String,
        route: String? = null,
        triggerScan: Boolean = false,
        actionLabel: String? = null
    ) {
        if (!hasNotificationPermission()) return
        val contentIntent = buildLaunchPendingIntent(id * 10 + 1, route, triggerScan)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        if (!actionLabel.isNullOrBlank()) {
            val actionIntent = buildLaunchPendingIntent(id * 10 + 2, route, triggerScan)
            builder.addAction(0, actionLabel, actionIntent)
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
            // Ignored if revoked concurrently
        }
    }
}
