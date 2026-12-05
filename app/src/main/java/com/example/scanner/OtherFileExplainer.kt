package com.example.scanner

import com.example.domain.model.FileCategory
import com.example.domain.model.OtherFileExplanation
import com.example.domain.model.OtherFileSafetyHint
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import java.io.File
import java.util.Locale

/**
 * Literal, unit-tested auto-exclusion policy for the "Demystify Other" screen.
 * Android 11+ already restricts /Android/data and /Android/obb at the OS level,
 * so this policy explicitly protects /Android/ leftovers, system paths, hidden dotfiles,
 * cryptographic keystores, and active SQLite/database sidecars in shared storage.
 */
object OtherFileExclusionPolicy {

    val PROTECTED_PATH_SEGMENTS: List<String> = listOf(
        "/android/data/",
        "/android/obb/",
        "/android/media/",
        "/android/obj/",
        "/lost.dir/",
        "/.android_secure/",
        "/system/",
        "/data/",
        "/proc/",
        "/vendor/",
        "/oem/",
        "/odm/",
        "/apex/",
        "/mnt/",
        "/dev/",
        "/ai_cleaner_vault/",
        "/ai_cleaner_trash/"
    )

    val PROTECTED_EXTENSIONS: Set<String> = setOf(
        "keystore", "jks", "bks", "p12", "pfx",
        "key", "pem", "der", "crt",
        "db-wal", "db-shm", "db-journal",
        "crypt14", "crypt15", "lck", "lock"
    )

    val PROTECTED_EXACT_NAMES: Set<String> = setOf(
        ".nomedia",
        ".thumbnails",
        ".trash",
        ".trashed",
        "desktop.ini",
        "thumbs.db"
    )

    /**
     * Returns true if the file MUST be automatically excluded from "Demystify Other"
     * selection/deletion because it belongs to a protected OS directory, hidden dotfile/dot-folder,
     * keystore, active database sidecar, or RiskLevel.PROTECTED.
     */
    fun isAutoExcluded(file: ScannedFile): Boolean {
        if (file.riskLevel == RiskLevel.PROTECTED) return true
        return isProtectedPathOrName(
            path = file.absolutePath ?: file.folderLabel,
            fileName = file.name,
            extension = file.extension
        )
    }

    fun isProtectedPathOrName(
        path: String?,
        fileName: String,
        extension: String = ""
    ): Boolean {
        val lowerName = fileName.trim().lowercase(Locale.US)
        if (lowerName.isBlank()) return true
        if (lowerName.startsWith(".")) return true
        if (lowerName in PROTECTED_EXACT_NAMES) return true

        val normalizedExt = extension.trim().lowercase(Locale.US).removePrefix(".")
        if (normalizedExt in PROTECTED_EXTENSIONS) return true
        if (PROTECTED_EXTENSIONS.any { lowerName.endsWith(".$it") }) return true

        val normalizedPath = (path ?: "")
            .replace('\\', '/')
            .lowercase(Locale.US)
        if (normalizedPath.isNotBlank()) {
            val paddedPath = if (normalizedPath.startsWith("/")) "$normalizedPath/" else "/$normalizedPath/"
            if (PROTECTED_PATH_SEGMENTS.any { segment -> paddedPath.contains(segment) }) {
                return true
            }
            val segments = normalizedPath.split('/').filter { it.isNotBlank() }
            if (segments.any { seg -> seg.startsWith(".") }) {
                return true
            }
        }
        return false
    }
}

/**
 * Pure-JVM explainer for FileCategory.OTHER files.
 * Combines MagicBytesDetector true-format headers with extension and folder context
 * to give plain-language "Why this exists" guidance.
 */
object OtherFileExplainer {

    data class InspectionSummary(
        val removableItems: List<OtherFileExplanation>,
        val autoExcludedCount: Int,
        val totalRemovableBytes: Long
    )

