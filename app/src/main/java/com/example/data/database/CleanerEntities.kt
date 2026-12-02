package com.example.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val filesScanned: Int,
    val safeBytes: Long,
    val reviewBytes: Long,
    val protectedBytes: Long,
    val duplicateGroups: Int,
    val scanMode: String = "NORMAL"
)

@Entity(tableName = "clean_history")
data class CleanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val filesRemoved: Int,
    val bytesFreed: Long,
    val duplicatesReviewed: Int,
    val protectedTouched: Int = 0
)

@Entity(tableName = "granted_folders")
data class GrantedFolderEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val grantedAtMs: Long
)

@Entity(tableName = "trash_items")
data class TrashItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val originalPath: String,
    val trashPath: String,
    val sizeBytes: Long,
    val categoryName: String,
    val deletedAtMs: Long,
    val expiresAtMs: Long
)

@Entity(tableName = "whitelist_rules")
data class WhitelistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // "FOLDER", "EXTENSION", "FILE"
    val pattern: String,
    val label: String,
    val createdAtMs: Long
)

@Entity(tableName = "storage_snapshots")
data class StorageSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val topFolderSummary: String
)

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val originalPath: String,
    val encryptedFilePath: String,
    val ivBase64: String,
    val mimeType: String,
    val originalSizeBytes: Long,
    val lockedAtMs: Long,
    val isDecoy: Boolean = false
)

/** NEW-19: Encrypted Secure Notes stored in the same hardware-backed Vault (supports Primary & Decoy). */
@Entity(tableName = "vault_notes")
data class VaultNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleCipherBase64: String,
    val titleIvBase64: String,
    val bodyCipherBase64: String,
    val bodyIvBase64: String,
    val updatedAtMs: Long,
    val isDecoy: Boolean = false
)

/** NEW-20: Offline RFC 6238 TOTP 2FA secrets encrypted with AES-256-GCM. */
@Entity(tableName = "vault_totp")
data class VaultTotpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val issuer: String,
    val accountLabel: String,
    val secretCipherBase64: String,
    val secretIvBase64: String,
    val periodSec: Int = 30,
    val digits: Int = 6,
    val createdAtMs: Long,
    val isDecoy: Boolean = false
)

/** NEW-28: Permission Change Watcher baseline snapshot per package. */
@Entity(tableName = "app_permission_snapshots")
data class AppPermissionSnapshotEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val permissionsCsv: String,
    val updatedAtMs: Long
)

/** NEW-28: Logged permission escalation events. */
@Entity(tableName = "permission_change_logs")
data class PermissionChangeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val addedPermission: String,
    val detectedAtMs: Long
)

/** NEW-18: Failed Vault unlock audit trail (log-only by default; zero hidden camera capture). */
@Entity(tableName = "intruder_logs")
data class IntruderLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val reason: String
)

/** NEW-21: SHA-256 Data Integrity baseline records for user-selected folders. */
@Entity(tableName = "data_integrity_records")
data class DataIntegrityRecordEntity(
    @PrimaryKey val filePath: String,
    val folderLabel: String,
    val sha256: String,
    val sizeBytes: Long,
    val recordedAtMs: Long
)

/** v4.0: 7-Day Battery Drain, Wattage & Thermal History telemetry samples. */
@Entity(tableName = "battery_telemetry_logs")
data class BatteryTelemetryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val levelPercent: Int,
    val tempCelsius: Float,
    val voltageMv: Int,
    val currentMa: Float,
    val wattageWatts: Float,
    val isCharging: Boolean,
    val plugTypeLabel: String
)

/** v4.0: Offline App-Growth Delta Tracker snapshots for spotting bloating apps over time. */
@Entity(tableName = "app_size_snapshots")
data class AppSizeSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val totalBytes: Long,
    val capturedAtMs: Long
)

/**
 * Automation Center rule persisted in Room (v6) and evaluated periodically by AutomationWorker (WorkManager).
 * triggerType: "STORAGE_THRESHOLD" | "TIME_OF_DAY"
 * actionType : "CLEAN_TRASH" | "CLEAN_EMPTY_FOLDERS" | "CLEAN_THUMBNAILS"
 */
@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isEnabled: Boolean = true,
    val triggerType: String = "STORAGE_THRESHOLD",
    val thresholdPercent: Int = 90,
    val scheduleLabel: String = "Storage > 90%",
    val actionType: String = "CLEAN_TRASH",
    val lastRunMs: Long = 0L,
    val lastResultSummary: String = "Never run yet",
    @ColumnInfo(defaultValue = "-1") val scheduleHour: Int = -1,
    @ColumnInfo(defaultValue = "0") val scheduleDayOfWeek: Int = 0
)

/**
 * Privacy-first local notification counter (Room v8): stores ONLY packageName and numeric counts.
 * Zero notification titles, message bodies, or personal content are ever read or persisted.
 */
@Entity(tableName = "app_notification_counts")
data class AppNotificationStatEntity(
    @PrimaryKey val packageName: String,
    val countLast7Days: Int = 0,
    val countTotal: Int = 0,
    val windowStartMs: Long = 0L,
    val lastPostedMs: Long = 0L
)

/**
 * Persisted last-scan file distribution summary (Room v9) so the Files tab donut chart
 * and category counts hydrate immediately across app restarts before background refresh completes.
 */
@Entity(tableName = "file_distribution_cache")
data class FileDistributionCacheEntity(
    @PrimaryKey val id: Int = 1,
    val updatedAtMs: Long = 0L,
    val scanMode: String = "NORMAL",
    val totalFilesScanned: Int = 0,
    val imagesBytes: Long = 0L,
    val imagesCount: Int = 0,
    val videosBytes: Long = 0L,
    val videosCount: Int = 0,
    val audioBytes: Long = 0L,
    val audioCount: Int = 0,
    val documentsBytes: Long = 0L,
    val documentsCount: Int = 0,
    val archivesBytes: Long = 0L,
    val archivesCount: Int = 0,
    val downloadsBytes: Long = 0L,
    val downloadsCount: Int = 0,
    val otherBytes: Long = 0L,
    val otherCount: Int = 0,
    val burstGroupCount: Int = 0,
    val potentiallyRecoverableBytes: Long = 0L
)

/**
 * Persisted local charging sessions (Room v9) for the Charging Lab history view.
 */
@Entity(tableName = "charging_sessions")
data class ChargingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimestampMs: Long,
    val endTimestampMs: Long,
    val startLevelPercent: Int,
    val endLevelPercent: Int,
    val avgPowerWatts: Float,
    val peakPowerWatts: Float,
    val minTempCelsius: Float,
    val maxTempCelsius: Float,
    val plugTypeLabel: String,
    val sampleCount: Int = 1,
    val isOngoing: Boolean = true
)

