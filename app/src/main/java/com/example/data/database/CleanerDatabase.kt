package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ScanHistoryEntity::class,
        CleanHistoryEntity::class,
        GrantedFolderEntity::class,
        TrashItemEntity::class,
        WhitelistEntity::class,
        StorageSnapshotEntity::class,
        VaultItemEntity::class,
        VaultNoteEntity::class,
        VaultTotpEntity::class,
        AppPermissionSnapshotEntity::class,
        PermissionChangeLogEntity::class,
        IntruderLogEntity::class,
        DataIntegrityRecordEntity::class,
        BatteryTelemetryEntity::class,
        AppSizeSnapshotEntity::class,
        AutomationRuleEntity::class,
        AppNotificationStatEntity::class,
        FileDistributionCacheEntity::class,
        ChargingSessionEntity::class
    ],
    version = 10,
    exportSchema = true
)
abstract class CleanerDatabase : RoomDatabase() {
    abstract fun cleanerDao(): CleanerDao

    companion object {
        @Volatile
        private var INSTANCE: CleanerDatabase? = null

        /**
         * Non-destructive Room migrations ensure user Vault, Trash, Whitelist, and Scan History
         * are NEVER silently wiped across Play Store app updates.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trash_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `originalPath` TEXT NOT NULL,
                        `trashPath` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `deletedAtMs` INTEGER NOT NULL,
                        `expiresAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `whitelist_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ruleType` TEXT NOT NULL,
                        `pattern` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `storage_snapshots` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `usedBytes` INTEGER NOT NULL,
                        `freeBytes` INTEGER NOT NULL,
                        `topFolderSummary` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vault_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `originalPath` TEXT NOT NULL,
                        `encryptedFilePath` TEXT NOT NULL,
                        `ivBase64` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `originalSizeBytes` INTEGER NOT NULL,
                        `lockedAtMs` INTEGER NOT NULL,
                        `isDecoy` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val cursor = db.query("PRAGMA table_info(`vault_items`)")
                var hasIsDecoy = false
                cursor.use {
                    val nameIdx = it.getColumnIndex("name")
                    while (it.moveToNext()) {
                        if (nameIdx >= 0 && it.getString(nameIdx) == "isDecoy") {
                            hasIsDecoy = true
                            break
                        }
                    }
                }
                if (!hasIsDecoy) {
                    db.execSQL("ALTER TABLE `vault_items` ADD COLUMN `isDecoy` INTEGER NOT NULL DEFAULT 0")
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vault_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `titleCipherBase64` TEXT NOT NULL,
                        `titleIvBase64` TEXT NOT NULL,
                        `bodyCipherBase64` TEXT NOT NULL,
                        `bodyIvBase64` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `isDecoy` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vault_totp` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `issuer` TEXT NOT NULL,
                        `accountLabel` TEXT NOT NULL,
                        `secretCipherBase64` TEXT NOT NULL,
                        `secretIvBase64` TEXT NOT NULL,
                        `periodSec` INTEGER NOT NULL DEFAULT 30,
                        `digits` INTEGER NOT NULL DEFAULT 6,
                        `createdAtMs` INTEGER NOT NULL,
                        `isDecoy` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smart_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL DEFAULT 1,
                        `minStoragePercent` INTEGER NOT NULL DEFAULT 85,
                        `startHour` INTEGER NOT NULL DEFAULT 22,
                        `endHour` INTEGER NOT NULL DEFAULT 6,
                        `minFileAgeDays` INTEGER NOT NULL DEFAULT 30,
                        `targetDownloads` INTEGER NOT NULL DEFAULT 1,
                        `targetThumbnails` INTEGER NOT NULL DEFAULT 1,
                        `targetEmptyFolders` INTEGER NOT NULL DEFAULT 1,
                        `targetOldApks` INTEGER NOT NULL DEFAULT 1,
                        `skipPathsCsv` TEXT NOT NULL DEFAULT '/DCIM/Camera,/Documents',
                        `lastTriggeredMs` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_permission_snapshots` (
                        `packageName` TEXT PRIMARY KEY NOT NULL,
                        `appName` TEXT NOT NULL,
                        `permissionsCsv` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `permission_change_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `addedPermission` TEXT NOT NULL,
                        `detectedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `intruder_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `data_integrity_records` (
                        `filePath` TEXT PRIMARY KEY NOT NULL,
                        `folderLabel` TEXT NOT NULL,
                        `sha256` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `recordedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `battery_telemetry_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `levelPercent` INTEGER NOT NULL,
                        `tempCelsius` REAL NOT NULL,
                        `voltageMv` INTEGER NOT NULL,
                        `currentMa` REAL NOT NULL,
                        `wattageWatts` REAL NOT NULL,
                        `isCharging` INTEGER NOT NULL,
                        `plugTypeLabel` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_size_snapshots` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `capturedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Idempotent check for scanMode column on scan_history
                val cursor = db.query("PRAGMA table_info(`scan_history`)")
                var hasScanMode = false
                cursor.use {
                    val nameIdx = it.getColumnIndex("name")
                    while (it.moveToNext()) {
                        if (nameIdx >= 0 && it.getString(nameIdx) == "scanMode") {
                            hasScanMode = true
                            break
                        }
                    }
                }
                if (!hasScanMode) {
                    db.execSQL("ALTER TABLE `scan_history` ADD COLUMN `scanMode` TEXT NOT NULL DEFAULT 'NORMAL'")
                }

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `automation_rules` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL DEFAULT 1,
                        `triggerType` TEXT NOT NULL DEFAULT 'STORAGE_THRESHOLD',
                        `thresholdPercent` INTEGER NOT NULL DEFAULT 90,
                        `scheduleLabel` TEXT NOT NULL DEFAULT 'Storage > 90%',
                        `actionType` TEXT NOT NULL DEFAULT 'CLEAN_TRASH',
                        `lastRunMs` INTEGER NOT NULL DEFAULT 0,
                        `lastResultSummary` TEXT NOT NULL DEFAULT 'Never run yet'
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Single source of truth: AutomationRuleEntity (`automation_rules`) replaces legacy `smart_rules`
                db.execSQL("DROP TABLE IF EXISTS `smart_rules`")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_notification_counts` (
                        `packageName` TEXT PRIMARY KEY NOT NULL,
                        `countLast7Days` INTEGER NOT NULL DEFAULT 0,
                        `countTotal` INTEGER NOT NULL DEFAULT 0,
                        `windowStartMs` INTEGER NOT NULL DEFAULT 0,
                        `lastPostedMs` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `file_distribution_cache` (
                        `id` INTEGER PRIMARY KEY NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL DEFAULT 0,
                        `scanMode` TEXT NOT NULL DEFAULT 'NORMAL',
                        `totalFilesScanned` INTEGER NOT NULL DEFAULT 0,
                        `imagesBytes` INTEGER NOT NULL DEFAULT 0,
                        `imagesCount` INTEGER NOT NULL DEFAULT 0,
                        `videosBytes` INTEGER NOT NULL DEFAULT 0,
                        `videosCount` INTEGER NOT NULL DEFAULT 0,
                        `audioBytes` INTEGER NOT NULL DEFAULT 0,
                        `audioCount` INTEGER NOT NULL DEFAULT 0,
                        `documentsBytes` INTEGER NOT NULL DEFAULT 0,
                        `documentsCount` INTEGER NOT NULL DEFAULT 0,
                        `archivesBytes` INTEGER NOT NULL DEFAULT 0,
                        `archivesCount` INTEGER NOT NULL DEFAULT 0,
                        `downloadsBytes` INTEGER NOT NULL DEFAULT 0,
                        `downloadsCount` INTEGER NOT NULL DEFAULT 0,
                        `otherBytes` INTEGER NOT NULL DEFAULT 0,
                        `otherCount` INTEGER NOT NULL DEFAULT 0,
                        `burstGroupCount` INTEGER NOT NULL DEFAULT 0,
                        `potentiallyRecoverableBytes` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `charging_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `startTimestampMs` INTEGER NOT NULL,
                        `endTimestampMs` INTEGER NOT NULL,
                        `startLevelPercent` INTEGER NOT NULL,
                        `endLevelPercent` INTEGER NOT NULL,
                        `avgPowerWatts` REAL NOT NULL,
                        `peakPowerWatts` REAL NOT NULL,
                        `minTempCelsius` REAL NOT NULL,
                        `maxTempCelsius` REAL NOT NULL,
                        `plugTypeLabel` TEXT NOT NULL,
                        `sampleCount` INTEGER NOT NULL DEFAULT 1,
                        `isOngoing` INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val existingCols = HashSet<String>()
                db.query("PRAGMA table_info(`automation_rules`)").use { cursor ->
                    val nameIdx = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) {
                        if (nameIdx >= 0) existingCols.add(cursor.getString(nameIdx))
                    }
                }
                if ("scheduleHour" !in existingCols) {
                    db.execSQL("ALTER TABLE `automation_rules` ADD COLUMN `scheduleHour` INTEGER NOT NULL DEFAULT -1")
                }
                if ("scheduleDayOfWeek" !in existingCols) {
                    db.execSQL("ALTER TABLE `automation_rules` ADD COLUMN `scheduleDayOfWeek` INTEGER NOT NULL DEFAULT 0")
                }
                // Backfill structured schedule columns for pre-v10 rules created with text labels
                db.execSQL(
                    "UPDATE `automation_rules` SET `scheduleDayOfWeek` = 1 WHERE `triggerType` = 'TIME_OF_DAY' AND LOWER(`scheduleLabel`) LIKE '%sunday%'"
                )
                db.execSQL(
                    "UPDATE `automation_rules` SET `scheduleHour` = -2 WHERE `triggerType` = 'TIME_OF_DAY' AND (LOWER(`scheduleLabel`) LIKE '%night%' OR LOWER(`scheduleLabel`) LIKE '%2:00%')"
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10
        )

        fun getInstance(context: Context): CleanerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CleanerDatabase::class.java,
                    "ai_cleaner_local.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