    /**
     * Inspects all [FileCategory.OTHER] files ranked largest-first.
     * Pass [magicTypeResolver] to inject MagicBytesDetector on IO threads or mock headers in JVM tests.
     */
    fun inspect(
        files: List<ScannedFile>,
        whitelistedIds: Set<String> = emptySet(),
        magicTypeResolver: (ScannedFile) -> String? = ::defaultMagicResolver
    ): InspectionSummary {
        val otherFiles = files
            .filter { it.category == FileCategory.OTHER }
            .sortedByDescending { it.sizeBytes }

        var excludedCount = 0
        val removable = mutableListOf<OtherFileExplanation>()

        for (file in otherFiles) {
            if (file.id in whitelistedIds || OtherFileExclusionPolicy.isAutoExcluded(file)) {
                excludedCount++
                continue
            }
            val magicType = magicTypeResolver(file)
            removable.add(explain(file, magicType))
        }

        return InspectionSummary(
            removableItems = removable,
            autoExcludedCount = excludedCount,
            totalRemovableBytes = removable.sumOf { it.file.sizeBytes }
        )
    }

    private const val MAGIC_NONE_SENTINEL = "__NONE__"

    fun magicCacheKey(file: ScannedFile): String =
        "${file.id}|${file.sizeBytes}|${file.lastModifiedMs}"

    /**
     * Inspects [FileCategory.OTHER] files while caching binary magic-byte header reads by
     * `(id, sizeBytes, lastModifiedMs)` so post-clean refreshes avoid re-reading disk headers
     * for unchanged files, while pruning entries no longer present in [files].
     */
    fun inspectWithCache(
        files: List<ScannedFile>,
        cache: MutableMap<String, String>,
        whitelistedIds: Set<String> = emptySet(),
        magicTypeResolver: (ScannedFile) -> String? = ::defaultMagicResolver
    ): InspectionSummary {
        val activeKeys = HashSet<String>()
        for (file in files) {
            if (file.category == FileCategory.OTHER) {
                activeKeys.add(magicCacheKey(file))
            }
        }
        cache.keys.retainAll(activeKeys)

        return inspect(
            files = files,
            whitelistedIds = whitelistedIds,
            magicTypeResolver = { file ->
                val key = magicCacheKey(file)
                val cached = cache[key]
                if (cached != null) {
                    if (cached == MAGIC_NONE_SENTINEL) null else cached
                } else {
                    val detected = magicTypeResolver(file)
                    cache[key] = detected ?: MAGIC_NONE_SENTINEL
                    detected
                }
            }
        )
    }

    fun explain(file: ScannedFile, detectedMagicType: String?): OtherFileExplanation {
        val ext = file.extension.trim().lowercase(Locale.US).removePrefix(".")
        val lowerName = file.name.lowercase(Locale.US)
        val folderLower = (file.absolutePath ?: file.folderLabel).lowercase(Locale.US)

        if (OtherFileExclusionPolicy.isAutoExcluded(file)) {
            return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = detectedMagicType ?: ext.uppercase(Locale.US).ifBlank { "Protected" },
                whyExistsEn = "Protected OS, hidden, or active app database file — excluded automatically.",
                whyExistsHi = "यह सुरक्षित सिस्टम या सक्रिय ऐप डेटाबेस फ़ाइल है — स्वतः सुरक्षित रखी गई।",
                safetyHint = OtherFileSafetyHint.PROTECTED_EXCLUDED,
                isAutoExcluded = true
            )
        }

