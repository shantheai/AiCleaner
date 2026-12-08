package com.example.domain.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.core.net.toUri

/**
 * Curated 6-Theme Appearance Gallery:
 * - Aurora Frosted Liquid Glass (Default)
 * - 4 Dark Frosted Liquid Glass themes (AMOLED, Midnight, Soft Slate, Emerald)
 * - 1 Normal non-glass theme (Crisp Emerald Light)
 */
enum class AppThemeMode(val id: String, val displayName: String, val subtitle: String) {
    CRYSTAL_LIGHT("crystal_light", "Crisp Light", "Airy lavender-white canvas with clear frosted glass"),
    LIQUID_GLASS("liquid_glass", "Aurora Glass", "Midnight slate with cobalt, violet, amber & gold refraction (Default)"),
    OBSIDIAN_AURORA("obsidian_aurora", "Midnight Glass", "Deep violet-indigo slate with luminous glass"),
    AMOLED_BLACK("amoled_black", "AMOLED Glass", "Pure OLED black with crisp specular rims"),
    OBSIDIAN_PURE("obsidian_pure", "Soft Slate", "Elevated neutral graphite with cool frosted panes"),
    EMERALD_INTELLIGENCE("emerald_intelligence", "Emerald Glass", "Deep forest slate with emerald refraction"),
    SYSTEM_DYNAMIC("system_dynamic", "Follow System", "Matches Android system theme & dynamic colors")
}

enum class AiCoreState {
    IDLE,
    SCANNING,
    ANALYSING,
    FOUND,
    WARNING,
    CLEANING,
    COMPLETE,
    ERROR
}

enum class RiskLevel(val labelEn: String, val labelHi: String) {
    SAFE_TO_CLEAN("Safe to clean", "साफ़ करने के लिए सुरक्षित"),
    REVIEW_FIRST("Review first", "पहले जांचें"),
    PROTECTED("Protected", "सुरक्षित (Protected)")
}

enum class FileCategory(val labelEn: String, val labelHi: String) {
    APPS("Apps", "ऐप्स"),
    VIDEOS("Videos", "वीडियो"),
    IMAGES("Images", "फ़ोटो"),
    AUDIO("Audio", "ऑडियो"),
    DOCUMENTS("Documents", "दस्तावेज़"),
    DOWNLOADS("Downloads", "डाउनलोड्स"),
    ARCHIVES("Archives", "आर्काइव (ZIP/APK)"),
    JUNK("Temporary & Junk", "अस्थायी फ़ाइलें"),
    OTHER("Other", "अन्य")
}

enum class StorageHealth(val labelEn: String, val labelHi: String) {
    GOOD("Good", "अच्छी स्थिति"),
    GETTING_FULL("Getting Full", "जगह भर रही है"),
    CRITICAL("Critical", "बहुत कम जगह")
}

enum class ScanStage(val labelEn: String, val labelHi: String) {
    IDLE("Ready to scan", "स्कैन के लिए तैयार"),
    DISCOVERING("Discovering accessible files...", "फ़ाइलें खोजी जा रही हैं..."),
    ANALYSING("Analysing media, videos, docs & leftovers...", "मीडिया, वीडियो, दस्तावेज़ और अवशेष विश्लेषण..."),
    CLASSIFYING("Classifying Safe, Review & Protected...", "सुरक्षा वर्गीकरण हो रहा है..."),
    HASHING_DUPLICATES("Hashing & detecting duplicates...", "डुप्लीकेट फ़ाइलें जांची जा रही हैं..."),
    CALCULATING("Calculating recoverable space...", "बचत की गणना हो रही है..."),
    READY("Scan complete", "स्कैन पूरा हुआ")
}

enum class FileSource {
    APP_CACHE,
    EXTERNAL_STORAGE,
    SAF_FOLDER,
    PHOTO_PICKER
}

enum class ApkInstallStatus(val label: String) {
    ALREADY_INSTALLED("Already Installed"),
    OLDER_VERSION("Older Installer"),
    UPDATE_AVAILABLE("Newer Update"),
    NOT_INSTALLED("Not Installed")
}

enum class MessengerApp(val displayName: String) {
    WHATSAPP("WhatsApp"),
    WHATSAPP_BUSINESS("WhatsApp Business"),
    TELEGRAM("Telegram")
}

