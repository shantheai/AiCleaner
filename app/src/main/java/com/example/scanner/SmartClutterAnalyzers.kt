package com.example.scanner

import com.example.data.database.AppSizeSnapshotEntity
import com.example.domain.model.AppGrowthDelta
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RedundantArchiveItem
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.ScreenshotAlbumGroup
import com.example.domain.model.VoiceNoteGroup
import java.io.File
import java.util.zip.ZipFile

/**
 * Purely offline v4.0 Smart Clutter Analyzers (No OCR, No PDF, No Internet):
 * 1. Redundant ZIP / Already-Extracted Archive Detector
 * 2. Voice Note & Audio Clutter Analyzer (.opus/.ogg/.amr/.m4a)
 * 3. Smart Screenshot Organizer by source app & age (metadata-only, zero OCR)
 * 4. Offline App-Growth Delta Calculator (compares current app sizes vs Room snapshots)
 */
object SmartClutterAnalyzers {

    private val ARCHIVE_EXTS = setOf("zip", "rar", "7z", "tar", "gz", "tgz")
    private val VOICE_EXTS = setOf("opus", "ogg", "amr", "3gp", "m4a", "aac", "wav")
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    /**
     * Scans archives (.zip/.rar/.7z) and inspects .zip entries to detect archives that were
     * already extracted into a sibling folder or sibling files alongside the archive.
     */
    fun findRedundantArchives(
        files: List<ScannedFile>,
        nowMs: Long = System.currentTimeMillis()
    ): List<RedundantArchiveItem> {
        val archives = files.filter {
            it.extension.lowercase() in ARCHIVE_EXTS || it.category == FileCategory.ARCHIVES
        }.filterNot { it.extension.equals("apk", ignoreCase = true) }

        return archives.map { scanned ->
            val ageDays = if (scanned.lastModifiedMs > 0L) {
                ((nowMs - scanned.lastModifiedMs).coerceAtLeast(0L) / DAY_MS).toInt()
            } else 0
            val isStale = ageDays >= 30

            val diskFile = scanned.absolutePath?.let { File(it) }
            if (diskFile != null && diskFile.exists() && diskFile.isFile && scanned.extension.equals("zip", ignoreCase = true)) {
                inspectZipFileOnDisk(scanned, diskFile, isStale, ageDays)
            } else {
                RedundantArchiveItem(
                    file = scanned,
                    entryCount = 0,
                    matchedExtractedPath = null,
                    isAlreadyExtracted = false,
                    isStaleArchive = isStale,
                    reason = if (isStale) "Archive unused for $ageDays days" else "Compressed archive (${scanned.extension.uppercase()})"
                )
            }
        }.sortedWith(
            compareByDescending<RedundantArchiveItem> { it.isAlreadyExtracted }
                .thenByDescending { it.isStaleArchive }
                .thenByDescending { it.file.sizeBytes }
        )
    }

