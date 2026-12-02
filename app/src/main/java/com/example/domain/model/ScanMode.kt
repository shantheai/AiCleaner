package com.example.domain.model

import androidx.compose.runtime.Immutable

/**
 * Scan depth & forensics modes for the AI Cleaner storage engine.
 * - NORMAL: Fast everyday scan (limited depth, skips non-thumbnail hidden dirs, hashes >= 512 KB).
 * - DEEP: Forensic scan (deep traversal, inspects hidden dirs, checks binary Magic Bytes for misnamed files,
 *   parses EXIF metadata, and hashes files >= 4 KB).
 */
enum class ScanMode(
    val displayName: String,
    val labelEn: String,
    val labelHi: String,
    val badgeLabel: String,
    val description: String
) {
    NORMAL(
        displayName = "Quick Scan",
        labelEn = "Quick Scan",
        labelHi = "क्विक स्कैन",
        badgeLabel = "Quick",
        description = "Fast scan • Depth 5 • .thumbnails included • Hashes files ≥ 512 KB"
    ),
    DEEP(
        displayName = "Deep Scan",
        labelEn = "Deep Scan",
        labelHi = "डीप स्कैन",
        badgeLabel = "Thorough",
        description = "Thorough scan • Depth 16 • Hidden files + binary headers + EXIF • Hashes ≥ 4 KB"
    )
}

@Immutable
data class ScannerConfig(
    val mode: ScanMode = ScanMode.NORMAL,
    val maxDepth: Int = 5,
    val maxExternalFiles: Int = 25_000,
    val includeHiddenFiles: Boolean = false,
    val minSizeForHashing: Long = 512L * 1024L,
    val checkMagicBytes: Boolean = false,
    val parseExif: Boolean = false
) {
    companion object {
        const val QUICK_MAX_FILES = 25_000
        const val DEEP_MAX_FILES = 60_000

        fun forMode(mode: ScanMode): ScannerConfig = when (mode) {
            ScanMode.NORMAL -> ScannerConfig(
                mode = ScanMode.NORMAL,
                maxDepth = 5,
                maxExternalFiles = QUICK_MAX_FILES,
                includeHiddenFiles = false,
                minSizeForHashing = 512L * 1024L,
                checkMagicBytes = false,
                parseExif = false
            )
            ScanMode.DEEP -> ScannerConfig(
                mode = ScanMode.DEEP,
                maxDepth = 16,
                maxExternalFiles = DEEP_MAX_FILES,
                includeHiddenFiles = true,
                minSizeForHashing = 4L * 1024L,
                checkMagicBytes = true,
                parseExif = true
            )
        }
    }
}