enum class MessengerMediaKind(val displayName: String) {
    SENT_MEDIA("Sent Media"),
    RECEIVED_MEDIA("Received Media"),
    VOICE_NOTES("Voice Notes & Audio"),
    DOCUMENTS("Documents"),
    STICKERS_STATUS("Stickers & Statuses")
}

enum class SensitiveDocKind(val label: String, val defaultProtect: Boolean) {
    ID_CARD("Government ID / Passport", true),
    FINANCIAL("Bank / Tax / Statement", true),
    OTP_SCREENSHOT("OTP / Verification Code", false),
    RECEIPT_TICKET("Bill / Ticket / Invoice", false)
}

enum class CleaningProfile(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    QUICK_DAILY("Quick Daily", "Safe junk, .thumbnails bloat & 0-byte stubs", "Fast"),
    DEEP_MONTHLY("Deep Monthly", "Safe junk + installed APKs + old OTP screenshots + empty folders", "Thorough"),
    LOW_SPACE_RESCUE("Low Space Rescue", "Safe junk + exact duplicates + WhatsApp Sent media", "Max Space"),
    PRIVACY_SCRUB("Privacy Scrub", "Clean OTP screenshots, temporary caches & review EXIF GPS", "Private")
}

enum class PinAuthOutcome {
    NOT_CONFIGURED,
    PRIMARY_VAULT,
    DECOY_VAULT,
    INVALID,
    LOCKED_OUT
}

@Immutable
data class SwipeSessionSnapshot(
    val activeFilterName: String = "SMART",
    val selectedMonth: String? = null,
    val reviewedIds: Set<String> = emptySet(),
    val queuedTrashIds: Set<String> = emptySet(),
    val vaultedCount: Int = 0
) {
    val hasSavedProgress: Boolean
        get() = reviewedIds.isNotEmpty() || queuedTrashIds.isNotEmpty() || vaultedCount > 0
}

@Immutable
data class DeviceStorageSummary(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val volumeCount: Int = 1,
    val hasRemovableStorage: Boolean = false
) {
    val usedPercent: Int
        get() = if (totalBytes > 0L) ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100) else 0

    val health: StorageHealth
        get() = when {
            usedPercent >= 90 -> StorageHealth.CRITICAL
            usedPercent >= 75 -> StorageHealth.GETTING_FULL
            else -> StorageHealth.GOOD
        }
}

@Immutable
data class ScannedFile(
    val id: String,
    val name: String,
    val uriString: String,
    val absolutePath: String? = null,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val extension: String,
    val category: FileCategory,
    val riskLevel: RiskLevel,
    val reason: String,
    val confidencePercent: Int,
    val source: FileSource,
    val folderLabel: String,
    val canDeleteDirectly: Boolean,
    val isScreenshot: Boolean = false,
    val isBlurryCandidate: Boolean = false,
    val isDarkOrOverexposed: Boolean = false,
    val isCorruptedMedia: Boolean = false,
    val isThumbnailBloat: Boolean = false,
    val isZeroByteStub: Boolean = false,
    val sharpnessScore: Double? = null,
    val sha256: String? = null,
    val apkPackageName: String? = null,
    val apkVersionName: String? = null,
    val apkInstallStatus: ApkInstallStatus? = null,
    val messengerApp: MessengerApp? = null,
    val messengerKind: MessengerMediaKind? = null,
    val aiLabel: String? = null,
    val aiCategory: String? = null,
    val aiConfidencePercent: Int? = null
) {
    val uri: Uri get() = uriString.toUri()
}

// Note (P0-7 Audit): Classes containing kotlin.collections.List use @Stable rather than @Immutable
// because standard Kotlin List is a read-only interface rather than a guaranteed persistent immutable list.
@Stable
data class DuplicateGroup(
    val hash: String,
    val files: List<ScannedFile>,
    val reliableOriginalId: String?
) {
    val totalSizeBytes: Long get() = files.sumOf { it.sizeBytes }
    val potentialSavingsBytes: Long
        get() = if (files.size > 1) files.drop(1).sumOf { it.sizeBytes } else 0L
}

@Stable
data class SimilarMediaGroup(
    val groupId: String,
    val files: List<ScannedFile>,
    val bestPickFileId: String? = null,
    val reason: String
) {
    val totalSizeBytes: Long get() = files.sumOf { it.sizeBytes }
}

