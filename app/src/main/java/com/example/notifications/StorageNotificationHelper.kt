package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.UserPreferences
import com.example.utils.FormatUtils

class StorageNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_INFO = "storage_alerts_info"
        const val CHANNEL_CRITICAL = "storage_alerts_critical"
        const val CHANNEL_WEEKLY = "storage_weekly_summary"
        private const val NOTIF_ID_THRESHOLD = 1001
        private const val NOTIF_ID_SUMMARY = 1002
        private const val NOTIF_ID_DUPLICATE_WATCH = 1003
    }

    fun ensureChannelsCreated() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val infoChannel = NotificationChannel(
                CHANNEL_INFO,
                context.getString(R.string.channel_storage_info_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_storage_info_desc)
            }
            val criticalChannel = NotificationChannel(
                CHANNEL_CRITICAL,
                context.getString(R.string.channel_storage_critical_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_storage_critical_desc)
            }
            val weeklyChannel = NotificationChannel(
                CHANNEL_WEEKLY,
                context.getString(R.string.channel_weekly_summary_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_weekly_summary_desc)
            }
            manager.createNotificationChannels(listOf(infoChannel, criticalChannel, weeklyChannel))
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
                postNotification(
                    channelId = CHANNEL_CRITICAL,
                    id = NOTIF_ID_THRESHOLD,
                    title = "Storage critically full ($percent%)",
                    body = "Only ${FormatUtils.formatBytes(summary.freeBytes)} remaining. Review safe cleanup options in AI Cleaner."
                )
                "Critical 95%+ storage alert posted."
            }
            percent >= 85 && prefs.alert85Enabled -> {
                postNotification(
                    channelId = CHANNEL_INFO,
                    id = NOTIF_ID_THRESHOLD,
                    title = "Storage is getting full ($percent%)",
                    body = "${FormatUtils.formatBytes(summary.freeBytes)} free. Run AI Smart Scan to review recoverable files."
                )
                "85%+ storage alert posted."
            }
            forcePreview && prefs.weeklySummaryEnabled -> {
                postNotification(
                    channelId = CHANNEL_WEEKLY,
                    id = NOTIF_ID_SUMMARY,
                    title = "AI Cleaner Storage Summary",
                    body = "${FormatUtils.formatBytes(summary.usedBytes)} used of ${FormatUtils.formatBytes(summary.totalBytes)} ($percent% • ${summary.health.labelEn})."
                )
                "Storage summary notification posted."
            }
            forcePreview -> {
                postNotification(
                    channelId = CHANNEL_INFO,
                    id = NOTIF_ID_SUMMARY,
                    title = "Storage Health: ${summary.health.labelEn} ($percent%)",
                    body = "${FormatUtils.formatBytes(summary.freeBytes)} available. Threshold alerts trigger at 85% and 95%."
                )
                "Storage health check notification posted."
            }
            else -> "Storage is at $percent% — below alert threshold."
        }
    }

    fun postDuplicateWatchNotification(
        alert: com.example.domain.model.DuplicateWatchAlert,
        hindi: Boolean = false
    ): Boolean {
        if (!alert.hasNewDuplicates || !hasNotificationPermission()) return false
        ensureChannelsCreated()
        val formattedBytes = FormatUtils.formatBytes(alert.newDuplicateBytes)
        val title = if (hindi) {
            "डुप्लीकेट वॉच अलर्ट"
        } else {
            "Duplicate Watch"
        }
        val body = com.example.scanner.DuplicateWatchEvaluator.formatAlertMessage(
            alert = alert,
            formattedBytes = formattedBytes,
            hindi = hindi
        )
        val launchIntent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(com.example.MainActivity.EXTRA_SHORTCUT_ROUTE, com.example.navigation.CleanerRoutes.DUPLICATES)
        }
        val pendingFlags = android.app.PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) android.app.PendingIntent.FLAG_IMMUTABLE else 0
        val pendingIntent = android.app.PendingIntent.getActivity(
            context,
            NOTIF_ID_DUPLICATE_WATCH,
            launchIntent,
            pendingFlags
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

    private fun postNotification(channelId: String, id: Int, title: String, body: String) {
        if (!hasNotificationPermission()) return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Ignored if revoked concurrently
        }
    }
}
