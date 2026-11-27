package com.example.scanner

import com.example.data.database.AutomationRuleEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.service.AutomationWorker
import java.util.Calendar
import java.util.Locale

/**
 * Unified Smart Rules & Automation Dry-Run Evaluator (Room v7 — AutomationRuleEntity).
 *
 * Non-negotiable safety invariants:
 * - Rules NEVER auto-shred or permanently wipe files — execution ONLY moves candidates to Safe Trash Vault.
 * - Protected files (`RiskLevel.PROTECTED`) and protected directories (`/DCIM`, `/Pictures`, `/Documents`)
 *   are ALWAYS skipped unconditionally.
 * - Always provides a deterministic dry-run preview before manual execution.
 */
object SmartRulesEngine {

    private val DEFAULT_PROTECTED_TOKENS = listOf("/dcim/camera", "/dcim", "/documents", "/pictures")
    private const val DEFAULT_OLD_DOWNLOAD_AGE_MS = 60L * 24L * 60L * 60L * 1000L

    data class RuleEvaluationPreview(
        val rule: AutomationRuleEntity,
        val storageConditionMet: Boolean,
        val timeWindowMet: Boolean,
        val matchedFiles: List<ScannedFile>,
        val matchedEmptyFolders: List<String>,
        val estimatedReclaimBytes: Long
    ) {
        val wouldTriggerAutomatically: Boolean
            get() = rule.isEnabled && storageConditionMet && timeWindowMet &&
                (matchedFiles.isNotEmpty() || matchedEmptyFolders.isNotEmpty())
    }

    fun isHourInWindow(currentHour24: Int, startHour: Int, endHour: Int): Boolean {
        val h = currentHour24.coerceIn(0, 23)
        val start = startHour.coerceIn(0, 23)
        val end = endHour.coerceIn(0, 23)
        return if (start == end) {
            true // 24-hour window
        } else if (start < end) {
            h in start until end
        } else {
            // Overnight window e.g. 22:00 -> 06:00
            h >= start || h < end
        }
    }

    fun evaluateRule(
        rule: AutomationRuleEntity,
        scannedFiles: List<ScannedFile>,
        emptyFolders: List<String>,
        currentStoragePercent: Int,
        nowMs: Long = System.currentTimeMillis(),
        currentHour24: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): RuleEvaluationPreview {
        val storageMet = when (rule.triggerType) {
            AutomationWorker.TRIGGER_STORAGE_THRESHOLD -> currentStoragePercent >= rule.thresholdPercent
            else -> true
        }

        val labelLower = rule.scheduleLabel.lowercase(Locale.US)
        val timeMet = when {
            rule.triggerType == AutomationWorker.TRIGGER_STORAGE_THRESHOLD -> true
            labelLower.contains("night") || labelLower.contains("22:00") || labelLower.contains("10 pm") ->
                isHourInWindow(currentHour24, 22, 6)
            else -> true
        }

        val matchedFiles = scannedFiles.filter { file ->
            if (!file.canDeleteDirectly || file.riskLevel == RiskLevel.PROTECTED) return@filter false

            val pathHaystack = "${file.absolutePath ?: ""} ${file.folderLabel}".lowercase(Locale.US)
            if (DEFAULT_PROTECTED_TOKENS.any { token -> pathHaystack.contains(token) }) return@filter false

            val ageMs = (nowMs - file.lastModifiedMs).coerceAtLeast(0L)
            when (rule.actionType) {
                AutomationWorker.ACTION_CLEAN_THUMBNAILS ->
                    file.isThumbnailBloat || file.isZeroByteStub

                AutomationWorker.ACTION_CLEAN_TRASH -> {
                    val isThumbnail = file.isThumbnailBloat || file.isZeroByteStub
                    val isOldDownload = file.category == FileCategory.DOWNLOADS && ageMs >= DEFAULT_OLD_DOWNLOAD_AGE_MS
                    val isObsoleteApk = file.extension.equals("apk", ignoreCase = true) && file.riskLevel == RiskLevel.SAFE_TO_CLEAN
                    isThumbnail || isOldDownload || isObsoleteApk
                }

                AutomationWorker.ACTION_CLEAN_EMPTY_FOLDERS -> false

                else -> file.riskLevel == RiskLevel.SAFE_TO_CLEAN
            }
        }

        val matchedEmpty = if (
            rule.actionType == AutomationWorker.ACTION_CLEAN_EMPTY_FOLDERS ||
            rule.actionType == AutomationWorker.ACTION_CLEAN_TRASH
        ) {
            emptyFolders.filter { folderPath ->
                val lower = folderPath.lowercase(Locale.US)
                DEFAULT_PROTECTED_TOKENS.none { lower.contains(it) }
            }
        } else {
            emptyList()
        }

        return RuleEvaluationPreview(
            rule = rule,
            storageConditionMet = storageMet,
            timeWindowMet = timeMet,
            matchedFiles = matchedFiles,
            matchedEmptyFolders = matchedEmpty,
            estimatedReclaimBytes = matchedFiles.sumOf { it.sizeBytes }
        )
    }

    fun defaultNightlyRule(): AutomationRuleEntity = AutomationRuleEntity(
        name = "Nightly Low-Space Rescue (85%+)",
        isEnabled = true,
        triggerType = AutomationWorker.TRIGGER_STORAGE_THRESHOLD,
        thresholdPercent = 85,
        scheduleLabel = "Storage > 85% (Nightly 22:00–06:00)",
        actionType = AutomationWorker.ACTION_CLEAN_TRASH
    )
}