@Stable
data class VideoSimilarGroup(
    val groupId: String,
    val files: List<ScannedFile>,
    val durationSec: Long,
    val bestPickFileId: String?,
    val reason: String
) {
    val totalSizeBytes: Long get() = files.sumOf { it.sizeBytes }
    val potentialSavingsBytes: Long
        get() = if (files.size > 1) files.filter { it.id != bestPickFileId }.sumOf { it.sizeBytes } else 0L
}

@Immutable
data class SensitiveDocCandidate(
    val file: ScannedFile,
    val kind: SensitiveDocKind,
    val detectedHint: String,
    val recommendedProtect: Boolean
)

@Immutable
data class ResidualFolderInfo(
    val folderPath: String,
    val displayName: String,
    val suspectedPackage: String,
    val fileCount: Int,
    val totalBytes: Long
)

@Immutable
data class FolderSizeInfo(
    val folderPath: String,
    val fileCount: Int,
    val totalBytes: Long,
    val recoverableBytes: Long
)

@Stable
data class AppPermissionAuditInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val dangerousPermissions: List<String>,
    val riskScore: Int,
    val riskLabel: String
)

@Stable
data class HighPrivilegeAppInfo(
    val packageName: String,
    val appName: String,
    val capabilities: List<String>
)

@Immutable
data class ExifMetadataSummary(
    val hasExif: Boolean,
    val hasGps: Boolean,
    val hasCameraTag: Boolean,
    val exifBytesEstimate: Int,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val cameraModel: String? = null
)

@Immutable
data class OfflineMapArchiveState(
    val importedArchiveNames: List<String> = emptyList(),
    val activeTileSourceLabel: String = "Built-in Offline Editorial Grid",
    val archiveDirectoryPath: String = ""
) {
    val hasCustomArchives: Boolean get() = importedArchiveNames.isNotEmpty()
}

@Immutable
data class OfflineUpdateState(
    val hasCustomModel: Boolean = false,
    val customModelSizeBytes: Long = 0L,
    val hasCustomLabels: Boolean = false,
    val hasCustomSignatures: Boolean = false,
    val customSignaturesSizeBytes: Long = 0L,
    val lastUpdatedMs: Long = 0L
) {
    val hasAnyCustomPack: Boolean get() = hasCustomModel || hasCustomLabels || hasCustomSignatures
}

@Stable
data class VcfContactEntry(
    val rawCard: String,
    val fullName: String,
    val phones: List<String>,
    val emails: List<String>
)

@Immutable
data class VcfAnalysisResult(
    val sourceLabel: String = "",
    val totalContacts: Int = 0,
    val duplicateNumberCount: Int = 0,
    val duplicateNameCount: Int = 0,
    val emptyContactCount: Int = 0,
    val uniqueMergedCount: Int = 0,
    val cleanedVcfContent: String = ""
)

@Immutable
data class IcsAnalysisResult(
    val sourceLabel: String = "",
    val totalEvents: Int = 0,
    val duplicateEventCount: Int = 0,
    val uniqueEventCount: Int = 0,
    val cleanedIcsContent: String = ""
)

@Immutable
data class ForecastDataPoint(
    val dayOffset: Float,
    val usedPercent: Float,
    val usedBytes: Long
)

@Stable
data class StorageForecastReport(
    val hasEnoughData: Boolean = false,
    val dailyGrowthBytes: Long = 0L,
    val slopeBytesPerDay: Double = 0.0,
    val interceptBytes: Double = 0.0,
    val estimatedDaysUntilFull: Int? = null,
    val recommendedCleanTodayBytes: Long = 0L,
    val headline: String = "Collect at least 2 storage snapshots to predict trends.",
    val isGrowing: Boolean = false,
    val actualPoints: List<ForecastDataPoint> = emptyList(),
    val projectedPoints: List<ForecastDataPoint> = emptyList()
)

@Stable
data class IntegrityVerificationReport(
    val folderLabel: String = "",
    val totalChecked: Int = 0,
    val intactCount: Int = 0,
    val modifiedPaths: List<String> = emptyList(),
    val missingPaths: List<String> = emptyList(),
    val newFilesRecorded: Int = 0,
    val csvReport: String = ""
)

@Immutable
data class DecryptedVaultNote(
    val id: Long,
    val title: String,
    val body: String,
    val updatedAtMs: Long,
    val isDecoy: Boolean
)

