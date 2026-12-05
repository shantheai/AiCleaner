package com.example.scanner

import com.example.domain.model.DuplicateGroup
import com.example.domain.model.DuplicateWatchAlert
import com.example.domain.model.DuplicateWatchBaseline
import com.example.domain.model.FileCategory
import java.util.Locale

/**
 * Duplicate Watch (Post-Clean Monitoring):
 * - Compares subsequent scans strictly by content hash-set membership against the post-clean baseline.
 * - Moves/renames keep the same content hash -> zero false alarms.
 * - Cleaned-then-reappeared files are absent from the recaptured baseline -> accurately flagged.
 * - Truncates SHA-256 hashes to 32 hex chars (128-bit fingerprint) and caps baseline at 20,000 entries
 *   so Jetpack DataStore stays fast and bounded.
 * - Enforces a strict 7-day notification cap (max one alert per week).
 */
object DuplicateWatchEvaluator {

    const val HASH_PREFIX_LENGTH = 32
    const val MAX_BASELINE_HASHES = 20_000
    const val NOTIFICATION_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L

    fun normalizeFingerprint(rawHash: String): String {
        val cleaned = rawHash.trim().lowercase(Locale.US)
        return if (cleaned.length > HASH_PREFIX_LENGTH) {
            cleaned.substring(0, HASH_PREFIX_LENGTH)
        } else {
            cleaned
        }
    }

    /**
     * Captures a deterministically bounded set of duplicate content fingerprints from [duplicateGroups].
     */
    fun captureBaselineHashes(
        duplicateGroups: List<DuplicateGroup>,
        maxEntries: Int = MAX_BASELINE_HASHES
    ): Set<String> {
        val normalized = duplicateGroups
            .asSequence()
            .filter { it.files.size > 1 && it.hash.isNotBlank() }
            .map { normalizeFingerprint(it.hash) }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
            .take(maxEntries.coerceAtLeast(1))
            .toCollection(LinkedHashSet())
        return normalized
    }

    /**
     * Diffs [currentGroups] against [baseline] strictly by hash-set membership.
     * Returns an empty alert if no baseline has been captured yet (before first clean/scan baseline).
     */
    fun evaluate(
        currentGroups: List<DuplicateGroup>,
        baseline: DuplicateWatchBaseline
    ): DuplicateWatchAlert {
        if (baseline.baselineCapturedAtMs <= 0L) {
            return DuplicateWatchAlert()
        }
        var newGroups = 0
        var newExtraFiles = 0
        var newPhotoExtras = 0
        var newBytes = 0L

        for (group in currentGroups) {
            if (group.files.size <= 1 || group.hash.isBlank()) continue
            val fp = normalizeFingerprint(group.hash)
            if (fp.isBlank() || fp in baseline.baselineHashes) continue

            val extras = (group.files.size - 1).coerceAtLeast(0)
            val savings = group.potentialSavingsBytes.coerceAtLeast(0L)
            if (extras > 0 && savings > 0L) {
                newGroups++
                newExtraFiles += extras
                newBytes += savings
                val keptOriginalId = group.reliableOriginalId
                val extraFiles = if (keptOriginalId != null && group.files.any { it.id == keptOriginalId }) {
                    group.files.filter { it.id != keptOriginalId }
                } else {
                    group.files.drop(1)
                }
                newPhotoExtras += extraFiles.count { it.category == FileCategory.IMAGES }
            }
        }

        return DuplicateWatchAlert(
            newDuplicateFilesCount = newExtraFiles,
            newDuplicateGroupsCount = newGroups,
            newDuplicateBytes = newBytes,
            photoCount = newPhotoExtras,
            baselineCapturedAtMs = baseline.baselineCapturedAtMs
        )
    }

    /**
     * Enforces the strict 7-day notification cap and user toggle.
     */
    fun shouldNotify(
        alert: DuplicateWatchAlert,
        enabled: Boolean,
        lastNotifiedAtMs: Long,
        nowMs: Long
    ): Boolean {
        if (!enabled || !alert.hasNewDuplicates) return false
        if (lastNotifiedAtMs <= 0L) return true
        return (nowMs - lastNotifiedAtMs) >= NOTIFICATION_COOLDOWN_MS
    }

    fun formatAlertMessage(
        alert: DuplicateWatchAlert,
        formattedBytes: String,
        hindi: Boolean = false
    ): String {
        val count = alert.newDuplicateFilesCount
        val mostlyPhotos = alert.photoCount > 0 && alert.photoCount == count
        return if (hindi) {
            val noun = if (mostlyPhotos) "नई डुप्लीकेट फ़ोटो" else "नई डुप्लीकेट फ़ाइलें"
            "आपकी पिछली सफाई के बाद $count $noun मिलीं — $formattedBytes।"
        } else {
            val noun = when {
                mostlyPhotos && count == 1 -> "new duplicate photo"
                mostlyPhotos -> "new duplicate photos"
                count == 1 -> "new duplicate file"
                else -> "new duplicate files"
            }
            "$count $noun since your last clean — $formattedBytes."
        }
    }
}
