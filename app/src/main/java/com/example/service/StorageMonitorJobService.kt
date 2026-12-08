package com.example.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import com.example.data.database.CleanerDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.CleanerHistoryRepository
import com.example.data.storage.DeviceStorageProvider
import com.example.notifications.StorageNotificationHelper
import com.example.widget.StorageAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Battery-friendly periodic background Storage Health Monitor using Android JobScheduler.
 * Runs at most every 12 hours while scheduled (re-armed on app launch; does not request
 * RECEIVE_BOOT_COMPLETED to keep the permission footprint minimal), records a real storage snapshot
 * for the growth timeline chart, updates the home screen widget, and posts threshold alerts
 * if storage exceeds user-configured thresholds (85% / 95%).
 */
class StorageMonitorJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        scope.launch {
            try {
                val appContext = applicationContext
                val storage = DeviceStorageProvider(appContext).getDeviceStorageSummary()
                val db = CleanerDatabase.getInstance(appContext)
                val historyRepo = CleanerHistoryRepository(db.cleanerDao())
                val prefs = UserPreferencesRepository(appContext).preferencesFlow.first()

                historyRepo.recordStorageSnapshotIfDue(
                    totalBytes = storage.totalBytes,
                    usedBytes = storage.usedBytes,
                    freeBytes = storage.freeBytes,
                    topFolderSummary = "Scheduled check (${storage.usedPercent}% used)"
                )

                val health = com.example.diagnostics.DeviceHealthProvider(appContext).collectSnapshot()
                historyRepo.recordBatteryTelemetryIfDue(
                    levelPercent = health.batteryLevelPercent,
                    tempCelsius = health.batteryTempCelsius,
                    voltageMv = health.batteryVoltageMv,
                    currentMa = health.batteryCurrentMa ?: 0f,
                    wattageWatts = health.batteryWattageWatts ?: 0f,
                    isCharging = health.batteryStatusLabel == "Charging" || health.batteryStatusLabel == "Full",
                    plugTypeLabel = health.batteryPlugTypeLabel
                )

                val notifHelper = StorageNotificationHelper(appContext)
                notifHelper.evaluateStorageAlert(
                    summary = storage,
                    prefs = prefs,
                    forcePreview = false
                )
                notifHelper.evaluateBatteryAlerts(
                    report = health,
                    prefs = prefs,
                    bypassCooldown = false
                )

                StorageAppWidgetProvider.updateAllWidgets(appContext)
            } catch (_: Exception) {
                // Never crash background job
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 7401
        private const val PERIODIC_INTERVAL_MS = 12L * 60L * 60L * 1000L

        fun scheduleOrCancel(context: Context, enabled: Boolean) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (!enabled) {
                scheduler.cancel(JOB_ID)
                return
            }
            val existing = scheduler.allPendingJobs.any { it.id == JOB_ID }
            if (existing) return

            val component = ComponentName(context, StorageMonitorJobService::class.java)
            val jobInfoBuilder = JobInfo.Builder(JOB_ID, component)
                .setPeriodic(PERIODIC_INTERVAL_MS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                jobInfoBuilder.setRequiresBatteryNotLow(true)
            }
            val jobInfo = jobInfoBuilder.build()
            try {
                scheduler.schedule(jobInfo)
            } catch (_: Exception) {
            }
        }
    }
}
