package com.example.service

import android.content.Context
import android.os.Environment
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.database.AutomationRuleEntity
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.CleanerDatabase
import com.example.data.repository.CleanerHistoryRepository
import com.example.data.storage.DeviceStorageProvider
import com.example.scanner.EmptyFolderSweeper
import com.example.scanner.TrashVaultManager
import com.example.utils.FormatUtils
import com.example.widget.StorageAppWidgetProvider
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * WorkManager CoroutineWorker powering the AI Cleaner Automation Center.
 *
 * Scheduled via `WorkManager.enqueueUniquePeriodicWork` every 12 hours:
 * 1. Queries Room for enabled [AutomationRuleEntity] rules.
 * 2. Evaluates `STORAGE_THRESHOLD` (e.g., storage >= 90%) or `TIME_OF_DAY` using structured
 *    numeric `scheduleHour` / `scheduleDayOfWeek` columns (L-8, locale-independent).
 * 3. Executes safe, transparent actions:
 *    - `CLEAN_TRASH`: Delegates directly to [TrashVaultManager.purgeExpiredItemsWithBytes] so a
 *      single user-configured retention policy applies everywhere (M-4).
 *    - `CLEAN_EMPTY_FOLDERS`: Deletes verified 0-file empty directories.
 *    - `CLEAN_THUMBNAILS`: Sweeps hidden `.thumbnails` / `.thumbdata` cache bloat.
 * 4. Records a fresh StorageSnapshotEntity so the Linear Regression Storage Forecast stays accurate.
 */
class AutomationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            executeEnabledRules(applicationContext, forceRunSchedule = false)
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    data class AutomationRunSummary(
        val evaluatedCount: Int,
        val triggeredCount: Int,
        val itemsCleaned: Int,
        val bytesFreed: Long,
        val summaryText: String
    )

    companion object {
        const val UNIQUE_WORK_NAME = "ai_cleaner_automation_12h"
        const val TRIGGER_STORAGE_THRESHOLD = "STORAGE_THRESHOLD"
        const val TRIGGER_TIME_OF_DAY = "TIME_OF_DAY"

        const val ACTION_CLEAN_TRASH = "CLEAN_TRASH"
        const val ACTION_CLEAN_EMPTY_FOLDERS = "CLEAN_EMPTY_FOLDERS"
        const val ACTION_CLEAN_THUMBNAILS = "CLEAN_THUMBNAILS"

        /** Structured scheduleHour sentinel for the nightly window (22:00–06:59). */
        const val SCHEDULE_HOUR_ANY = -1
        const val SCHEDULE_HOUR_NIGHTLY = -2

        /** Structured scheduleDayOfWeek sentinel for any day (1..7 match Calendar.SUNDAY..SATURDAY). */
        const val SCHEDULE_DAY_ANY = 0

        /**
         * Enqueues the 12-hour unique periodic AutomationWorker via WorkManager.
         */
        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<AutomationWorker>(12L, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancelPeriodic(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }

        /**
         * Pure-JVM rule trigger evaluation helper for unit testing and runtime execution.
         * Uses structured [AutomationRuleEntity.scheduleDayOfWeek] and [AutomationRuleEntity.scheduleHour]
         * columns (locale-independent) with graceful fallback for legacy rules that predate v10.
         */
        fun shouldTriggerRule(
            rule: AutomationRuleEntity,
            currentUsedPercent: Int,
            nowMs: Long = System.currentTimeMillis(),
            forceRunSchedule: Boolean = false
        ): Boolean {
            if (!rule.isEnabled) return false
            if (forceRunSchedule) return true
            return when (rule.triggerType) {
                TRIGGER_STORAGE_THRESHOLD -> currentUsedPercent >= rule.thresholdPercent
                TRIGGER_TIME_OF_DAY -> {
                    val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
                    val hasStructuredDay = rule.scheduleDayOfWeek in Calendar.SUNDAY..Calendar.SATURDAY
                    val hasStructuredHour = rule.scheduleHour == SCHEDULE_HOUR_NIGHTLY || rule.scheduleHour in 0..23

                    if (hasStructuredDay || hasStructuredHour) {
                        val dayMatches = !hasStructuredDay || cal.get(Calendar.DAY_OF_WEEK) == rule.scheduleDayOfWeek
                        val hr = cal.get(Calendar.HOUR_OF_DAY)
                        val hourMatches = when {
                            !hasStructuredHour -> true
                            rule.scheduleHour == SCHEDULE_HOUR_NIGHTLY -> hr in 0..6 || hr >= 22
                            else -> hr == rule.scheduleHour
                        }
                        dayMatches && hourMatches
                    } else {
                        // Legacy fallback when structured fields are unset
                        val label = rule.scheduleLabel.lowercase()
                        when {
                            label.contains("sunday") -> cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                            label.contains("night") || label.contains("2:00") -> {
                                val hr = cal.get(Calendar.HOUR_OF_DAY)
                                hr in 0..6 || hr >= 22
                            }
                            else -> (nowMs - rule.lastRunMs) >= 11L * 60L * 60L * 1000L
                        }
                    }
                }
                else -> false
            }
        }

        /**
         * Executes all enabled rules (used both by [AutomationWorker.doWork] and the UI "Run Now" button).
         */
        suspend fun executeEnabledRules(
            context: Context,
            forceRunSchedule: Boolean = false
        ): AutomationRunSummary {
            val appCtx = context.applicationContext
            val db = CleanerDatabase.getInstance(appCtx)
            val dao = db.cleanerDao()
            val historyRepo = CleanerHistoryRepository(dao)
            val trashVaultManager = TrashVaultManager(appCtx, historyRepo)
            val storage = DeviceStorageProvider(appCtx).getDeviceStorageSummary()
            val now = System.currentTimeMillis()

            // Always capture a fresh snapshot so Predictive Storage Forecast stays up to date
            historyRepo.recordStorageSnapshotIfDue(
                totalBytes = storage.totalBytes,
                usedBytes = storage.usedBytes,
                freeBytes = storage.freeBytes,
                topFolderSummary = "Automation check (${storage.usedPercent}% used)"
            )

            val enabledRules = dao.getEnabledAutomationRulesOnce()
            val whitelistRules = dao.getWhitelistOnce()
            var triggeredCount = 0
            var totalItemsCleaned = 0
            var totalBytesFreed = 0L

            for (rule in enabledRules) {
                if (!shouldTriggerRule(rule, storage.usedPercent, now, forceRunSchedule)) {
                    continue
                }
                triggeredCount++

                val (cleaned, freed, note) = when (rule.actionType) {
                    ACTION_CLEAN_TRASH -> purgeExpiredTrashViaManager(trashVaultManager, now)
                    ACTION_CLEAN_EMPTY_FOLDERS -> purgeEmptyFolders(whitelistRules)
                    ACTION_CLEAN_THUMBNAILS -> purgeThumbnailCacheBloat(whitelistRules)
                    else -> Triple(0, 0L, "No matching action")
                }

                totalItemsCleaned += cleaned
                totalBytesFreed += freed
                dao.updateAutomationRuleLastRun(rule.id, now, note)
            }

            if (totalItemsCleaned > 0 || totalBytesFreed > 0L) {
                dao.insertCleanHistory(
                    CleanHistoryEntity(
                        timestampMs = now,
                        filesRemoved = totalItemsCleaned,
                        bytesFreed = totalBytesFreed,
                        duplicatesReviewed = 0,
                        protectedTouched = 0
                    )
                )
            }

            StorageAppWidgetProvider.updateAllWidgets(appCtx)

            val summary = when {
                enabledRules.isEmpty() -> "No enabled automation rules to run."
                triggeredCount == 0 -> "Checked ${enabledRules.size} rule(s) — storage at ${storage.usedPercent}%, no thresholds met."
                totalItemsCleaned == 0 -> "Ran $triggeredCount rule(s) — everything is already clean."
                else -> "Ran $triggeredCount rule(s): cleaned $totalItemsCleaned item(s) (${FormatUtils.formatBytes(totalBytesFreed)})."
            }

            return AutomationRunSummary(
                evaluatedCount = enabledRules.size,
                triggeredCount = triggeredCount,
                itemsCleaned = totalItemsCleaned,
                bytesFreed = totalBytesFreed,
                summaryText = summary
            )
        }

        private suspend fun purgeExpiredTrashViaManager(
            trashVaultManager: TrashVaultManager,
            nowMs: Long
        ): Triple<Int, Long, String> {
            val (removed, freed) = trashVaultManager.purgeExpiredItemsWithBytes(nowMs)
            val msg = if (removed > 0) {
                "Purged $removed expired Safe Trash item(s) (${FormatUtils.formatBytes(freed)})"
            } else {
                "No expired Safe Trash items to purge"
            }
            return Triple(removed, freed, msg)
        }

        private suspend fun purgeEmptyFolders(
            whitelistRules: List<com.example.data.database.WhitelistEntity>
        ): Triple<Int, Long, String> {
            val emptyDirs = EmptyFolderSweeper.findEmptyFolders(whitelistRules = whitelistRules)
            val deleted = if (emptyDirs.isNotEmpty()) {
                EmptyFolderSweeper.deleteEmptyFolders(emptyDirs, whitelistRules = whitelistRules)
            } else 0
            val msg = if (deleted > 0) "Deleted $deleted empty folder(s)" else "0 empty folders found"
            return Triple(deleted, 0L, msg)
        }

        private fun purgeThumbnailCacheBloat(
            whitelistRules: List<com.example.data.database.WhitelistEntity>
        ): Triple<Int, Long, String> {
            val root = try {
                Environment.getExternalStorageDirectory()
            } catch (_: Exception) {
                null
            } ?: return Triple(0, 0L, "Storage root unavailable")

            val candidateDirs = listOf(
                File(root, "DCIM/.thumbnails"),
                File(root, "Pictures/.thumbnails"),
                File(root, "Movies/.thumbnails")
            )
            var count = 0
            var freed = 0L
            for (dir in candidateDirs) {
                if (!dir.exists() || !dir.isDirectory) continue
                if (com.example.scanner.StorageScannerEngine.matchesWhitelistPath(dir.absolutePath, whitelistRules)) continue
                val children = dir.listFiles() ?: continue
                for (child in children) {
                    if (child.isFile &&
                        child.name != ".nomedia" &&
                        !com.example.scanner.StorageScannerEngine.matchesWhitelistPath(child.absolutePath, whitelistRules)
                    ) {
                        val size = child.length().coerceAtLeast(0L)
                        if (child.delete()) {
                            count++
                            freed += size
                        }
                    }
                }
            }
            val msg = if (count > 0) {
                "Cleared $count thumbnail file(s) (${FormatUtils.formatBytes(freed)})"
            } else {
                "No .thumbnails cache bloat found"
            }
            return Triple(count, freed, msg)
        }
    }
}