    private fun inspectZipFileOnDisk(
        scanned: ScannedFile,
        zipDiskFile: File,
        isStale: Boolean,
        ageDays: Int
    ): RedundantArchiveItem {
        val parentDir = zipDiskFile.parentFile
        val baseName = zipDiskFile.nameWithoutExtension
        var entryCount = 0
        var matchedPath: String? = null
        var matchedEntries = 0
        var checkedEntries = 0

        try {
            // Quick check: sibling folder matching archive basename
            if (parentDir != null && baseName.length >= 2) {
                val siblingFolder = File(parentDir, baseName)
                if (siblingFolder.exists() && siblingFolder.isDirectory && (siblingFolder.list()?.isNotEmpty() == true)) {
                    matchedPath = siblingFolder.name
                }
            }

            ZipFile(zipDiskFile).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    entryCount++
                    if (!entry.isDirectory && checkedEntries < 12 && parentDir != null) {
                        checkedEntries++
                        val cleanRel = entry.name.trimStart('/')
                        if (!cleanRel.contains("..")) {
                            val directCandidate = File(parentDir, cleanRel)
                            val folderCandidate = File(File(parentDir, baseName), cleanRel)
                            if (directCandidate.exists() || folderCandidate.exists()) {
                                matchedEntries++
                                if (matchedPath == null) {
                                    matchedPath = cleanRel.substringBefore('/')
                                }
                            }
                        }
                    }
                    if (entryCount >= 500) break
                }
            }
        } catch (_: Exception) {
            // Corrupt or encrypted ZIP — keep safe
        }

        val alreadyExtracted = matchedPath != null && (matchedEntries >= 1 || File(parentDir, baseName).isDirectory)
        val reason = when {
            alreadyExtracted && matchedEntries > 0 ->
                "Already extracted ($matchedEntries/$checkedEntries sampled files found in '$matchedPath')"
            alreadyExtracted ->
                "Extracted sibling folder '$matchedPath/' already exists alongside this ZIP"
            isStale ->
                "Stale ZIP ($entryCount entries) untouched for $ageDays days"
            else ->
                "$entryCount entries inside ZIP"
        }

        return RedundantArchiveItem(
            file = scanned,
            entryCount = entryCount,
            matchedExtractedPath = matchedPath,
            isAlreadyExtracted = alreadyExtracted,
            isStaleArchive = isStale,
            reason = reason
        )
    }

    /**
     * Identifies voice notes & recorded audio clutter (WhatsApp PTT .opus, Telegram .ogg,
     * voice recordings .amr/.m4a) grouped by age bucket so users can clear old voice clutter in 1 tap.
     */
    fun analyzeVoiceNotes(
        files: List<ScannedFile>,
        nowMs: Long = System.currentTimeMillis()
    ): List<VoiceNoteGroup> {
        val voiceFiles = files.filter { f ->
            val ext = f.extension.lowercase()
            val path = (f.absolutePath ?: f.folderLabel).lowercase()
            val name = f.name.lowercase()
            val isVoiceByFormat = ext in setOf("opus", "amr")
            val isVoiceByPath = ext in VOICE_EXTS && (
                path.contains("voice") ||
                    path.contains("ptt") ||
                    path.contains("record") ||
                    path.contains("whatsapp audio") ||
                    path.contains("telegram audio") ||
                    name.startsWith("ptt-") ||
                    name.startsWith("aud-") ||
                    name.startsWith("voice")
                )
            isVoiceByFormat || isVoiceByPath
        }.sortedByDescending { it.sizeBytes }

        if (voiceFiles.isEmpty()) return emptyList()

        val older90 = mutableListOf<ScannedFile>()
        val mid30To90 = mutableListOf<ScannedFile>()
        val recent = mutableListOf<ScannedFile>()

        for (f in voiceFiles) {
            val ageDays = if (f.lastModifiedMs > 0L) ((nowMs - f.lastModifiedMs).coerceAtLeast(0L) / DAY_MS) else 0L
            when {
                ageDays >= 90L -> older90.add(f)
                ageDays >= 30L -> mid30To90.add(f)
                else -> recent.add(f)
            }
        }

        return listOfNotNull(
            older90.takeIf { it.isNotEmpty() }?.let {
                VoiceNoteGroup("90d_plus", "Old Voice Notes (> 90 days)", it, it.sumOf { f -> f.sizeBytes })
            },
            mid30To90.takeIf { it.isNotEmpty() }?.let {
                VoiceNoteGroup("30d_90d", "Medium-Age Voice Notes (30–90 days)", it, it.sumOf { f -> f.sizeBytes })
            },
            recent.takeIf { it.isNotEmpty() }?.let {
                VoiceNoteGroup("recent", "Recent Voice Notes (< 30 days)", it, it.sumOf { f -> f.sizeBytes })
            }
        )
    }

    /**
     * Metadata-only Smart Screenshot Organizer (Zero OCR).
     * Parses source app name from standard Android/OEM screenshot filenames
     * (e.g., `Screenshot_20261122-191946_Instagram.jpg` -> `Instagram`).
     */
    fun organizeScreenshotsByApp(files: List<ScannedFile>): List<ScreenshotAlbumGroup> {
        val screenshots = files.filter {
            it.isScreenshot ||
                it.name.startsWith("screenshot", ignoreCase = true) ||
                it.folderLabel.contains("screenshot", ignoreCase = true)
        }
        if (screenshots.isEmpty()) return emptyList()

        val grouped = screenshots.groupBy { extractScreenshotSourceApp(it.name, it.folderLabel) }
        return grouped.entries.map { (appLabel, items) ->
            val sorted = items.sortedByDescending { it.lastModifiedMs }
            ScreenshotAlbumGroup(
                sourceAppLabel = appLabel,
                files = sorted,
                totalBytes = sorted.sumOf { it.sizeBytes }
            )
        }.sortedByDescending { it.totalBytes }
    }

    fun extractScreenshotSourceApp(fileName: String, folderLabel: String): String {
        val base = fileName.substringBeforeLast('.')
        // Samsung / Pixel / Xiaomi / OnePlus patterns: Screenshot_20261122_191946_Chrome or Screenshot_2026-11-22-19-19-46-123_com.whatsapp
        val parts = base.split('_', '-').filter { it.isNotBlank() }
        val lastToken = parts.lastOrNull().orEmpty()
        val looksLikeDateOrNum = lastToken.all { it.isDigit() } || lastToken.length <= 2
        if (!looksLikeDateOrNum && !lastToken.equals("screenshot", ignoreCase = true)) {
            val cleaned = lastToken
                .removePrefix("com.")
                .removePrefix("org.")
                .removePrefix("in.")
                .substringAfterLast('.')
                .replaceFirstChar { it.uppercase() }
            if (cleaned.length in 2..28) return cleaned
        }
        return when {
            folderLabel.contains("whatsapp", ignoreCase = true) -> "WhatsApp"
            folderLabel.contains("telegram", ignoreCase = true) -> "Telegram"
            folderLabel.contains("instagram", ignoreCase = true) -> "Instagram"
            else -> "General Screenshots"
        }
    }

    /**
     * Computes 7-day app storage growth deltas by comparing each app's current total size
     * against its earliest Room snapshot in the lookback window.
     */
    fun computeAppGrowthDeltas(
        currentApps: List<InstalledAppInfo>,
        snapshots: List<AppSizeSnapshotEntity>,
        minDeltaBytes: Long = 1L * 1024L * 1024L
    ): List<AppGrowthDelta> {
        if (currentApps.isEmpty() || snapshots.isEmpty()) return emptyList()

        val earliestByPkg = mutableMapOf<String, AppSizeSnapshotEntity>()
        for (snap in snapshots.sortedBy { it.capturedAtMs }) {
            earliestByPkg.putIfAbsent(snap.packageName, snap)
        }

        val now = System.currentTimeMillis()
        return currentApps.mapNotNull { app ->
            val base = earliestByPkg[app.packageName] ?: return@mapNotNull null
            val currentBytes = app.totalReportedBytes
            val delta = currentBytes - base.totalBytes
            if (delta < minDeltaBytes) return@mapNotNull null
            val days = (((now - base.capturedAtMs).coerceAtLeast(DAY_MS)) / DAY_MS).toInt().coerceIn(1, 30)
            AppGrowthDelta(
                packageName = app.packageName,
                appName = app.appName,
                currentBytes = currentBytes,
                baselineBytes = base.totalBytes,
                deltaBytes = delta,
                windowDays = days
            )
        }.sortedByDescending { it.deltaBytes }
    }

    fun selectOldScreenshotIds(
        files: List<ScannedFile>,
        minAgeDays: Int = 30,
        nowMs: Long = System.currentTimeMillis()
    ): Set<String> {
        val cutoff = nowMs - minAgeDays.toLong() * DAY_MS
        return files.filter {
            (it.isScreenshot || it.name.startsWith("screenshot", ignoreCase = true)) &&
                it.riskLevel != RiskLevel.PROTECTED &&
                it.canDeleteDirectly &&
                it.lastModifiedMs in 1L..cutoff
        }.map { it.id }.toSet()
    }
}
