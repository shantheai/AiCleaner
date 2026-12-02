package com.example.scanner

import com.example.data.storage.RawFileMetadata
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile

/**
 * Deterministic, conservative local AI classification engine.
 * Rules:
 * - Never auto-classify personal photos, videos, or documents as SAFE_TO_CLEAN.
 * - Never mark arbitrary files as junk solely because they are old.
 * - Always explain WHY an item was classified with a confidence percentage.
 */
object FileClassifier {

    // Always safe temporary / cache artifacts regardless of folder
    private val SAFE_TEMP_EXTENSIONS = setOf(
        "tmp", "temp", "cache", "chk", "dmp"
    )
    // Only safe to auto-clean when inside a recognized cache/temp/download/log context
    private val CONTEXTUAL_TEMP_EXTENSIONS = setOf(
        "log", "part", "crdownload"
    )
    // Backup copies should never be auto-selected as SAFE_TO_CLEAN
    private val BACKUP_REVIEW_EXTENSIONS = setOf("bak", "old")
    private val ARCHIVE_EXTENSIONS = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "bmp", "dng")
    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "avi", "webm", "3gp", "m4v")
    private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "m4a", "flac", "ogg", "aac", "opus")
    private val DOCUMENT_EXTENSIONS = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "epub")

    const val LARGE_FILE_THRESHOLD_BYTES: Long = 20L * 1024L * 1024L // 20 MB
    private const val DAY_MS: Long = 24L * 60L * 60L * 1000L

    fun classify(raw: RawFileMetadata, nowMs: Long = System.currentTimeMillis()): ScannedFile {
        val ext = raw.name.substringAfterLast('.', "").lowercase()
        val lowerName = raw.name.lowercase()
        val lowerFolder = raw.folderLabel.lowercase()
        val lowerPath = (raw.absolutePath ?: "${raw.folderLabel}/${raw.name}").lowercase()
        val ageDays = if (raw.lastModifiedMs > 0L) ((nowMs - raw.lastModifiedMs) / DAY_MS).coerceAtLeast(0L) else 0L

        val isScreenshot = lowerName.contains("screenshot") ||
            lowerName.startsWith("scr_") ||
            lowerFolder.contains("screenshot")

        val isDownloadFolder = lowerFolder.contains("download")
        val isTempOrCacheContext = raw.source == FileSource.APP_CACHE ||
            lowerPath.contains("/cache/") ||
            lowerPath.contains("/.cache/") ||
            lowerPath.contains("/temp/") ||
            lowerPath.contains("/tmp/") ||
            lowerPath.contains("/logs/") ||
            lowerFolder.contains("cache") ||
            lowerFolder.contains("temp") ||
            lowerFolder.contains("tmp") ||
            isDownloadFolder

        val category = detectCategory(ext, raw.mimeType, lowerName, isDownloadFolder, isTempOrCacheContext, raw.source)

        val (risk, reason, confidence) = when {
            // 0. Never flag .nomedia markers as junk
            lowerName == ".nomedia" -> Triple(
                RiskLevel.PROTECTED,
                "Android media scanner marker (.nomedia) — protected from cleaning",
                99
            )

            // 1. App's own cache directory -> always safe to clean
            raw.source == FileSource.APP_CACHE -> Triple(
                RiskLevel.SAFE_TO_CLEAN,
                "Temporary cache stored inside AI Cleaner's own cache directory",
                98
            )

            // 2. Zero-byte leftover files (not media/docs) -> safe to clean
            raw.sizeBytes == 0L && ext !in DOCUMENT_EXTENSIONS -> Triple(
                RiskLevel.SAFE_TO_CLEAN,
                "Empty 0-byte leftover file with no stored content",
                94
            )

            // 3. Explicit temporary / cache artifacts or hidden .thumbdata files
            ext in SAFE_TEMP_EXTENSIONS || lowerName.startsWith(".thumbdata") || lowerName.endsWith(".tmp") -> Triple(
                RiskLevel.SAFE_TO_CLEAN,
                "Recognized temporary or cache artifact (.$ext)",
                92
            )

            // 3b. Contextual logs / partial downloads: SAFE_TO_CLEAN only in cache/temp/download folders
            ext in CONTEXTUAL_TEMP_EXTENSIONS && isTempOrCacheContext -> Triple(
                RiskLevel.SAFE_TO_CLEAN,
                "Temporary log or incomplete download artifact (.$ext) in cache/download folder",
                88
            )

            ext in CONTEXTUAL_TEMP_EXTENSIONS -> Triple(
                RiskLevel.REVIEW_FIRST,
                "Log or partial file (.$ext) outside standard cache folders — review before removing",
                78
            )

            // 3c. Backup copies (.bak / .old) -> always REVIEW_FIRST (may contain user/app backups)
            ext in BACKUP_REVIEW_EXTENSIONS -> Triple(
                RiskLevel.REVIEW_FIRST,
                "Backup file (.$ext) — verify you no longer need this copy before deleting",
                80
            )

            // 4. APK installer files -> Review First (could be needed offline installer)
            ext == "apk" || ext == "apks" || ext == "xapk" -> Triple(
                RiskLevel.REVIEW_FIRST,
                if (ageDays >= 30) "APK installer package older than 30 days — review before removing"
                else "APK installer package — keep only if you plan to reinstall offline",
                86
            )

            // 5. Archives (ZIP/RAR/7z) -> Review First
            ext in ARCHIVE_EXTENSIONS -> Triple(
                RiskLevel.REVIEW_FIRST,
                "Compressed archive (.$ext) — verify contents were extracted before removing",
                78
            )

            // 6. Screenshots -> Review First (never auto-delete personal media!)
            isScreenshot && category == FileCategory.IMAGES -> Triple(
                RiskLevel.REVIEW_FIRST,
                "Screenshot detected — review manually to remove unneeded captures",
                80
            )

            // 7. Large videos / files > 20 MB -> Review First
            raw.sizeBytes >= LARGE_FILE_THRESHOLD_BYTES -> Triple(
                RiskLevel.REVIEW_FIRST,
                "Large file over 20 MB taking significant space — manual review required",
                75
            )

            // 8. Downloads folder items -> Review First (explain clearly, never call junk just for age)
            isDownloadFolder && ext !in DOCUMENT_EXTENSIONS -> Triple(
                RiskLevel.REVIEW_FIRST,
                if (ageDays >= 90) "Downloaded file from ${ageDays}d ago — review to confirm if still needed"
                else "File in Downloads folder — review before deleting",
                70
            )

            // 9. Personal photos, videos, audio, and documents -> PROTECTED by default
            category in setOf(FileCategory.IMAGES, FileCategory.VIDEOS, FileCategory.AUDIO, FileCategory.DOCUMENTS) -> Triple(
                RiskLevel.PROTECTED,
                "Personal media or document — protected from one-tap cleaning",
                99
            )

            // 10. Everything else -> PROTECTED for safety
            else -> Triple(
                RiskLevel.PROTECTED,
                "Unclassified user file — protected by conservative safety rules",
                95
            )
        }

        return ScannedFile(
            id = raw.id,
            name = raw.name,
            uriString = raw.uriString,
            absolutePath = raw.absolutePath,
            sizeBytes = raw.sizeBytes,
            lastModifiedMs = raw.lastModifiedMs,
            mimeType = raw.mimeType,
            extension = ext,
            category = category,
            riskLevel = risk,
            reason = reason,
            confidencePercent = confidence,
            source = raw.source,
            folderLabel = raw.folderLabel,
            canDeleteDirectly = raw.canDeleteDirectly,
            isScreenshot = isScreenshot
        )
    }

    private fun detectCategory(
        ext: String,
        mimeType: String,
        lowerName: String,
        isDownloadFolder: Boolean,
        isTempOrCacheContext: Boolean,
        source: FileSource
    ): FileCategory {
        val mime = mimeType.lowercase()
        return when {
            source == FileSource.APP_CACHE ||
                ext in SAFE_TEMP_EXTENSIONS ||
                (ext in CONTEXTUAL_TEMP_EXTENSIONS && isTempOrCacheContext) ||
                lowerName.startsWith(".thumbdata") ->
                FileCategory.JUNK
            ext == "apk" || ext == "apks" || ext == "xapk" || ext in ARCHIVE_EXTENSIONS ->
                FileCategory.ARCHIVES
            mime.startsWith("image/") || ext in IMAGE_EXTENSIONS ->
                FileCategory.IMAGES
            mime.startsWith("video/") || ext in VIDEO_EXTENSIONS ->
                FileCategory.VIDEOS
            mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS ->
                FileCategory.AUDIO
            ext in DOCUMENT_EXTENSIONS || mime.startsWith("text/") || mime == "application/pdf" ->
                FileCategory.DOCUMENTS
            isDownloadFolder ->
                FileCategory.DOWNLOADS
            else ->
                FileCategory.OTHER
        }
    }
}