@Immutable
data class DecryptedTotpEntry(
    val id: Long,
    val issuer: String,
    val accountLabel: String,
    val secretBase32: String,
    val periodSec: Int = 30,
    val digits: Int = 6,
    val isDecoy: Boolean = false
)

@Immutable
data class ScanProgressState(
    val isScanning: Boolean = false,
    val stage: ScanStage = ScanStage.IDLE,
    val filesChecked: Int = 0,
    val categoriesFound: Int = 0,
    val duplicateGroupsDetected: Int = 0,
    val duplicateFilesScanned: Int = 0,
    val duplicatePotentialBytes: Long = 0L,
    val recoverableBytesSoFar: Long = 0L,
    val currentFileLabel: String = "",
    val wasCancelled: Boolean = false
)

@Stable
data class ScanResultSummary(
    val timestampMs: Long = 0L,
    val files: List<ScannedFile> = emptyList(),
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val similarMediaGroups: List<SimilarMediaGroup> = emptyList(),
    val videoSimilarGroups: List<VideoSimilarGroup> = emptyList(),
    val sensitiveDocCandidates: List<SensitiveDocCandidate> = emptyList(),
    val residualFolders: List<ResidualFolderInfo> = emptyList(),
    val thumbnailBloatFiles: List<ScannedFile> = emptyList(),
    val zeroByteFiles: List<ScannedFile> = emptyList(),
    val blurryFiles: List<ScannedFile> = emptyList(),
    val darkOrOverexposedFiles: List<ScannedFile> = emptyList(),
    val corruptedMediaFiles: List<ScannedFile> = emptyList(),
    val emptyFolders: List<String> = emptyList(),
    val folderSummaries: List<FolderSizeInfo> = emptyList(),
    val safeToCleanBytes: Long = 0L,
    val reviewFirstBytes: Long = 0L,
    val protectedBytes: Long = 0L,
    val hasCompletedScan: Boolean = false,
    val scanMode: ScanMode = ScanMode.NORMAL,
    val misnamedFilesCount: Int = 0,
    val elapsedDurationMs: Long = 0L,
    val coverageSummary: String = "",
    val skippedCategoriesNote: String? = null,
    val wasFileScanTruncated: Boolean = false,
    val scannedFileCap: Int? = null
) {
    val potentiallyRecoverableBytes: Long get() = safeToCleanBytes + reviewFirstBytes
    val safeFiles: List<ScannedFile> get() = files.filter { it.riskLevel == RiskLevel.SAFE_TO_CLEAN }
    val reviewFiles: List<ScannedFile> get() = files.filter { it.riskLevel == RiskLevel.REVIEW_FIRST }
    val protectedFiles: List<ScannedFile> get() = files.filter { it.riskLevel == RiskLevel.PROTECTED }
    val messengerFiles: List<ScannedFile> get() = files.filter { it.messengerApp != null }
}

@Immutable
data class CleanProgressState(
    val isCleaning: Boolean = false,
    val processedCount: Int = 0,
    val totalToClean: Int = 0,
    val freedBytesSoFar: Long = 0L,
    val currentItemName: String = ""
)

@Immutable
data class CleanResultSummary(
    val timestampMs: Long = 0L,
    val filesRemoved: Int = 0,
    val bytesFreed: Long = 0L,
    val duplicateGroupsReviewed: Int = 0,
    val failedCount: Int = 0,
    val protectedFilesTouched: Int = 0,
    val movedToTrashCount: Int = 0,
    val wasCancelled: Boolean = false,
    val requestedCount: Int = 0,
    val skippedCount: Int = 0,
    val measuredFreeSpaceDeltaBytes: Long? = null
)

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val apkSizeBytes: Long,
    val appDataBytes: Long? = null,
    val cacheBytes: Long? = null,
    val isSystemApp: Boolean,
    val lastUpdatedMs: Long,
    val lastUsedMs: Long = 0L
) {
    val totalReportedBytes: Long
        get() = apkSizeBytes + (appDataBytes ?: 0L) + (cacheBytes ?: 0L)

    fun isDormant(daysThreshold: Int = 30, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isSystemApp || lastUsedMs <= 0L) return false
        val daysUnused = (nowMs - lastUsedMs) / (1000L * 60L * 60L * 24L)
        return daysUnused >= daysThreshold
    }
}

