package com.example.scanner

import com.example.domain.model.ExtensionUsageStat
import com.example.domain.model.FileAgeBucket
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile

/**
 * Pure-Kotlin File Aging & Format Footprint Analyzer:
 * - Groups scanned files into 5 age tiers (<30d, 1-3m, 3-6m, 6-12m, >1yr) to expose
 *   forgotten downloads, old installers, and stale videos eating storage.
 * - Aggregates storage by file extension (.mp4, .jpg, .apk, .zip, .pdf, etc.).
 * - Identifies safe/reviewable "Forgotten Heavy Files" (>90 days old & >5 MB).
 */
object StorageAgingAnalyzer {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun computeAgeBuckets(
        files: List<ScannedFile>,
        nowMs: Long = System.currentTimeMillis()
    ): List<FileAgeBucket> {
        val specs = listOf(
            Triple("fresh", "< 30 Days", 0 to 29),
            Triple("recent", "1–3 Months", 30 to 89),
            Triple("mid", "3–6 Months", 90 to 179),
            Triple("old", "6–12 Months", 180 to 364),
            Triple("forgotten", "> 1 Year", 365 to null)
        )

        return specs.map { (key, label, bounds) ->
            val minDays = bounds.first
            val maxDays = bounds.second
            val matched = files.filter { f ->
                val ageDays = ((nowMs - f.lastModifiedMs).coerceAtLeast(0L) / DAY_MS).toInt()
                ageDays >= minDays && (maxDays == null || ageDays <= maxDays)
            }
            FileAgeBucket(
                key = key,
                label = label,
                fileCount = matched.size,
                totalBytes = matched.sumOf { it.sizeBytes },
                minAgeDays = minDays,
                maxAgeDays = maxDays
            )
        }
    }

    fun computeExtensionStats(
        files: List<ScannedFile>,
        limit: Int = 10
    ): List<ExtensionUsageStat> {
        return files
            .groupBy { f ->
                val ext = f.extension.lowercase().trim()
                if (ext.isBlank()) "(no ext)" else ".$ext"
            }
            .map { (ext, list) ->
                ExtensionUsageStat(
                    extension = ext,
                    fileCount = list.size,
                    totalBytes = list.sumOf { it.sizeBytes }
                )
            }
            .sortedByDescending { it.totalBytes }
            .take(limit)
    }

    fun findForgottenHeavyFiles(
        files: List<ScannedFile>,
        minAgeDays: Int = 90,
        minSizeBytes: Long = 5L * 1024L * 1024L,
        nowMs: Long = System.currentTimeMillis()
    ): List<ScannedFile> {
        return files
            .filter { f ->
                val ageDays = ((nowMs - f.lastModifiedMs).coerceAtLeast(0L) / DAY_MS).toInt()
                ageDays >= minAgeDays &&
                    f.sizeBytes >= minSizeBytes &&
                    f.riskLevel != RiskLevel.PROTECTED
            }
            .sortedByDescending { it.sizeBytes }
    }
}
