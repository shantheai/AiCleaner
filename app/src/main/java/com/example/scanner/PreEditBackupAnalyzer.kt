package com.example.scanner

import com.example.domain.model.FileCategory
import com.example.domain.model.PreEditBackupCandidate
import com.example.domain.model.PreEditMatchKind
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import java.util.Locale

/**
 * Pre-Edit Backup Cleaner (Strict Pair Matching + Known Editor Backup Folders).
 *
 * Identifies silent gigabytes of original pre-edit photos kept by editors:
 * 1. Strict Pair Matching: matches an original image (e.g. IMG_1234.jpg) strictly paired with
 *    an edited sibling (IMG_1234_edited.jpg, IMG_1234-EDIT.jpg, IMG_1234~2.jpg, IMG_1234-01.jpeg,
 *    IMG_1234_snapseed.jpg, IMG_1234_lr.jpg, etc.) in the same folder or linked media/editor folder
 *    with distinct content size/hash (not identical duplicates).
 * 2. Known Editor Backup Folders: identifies preserved originals/working copies inside recognized
 *    photo-editor backup folders (Snapseed, Lightroom, VSCO, PicsArt, .photoeditor, DCIM/.originals, etc.).
 *
 * Safety invariant: every candidate is ALWAYS tagged RiskLevel.REVIEW_FIRST (never SAFE_TO_CLEAN,
 * never auto-selected) and always skips RiskLevel.PROTECTED and Whitelisted items.
 */
object PreEditBackupAnalyzer {

    private val EDITED_SUFFIX_REGEX = Regex(
        """(?i)^(.+?)(?:[_\-.]edited?|[_\-.]edit\d*|[_\-.]snapseed|[_\-.]lightroom|[_\-.]lr|[_\-.]vsco|[_\-.]picsart|[_\-.]retouch|[_\-.]enhanced|[_\-.]filtered|[_\-.]hdr|~\d+|-0\d)$"""
    )

    private val EDITOR_FOLDER_LABELS: List<Pair<String, String>> = listOf(
        "/snapseed" to "Snapseed",
        "/lightroom" to "Adobe Lightroom",
        "/adobelightroom" to "Adobe Lightroom",
        "/vsco" to "VSCO",
        "/picsart" to "PicsArt",
        "/polarr" to "Polarr",
        "/afterlight" to "Afterlight",
        "/pixlr" to "Pixlr",
        "/facetune" to "Facetune",
        "/remini" to "Remini",
        "/hypic" to "Hypic",
        "/meitu" to "Meitu",
        "/.photoeditor" to "Photo Editor Backup",
        "/dcim/.originals" to "Camera Editor Originals",
        "/pictures/editor_backups" to "Editor Backups",
        "/pictures/pre_edit" to "Pre-Edit Backups"
    )

    private val EXCLUDED_SYSTEM_SEGMENTS = listOf(
        "/ai_cleaner_vault/",
        "/ai_cleaner_trash/",
        "/.thumbnails/",
        "/android/data/",
        "/android/obb/"
    )

    fun analyze(
        files: List<ScannedFile>,
        whitelistedIds: Set<String> = emptySet()
    ): List<PreEditBackupCandidate> {
        val images = files.filter { file ->
            file.category == FileCategory.IMAGES &&
                file.sizeBytes > 0L &&
                file.riskLevel != RiskLevel.PROTECTED &&
                file.id !in whitelistedIds &&
                !isExcludedPath(file.absolutePath ?: file.folderLabel)
        }
        if (images.isEmpty()) return emptyList()

        val candidatesById = LinkedHashMap<String, PreEditBackupCandidate>()

        // Strategy 1: Strict original <-> edited pair matching
        // Group potential originals by normalized stem (without extension)
        val originalsByStem = HashMap<String, MutableList<ScannedFile>>()
        val editedFiles = mutableListOf<Pair<ScannedFile, String>>() // (editedFile, originalStemLower)

        for (img in images) {
            val stem = img.name.substringBeforeLast('.', img.name).trim()
            val match = EDITED_SUFFIX_REGEX.matchEntire(stem)
            if (match != null) {
                val baseStem = match.groupValues[1].trim().lowercase(Locale.US)
                if (baseStem.length >= 3) {
                    editedFiles.add(img to baseStem)
                }
            } else {
                val normalizedStem = stem.lowercase(Locale.US)
                if (normalizedStem.length >= 3) {
                    originalsByStem.getOrPut(normalizedStem) { mutableListOf() }.add(img)
                }
            }
        }

        for ((edited, baseStem) in editedFiles) {
            val matchingOriginals = originalsByStem[baseStem] ?: continue
            val editedDir = normalizeParentDir(edited)
            val editorTag = detectEditorLabelFromNameOrPath(edited.name, edited.absolutePath ?: edited.folderLabel)

            for (original in matchingOriginals) {
                if (original.id == edited.id) continue
                if (candidatesById.containsKey(original.id)) continue

                // Must be distinct content (not an identical byte-for-byte duplicate)
                if (!isDistinctEditedVersion(original, edited)) continue

                val originalDir = normalizeParentDir(original)
                if (!areLinkedPhotoDirs(originalDir, editedDir)) continue

                val safeReviewCopy = original.copy(riskLevel = RiskLevel.REVIEW_FIRST)
                candidatesById[original.id] = PreEditBackupCandidate(
                    file = safeReviewCopy,
                    matchKind = PreEditMatchKind.STRICT_PAIR,
                    pairedEditedFileName = edited.name,
                    editorLabel = editorTag,
                    detailText = "Original paired with ${edited.name}"
                )
            }
        }

        // Strategy 2: Known photo-editor backup folders (excluding edited output files already paired)
        val editedIds = editedFiles.map { it.first.id }.toHashSet()
        for (img in images) {
            if (candidatesById.containsKey(img.id) || img.id in editedIds) continue
            val fullPath = (img.absolutePath ?: img.folderLabel).replace('\\', '/').lowercase(Locale.US)
            val editorLabel = matchKnownEditorBackupFolder(fullPath, img.name) ?: continue
            val safeReviewCopy = img.copy(riskLevel = RiskLevel.REVIEW_FIRST)
            candidatesById[img.id] = PreEditBackupCandidate(
                file = safeReviewCopy,
                matchKind = PreEditMatchKind.EDITOR_BACKUP_FOLDER,
                pairedEditedFileName = null,
                editorLabel = editorLabel,
                detailText = "Editor backup copy in $editorLabel folder"
            )
        }

        return candidatesById.values.sortedByDescending { it.file.sizeBytes }
    }