@Immutable
data class CacheClearSessionState(
    val isRunning: Boolean = false,
    val totalApps: Int = 0,
    val processedApps: Int = 0,
    val clearedApps: Int = 0,
    val estimatedCacheFreedBytes: Long = 0L,
    val currentAppName: String = "",
    val currentPackageName: String = "",
    val lastSummaryMessage: String? = null
)

@Immutable
data class DeviceHealthReport(
    val batteryLevelPercent: Int = 0,
    val batteryTempCelsius: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val batteryCurrentMa: Float? = null,
    val batteryCurrentFormatted: String = "N/A",
    val batteryWattageWatts: Float? = null,
    val batteryPlugTypeLabel: String = "Battery",
    val chargingSpeedLabel: String = "Discharging",
    val isSlowOrBadCableSuspected: Boolean = false,
    val estimatedMinutesToFull: Int? = null,
    val batteryHealthPercentEstimate: Int = 0,
    val batteryHealthLabel: String = "Unavailable",
    val batteryStatusLabel: String = "Unknown",
    val batteryTech: String = "Li-ion",
    val batteryCycleCount: Int? = null,
    val batteryChargeCounterMah: Int? = null,
    val batteryDesignCapacityMah: Int? = null,
    val batteryEstimatedCapacityMah: Int? = null,
    val batterySnapshotTimestampMs: Long = 0L,
    val thermalStatusLabel: String = "Nominal",
    val isThermalThrottling: Boolean = false,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val ramLowMemoryThresholdBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val deviceModel: String = "",
    val androidVersionLabel: String = "",
    val cpuCores: Int = 0,
    val writeSpeedMBps: Double? = null,
    val readSpeedMBps: Double? = null,
    val randomWriteIops: Int? = null,
    val randomReadIops: Int? = null,
    val ramCopySpeedGBps: Double? = null,
    val ramLatencyNs: Double? = null,
    val cpuThroughputMBps: Double? = null,
    val benchmarkDurationSec: Double? = null,
    val benchmarkSizeMb: Int? = null,
    val benchmarkRamGb: Double? = null,
    val storageTierLabel: String? = null,
    val isPlayProtectClean: Boolean = true,
    val hasInternetPermission: Boolean = false,
    val adbEnabled: Boolean = false,
    val developerOptionsEnabled: Boolean = false,
    val rootOrCustomRomIndicator: String = "Standard Release Build",
    val activeVpnInterface: String? = null
)

@Immutable
data class MemoryTrimResult(
    val packagesTrimmed: Int,
    val availableBeforeBytes: Long,
    val availableAfterBytes: Long,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val signedDeltaBytes: Long get() = availableAfterBytes - availableBeforeBytes
    val reclaimedBytes: Long get() = signedDeltaBytes.coerceAtLeast(0L)
}

@Immutable
data class HardwareBenchmarkProgress(
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val stageLabel: String = "",
    val liveSpeedLabel: String = "",
    val elapsedSeconds: Double = 0.0,
    val throughputSamples: List<Float> = emptyList()
)

@Stable
data class PendingMediaDeleteRequest(
    val uris: List<Uri>,
    val fileIds: Set<String>,
    val totalBytes: Long,
    val duplicateGroupsReviewed: Int = 0
)

@Stable
data class BestPhotoRanking(
    val bestFileId: String?,
    val scoresByFileId: Map<String, Int> = emptyMap(),
    val resolutionsByFileId: Map<String, String> = emptyMap(),
    val reasonSummary: String = ""
)

@Immutable
data class CompressionResult(
    val originalBytes: Long,
    val compressedBytes: Long,
    val outputPath: String,
    val savedBytes: Long,
    val savedPercent: Int,
    val operationLabel: String = "Compressed"
)

@Stable
data class BatchCompressionSummary(
    val totalProcessed: Int,
    val succeededCount: Int,
    val totalOriginalBytes: Long,
    val totalCompressedBytes: Long,
    val totalSavedBytes: Long,
    val outputFolderPath: String,
    val processedFileIds: Set<String>
) {
    val savedPercent: Int
        get() = if (totalOriginalBytes > 0L) {
            ((totalSavedBytes * 100.0) / totalOriginalBytes).toInt().coerceIn(0, 99)
        } else 0
}

