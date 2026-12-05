package com.example.data.repository

import com.example.data.database.AppPermissionSnapshotEntity
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.CleanerDao
import com.example.data.database.DataIntegrityRecordEntity
import com.example.data.database.GrantedFolderEntity
import com.example.data.database.IntruderLogEntity
import com.example.data.database.PermissionChangeLogEntity
import com.example.data.database.ScanHistoryEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.data.database.TrashItemEntity
import com.example.data.database.VaultItemEntity
import com.example.data.database.VaultNoteEntity
import com.example.data.database.VaultTotpEntity
import com.example.data.database.WhitelistEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CleanerHistoryRepository(private val dao: CleanerDao) {

    val scanHistory: Flow<List<ScanHistoryEntity>> = dao.observeScanHistory()
    val cleanHistory: Flow<List<CleanHistoryEntity>> = dao.observeCleanHistory()
    val grantedFolders: Flow<List<GrantedFolderEntity>> = dao.observeGrantedFolders()
    val totalBytesFreed: Flow<Long> = dao.observeTotalBytesFreed()
    val totalFilesRemoved: Flow<Int> = dao.observeTotalFilesRemoved()
    val trashItems: Flow<List<TrashItemEntity>> = dao.observeTrashItems()
    val whitelistRules: Flow<List<WhitelistEntity>> = dao.observeWhitelist()
    val storageSnapshots: Flow<List<StorageSnapshotEntity>> = dao.observeStorageSnapshots()
    val vaultItems: Flow<List<VaultItemEntity>> = dao.observeVaultItems()
    val vaultNotes: Flow<List<VaultNoteEntity>> = dao.observeVaultNotes()
    val vaultTotps: Flow<List<VaultTotpEntity>> = dao.observeVaultTotps()
    val automationRules: Flow<List<com.example.data.database.AutomationRuleEntity>> = dao.observeAutomationRules()
    val permissionChangeLogs: Flow<List<PermissionChangeLogEntity>> = dao.observePermissionChangeLogs()
    val intruderLogs: Flow<List<IntruderLogEntity>> = dao.observeIntruderLogs()
    val fileDistributionCache: Flow<com.example.data.database.FileDistributionCacheEntity?> = dao.observeFileDistributionCache()
    val chargingSessions: Flow<List<com.example.data.database.ChargingSessionEntity>> = dao.observeChargingSessions()

    suspend fun recordScan(entry: ScanHistoryEntity) = dao.insertScanHistory(entry)
    suspend fun recordClean(entry: CleanHistoryEntity) = dao.insertCleanHistory(entry)

    suspend fun addGrantedFolder(uriString: String, displayName: String) {
        dao.insertGrantedFolder(
            GrantedFolderEntity(
                uriString = uriString,
                displayName = displayName,
                grantedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeGrantedFolder(uriString: String) = dao.deleteGrantedFolder(uriString)
    suspend fun getGrantedFoldersOnce(): List<GrantedFolderEntity> = dao.getGrantedFoldersOnce()
    suspend fun getAllScanHistoryOnce(): List<ScanHistoryEntity> = dao.getAllScanHistoryOnce()
    suspend fun getAllCleanHistoryOnce(): List<CleanHistoryEntity> = dao.getAllCleanHistoryOnce()

    suspend fun restoreHistory(scans: List<ScanHistoryEntity>, cleans: List<CleanHistoryEntity>) {
        dao.clearScanHistory()
        dao.clearCleanHistory()
        scans.forEach { dao.insertScanHistory(it) }
        cleans.forEach { dao.insertCleanHistory(it) }
    }

    suspend fun clearLocalHistoryOnly() {
        dao.clearScanHistory()
        dao.clearCleanHistory()
    }

    // Safe Trash Vault
    suspend fun getTrashItemsOnce(): List<TrashItemEntity> = dao.getTrashItemsOnce()
    suspend fun insertTrashItem(item: TrashItemEntity): Long = dao.insertTrashItem(item)
    suspend fun deleteTrashItemById(id: Long) = dao.deleteTrashItemById(id)
    suspend fun clearAllTrashItems() = dao.clearAllTrashItems()

    // Protected Whitelist
    suspend fun getWhitelistOnce(): List<WhitelistEntity> = dao.getWhitelistOnce()
    suspend fun addWhitelistRule(ruleType: String, pattern: String, label: String) {
        dao.insertWhitelistRule(
            WhitelistEntity(
                ruleType = ruleType,
                pattern = pattern.trim(),
                label = label.trim().ifBlank { pattern.trim() },
                createdAtMs = System.currentTimeMillis()
            )
        )
    }
    suspend fun removeWhitelistRule(id: Long) = dao.deleteWhitelistRule(id)

    // Storage Snapshots
    suspend fun recordStorageSnapshotIfDue(
        totalBytes: Long,
        usedBytes: Long,
        freeBytes: Long,
        topFolderSummary: String
    ) {
        val latest = dao.getLatestStorageSnapshot()
        val now = System.currentTimeMillis()
        if (latest == null || (now - latest.timestampMs) >= 4L * 60L * 60L * 1000L) {
            dao.insertStorageSnapshot(
                StorageSnapshotEntity(
                    timestampMs = now,
                    totalBytes = totalBytes,
                    usedBytes = usedBytes,
                    freeBytes = freeBytes,
                    topFolderSummary = topFolderSummary
                )
            )
        }
    }

    // Encrypted Private Media Vault
    suspend fun getVaultItemsOnce(): List<VaultItemEntity> = dao.getVaultItemsOnce()
    suspend fun getVaultItemsByModeOnce(isDecoy: Boolean): List<VaultItemEntity> = dao.getVaultItemsByModeOnce(isDecoy)
    suspend fun recordVaultItem(item: VaultItemEntity) = dao.insertVaultItem(item)
    suspend fun removeVaultItem(id: Long) = dao.deleteVaultItemById(id)

    // Secure Notes (NEW-19)
    suspend fun getVaultNotesByModeOnce(isDecoy: Boolean): List<VaultNoteEntity> = dao.getVaultNotesByModeOnce(isDecoy)
    suspend fun insertVaultNote(note: VaultNoteEntity) = dao.insertVaultNote(note)
    suspend fun deleteVaultNoteById(id: Long) = dao.deleteVaultNoteById(id)

    // Offline TOTP 2FA (NEW-20)
    suspend fun getVaultTotpsByModeOnce(isDecoy: Boolean): List<VaultTotpEntity> = dao.getVaultTotpsByModeOnce(isDecoy)
    suspend fun insertVaultTotp(entry: VaultTotpEntity) = dao.insertVaultTotp(entry)
    suspend fun deleteVaultTotpById(id: Long) = dao.deleteVaultTotpById(id)

    suspend fun clearAllVaultTables() {
        dao.clearVaultItems()
        dao.clearVaultNotes()
        dao.clearVaultTotps()
    }

    // Permission Change Watcher (NEW-28)
    suspend fun getPermissionSnapshotsOnce(): List<AppPermissionSnapshotEntity> = dao.getPermissionSnapshotsOnce()
    suspend fun savePermissionSnapshots(snapshots: List<AppPermissionSnapshotEntity>) = dao.insertPermissionSnapshots(snapshots)
    suspend fun recordPermissionChanges(logs: List<PermissionChangeLogEntity>) = dao.insertPermissionChangeLogs(logs)
    suspend fun clearPermissionChangeLogs() = dao.clearPermissionChangeLogs()

    // Intruder Logs (NEW-18)
    suspend fun recordIntruderLog(reason: String) {
        dao.insertIntruderLog(
            IntruderLogEntity(timestampMs = System.currentTimeMillis(), reason = reason)
        )
    }
    suspend fun clearIntruderLogs() = dao.clearIntruderLogs()

    // Data Integrity Verifier (NEW-21)
    suspend fun getIntegrityRecordsByFolder(folderLabel: String): List<DataIntegrityRecordEntity> =
        dao.getIntegrityRecordsByFolder(folderLabel)
    suspend fun saveIntegrityRecords(records: List<DataIntegrityRecordEntity>) =
        dao.insertIntegrityRecords(records)

    // v4.0: 7-Day Battery Drain & Thermal History Logger (dynamic rolling 7-day window)
    fun observeBatteryTelemetryLast7Days(): Flow<List<com.example.data.database.BatteryTelemetryEntity>> {
        return dao.observeBatteryTelemetrySince(0L).map { entries ->
            val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
            entries.filter { it.timestampMs >= cutoff }
        }
    }

    suspend fun recordBatteryTelemetryIfDue(
        levelPercent: Int,
        tempCelsius: Float,
        voltageMv: Int,
        currentMa: Float,
        wattageWatts: Float,
        isCharging: Boolean,
        plugTypeLabel: String,
        retentionDays: Int = 14,
        force: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val latest = dao.getLatestBatteryTelemetry()
        val minGapMs = 15L * 60L * 1000L
        val changedMeaningfully = latest == null ||
            kotlin.math.abs(latest.levelPercent - levelPercent) >= 2 ||
            latest.isCharging != isCharging ||
            kotlin.math.abs(latest.tempCelsius - tempCelsius) >= 1.5f
        if (force || latest == null || (now - latest.timestampMs) >= minGapMs || changedMeaningfully) {
            dao.insertBatteryTelemetry(
                com.example.data.database.BatteryTelemetryEntity(
                    timestampMs = now,
                    levelPercent = levelPercent,
                    tempCelsius = tempCelsius,
                    voltageMv = voltageMv,
                    currentMa = currentMa,
                    wattageWatts = wattageWatts,
                    isCharging = isCharging,
                    plugTypeLabel = plugTypeLabel
                )
            )
            val safeRetention = retentionDays.coerceIn(7, 30).toLong()
            dao.pruneOldBatteryTelemetry(now - (safeRetention + 1L) * 24L * 60L * 60L * 1000L)
        }
        updateChargingSessionTracker(
            nowMs = now,
            levelPercent = levelPercent,
            tempCelsius = tempCelsius,
            wattageWatts = wattageWatts,
            isCharging = isCharging,
            plugTypeLabel = plugTypeLabel,
            retentionDays = retentionDays
        )
    }

    private suspend fun updateChargingSessionTracker(
        nowMs: Long,
        levelPercent: Int,
        tempCelsius: Float,
        wattageWatts: Float,
        isCharging: Boolean,
        plugTypeLabel: String,
        retentionDays: Int
    ) {
        val ongoing = dao.getOngoingChargingSession()
        if (isCharging) {
            if (ongoing == null || (nowMs - ongoing.endTimestampMs) > 45L * 60L * 1000L) {
                if (ongoing != null) {
                    dao.upsertChargingSession(ongoing.copy(isOngoing = false))
                }
                val initialValidSample = if (wattageWatts > 0f) 1 else 0
                dao.upsertChargingSession(
                    com.example.data.database.ChargingSessionEntity(
                        startTimestampMs = nowMs,
                        endTimestampMs = nowMs,
                        startLevelPercent = levelPercent,
                        endLevelPercent = levelPercent,
                        avgPowerWatts = wattageWatts.coerceAtLeast(0f),
                        peakPowerWatts = wattageWatts.coerceAtLeast(0f),
                        minTempCelsius = tempCelsius,
                        maxTempCelsius = tempCelsius,
                        plugTypeLabel = plugTypeLabel,
                        sampleCount = initialValidSample,
                        isOngoing = true
                    )
                )
            } else {
                val (nextSamples, nextAvg) = if (wattageWatts > 0f) {
                    val prevCount = ongoing.sampleCount.coerceAtLeast(0)
                    val updatedCount = prevCount + 1
                    val updatedAvg = ((ongoing.avgPowerWatts * prevCount) + wattageWatts) / updatedCount
                    updatedCount to updatedAvg
                } else {
                    ongoing.sampleCount to ongoing.avgPowerWatts
                }
                val nextPeak = maxOf(ongoing.peakPowerWatts, wattageWatts)
                val nextMinTemp = if (ongoing.minTempCelsius <= 0f) tempCelsius else minOf(ongoing.minTempCelsius, tempCelsius)
                val nextMaxTemp = maxOf(ongoing.maxTempCelsius, tempCelsius)
                dao.upsertChargingSession(
                    ongoing.copy(
                        endTimestampMs = nowMs,
                        endLevelPercent = levelPercent,
                        avgPowerWatts = nextAvg,
                        peakPowerWatts = nextPeak,
                        minTempCelsius = nextMinTemp,
                        maxTempCelsius = nextMaxTemp,
                        plugTypeLabel = plugTypeLabel,
                        sampleCount = nextSamples,
                        isOngoing = true
                    )
                )
            }
            val safeRetention = retentionDays.coerceIn(7, 30).toLong()
            dao.pruneOldChargingSessions(nowMs - (safeRetention + 1L) * 24L * 60L * 60L * 1000L)
        } else if (ongoing != null) {
            dao.upsertChargingSession(
                ongoing.copy(
                    endTimestampMs = nowMs,
                    endLevelPercent = levelPercent,
                    isOngoing = false
                )
            )
        }
    }

    suspend fun clearBatteryTelemetry() {
        dao.clearBatteryTelemetry()
        dao.clearChargingSessions()
    }

    suspend fun saveFileDistributionCache(cache: com.example.data.database.FileDistributionCacheEntity) {
        dao.upsertFileDistributionCache(cache)
    }

    suspend fun getFileDistributionCacheOnce(): com.example.data.database.FileDistributionCacheEntity? =
        dao.getFileDistributionCacheOnce()

    // v4.0: Offline App-Growth Delta Tracker
    suspend fun recordAppSizeSnapshotsIfDue(
        apps: List<com.example.domain.model.InstalledAppInfo>,
        force: Boolean = false
    ) {
        if (apps.isEmpty()) return
        val now = System.currentTimeMillis()
        val latestTs = dao.getLatestAppSnapshotTimestamp()
        val minIntervalMs = 6L * 60L * 60L * 1000L
        if (force || latestTs == null || (now - latestTs) >= minIntervalMs) {
            val entities = apps.take(150).map { app ->
                com.example.data.database.AppSizeSnapshotEntity(
                    packageName = app.packageName,
                    appName = app.appName,
                    totalBytes = app.totalReportedBytes,
                    capturedAtMs = now
                )
            }
            dao.insertAppSizeSnapshots(entities)
            dao.pruneOldAppSnapshots(now - 14L * 24L * 60L * 60L * 1000L)
        }
    }

    suspend fun getAppSizeSnapshotsLast7Days(): List<com.example.data.database.AppSizeSnapshotEntity> {
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        return dao.getAppSizeSnapshotsSince(sevenDaysAgo)
    }

    suspend fun getEarliestAppSnapshotTimestamp(): Long? = dao.getEarliestAppSnapshotTimestamp()

    // Opt-in Offline Notification Volume Counter
    fun observeAppNotificationStats(): Flow<List<com.example.data.database.AppNotificationStatEntity>> =
        dao.observeAppNotificationStats()

    suspend fun clearAppNotificationStats() = dao.clearAppNotificationStats()

    // Automation Center Rules (WorkManager)
    suspend fun saveAutomationRule(rule: com.example.data.database.AutomationRuleEntity) = dao.insertAutomationRule(rule)
    suspend fun setAutomationRuleEnabled(id: Long, enabled: Boolean) = dao.setAutomationRuleEnabled(id, enabled)
    suspend fun deleteAutomationRule(id: Long) = dao.deleteAutomationRuleById(id)
    suspend fun getAutomationRulesOnce() = dao.getAutomationRulesOnce()

    // Privacy Center: Complete local data wipe (PART 4.4)
    suspend fun wipeAllLocalDatabaseTables() {
        dao.clearScanHistory()
        dao.clearCleanHistory()
        dao.clearGrantedFolders()
        dao.clearAllTrashItems()
        dao.clearWhitelist()
        dao.clearStorageSnapshots()
        dao.clearVaultItems()
        dao.clearVaultNotes()
        dao.clearVaultTotps()
        dao.clearAutomationRules()
        dao.clearPermissionSnapshots()
        dao.clearPermissionChangeLogs()
        dao.clearIntruderLogs()
        dao.clearIntegrityRecords()
        dao.clearBatteryTelemetry()
        dao.clearChargingSessions()
        dao.clearFileDistributionCache()
        dao.clearAppSizeSnapshots()
        dao.clearAppNotificationStats()
    }
}
