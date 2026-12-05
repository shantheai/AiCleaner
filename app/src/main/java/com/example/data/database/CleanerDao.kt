package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CleanerDao {

    @Query("SELECT * FROM scan_history ORDER BY timestampMs DESC LIMIT 30")
    fun observeScanHistory(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history ORDER BY timestampMs DESC")
    suspend fun getAllScanHistoryOnce(): List<ScanHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanHistory(entry: ScanHistoryEntity)

    @Query("DELETE FROM scan_history")
    suspend fun clearScanHistory()

    @Query("SELECT * FROM clean_history ORDER BY timestampMs DESC LIMIT 30")
    fun observeCleanHistory(): Flow<List<CleanHistoryEntity>>

    @Query("SELECT * FROM clean_history ORDER BY timestampMs DESC")
    suspend fun getAllCleanHistoryOnce(): List<CleanHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCleanHistory(entry: CleanHistoryEntity)

    @Query("DELETE FROM clean_history")
    suspend fun clearCleanHistory()

    @Query("SELECT COALESCE(SUM(bytesFreed), 0) FROM clean_history")
    fun observeTotalBytesFreed(): Flow<Long>

    @Query("SELECT COALESCE(SUM(filesRemoved), 0) FROM clean_history")
    fun observeTotalFilesRemoved(): Flow<Int>

    @Query("SELECT * FROM granted_folders ORDER BY grantedAtMs DESC")
    fun observeGrantedFolders(): Flow<List<GrantedFolderEntity>>

    @Query("SELECT * FROM granted_folders ORDER BY grantedAtMs DESC")
    suspend fun getGrantedFoldersOnce(): List<GrantedFolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrantedFolder(folder: GrantedFolderEntity)

    @Query("DELETE FROM granted_folders WHERE uriString = :uriString")
    suspend fun deleteGrantedFolder(uriString: String)

    @Query("DELETE FROM granted_folders")
    suspend fun clearGrantedFolders()

    // Safe Trash Vault
    @Query("SELECT * FROM trash_items ORDER BY deletedAtMs DESC")
    fun observeTrashItems(): Flow<List<TrashItemEntity>>

    @Query("SELECT * FROM trash_items ORDER BY deletedAtMs DESC")
    suspend fun getTrashItemsOnce(): List<TrashItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrashItem(item: TrashItemEntity): Long

    @Query("DELETE FROM trash_items WHERE id = :id")
    suspend fun deleteTrashItemById(id: Long)

    @Query("DELETE FROM trash_items")
    suspend fun clearAllTrashItems()

    // Protected Whitelist
    @Query("SELECT * FROM whitelist_rules ORDER BY createdAtMs DESC")
    fun observeWhitelist(): Flow<List<WhitelistEntity>>

    @Query("SELECT * FROM whitelist_rules ORDER BY createdAtMs DESC")
    suspend fun getWhitelistOnce(): List<WhitelistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWhitelistRule(rule: WhitelistEntity)

    @Query("DELETE FROM whitelist_rules WHERE id = :id")
    suspend fun deleteWhitelistRule(id: Long)

    @Query("DELETE FROM whitelist_rules")
    suspend fun clearWhitelist()

    // Storage Growth Snapshots
    @Query("SELECT * FROM storage_snapshots ORDER BY timestampMs DESC LIMIT 60")
    fun observeStorageSnapshots(): Flow<List<StorageSnapshotEntity>>

    @Query("SELECT * FROM storage_snapshots ORDER BY timestampMs DESC LIMIT 1")
    suspend fun getLatestStorageSnapshot(): StorageSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStorageSnapshot(snapshot: StorageSnapshotEntity)

    @Query("DELETE FROM storage_snapshots")
    suspend fun clearStorageSnapshots()

    // Encrypted Private Media Vault (Primary & Decoy)
    @Query("SELECT * FROM vault_items ORDER BY lockedAtMs DESC")
    fun observeVaultItems(): Flow<List<VaultItemEntity>>

    @Query("SELECT * FROM vault_items WHERE isDecoy = :isDecoy ORDER BY lockedAtMs DESC")
    suspend fun getVaultItemsByModeOnce(isDecoy: Boolean): List<VaultItemEntity>

    @Query("SELECT * FROM vault_items ORDER BY lockedAtMs DESC")
    suspend fun getVaultItemsOnce(): List<VaultItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultItem(item: VaultItemEntity)

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteVaultItemById(id: Long)

    @Query("DELETE FROM vault_items")
    suspend fun clearVaultItems()

    // Secure Notes (NEW-19)
    @Query("SELECT * FROM vault_notes ORDER BY updatedAtMs DESC")
    fun observeVaultNotes(): Flow<List<VaultNoteEntity>>

    @Query("SELECT * FROM vault_notes WHERE isDecoy = :isDecoy ORDER BY updatedAtMs DESC")
    suspend fun getVaultNotesByModeOnce(isDecoy: Boolean): List<VaultNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultNote(note: VaultNoteEntity)

    @Query("DELETE FROM vault_notes WHERE id = :id")
    suspend fun deleteVaultNoteById(id: Long)

    @Query("DELETE FROM vault_notes")
    suspend fun clearVaultNotes()

    // Offline TOTP 2FA (NEW-20)
    @Query("SELECT * FROM vault_totp ORDER BY createdAtMs DESC")
    fun observeVaultTotps(): Flow<List<VaultTotpEntity>>

    @Query("SELECT * FROM vault_totp WHERE isDecoy = :isDecoy ORDER BY createdAtMs DESC")
    suspend fun getVaultTotpsByModeOnce(isDecoy: Boolean): List<VaultTotpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultTotp(entry: VaultTotpEntity)

    @Query("DELETE FROM vault_totp WHERE id = :id")
    suspend fun deleteVaultTotpById(id: Long)

    @Query("DELETE FROM vault_totp")
    suspend fun clearVaultTotps()

    // Permission Change Watcher (NEW-28)
    @Query("SELECT * FROM app_permission_snapshots")
    suspend fun getPermissionSnapshotsOnce(): List<AppPermissionSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermissionSnapshots(snapshots: List<AppPermissionSnapshotEntity>)

    @Query("DELETE FROM app_permission_snapshots")
    suspend fun clearPermissionSnapshots()

    @Query("SELECT * FROM permission_change_logs ORDER BY detectedAtMs DESC LIMIT 50")
    fun observePermissionChangeLogs(): Flow<List<PermissionChangeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermissionChangeLogs(logs: List<PermissionChangeLogEntity>)

    @Query("DELETE FROM permission_change_logs")
    suspend fun clearPermissionChangeLogs()

    // Intruder Log (NEW-18)
    @Query("SELECT * FROM intruder_logs ORDER BY timestampMs DESC LIMIT 40")
    fun observeIntruderLogs(): Flow<List<IntruderLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntruderLog(log: IntruderLogEntity)

    @Query("DELETE FROM intruder_logs")
    suspend fun clearIntruderLogs()

    // Data Integrity Verifier (NEW-21)
    @Query("SELECT * FROM data_integrity_records WHERE folderLabel = :folderLabel")
    suspend fun getIntegrityRecordsByFolder(folderLabel: String): List<DataIntegrityRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntegrityRecords(records: List<DataIntegrityRecordEntity>)

    @Query("DELETE FROM data_integrity_records")
    suspend fun clearIntegrityRecords()

    // v4.0: 7-Day Battery Drain & Thermal History Logger
    @Query("SELECT * FROM battery_telemetry_logs WHERE timestampMs >= :sinceMs ORDER BY timestampMs ASC")
    fun observeBatteryTelemetrySince(sinceMs: Long): Flow<List<BatteryTelemetryEntity>>

    @Query("SELECT * FROM battery_telemetry_logs ORDER BY timestampMs DESC LIMIT 1")
    suspend fun getLatestBatteryTelemetry(): BatteryTelemetryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatteryTelemetry(entry: BatteryTelemetryEntity)

    @Query("DELETE FROM battery_telemetry_logs WHERE timestampMs < :olderThanMs")
    suspend fun pruneOldBatteryTelemetry(olderThanMs: Long)

    @Query("DELETE FROM battery_telemetry_logs")
    suspend fun clearBatteryTelemetry()

    // v4.0: Offline App-Growth Delta Tracker
    @Query("SELECT * FROM app_size_snapshots WHERE capturedAtMs >= :sinceMs ORDER BY capturedAtMs ASC")
    suspend fun getAppSizeSnapshotsSince(sinceMs: Long): List<AppSizeSnapshotEntity>

    @Query("SELECT MAX(capturedAtMs) FROM app_size_snapshots")
    suspend fun getLatestAppSnapshotTimestamp(): Long?

    @Query("SELECT MIN(capturedAtMs) FROM app_size_snapshots")
    suspend fun getEarliestAppSnapshotTimestamp(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppSizeSnapshots(snapshots: List<AppSizeSnapshotEntity>)

    @Query("DELETE FROM app_size_snapshots WHERE capturedAtMs < :olderThanMs")
    suspend fun pruneOldAppSnapshots(olderThanMs: Long)

    @Query("DELETE FROM app_size_snapshots")
    suspend fun clearAppSizeSnapshots()

    // Automation Center Rules (WorkManager CoroutineWorker)
    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    fun observeAutomationRules(): Flow<List<AutomationRuleEntity>>

    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    suspend fun getAutomationRulesOnce(): List<AutomationRuleEntity>

    @Query("SELECT * FROM automation_rules WHERE isEnabled = 1 ORDER BY id DESC")
    suspend fun getEnabledAutomationRulesOnce(): List<AutomationRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutomationRule(rule: AutomationRuleEntity)

    @Query("UPDATE automation_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setAutomationRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE automation_rules SET lastRunMs = :lastRunMs, lastResultSummary = :summary WHERE id = :id")
    suspend fun updateAutomationRuleLastRun(id: Long, lastRunMs: Long, summary: String)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteAutomationRuleById(id: Long)

    @Query("DELETE FROM automation_rules")
    suspend fun clearAutomationRules()

    // Opt-in Offline Notification Volume Counter (Room v8)
    @Query("SELECT * FROM app_notification_counts ORDER BY countLast7Days DESC, lastPostedMs DESC")
    fun observeAppNotificationStats(): Flow<List<AppNotificationStatEntity>>

    @Query("SELECT * FROM app_notification_counts WHERE packageName = :packageName LIMIT 1")
    suspend fun getAppNotificationStat(packageName: String): AppNotificationStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppNotificationStat(stat: AppNotificationStatEntity)

    @Query("DELETE FROM app_notification_counts")
    suspend fun clearAppNotificationStats()

    // Persisted Files Tab Distribution Cache (Room v9)
    @Query("SELECT * FROM file_distribution_cache WHERE id = 1 LIMIT 1")
    fun observeFileDistributionCache(): Flow<FileDistributionCacheEntity?>

    @Query("SELECT * FROM file_distribution_cache WHERE id = 1 LIMIT 1")
    suspend fun getFileDistributionCacheOnce(): FileDistributionCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFileDistributionCache(cache: FileDistributionCacheEntity)

    @Query("DELETE FROM file_distribution_cache")
    suspend fun clearFileDistributionCache()

    // Persisted Charging Session History (Room v9)
    @Query("SELECT * FROM charging_sessions ORDER BY startTimestampMs DESC LIMIT 40")
    fun observeChargingSessions(): Flow<List<ChargingSessionEntity>>

    @Query("SELECT * FROM charging_sessions WHERE isOngoing = 1 ORDER BY startTimestampMs DESC LIMIT 1")
    suspend fun getOngoingChargingSession(): ChargingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChargingSession(session: ChargingSessionEntity): Long

    @Query("DELETE FROM charging_sessions WHERE startTimestampMs < :olderThanMs")
    suspend fun pruneOldChargingSessions(olderThanMs: Long)

    @Query("DELETE FROM charging_sessions")
    suspend fun clearChargingSessions()
}