@Immutable
data class FileAgeBucket(
    val key: String,
    val label: String,
    val fileCount: Int,
    val totalBytes: Long,
    val minAgeDays: Int,
    val maxAgeDays: Int?
)

@Immutable
data class ExtensionUsageStat(
    val extension: String,
    val fileCount: Int,
    val totalBytes: Long
)

@Immutable
data class SmartRecommendation(
    val id: String,
    val title: String,
    val description: String,
    val sizeLabel: String,
    val riskLevel: RiskLevel,
    val actionTarget: String
)

enum class AppLanguage(val code: String, val displayName: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी")
}

enum class ChargingAnimStyle(val id: String, val displayName: String) {
    LIQUID_WAVE("liquid_wave", "Liquid Drop Wave"),
    NEON_PLASMA("neon_plasma", "Neon Plasma Orb"),
    PULSE_CORE("pulse_core", "Pulse Sonar Ring")
}

@Immutable
data class RedundantArchiveItem(
    val file: ScannedFile,
    val entryCount: Int,
    val matchedExtractedPath: String?,
    val isAlreadyExtracted: Boolean,
    val isStaleArchive: Boolean,
    val reason: String
)

@Immutable
data class VoiceNoteGroup(
    val bucketKey: String,
    val label: String,
    val files: List<ScannedFile>,
    val totalBytes: Long
)

@Stable
data class ScreenshotAlbumGroup(
    val sourceAppLabel: String,
    val files: List<ScannedFile>,
    val totalBytes: Long
)

@Immutable
data class AppGrowthDelta(
    val packageName: String,
    val appName: String,
    val currentBytes: Long,
    val baselineBytes: Long,
    val deltaBytes: Long,
    val windowDays: Int
)

@Stable
data class LinkSanitizeResult(
    val originalInput: String,
    val cleanedUrl: String,
    val removedParams: List<String>,
    val unwrappedRedirect: Boolean,
    val hadTrackers: Boolean
)

@Stable
data class AppTrackerReport(
    val packageName: String,
    val appName: String,
    val detectedTrackers: List<String>,
    val categories: List<String>,
    val scannedDexCount: Int
)

@Immutable
data class ApkSignatureReport(
    val label: String,
    val packageName: String,
    val sourcePath: String,
    val sha256Fingerprint: String,
    val subjectDn: String,
    val isDebugSigned: Boolean,
    val isInstalledMismatch: Boolean,
    val statusNote: String
)

@Immutable
data class SuspiciousPayloadFinding(
    val file: ScannedFile,
    val severity: String,
    val findingType: String,
    val detail: String
)

@Immutable
data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.LIQUID_GLASS,
    val reducedTransparency: Boolean = false,
    val reducedMotion: Boolean = false,
    val performanceMode: Boolean = false,
    val highContrast: Boolean = false,
    val hindiEnabled: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val chargingAnimStyle: ChargingAnimStyle = ChargingAnimStyle.LIQUID_WAVE,
    val alert85Enabled: Boolean = true,
    val alert95Enabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val confirmBeforeClean: Boolean = true,
    val useSafeTrashVault: Boolean = true,
    val trashRetentionDays: Int = 15,
    val scheduledMonitorEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val safOnlyMode: Boolean = false,
    val flagSecureEnabled: Boolean = false,
    val duplicateWatchEnabled: Boolean = true,
    val clipboardAutoClearSec: Int = 20,
    val autoLockTimeoutSec: Int = 60,
    val deadManSwitchDays: Int = 0,
    val intruderLogEnabled: Boolean = true,
    val batteryChargeTargetReminderEnabled: Boolean = true,
    val batteryChargeTargetPercent: Int = 80,
    val batteryLowAlertEnabled: Boolean = true,
    val batteryLowThresholdPercent: Int = 20,
    val batteryHighTempAlertEnabled: Boolean = true,
    val batteryHighTempThresholdC: Int = 42,
    val batteryTempRecoveryAlertEnabled: Boolean = false,
    val batteryUnusualDrainAlertEnabled: Boolean = false,
    val batterySlowChargingAlertEnabled: Boolean = true,
    val batteryHistoryRetentionDays: Int = 14,
    val storageDisclosureAccepted: Boolean = false,
    val notificationPromptShown: Boolean = false
)

