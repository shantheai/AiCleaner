package com.example.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.database.AppNotificationStatEntity
import com.example.data.database.CleanerDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Privacy-first offline NotificationListenerService.
 *
 * Counts ONLY numeric notification frequency per package in local Room storage so the
 * Apps Overview -> Notifying section can rank noisy apps and link to Android's mute settings.
 * Never reads notification titles, message text, images, or actions, and sends zero data off-device.
 */
class AppNotificationCounterService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return
        if (sbn.isOngoing) return

        val postedAt = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        serviceScope.launch {
            try {
                val dao = CleanerDatabase.getInstance(applicationContext).cleanerDao()
                val existing = dao.getAppNotificationStat(pkg)
                val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L

                val updated = if (existing == null) {
                    AppNotificationStatEntity(
                        packageName = pkg,
                        countLast7Days = 1,
                        countTotal = 1,
                        windowStartMs = postedAt,
                        lastPostedMs = postedAt
                    )
                } else {
                    val windowExpired = (postedAt - existing.windowStartMs) >= sevenDaysMs
                    AppNotificationStatEntity(
                        packageName = pkg,
                        countLast7Days = if (windowExpired) 1 else existing.countLast7Days + 1,
                        countTotal = existing.countTotal + 1,
                        windowStartMs = if (windowExpired) postedAt else existing.windowStartMs,
                        lastPostedMs = postedAt
                    )
                }
                dao.upsertAppNotificationStat(updated)
            } catch (_: Exception) {
                // Ignore transient DB errors while system is booting
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