        // 1. Magic-bytes verified true format first (catches disguised .dat/.bin/extensionless blobs)
        when (detectedMagicType) {
            "SQLITE" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "SQLite Database",
                whyExistsEn = "An app database or offline backup (verified by binary header). Keep if you still use the app that created it.",
                whyExistsHi = "यह किसी ऐप का डेटाबेस या ऑफ़लाइन बैकअप है। यदि ऐप अभी उपयोग में है तो इसे रखें।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
            "ZIP/APK", "RAR", "7Z", "GZIP", "BZIP2", "XZ" -> {
                val badge = if (ext.isBlank() || ext in setOf("dat", "bin", "tmp", "cache")) {
                    "Disguised $detectedMagicType Archive"
                } else {
                    "$detectedMagicType Archive"
                }
                return OtherFileExplanation(
                    file = file,
                    detectedMagicType = detectedMagicType,
                    formatBadge = badge,
                    whyExistsEn = "Compressed package or bundle left behind by a download, game, or app export. Safe to review if already unpacked.",
                    whyExistsHi = "डाउनलोड या ऐप एक्सपोर्ट का संपीड़ित पैकेज। यदि पहले निकाला जा चुका है तो हटाने योग्य।",
                    safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
                )
            }
            "JPEG", "PNG", "GIF", "WEBP", "HEIC/HEIF", "AVIF", "BMP", "TIFF" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Hidden $detectedMagicType Image",
                whyExistsEn = "An image stored without a standard photo extension (often a cached thumbnail, sticker, or messenger preview).",
                whyExistsHi = "बिना सामान्य फ़ोटो एक्सटेंशन के सहेजी गई छवि (अक्सर कैश थंबनेल या प्रीव्यू)।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            "MP4/MOV", "MKV/WEBM", "AVI", "MP3", "FLAC", "OGG", "WAV" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Media Blob ($detectedMagicType)",
                whyExistsEn = "Audio or video stream cached under a generic filename by a media player, browser, or messaging app.",
                whyExistsHi = "मीडिया प्लेयर या मैसेजिंग ऐप द्वारा सामान्य नाम से कैश किया गया ऑडियो या वीडियो।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            "PDF", "RTF" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Hidden $detectedMagicType Document",
                whyExistsEn = "A document saved with an unusual extension. Open or verify before deleting.",
                whyExistsHi = "असामान्य एक्सटेंशन से सहेजा गया दस्तावेज़। हटाने से पहले जांचें।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
            "WOFF2" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Web Font (WOFF2)",
                whyExistsEn = "Cached font file saved by a browser, theme, or document editor.",
                whyExistsHi = "ब्राउज़र या एडिटर द्वारा कैश की गई फ़ॉन्ट फ़ाइल।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            "DEX", "ELF", "EXE/PE" -> return OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Binary Executable ($detectedMagicType)",
                whyExistsEn = "Compiled executable or installer payload outside normal app storage. Review carefully before removing.",
                whyExistsHi = "सामान्य ऐप स्टोरेज से बाहर की बाइनरी या इंस्टॉलर फ़ाइल। सावधानी से जांचें।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
        }