enum class VideoCompressionPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetHeightPx: Int,
    val targetBitrateBps: Int,
    val preferHevc: Boolean,
    val isLosslessRemux: Boolean = false
) {
    BALANCED_1080P(
        id = "balanced_1080p",
        title = "Balanced 1080p",
        subtitle = "Crisp Full HD H.264 • ~45–60% smaller",
        targetHeightPx = 1080,
        targetBitrateBps = 4_500_000,
        preferHevc = false
    ),
    COMPACT_720P(
        id = "compact_720p",
        title = "Compact 720p",
        subtitle = "Great for WhatsApp & sharing • ~65–80% smaller",
        targetHeightPx = 720,
        targetBitrateBps = 2_200_000,
        preferHevc = false
    ),
    EFFICIENCY_HEVC(
        id = "efficiency_hevc",
        title = "High Efficiency HEVC",
        subtitle = "Modern H.265 codec • maximum quality per MB",
        targetHeightPx = 1080,
        targetBitrateBps = 3_000_000,
        preferHevc = true
    ),
    LOSSLESS_REMUX(
        id = "lossless_remux",
        title = "Lossless Remux",
        subtitle = "0% pixel re-encode • strips metadata & optional audio",
        targetHeightPx = 0,
        targetBitrateBps = 0,
        preferHevc = false,
        isLosslessRemux = true
    )
}

@Immutable
data class VideoTranscodeProgress(
    val isRunning: Boolean = false,
    val progressPercent: Int = 0,
    val elapsedSeconds: Double = 0.0,
    val fileName: String = "",
    val presetLabel: String = ""
)

@Immutable
data class CleanupMilestone(
    val id: String,
    val title: String,
    val thresholdBytes: Long,
    val badgeLabel: String
) {
    companion object {
        val TIERS: List<CleanupMilestone> = listOf(
            CleanupMilestone("starter", "Fresh Start", 0L, "Starter"),
            CleanupMilestone("tidy_100m", "Tidy Saver", 100L * 1024L * 1024L, "100 MB"),
            CleanupMilestone("gb_club", "Gigabyte Club", 1024L * 1024L * 1024L, "1 GB"),
            CleanupMilestone("vault_master", "Storage Master", 5L * 1024L * 1024L * 1024L, "5 GB"),
            CleanupMilestone("pro_25g", "Space Architect", 25L * 1024L * 1024L * 1024L, "25 GB"),
            CleanupMilestone("legend_100g", "Storage Legend", 100L * 1024L * 1024L * 1024L, "100 GB")
        )
    }
}