    private fun isExcludedPath(path: String?): Boolean {
        val lower = (path ?: "").replace('\\', '/').lowercase(Locale.US)
        val padded = if (lower.startsWith("/")) "$lower/" else "/$lower/"
        return EXCLUDED_SYSTEM_SEGMENTS.any { padded.contains(it) }
    }

    private fun isDistinctEditedVersion(original: ScannedFile, edited: ScannedFile): Boolean {
        if (!original.sha256.isNullOrBlank() && !edited.sha256.isNullOrBlank()) {
            return !original.sha256.equals(edited.sha256, ignoreCase = true)
        }
        return original.sizeBytes != edited.sizeBytes ||
            !original.extension.equals(edited.extension, ignoreCase = true)
    }

    private fun normalizeParentDir(file: ScannedFile): String {
        val path = (file.absolutePath ?: file.folderLabel).replace('\\', '/').lowercase(Locale.US)
        val idx = path.lastIndexOf('/')
        return if (idx > 0) path.substring(0, idx) else path
    }

    /**
     * Strict directory linkage:
     * - Same folder (e.g., DCIM/Camera -> DCIM/Camera), OR
     * - One is inside a known editor folder (e.g., Pictures/Snapseed or Pictures/Lightroom)
     *   paired with DCIM / Pictures.
     */
    private fun areLinkedPhotoDirs(originalDir: String, editedDir: String): Boolean {
        if (originalDir == editedDir) return true
        val editedInEditorFolder = EDITOR_FOLDER_LABELS.any { (segment, _) ->
            editedDir.contains(segment) || originalDir.contains(segment)
        }
        if (editedInEditorFolder) {
            val origIsMedia = originalDir.contains("/dcim") || originalDir.contains("/pictures") || originalDir.contains("camera")
            val editIsMedia = editedDir.contains("/dcim") || editedDir.contains("/pictures") || editedDir.contains("snapseed") || editedDir.contains("lightroom")
            return origIsMedia && editIsMedia
        }
        return false
    }

    private fun matchKnownEditorBackupFolder(lowerPath: String, fileName: String): String? {
        val padded = if (lowerPath.startsWith("/")) lowerPath else "/$lowerPath"
        for ((segment, label) in EDITOR_FOLDER_LABELS) {
            if (padded.contains("$segment/") || padded.endsWith(segment)) {
                // Inside dedicated original/backup folders, flag all images;
                // inside general editor export folders (Snapseed/Lightroom/VSCO/PicsArt),
                // flag files explicitly marked as backup/original/raw/dng or inside a backup subfolder
                val isDedicatedBackupDir = segment.contains("original") ||
                    segment.contains("backup") ||
                    segment.contains("pre_edit") ||
                    segment.contains(".photoeditor")
                val lowerName = fileName.lowercase(Locale.US)
                val looksLikeBackupArtifact = padded.contains("/backup") ||
                    padded.contains("/original") ||
                    padded.contains("/.originals") ||
                    lowerName.contains("original") ||
                    lowerName.contains("backup") ||
                    lowerName.endsWith(".dng") ||
                    lowerName.endsWith(".tif") ||
                    lowerName.endsWith(".tiff")
                if (isDedicatedBackupDir || looksLikeBackupArtifact) {
                    return label
                }
            }
        }
        return null
    }

    private fun detectEditorLabelFromNameOrPath(name: String, path: String): String {
        val combined = "$name $path".lowercase(Locale.US)
        return when {
            combined.contains("snapseed") || name.contains("-01.") -> "Snapseed"
            combined.contains("lightroom") || combined.contains("_lr") -> "Adobe Lightroom"
            combined.contains("vsco") -> "VSCO"
            combined.contains("picsart") -> "PicsArt"
            combined.contains("~2") || combined.contains("~3") -> "Google Photos Editor"
            else -> "Photo Editor"
        }
    }
}