        // 2. Extension & path heuristics when magic bytes are plain text or proprietary
        return when {
            ext in setOf("log", "tmp", "temp", "bak", "old", "cache", "dmp", "crash", "trace") ||
                lowerName.contains("cache") || lowerName.contains("log") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = ext.uppercase(Locale.US).ifBlank { "TEMP/LOG" },
                whyExistsEn = "Diagnostic log, crash dump, or leftover temporary file created by an app. Usually safe to remove.",
                whyExistsHi = "ऐप द्वारा बनाई गई लॉग या अस्थायी फ़ाइल। सामान्यतः हटाना सुरक्षित है।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            ext in setOf("srt", "vtt", "ass", "ssa", "sub", "lrc") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Subtitles / Lyrics",
                whyExistsEn = "Subtitle or lyrics sidecar file for a video or song. Safe to remove if you already deleted the matching media.",
                whyExistsHi = "वीडियो या गाने की सबटाइटल/लिरिक्स फ़ाइल। यदि मूल मीडिया हटा दिया है तो इसे हटा सकते हैं।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            ext in setOf("ttf", "otf", "woff") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Font File",
                whyExistsEn = "Custom font package downloaded for a theme, launcher, or design app.",
                whyExistsHi = "थीम या डिज़ाइन ऐप के लिए डाउनलोड की गई फ़ॉन्ट फ़ाइल।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            ext in setOf("mbtiles", "map", "gpx", "kml", "kmz", "osm") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Offline Map / GPS",
                whyExistsEn = "Offline map tiles or GPS route track saved by a navigation or fitness app.",
                whyExistsHi = "नेविगेशन या फिटनेस ऐप का ऑफ़लाइन मैप या GPS ट्रैक डेटा।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
            ext in setOf("json", "xml", "yaml", "yml", "ini", "cfg", "conf", "properties", "plist") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Config / Export (${ext.uppercase(Locale.US)})",
                whyExistsEn = "Settings export or structured app configuration file. Keep if it is a backup you still need.",
                whyExistsHi = "ऐप सेटिंग्स या कॉन्फ़िगरेशन एक्सपोर्ट फ़ाइल। यदि यह आपका बैकअप है तो इसे सुरक्षित रखें।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
            ext in setOf("torrent") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = "Torrent Metadata",
                whyExistsEn = "Small metadata file used to start a torrent download. Safe to delete once your download finished.",
                whyExistsHi = "टॉरेंट डाउनलोड शुरू करने की मेटाडेटा फ़ाइल। डाउनलोड पूरा होने के बाद इसे हटा सकते हैं।",
                safetyHint = OtherFileSafetyHint.SAFE_TO_REVIEW
            )
            ext in setOf("vcf", "ics") -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = if (ext == "vcf") "Contacts Backup" else "Calendar Invite",
                whyExistsEn = if (ext == "vcf") {
                    "Exported contacts backup (.vcf). Verify your contacts are already imported before deleting."
                } else {
                    "Calendar event invite (.ics). Safe to remove once added to your calendar."
                },
                whyExistsHi = if (ext == "vcf") {
                    "संपर्क बैकअप (.vcf)। हटाने से पहले जांचें कि संपर्क पहले से सुरक्षित हैं।"
                } else {
                    "कैलेंडर आमंत्रण (.ics)। कैलेंडर में जोड़ने के बाद हटाया जा सकता है।"
                },
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
            ext in setOf("dat", "bin", "pak", "idx", "raw", "blob") || ext.isBlank() -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = if (ext.isBlank()) "Extensionless Data" else "Data Blob (.${ext})",
                whyExistsEn = if (folderLower.contains("download")) {
                    "Incomplete download or generic binary file inside Downloads. Safe to review if you don't recognize it."
                } else {
                    "Proprietary app data or cached asset stored outside standard media folders. Check the folder name before removing."
                },
                whyExistsHi = "किसी ऐप का डेटा या अधूरा डाउनलोड। हटाने से पहले फ़ोल्डर का नाम जांचें।",
                safetyHint = if (folderLower.contains("download")) {
                    OtherFileSafetyHint.SAFE_TO_REVIEW
                } else {
                    OtherFileSafetyHint.APP_DATA_CAUTION
                }
            )
            else -> OtherFileExplanation(
                file = file,
                detectedMagicType = detectedMagicType,
                formatBadge = ".${ext.uppercase(Locale.US)} File",
                whyExistsEn = "Uncommon file format stored in ${file.folderLabel.ifBlank { "shared storage" }}. Inspect the folder before moving to Safe Trash.",
                whyExistsHi = "${file.folderLabel.ifBlank { "स्टोरेज" }} में सहेजी गई असामान्य फ़ाइल। Safe Trash में भेजने से पहले जांचें।",
                safetyHint = OtherFileSafetyHint.APP_DATA_CAUTION
            )
        }
    }

    private fun defaultMagicResolver(file: ScannedFile): String? {
        val path = file.absolutePath ?: return null
        val target = File(path)
        return MagicBytesDetector.getFileTypeFromMagicBytes(target)
    }
}