@Immutable
data class RetentionStats(
    val lifetimeBytesReclaimed: Long = 0L,
    val currentWeeklyStreak: Int = 0,
    val longestWeeklyStreak: Int = 0,
    val totalSessionsCompleted: Int = 0,
    val lastCleanEpochDay: Long = 0L
) {
    val currentMilestone: CleanupMilestone
        get() = CleanupMilestone.TIERS.lastOrNull { lifetimeBytesReclaimed >= it.thresholdBytes }
            ?: CleanupMilestone.TIERS.first()

    val nextMilestone: CleanupMilestone?
        get() = CleanupMilestone.TIERS.firstOrNull { lifetimeBytesReclaimed < it.thresholdBytes }

    val progressToNextMilestone: Float
        get() {
            val next = nextMilestone ?: return 1f
            val prevThreshold = currentMilestone.thresholdBytes
            val span = (next.thresholdBytes - prevThreshold).coerceAtLeast(1L)
            return ((lifetimeBytesReclaimed - prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
}

@Immutable
data class PlayComplianceAudit(
    val zeroNetworkManifest: Boolean = true,
    val noProhibitedMediaPermissions: Boolean = true,
    val recoverableTrashEnabled: Boolean = true,
    val hardwareKeystoreReady: Boolean = true,
    val r8ReleaseShrinkingEnabled: Boolean = true,
    val prominentDisclosureReady: Boolean = true,
    val cloudSyncBoundaryLabel: String = "Local-Only (Cloud-Ready Adapter)"
)

enum class UsageTimeframe(val labelEn: String, val labelHi: String, val days: Int) {
    LAST_24H("Last 24 hours", "पिछले 24 घंटे", 1),
    LAST_7D("Last 7 days", "पिछले 7 दिन", 7),
    LAST_30D("Last 30 days", "पिछले 30 दिन", 30)
}

@Immutable
data class DailyScreenTimeBar(
    val dayLabel: String,
    val durationMs: Long,
    val dayStartMs: Long
)

@Immutable
data class AppUsageMetricItem(
    val packageName: String,
    val appName: String,
    val screenTimeMs: Long = 0L,
    val launchCount: Int = 0,
    val dataBytes: Long = 0L,
    val storageBytes: Long = 0L,
    val lastUsedMs: Long = 0L
)

@Immutable
data class AppsUsageOverviewSnapshot(
    val timeframe: UsageTimeframe = UsageTimeframe.LAST_7D,
    val dailyBars: List<DailyScreenTimeBar> = emptyList(),
    val maxDayHours: Float = 1f,
    val topByOpens: List<AppUsageMetricItem> = emptyList(),
    val topByScreenTime: List<AppUsageMetricItem> = emptyList(),
    val topByData: List<AppUsageMetricItem> = emptyList(),
    val totalDataBytes: Long = 0L,
    val hasUsagePermission: Boolean = false,
    val hasDataStats: Boolean = false
)

enum class PhotoCompressionFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String,
    val subtitle: String
) {
    JPEG(
        id = "jpeg",
        label = "JPEG",
        extension = "jpg",
        mimeType = "image/jpeg",
        subtitle = "Universal compatibility across every device"
    ),
    WEBP(
        id = "webp",
        label = "WebP",
        extension = "webp",
        mimeType = "image/webp",
        subtitle = "Smaller than JPEG with crisp detail on all Android versions"
    ),
    AVIF(
        id = "avif",
        label = "AVIF",
        extension = "avif",
        mimeType = "image/avif",
        subtitle = "Up to 30–50% smaller on supported devices • auto-falls back to WebP"
    )
}

enum class OtherFileSafetyHint(val labelEn: String, val labelHi: String) {
    SAFE_TO_REVIEW("Usually safe to review", "जांचकर हटाना सुरक्षित"),
    APP_DATA_CAUTION("App data — check before deleting", "ऐप डेटा — हटाने से पहले जांचें"),
    PROTECTED_EXCLUDED("Protected system/critical file", "सुरक्षित सिस्टम फ़ाइल")
}

@Immutable
data class OtherFileExplanation(
    val file: ScannedFile,
    val detectedMagicType: String?,
    val formatBadge: String,
    val whyExistsEn: String,
    val whyExistsHi: String,
    val safetyHint: OtherFileSafetyHint,
    val isAutoExcluded: Boolean = false
)

enum class PreEditMatchKind(val labelEn: String, val labelHi: String) {
    STRICT_PAIR("Paired with edited photo", "एडिट फ़ोटो की मूल प्रति"),
    EDITOR_BACKUP_FOLDER("Editor backup folder", "एडिटर बैकअप फ़ोल्डर")
}

@Immutable
data class PreEditBackupCandidate(
    val file: ScannedFile,
    val matchKind: PreEditMatchKind,
    val pairedEditedFileName: String? = null,
    val editorLabel: String = "Photo Editor",
    val detailText: String = ""
)

@Stable
data class DuplicateWatchBaseline(
    val baselineHashes: Set<String> = emptySet(),
    val baselineCapturedAtMs: Long = 0L,
    val lastNotifiedAtMs: Long = 0L
)

@Immutable
data class DuplicateWatchAlert(
    val newDuplicateFilesCount: Int = 0,
    val newDuplicateGroupsCount: Int = 0,
    val newDuplicateBytes: Long = 0L,
    val photoCount: Int = 0,
    val baselineCapturedAtMs: Long = 0L
) {
    val hasNewDuplicates: Boolean get() = newDuplicateFilesCount > 0 && newDuplicateBytes > 0L
}

@Immutable
data class HeavyForgottenApp(
    val app: InstalledAppInfo,
    val daysUnused: Int
)

@Immutable
data class HonestMotivationSummary(
    val totalBytesFreed: Long = 0L,
    val currentWeeklyStreak: Int = 0,
    val longestWeeklyStreak: Int = 0,
    val totalSessionsCompleted: Int = 0,
    val headlineEn: String = "",
    val headlineHi: String = "",
    val equivalentEn: String = "",
    val equivalentHi: String = "",
    val taglineEn: String = "See every file before it's gone",
    val taglineHi: String = "हटाने से पहले हर फ़ाइल स्पष्ट देखें"
)



