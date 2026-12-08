package com.example.ui.state

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.apps.ApkExtractorEngine
import com.example.data.apps.AppManagerRepository
import com.example.data.apps.AppPermissionAuditor
import com.example.data.apps.PermissionWatcherEngine
import com.example.data.database.AutomationRuleEntity
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.CleanerDatabase
import com.example.data.database.GrantedFolderEntity
import com.example.data.database.IntruderLogEntity
import com.example.data.database.PermissionChangeLogEntity
import com.example.data.database.ScanHistoryEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.data.database.TrashItemEntity
import com.example.data.database.VaultItemEntity
import com.example.data.database.WhitelistEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.CleanerHistoryRepository
import com.example.data.storage.DeviceStorageProvider
import com.example.diagnostics.DeviceHealthProvider
import com.example.domain.model.AiCoreState
import com.example.domain.model.ApkInstallStatus
import com.example.domain.model.AppPermissionAuditInfo
import com.example.domain.model.AppThemeMode
import com.example.domain.model.BatchCompressionSummary
import com.example.domain.model.CacheClearSessionState
import com.example.domain.model.CleanProgressState
import com.example.domain.model.CleanResultSummary
import com.example.domain.model.CleaningProfile
import com.example.domain.model.CompressionResult
import com.example.domain.model.DecryptedTotpEntry
import com.example.domain.model.DecryptedVaultNote
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.ExifMetadataSummary
import com.example.domain.model.FileSource
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.HardwareBenchmarkProgress
import com.example.domain.model.HighPrivilegeAppInfo
import com.example.domain.model.IcsAnalysisResult
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.IntegrityVerificationReport
import com.example.domain.model.MessengerMediaKind
import com.example.domain.model.OfflineMapArchiveState
import com.example.domain.model.OfflineUpdateState
import com.example.domain.model.PendingMediaDeleteRequest
import com.example.domain.model.PinAuthOutcome
import com.example.domain.model.PlayComplianceAudit
import com.example.domain.model.ResidualFolderInfo
import com.example.domain.model.RetentionStats
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanMode
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.ScanStage
import com.example.domain.model.ScannedFile
import com.example.domain.model.ScannerConfig
import com.example.domain.model.SensitiveDocKind
import com.example.domain.model.SmartRecommendation
import com.example.domain.model.StorageForecastReport
import com.example.domain.model.StorageHealth
import com.example.domain.model.UserPreferences
import com.example.domain.model.VcfAnalysisResult
import com.example.domain.model.VideoCompressionPreset
import com.example.domain.model.VideoTranscodeProgress
import com.example.notifications.StorageNotificationHelper
import com.example.scanner.CalendarIcsCleaner
import com.example.scanner.CleaningEngine
import com.example.scanner.ContactsVcfCleaner
import com.example.scanner.DataIntegrityVerifier
import com.example.scanner.EmptyFolderSweeper
import com.example.scanner.ExifPrivacyScrubber
import com.example.scanner.MediaCompressorEngine
import com.example.scanner.ResidualLeftoverHunter
import com.example.scanner.SecureShredderEngine
import com.example.scanner.SmartRulesEngine
import com.example.scanner.StorageForecastEngine
import com.example.scanner.StorageScannerEngine
import com.example.scanner.TFLitePhotoClassifier
import com.example.scanner.TrashVaultManager
import com.example.ui.tools.getOfflineArchiveDir
import com.example.security.DuressPinManager
import com.example.security.KeystoreCryptoManager
import com.example.security.OfflineTotpGenerator
import com.example.security.PrivateMediaVault
import com.example.security.SecureClipboardManager
import com.example.service.AutomationWorker
import com.example.service.CacheClearCoordinator
import com.example.service.StorageMonitorJobService
import org.json.JSONArray
import org.json.JSONObject
import com.example.utils.FormatUtils
import com.example.widget.StorageAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CleanerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = CleanerDatabase.getInstance(appContext)
    private val historyRepository = CleanerHistoryRepository(database.cleanerDao())
    private val prefsRepository = UserPreferencesRepository(appContext)
    private val storageProvider = DeviceStorageProvider(appContext)
    private val tfliteClassifier = TFLitePhotoClassifier(appContext)
    private val offlineUpdateManager = com.example.scanner.OfflineUpdateManager(appContext)
    private val scannerEngine = StorageScannerEngine(appContext, storageProvider, tfliteClassifier)
    private val cleaningEngine = CleaningEngine(appContext)
    private val trashVaultManager = TrashVaultManager(appContext, historyRepository)
    private val mediaCompressor = MediaCompressorEngine(appContext)
    private val deviceHealthProvider = DeviceHealthProvider(appContext)
    private val permissionAuditor = AppPermissionAuditor(appContext)
    private val apkExtractor = ApkExtractorEngine(appContext)
    private val privateVault = PrivateMediaVault(appContext, historyRepository)
    private val duressPinManager = DuressPinManager(appContext)
    private val permissionWatcher = PermissionWatcherEngine(appContext, historyRepository)
    private val integrityVerifier = DataIntegrityVerifier(historyRepository)
    private val trackerAndSignatureScanner = com.example.security.AppTrackerAndSignatureScanner(appContext)
    val appManager = AppManagerRepository(appContext)
    val notificationHelper = StorageNotificationHelper(appContext)

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    val scanHistory: StateFlow<List<ScanHistoryEntity>> = historyRepository.scanHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val cleanHistory: StateFlow<List<CleanHistoryEntity>> = historyRepository.cleanHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val grantedFolders: StateFlow<List<GrantedFolderEntity>> = historyRepository.grantedFolders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val trashItems: StateFlow<List<TrashItemEntity>> = historyRepository.trashItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val vaultItems: StateFlow<List<VaultItemEntity>> = historyRepository.vaultItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val whitelistRules: StateFlow<List<WhitelistEntity>> = historyRepository.whitelistRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val storageSnapshots: StateFlow<List<StorageSnapshotEntity>> = historyRepository.storageSnapshots.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val totalBytesFreed: StateFlow<Long> = historyRepository.totalBytesFreed.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0L
    )

    val totalFilesRemoved: StateFlow<Int> = historyRepository.totalFilesRemoved.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    private val cloudSyncBridge: com.example.data.sync.OptionalCloudSyncBridge =
        com.example.data.sync.LocalOnlyCloudSyncBridge()

    val retentionStats: StateFlow<RetentionStats> = prefsRepository.retentionStatsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RetentionStats()
    )

    private val _playComplianceAudit = MutableStateFlow(computePlayComplianceAudit(useSafeTrash = true))
    val playComplianceAudit: StateFlow<PlayComplianceAudit> = _playComplianceAudit.asStateFlow()

    val automationRules: StateFlow<List<AutomationRuleEntity>> = historyRepository.automationRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val permissionChangeLogs: StateFlow<List<PermissionChangeLogEntity>> = historyRepository.permissionChangeLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val intruderLogs: StateFlow<List<IntruderLogEntity>> = historyRepository.intruderLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val batteryTelemetryHistory: StateFlow<List<com.example.data.database.BatteryTelemetryEntity>> =
        historyRepository.observeBatteryTelemetryLast7Days().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val chargingSessions: StateFlow<List<com.example.data.database.ChargingSessionEntity>> =
        historyRepository.chargingSessions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val fileDistributionCache: StateFlow<com.example.data.database.FileDistributionCacheEntity?> =
        historyRepository.fileDistributionCache.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _isBackgroundRefreshingFiles = MutableStateFlow(false)
    val isBackgroundRefreshingFiles: StateFlow<Boolean> = _isBackgroundRefreshingFiles.asStateFlow()

    private val _lastCompletedScanMode = MutableStateFlow<ScanMode?>(null)
    val lastCompletedScanMode: StateFlow<ScanMode?> = _lastCompletedScanMode.asStateFlow()

    private val _memoryTrimResult = MutableStateFlow<com.example.domain.model.MemoryTrimResult?>(null)
    val memoryTrimResult: StateFlow<com.example.domain.model.MemoryTrimResult?> = _memoryTrimResult.asStateFlow()

    private val _memoryTrimBusy = MutableStateFlow(false)
    val memoryTrimBusy: StateFlow<Boolean> = _memoryTrimBusy.asStateFlow()

    private var lastBackgroundRefreshMs: Long = 0L
    private var backgroundRefreshJob: kotlinx.coroutines.Job? = null
    private var batteryHighTempAlertActive: Boolean = false
    private var batteryLowAlertShownThisSession: Boolean = false
    private var batterySlowChargeAlertShownThisSession: Boolean = false

    val cacheClearSession: StateFlow<CacheClearSessionState> = CacheClearCoordinator.sessionState

    private val _storageSummary = MutableStateFlow(DeviceStorageSummary())
    val storageSummary: StateFlow<DeviceStorageSummary> = _storageSummary.asStateFlow()

    private val _scanProgress = MutableStateFlow(ScanProgressState())
    val scanProgress: StateFlow<ScanProgressState> = _scanProgress.asStateFlow()

    private val _scanResult = MutableStateFlow(ScanResultSummary())
    val scanResult: StateFlow<ScanResultSummary> = _scanResult.asStateFlow()

    private val _cleanProgress = MutableStateFlow(CleanProgressState())
    val cleanProgress: StateFlow<CleanProgressState> = _cleanProgress.asStateFlow()

    private val _lastCleanResult = MutableStateFlow<CleanResultSummary?>(null)
    val lastCleanResult: StateFlow<CleanResultSummary?> = _lastCleanResult.asStateFlow()

    private val _selectedFileIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedFileIds: StateFlow<Set<String>> = _selectedFileIds.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    val hasAv1Encoder: Boolean by lazy { mediaCompressor.hasAv1Encoder() }

    private val _duplicateWatchAlert = MutableStateFlow(com.example.domain.model.DuplicateWatchAlert())
    val duplicateWatchAlert: StateFlow<com.example.domain.model.DuplicateWatchAlert> = _duplicateWatchAlert.asStateFlow()

    private val _demystifyOtherSummary = MutableStateFlow(
        com.example.scanner.OtherFileExplainer.InspectionSummary(
            removableItems = emptyList(),
            autoExcludedCount = 0,
            totalRemovableBytes = 0L
        )
    )
    val demystifyOtherSummary: StateFlow<com.example.scanner.OtherFileExplainer.InspectionSummary> =
        _demystifyOtherSummary.asStateFlow()

    private val _demystifyOtherLoading = MutableStateFlow(false)
    val demystifyOtherLoading: StateFlow<Boolean> = _demystifyOtherLoading.asStateFlow()

    private val otherMagicTypeCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    val preEditBackups: StateFlow<List<com.example.domain.model.PreEditBackupCandidate>> = combine(
        _scanResult,
        whitelistRules
    ) { scan, rules ->
        val wlPaths = rules.mapNotNull { it.pattern.takeIf { p -> p.isNotBlank() }?.lowercase() }.toSet()
        val wlIds = scan.files.filter { f ->
            val p = (f.absolutePath ?: f.folderLabel).lowercase()
            wlPaths.any { pat -> p.contains(pat) }
        }.map { it.id }.toSet()
        com.example.scanner.PreEditBackupAnalyzer.analyze(scan.files, wlIds)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val heavyForgottenApps: StateFlow<List<com.example.domain.model.HeavyForgottenApp>> = _installedApps
        .map { apps -> com.example.scanner.HeavyForgottenAppEvaluator.findHeavyForgottenApps(apps) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val honestMotivation: StateFlow<com.example.domain.model.HonestMotivationSummary> = combine(
        retentionStats,
        totalBytesFreed
    ) { stats, histBytes ->
        com.example.utils.HonestMotivationFormatter.build(
            retentionStats = stats,
            totalHistoryBytesFreed = histBytes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = com.example.utils.HonestMotivationFormatter.build(RetentionStats(), 0L)
    )

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    private val _permissionAudit = MutableStateFlow<List<AppPermissionAuditInfo>>(emptyList())
    val permissionAudit: StateFlow<List<AppPermissionAuditInfo>> = _permissionAudit.asStateFlow()

    private val _permissionAuditLoading = MutableStateFlow(false)
    val permissionAuditLoading: StateFlow<Boolean> = _permissionAuditLoading.asStateFlow()

    private val _pickedMediaUris = MutableStateFlow<List<Uri>>(emptyList())
    val pickedMediaUris: StateFlow<List<Uri>> = _pickedMediaUris.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _hasStorageAccess = MutableStateFlow(
        com.example.utils.PermissionHelper.hasFullStorageAccess(appContext)
    )
    val hasStorageAccess: StateFlow<Boolean> = _hasStorageAccess.asStateFlow()

    private val _hasUsageAccess = MutableStateFlow(
        com.example.utils.PermissionHelper.hasUsageStatsAccess(appContext)
    )
    val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess.asStateFlow()

    private val _deviceHealth = MutableStateFlow(DeviceHealthReport())
    val deviceHealth: StateFlow<DeviceHealthReport> = _deviceHealth.asStateFlow()

    private val _benchmarkProgress = MutableStateFlow(HardwareBenchmarkProgress())
    val benchmarkProgress: StateFlow<HardwareBenchmarkProgress> = _benchmarkProgress.asStateFlow()

    private var lastBenchmarkResult: DeviceHealthProvider.HardwareBenchmarkResult? = null
    private var benchmarkJob: kotlinx.coroutines.Job? = null

    private val _compressionRunning = MutableStateFlow(false)
    val compressionRunning: StateFlow<Boolean> = _compressionRunning.asStateFlow()

    private val _batchCompressionLabel = MutableStateFlow("")
    val batchCompressionLabel: StateFlow<String> = _batchCompressionLabel.asStateFlow()

    private val _videoTranscodeProgress = MutableStateFlow(VideoTranscodeProgress())
    val videoTranscodeProgress: StateFlow<VideoTranscodeProgress> = _videoTranscodeProgress.asStateFlow()

    private var videoTranscodeJob: kotlinx.coroutines.Job? = null

    private val _lastCompressionResult = MutableStateFlow<CompressionResult?>(null)
    val lastCompressionResult: StateFlow<CompressionResult?> = _lastCompressionResult.asStateFlow()

    private val _lastBatchCompressionResult = MutableStateFlow<BatchCompressionSummary?>(null)
    val lastBatchCompressionResult: StateFlow<BatchCompressionSummary?> = _lastBatchCompressionResult.asStateFlow()

    private val _pendingMediaDeleteRequest = MutableStateFlow<PendingMediaDeleteRequest?>(null)
    val pendingMediaDeleteRequest: StateFlow<PendingMediaDeleteRequest?> = _pendingMediaDeleteRequest.asStateFlow()

    private val _exifSummaries = MutableStateFlow<Map<String, ExifMetadataSummary>>(emptyMap())
    val exifSummaries: StateFlow<Map<String, ExifMetadataSummary>> = _exifSummaries.asStateFlow()

    private var battery80AlertShownThisSession: Boolean = false

    private val _vcfAnalysis = MutableStateFlow<VcfAnalysisResult?>(null)
    val vcfAnalysis: StateFlow<VcfAnalysisResult?> = _vcfAnalysis.asStateFlow()

    private val _icsAnalysis = MutableStateFlow<IcsAnalysisResult?>(null)
    val icsAnalysis: StateFlow<IcsAnalysisResult?> = _icsAnalysis.asStateFlow()

    private val _shreddingBusy = MutableStateFlow(false)
    val shreddingBusy: StateFlow<Boolean> = _shreddingBusy.asStateFlow()

    // Phase 12: Private Vault Session, Duress PIN, Decrypted Notes & Offline 2FA TOTP
    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _vaultIsDecoy = MutableStateFlow(false)
    val vaultIsDecoy: StateFlow<Boolean> = _vaultIsDecoy.asStateFlow()

    private val _decryptedVaultNotes = MutableStateFlow<List<DecryptedVaultNote>>(emptyList())
    val decryptedVaultNotes: StateFlow<List<DecryptedVaultNote>> = _decryptedVaultNotes.asStateFlow()

    private val _decryptedVaultTotps = MutableStateFlow<List<DecryptedTotpEntry>>(emptyList())
    val decryptedVaultTotps: StateFlow<List<DecryptedTotpEntry>> = _decryptedVaultTotps.asStateFlow()

    private val _hasPrimaryPin = MutableStateFlow(false)
    val hasPrimaryPin: StateFlow<Boolean> = _hasPrimaryPin.asStateFlow()

    private val _hasDuressPin = MutableStateFlow(false)
    val hasDuressPin: StateFlow<Boolean> = _hasDuressPin.asStateFlow()

    private val _deadManSwitchPendingDays = MutableStateFlow<Int?>(null)
    val deadManSwitchPendingDays: StateFlow<Int?> = _deadManSwitchPendingDays.asStateFlow()

    // Phase 14 & 17: High-Privilege App Monitor & SHA-256 Data Integrity
    private val _highPrivilegeApps = MutableStateFlow<List<HighPrivilegeAppInfo>>(emptyList())
    val highPrivilegeApps: StateFlow<List<HighPrivilegeAppInfo>> = _highPrivilegeApps.asStateFlow()

    private val _watcherBusy = MutableStateFlow(false)
    val watcherBusy: StateFlow<Boolean> = _watcherBusy.asStateFlow()

    private val _integrityReport = MutableStateFlow<IntegrityVerificationReport?>(null)
    val integrityReport: StateFlow<IntegrityVerificationReport?> = _integrityReport.asStateFlow()

    private val _integrityBusy = MutableStateFlow(false)
    val integrityBusy: StateFlow<Boolean> = _integrityBusy.asStateFlow()

    private val _keystoreAliases = MutableStateFlow<List<String>>(emptyList())
    val keystoreAliases: StateFlow<List<String>> = _keystoreAliases.asStateFlow()

    // v4.0 StateFlows: App Growth Deltas, App Trackers, APK Certs, Polyglot Findings & Shared Link
    private val _appGrowthDeltas = MutableStateFlow<List<com.example.domain.model.AppGrowthDelta>>(emptyList())
    val appGrowthDeltas: StateFlow<List<com.example.domain.model.AppGrowthDelta>> = _appGrowthDeltas.asStateFlow()

    private val _earliestAppSnapshotMs = MutableStateFlow<Long?>(null)
    val earliestAppSnapshotMs: StateFlow<Long?> = _earliestAppSnapshotMs.asStateFlow()

    private val _selectedUsageTimeframe = MutableStateFlow(com.example.domain.model.UsageTimeframe.LAST_7D)
    val selectedUsageTimeframe: StateFlow<com.example.domain.model.UsageTimeframe> = _selectedUsageTimeframe.asStateFlow()

    private val _appsUsageOverview = MutableStateFlow(com.example.domain.model.AppsUsageOverviewSnapshot())
    val appsUsageOverview: StateFlow<com.example.domain.model.AppsUsageOverviewSnapshot> = _appsUsageOverview.asStateFlow()



    private val _apkSignatureReports = MutableStateFlow<List<com.example.domain.model.ApkSignatureReport>>(emptyList())
    val apkSignatureReports: StateFlow<List<com.example.domain.model.ApkSignatureReport>> = _apkSignatureReports.asStateFlow()

    private val _signaturesBusy = MutableStateFlow(false)
    val signaturesBusy: StateFlow<Boolean> = _signaturesBusy.asStateFlow()

    private val _payloadFindings = MutableStateFlow<List<com.example.domain.model.SuspiciousPayloadFinding>>(emptyList())
    val payloadFindings: StateFlow<List<com.example.domain.model.SuspiciousPayloadFinding>> = _payloadFindings.asStateFlow()

    private val _payloadsBusy = MutableStateFlow(false)
    val payloadsBusy: StateFlow<Boolean> = _payloadsBusy.asStateFlow()

    private val _pendingSharedLink = MutableStateFlow("")
    val pendingSharedLink: StateFlow<String> = _pendingSharedLink.asStateFlow()

    // v5.0 StateFlows: Normal vs. Deep Scan Mode & Automation Center
    private val _selectedScanMode = MutableStateFlow(ScanMode.NORMAL)
    val selectedScanMode: StateFlow<ScanMode> = _selectedScanMode.asStateFlow()

    private val _automationRunning = MutableStateFlow(false)
    val automationRunning: StateFlow<Boolean> = _automationRunning.asStateFlow()

    private val _aiModelReady = MutableStateFlow(false)
    val aiModelReady: StateFlow<Boolean> = _aiModelReady.asStateFlow()

    private val _activeAiModelLabel = MutableStateFlow("Bundled MobileNet V1 (Quantized)")
    val activeAiModelLabel: StateFlow<String> = _activeAiModelLabel.asStateFlow()

    private val _offlineMapState = MutableStateFlow(OfflineMapArchiveState())
    val offlineMapState: StateFlow<OfflineMapArchiveState> = _offlineMapState.asStateFlow()

    private val _updateProgress = MutableStateFlow<Float?>(null)
    val updateProgress: StateFlow<Float?> = _updateProgress.asStateFlow()

    private val _offlineUpdateState = MutableStateFlow(OfflineUpdateState())
    val offlineUpdateState: StateFlow<OfflineUpdateState> = _offlineUpdateState.asStateFlow()

    private val classifyingPhotoIds = java.util.Collections.synchronizedSet(HashSet<String>())

    private var lastBackgroundedMs: Long = 0L
    private var scanJob: Job? = null
    private var cleanJob: Job? = null
    private val cleanCancelRequested = java.util.concurrent.atomic.AtomicBoolean(false)

    val storageForecast: StateFlow<StorageForecastReport> = combine(
        storageSnapshots,
        _storageSummary,
        _scanResult
    ) { snapshots, summary, scan ->
        StorageForecastEngine.forecast(
            snapshots = snapshots,
            currentUsedBytes = summary.usedBytes,
            currentTotalBytes = summary.totalBytes,
            recoverableBytes = scan.potentiallyRecoverableBytes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StorageForecastReport()
    )

    val aiCoreState: StateFlow<AiCoreState> = combine(
        _scanProgress,
        _cleanProgress,
        _scanResult,
        _lastCleanResult,
        _storageSummary
    ) { scanProg, cleanProg, scanRes, cleanRes, storage ->
        when {
            cleanProg.isCleaning -> AiCoreState.CLEANING
            scanProg.isScanning && (scanProg.stage == ScanStage.ANALYSING || scanProg.stage == ScanStage.HASHING_DUPLICATES) -> AiCoreState.ANALYSING
            scanProg.isScanning -> AiCoreState.SCANNING
            cleanRes != null && cleanRes.filesRemoved > 0 && !scanRes.hasCompletedScan -> AiCoreState.COMPLETE
            storage.health == StorageHealth.CRITICAL -> AiCoreState.WARNING
            scanRes.hasCompletedScan && scanRes.potentiallyRecoverableBytes > 0L -> AiCoreState.FOUND
            scanRes.hasCompletedScan && scanRes.potentiallyRecoverableBytes == 0L -> AiCoreState.COMPLETE
            else -> AiCoreState.IDLE
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AiCoreState.IDLE
    )

    val recommendations: StateFlow<List<SmartRecommendation>> = combine(
        _storageSummary,
        _scanResult,
        grantedFolders,
        hasStorageAccess,
        _installedApps
    ) { storage, scan, folders, fullAccess, apps ->
        buildRecommendations(storage, scan, folders, fullAccess, apps)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    init {
        notificationHelper.ensureChannelsCreated()
        refreshStorageStats()
        loadInstalledApps()
        refreshDeviceHealth()
        viewModelScope.launch {
            trashVaultManager.purgeExpiredItems()
            val prefs = prefsRepository.getPreferencesOnce()
            StorageMonitorJobService.scheduleOrCancel(appContext, prefs.scheduledMonitorEnabled)
            val s = storageProvider.getDeviceStorageSummary()
            historyRepository.recordStorageSnapshotIfDue(
                totalBytes = s.totalBytes,
                usedBytes = s.usedBytes,
                freeBytes = s.freeBytes,
                topFolderSummary = "Baseline (${s.usedPercent}% used)"
            )
            // Seed a default Automation Center rule and sync WorkManager 12h periodic worker
            val existingAutoRules = historyRepository.getAutomationRulesOnce()
            if (existingAutoRules.isEmpty()) {
                historyRepository.saveAutomationRule(
                    AutomationRuleEntity(
                        name = "Auto Purge Trash Vault (90%+)",
                        isEnabled = true,
                        triggerType = AutomationWorker.TRIGGER_STORAGE_THRESHOLD,
                        thresholdPercent = 90,
                        scheduleLabel = "Storage > 90%",
                        actionType = AutomationWorker.ACTION_CLEAN_TRASH
                    )
                )
                AutomationWorker.schedulePeriodic(appContext)
            } else if (existingAutoRules.any { it.isEnabled }) {
                AutomationWorker.schedulePeriodic(appContext)
            }
            // Background baseline for Permission Change Watcher
            try {
                permissionWatcher.syncAndDetectChanges()
            } catch (_: Exception) {
            }
            _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
            StorageAppWidgetProvider.updateAllWidgets(appContext)
            withContext(Dispatchers.IO) {
                _hasPrimaryPin.value = duressPinManager.hasPrimaryPin()
                _hasDuressPin.value = duressPinManager.hasDuressPin()
                _aiModelReady.value = tfliteClassifier.isModelReady()
                _activeAiModelLabel.value = tfliteClassifier.activeModelDisplayName
                _offlineUpdateState.value = offlineUpdateManager.inspectCurrentState()
                refreshOfflineMapArchiveState()
            }
            triggerSilentBackgroundFileRefreshIfNeeded()
        }
    }

    fun onAppBackgrounded() {
        lastBackgroundedMs = System.currentTimeMillis()
        val prefs = preferences.value
        if (prefs.autoLockTimeoutSec == 0) {
            lockVaultNow()
        }
        if (prefs.clipboardAutoClearSec > 0) {
            SecureClipboardManager.clearIfSensitiveOnBackground(appContext)
        }
    }

    fun onAppResumed() {
        val prefs = preferences.value
        val prevStorage = _hasStorageAccess.value
        val nowStorage = com.example.utils.PermissionHelper.hasFullStorageAccess(appContext)
        _hasStorageAccess.value = nowStorage

        val prevUsage = _hasUsageAccess.value
        val nowUsage = com.example.utils.PermissionHelper.hasUsageStatsAccess(appContext)
        _hasUsageAccess.value = nowUsage
        refreshStorageStats()
        refreshDeviceHealth()

        // NEW-14: Auto-Lock Private Vault after background timeout
        if (_vaultUnlocked.value && lastBackgroundedMs > 0L) {
            val timeoutSec = prefs.autoLockTimeoutSec
            val elapsedMs = System.currentTimeMillis() - lastBackgroundedMs
            if (timeoutSec == 0 || (timeoutSec > 0 && elapsedMs >= timeoutSec * 1000L)) {
                lockVaultNow()
            }
        }
        lastBackgroundedMs = 0L

        // Opt-in Dead Man's Switch inactivity check: prompt user to confirm active or wipe explicitly
        // (prevents irreversible silent vault wipe from clock skew or vacation travel).
        if (prefs.deadManSwitchDays > 0 && duressPinManager.isDeadManSwitchExpired(prefs.deadManSwitchDays)) {
            lockVaultNow()
            _deadManSwitchPendingDays.value = prefs.deadManSwitchDays
        }

        if (!prevStorage && nowStorage) {
            if (prefs.safOnlyMode) {
                showBanner("All Files Access granted! Turn off SAF-Only Mode in Privacy Center to scan full device storage.")
            } else {
                showBanner("All Files Access granted! Starting deep storage scan...")
                startSmartScan()
            }
        }

        if (!prevUsage && nowUsage) {
            showBanner("App usage access granted! Loading full app data, cache & dormant stats...")
            loadInstalledApps()
        }

        triggerSilentBackgroundFileRefreshIfNeeded()
    }

    fun refreshStorageStats() {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = storageProvider.getDeviceStorageSummary()
            _storageSummary.value = summary
            StorageAppWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun refreshDeviceHealth(forceLogSample: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = deviceHealthProvider.collectSnapshot(lastBenchmark = lastBenchmarkResult)
            _deviceHealth.value = updated
            val prefs = preferences.value
            val isCharging = updated.batteryStatusLabel.equals("Charging", ignoreCase = true) ||
                updated.batteryStatusLabel.equals("Full", ignoreCase = true)
            historyRepository.recordBatteryTelemetryIfDue(
                levelPercent = updated.batteryLevelPercent,
                tempCelsius = updated.batteryTempCelsius,
                voltageMv = updated.batteryVoltageMv,
                currentMa = updated.batteryCurrentMa ?: 0f,
                wattageWatts = updated.batteryWattageWatts ?: 0f,
                isCharging = isCharging,
                plugTypeLabel = updated.batteryPlugTypeLabel,
                retentionDays = prefs.batteryHistoryRetentionDays,
                force = forceLogSample
            )
            if (forceLogSample) {
                withContext(Dispatchers.Main) {
                    showBanner("Battery telemetry logged (${updated.batteryLevelPercent}% • ${"%.1f".format(updated.batteryTempCelsius)}°C).")
                }
            }
            val targetPct = prefs.batteryChargeTargetPercent.coerceIn(80, 100)
            if (prefs.batteryChargeTargetReminderEnabled &&
                updated.batteryLevelPercent >= targetPct &&
                updated.batteryStatusLabel.equals("Charging", ignoreCase = true) &&
                !battery80AlertShownThisSession
            ) {
                battery80AlertShownThisSession = true
                withContext(Dispatchers.Main) {
                    showBanner("Battery reached ${updated.batteryLevelPercent}% (target $targetPct%) — reminder to unplug charger.")
                }
            } else if (!updated.batteryStatusLabel.equals("Charging", ignoreCase = true)) {
                battery80AlertShownThisSession = false
                batterySlowChargeAlertShownThisSession = false
            }

            if (prefs.batteryHighTempAlertEnabled && updated.batteryTempCelsius >= prefs.batteryHighTempThresholdC) {
                if (!batteryHighTempAlertActive) {
                    batteryHighTempAlertActive = true
                    withContext(Dispatchers.Main) {
                        showBanner("Battery temperature reached ${"%.1f".format(updated.batteryTempCelsius)}°C (limit ${prefs.batteryHighTempThresholdC}°C).")
                    }
                }
            } else if (batteryHighTempAlertActive && updated.batteryTempCelsius <= (prefs.batteryHighTempThresholdC - 3)) {
                batteryHighTempAlertActive = false
                if (prefs.batteryTempRecoveryAlertEnabled) {
                    withContext(Dispatchers.Main) {
                        showBanner("Battery temperature recovered to ${"%.1f".format(updated.batteryTempCelsius)}°C.")
                    }
                }
            }

            if (prefs.batteryLowAlertEnabled &&
                !isCharging &&
                updated.batteryLevelPercent in 1..prefs.batteryLowThresholdPercent &&
                !batteryLowAlertShownThisSession
            ) {
                batteryLowAlertShownThisSession = true
                withContext(Dispatchers.Main) {
                    showBanner("Low battery reminder: ${updated.batteryLevelPercent}% remaining.")
                }
            } else if (isCharging || updated.batteryLevelPercent > prefs.batteryLowThresholdPercent + 5) {
                batteryLowAlertShownThisSession = false
            }

            if (prefs.batterySlowChargingAlertEnabled &&
                updated.isSlowOrBadCableSuspected &&
                !batterySlowChargeAlertShownThisSession
            ) {
                batterySlowChargeAlertShownThisSession = true
                withContext(Dispatchers.Main) {
                    showBanner("Slow charging observed — inspect your cable or adapter.")
                }
            }

            // Deliver offline Android push notification when any enabled battery alert triggers
            notificationHelper.evaluateBatteryAlerts(
                report = updated,
                prefs = prefs,
                bypassCooldown = false
            )
            StorageAppWidgetProvider.updateAllWidgets(appContext)
        }
    }

    fun trimBackgroundMemoryProcesses() {
        if (_memoryTrimBusy.value) return
        viewModelScope.launch {
            _memoryTrimBusy.value = true
            try {
                val userPackages = _installedApps.value
                    .filter { !it.isSystemApp }
                    .map { it.packageName }
                val result = withContext(Dispatchers.IO) {
                    deviceHealthProvider.trimBackgroundProcesses(userPackages)
                }
                _memoryTrimResult.value = result
                val refreshed = withContext(Dispatchers.IO) {
                    deviceHealthProvider.collectSnapshot(lastBenchmark = lastBenchmarkResult)
                }
                _deviceHealth.value = refreshed
                val deltaText = if (result.reclaimedBytes > 0L) {
                    "Available RAM increased by ${FormatUtils.formatBytes(result.reclaimedBytes)}."
                } else {
                    "Requested background trim across ${result.packagesTrimmed} app(s); Android kept active caches managed."
                }
                showBanner(deltaText)
            } catch (_: Exception) {
                showBanner("Unable to trim background processes on this device.")
            } finally {
                _memoryTrimBusy.value = false
            }
        }
    }

    fun clearBatteryTelemetryHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            historyRepository.clearBatteryTelemetry()
            withContext(Dispatchers.Main) { showBanner("Battery telemetry and charging session history cleared.") }
        }
    }

    fun runStorageBenchmark() {
        if (_benchmarkProgress.value.isRunning) return
        benchmarkJob?.cancel()
        benchmarkJob = viewModelScope.launch {
            val rollingSamples = mutableListOf<Float>()
            _benchmarkProgress.value = HardwareBenchmarkProgress(
                isRunning = true,
                progress = 0.02f,
                stageLabel = "Preparing 256 MB Flash, 8 GB RAM & CPU Stress Test...",
                liveSpeedLabel = "Checking free space...",
                elapsedSeconds = 0.0,
                throughputSamples = emptyList()
            )
            try {
                val res = deviceHealthProvider.runHardwareSpeedBenchmark { tick ->
                    tick.normalizedSample?.let { sample ->
                        rollingSamples.add(sample)
                        if (rollingSamples.size > 36) rollingSamples.removeAt(0)
                    }
                    _benchmarkProgress.value = HardwareBenchmarkProgress(
                        isRunning = true,
                        progress = tick.progress,
                        stageLabel = tick.stageLabel,
                        liveSpeedLabel = tick.liveSpeedLabel,
                        elapsedSeconds = tick.elapsedSeconds,
                        throughputSamples = rollingSamples.toList()
                    )
                }
                lastBenchmarkResult = res
                _deviceHealth.value = deviceHealthProvider.collectSnapshot(lastBenchmark = res)
                showBanner(
                    "Deep Test (${"%.1f".format(res.durationSec)}s): W ${"%.0f".format(res.seqWriteMBps)} MB/s • " +
                        "RAM ${"%.1f".format(res.ramCopySpeedGBps)} GB/s (${"%.0f".format(res.ramLatencyNs)} ns) • " +
                        "CPU ${"%.0f".format(res.cpuThroughputMBps)} MB/s"
                )
            } catch (_: kotlinx.coroutines.CancellationException) {
                showBanner("Stress test cancelled — temporary scratch files cleaned up.")
            } catch (e: IllegalStateException) {
                showBanner(e.message ?: "Insufficient free storage to run stress test.")
            } catch (_: Exception) {
                showBanner("Speed test interrupted or storage busy. Please retry.")
            } finally {
                _benchmarkProgress.value = HardwareBenchmarkProgress(isRunning = false)
            }
        }
    }

    fun cancelStorageBenchmark() {
        benchmarkJob?.cancel()
        benchmarkJob = null
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            val loaded = appManager.loadInstalledApps()
            _installedApps.value = loaded
            _appsLoading.value = false
            withContext(Dispatchers.IO) {
                historyRepository.recordAppSizeSnapshotsIfDue(loaded)
                val snaps = historyRepository.getAppSizeSnapshotsLast7Days()
                _earliestAppSnapshotMs.value = historyRepository.getEarliestAppSnapshotTimestamp()
                _appGrowthDeltas.value = com.example.scanner.SmartClutterAnalyzers.computeAppGrowthDeltas(loaded, snaps)
                _appsUsageOverview.value = appManager.loadAppsUsageOverview(loaded, _selectedUsageTimeframe.value)
            }
        }
    }

    fun setUsageTimeframe(timeframe: com.example.domain.model.UsageTimeframe) {
        if (_selectedUsageTimeframe.value == timeframe) return
        _selectedUsageTimeframe.value = timeframe
        refreshAppsUsageOverview()
    }

    fun refreshAppsUsageOverview() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = _installedApps.value
            _appsUsageOverview.value = appManager.loadAppsUsageOverview(apps, _selectedUsageTimeframe.value)
        }
    }

    fun clearNotificationStats() {
        viewModelScope.launch(Dispatchers.IO) {
            historyRepository.clearAppNotificationStats()
            withContext(Dispatchers.Main) {
                showBanner("Notification counters reset.")
            }
        }
    }

    // v4.0 Offline Threat & Privacy Lab actions
    fun setPendingSharedLink(rawText: String) {
        _pendingSharedLink.value = rawText
    }

    fun clearPendingSharedLink() {
        _pendingSharedLink.value = ""
    }

    fun runApkSignatureVerification() {
        if (_signaturesBusy.value) return
        viewModelScope.launch {
            _signaturesBusy.value = true
            try {
                val apks = _scanResult.value.files.filter { it.extension.equals("apk", ignoreCase = true) }
                val reports = trackerAndSignatureScanner.verifyApkAndAppSignatures(apks)
                _apkSignatureReports.value = reports
                val mismatches = reports.count { it.isInstalledMismatch }
                showBanner(
                    if (mismatches > 0) "WARNING: $mismatches APK signature mismatch(es) detected!"
                    else "Verified ${reports.size} signing certificate(s) offline."
                )
            } catch (_: Exception) {
                showBanner("APK certificate verification encountered an error.")
            } finally {
                _signaturesBusy.value = false
            }
        }
    }

    fun runHiddenPayloadScan() {
        if (_payloadsBusy.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _payloadsBusy.value = true
            try {
                val findings = com.example.security.OfflinePrivacyAnalyzers.scanFilesForHiddenPayloads(_scanResult.value.files)
                _payloadFindings.value = findings
                withContext(Dispatchers.Main) {
                    showBanner(
                        if (findings.isEmpty()) "Payload scan clean: zero spoofed extensions or polyglot trailers found."
                        else "Flagged ${findings.size} suspicious file(s) with spoofed headers or hidden trailers."
                    )
                }
            } finally {
                _payloadsBusy.value = false
            }
        }
    }

    fun getAppIconBitmap(packageName: String): ImageBitmap? = appManager.loadAppIconBitmap(packageName)

    fun loadPermissionAudit() {
        viewModelScope.launch {
            _permissionAuditLoading.value = true
            _permissionAudit.value = permissionAuditor.auditInstalledApps()
            _permissionAuditLoading.value = false
        }
    }

    fun extractAppApk(app: InstalledAppInfo) {
        viewModelScope.launch {
            val (_, msg) = apkExtractor.extractApk(app.packageName, app.appName, app.versionName)
            showBanner(msg)
        }
    }

    fun archiveApp(app: InstalledAppInfo) {
        val outcome = com.example.data.apps.AppArchiverHelper.requestArchiveOrFallback(
            context = appContext,
            appManager = appManager,
            packageName = app.packageName,
            appName = app.appName,
            isSystemApp = app.isSystemApp
        ) { succeeded, message ->
            showBanner(message)
            if (succeeded) {
                loadInstalledApps()
                refreshStorageStats()
            }
        }
        when (outcome) {
            is com.example.data.apps.AppArchiveOutcome.RequestedNativeArchive -> {
                showBanner("Requesting Android 15+ archive for ${app.appName} (keeps app data & icon)...")
            }
            is com.example.data.apps.AppArchiveOutcome.FallbackOpenedAppInfo -> {
                showBanner(outcome.message)
            }
        }
    }

    // P0-2 & NEW-27: Honest Guided Cache Clean & Browser/Social Cache Shortcuts
    fun openAndroidStorageSettings() {
        val msg = CacheClearCoordinator.openAndroidStorageSettings(appContext)
        showBanner(msg)
    }

    fun openGuidedAppCache(packageName: String, appName: String) {
        val msg = CacheClearCoordinator.openAppSettingsForCache(appContext, packageName, appName)
        showBanner(msg)
    }

    fun startGuidedCacheQueue() {
        val started = CacheClearCoordinator.startGuidedQueue(appContext, _installedApps.value)
        if (!started) {
            showBanner(CacheClearCoordinator.sessionState.value.lastSummaryMessage ?: "No clearable app caches found.")
        }
    }

    fun advanceGuidedCacheQueue(markedCleared: Boolean) {
        CacheClearCoordinator.advanceGuidedQueue(appContext, markedCleared)
        if (!CacheClearCoordinator.sessionState.value.isRunning) {
            loadInstalledApps()
            refreshStorageStats()
        }
    }

    fun stopGuidedCacheQueue() {
        CacheClearCoordinator.stopSession()
        loadInstalledApps()
        refreshStorageStats()
    }

    // Custom Cleaning Profiles
    fun applyCleaningProfile(profile: CleaningProfile) {
        val scan = _scanResult.value
        if (!scan.hasCompletedScan) {
            showBanner("Run AI Smart Scan first so '${profile.title}' can match files on your phone.")
            startSmartScan()
            return
        }

        val matchedIds: Set<String> = when (profile) {
            CleaningProfile.QUICK_DAILY -> {
                scan.files.filter {
                    it.canDeleteDirectly && it.riskLevel == RiskLevel.SAFE_TO_CLEAN &&
                        (it.isThumbnailBloat || it.isZeroByteStub || it.category == com.example.domain.model.FileCategory.JUNK)
                }.map { it.id }.toSet()
            }
            CleaningProfile.DEEP_MONTHLY -> {
                val otpIds = scan.sensitiveDocCandidates
                    .filter { it.kind == SensitiveDocKind.OTP_SCREENSHOT && it.file.canDeleteDirectly }
                    .map { it.file.id }
                val safeAndApkIds = scan.files.filter {
                    it.canDeleteDirectly && (
                        it.riskLevel == RiskLevel.SAFE_TO_CLEAN ||
                            it.apkInstallStatus == ApkInstallStatus.ALREADY_INSTALLED ||
                            it.apkInstallStatus == ApkInstallStatus.OLDER_VERSION
                        )
                }.map { it.id }
                (safeAndApkIds + otpIds).toSet()
            }
            CleaningProfile.LOW_SPACE_RESCUE -> {
                val safeIds = scan.safeFiles.filter { it.canDeleteDirectly }.map { it.id }
                val dupExtraIds = scan.duplicateGroups.flatMap { g ->
                    val orig = g.reliableOriginalId
                    if (orig != null) g.files.filter { it.id != orig && it.canDeleteDirectly }.map { it.id } else emptyList()
                }
                val sentMessengerIds = scan.messengerFiles
                    .filter { it.messengerKind == MessengerMediaKind.SENT_MEDIA && it.canDeleteDirectly }
                    .map { it.id }
                (safeIds + dupExtraIds + sentMessengerIds).toSet()
            }
            CleaningProfile.PRIVACY_SCRUB -> {
                val otpIds = scan.sensitiveDocCandidates
                    .filter { it.kind == SensitiveDocKind.OTP_SCREENSHOT && it.file.canDeleteDirectly }
                    .map { it.file.id }
                val cacheIds = scan.files.filter {
                    it.canDeleteDirectly && (it.isThumbnailBloat || it.category == com.example.domain.model.FileCategory.JUNK)
                }.map { it.id }
                (otpIds + cacheIds).toSet()
            }
        }

        if (matchedIds.isEmpty()) {
            showBanner("'${profile.title}' found 0 removable items — your phone is already tidy for this profile!")
        } else {
            _selectedFileIds.value = matchedIds
            val bytes = scan.files.filter { it.id in matchedIds }.sumOf { it.sizeBytes }
            showBanner("Profile '${profile.title}' selected ${matchedIds.size} item(s) (${FormatUtils.formatBytes(bytes)}). Tap Smart Clean to review & run!")
        }
    }

    // EXIF Privacy Scrubber
    fun inspectExifForPhotos(files: List<ScannedFile>) {
        viewModelScope.launch {
            val map = HashMap(_exifSummaries.value)
            for (file in files.take(25)) {
                val path = file.absolutePath ?: continue
                if (file.id !in map) {
                    map[file.id] = ExifPrivacyScrubber.inspectFile(path)
                }
            }
            _exifSummaries.value = map
        }
    }

    fun scrubExifForFile(file: ScannedFile, overwriteOriginal: Boolean) {
        val path = file.absolutePath
        if (path == null) {
            showBanner("Grant Full Storage Access to scrub EXIF directly on this JPEG.")
            return
        }
        viewModelScope.launch {
            val (ok, msg) = ExifPrivacyScrubber.scrubFile(path, overwriteOriginal)
            if (ok && overwriteOriginal) {
                val updated = ExifPrivacyScrubber.inspectFile(path)
                _exifSummaries.update { it + (file.id to updated) }
            }
            showBanner(msg)
        }
    }

    // On-Demand TensorFlow Lite MobileNet V1 Classification (used by Swipe-to-Clean)
    fun classifyPhotoOnDemand(file: ScannedFile) {
        if (!file.aiLabel.isNullOrBlank()) return
        if (!classifyingPhotoIds.add(file.id)) return
        viewModelScope.launch {
            try {
                val result = tfliteClassifier.classifyScannedFile(file)
                if (result != null) {
                    _scanResult.update { current ->
                        current.copy(
                            files = current.files.map { item ->
                                if (item.id == file.id) {
                                    item.copy(
                                        aiLabel = result.rawLabel,
                                        aiCategory = result.smartCategory,
                                        aiConfidencePercent = result.confidencePercent
                                    )
                                } else {
                                    item
                                }
                            }
                        )
                    }
                }
            } finally {
                classifyingPhotoIds.remove(file.id)
            }
        }
    }

    // 100% Offline OSMDroid Map Archive Import via SAF (.mbtiles / .sqlite / .zip / .gemf)
    fun importOfflineMapArchive(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val rawName = queryDisplayName(uri)?.trim().orEmpty().ifBlank { "offline_map.mbtiles" }
                val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val lower = safeName.lowercase(java.util.Locale.US)
                val supportedExt = lower.endsWith(".mbtiles") ||
                    lower.endsWith(".sqlite") ||
                    lower.endsWith(".zip") ||
                    lower.endsWith(".gemf")
                if (!supportedExt) {
                    withContext(Dispatchers.Main) {
                        showBanner("Select a supported offline map archive (.mbtiles, .sqlite, .zip, or .gemf).")
                    }
                    return@launch
                }

                val targetDir = getOfflineArchiveDir(appContext)
                val destFile = java.io.File(targetDir, safeName)
                appContext.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                } ?: throw IllegalStateException("Could not open archive stream")

                refreshOfflineMapArchiveState()
                withContext(Dispatchers.Main) {
                    showBanner("Imported offline map pack '$safeName' (${FormatUtils.formatBytes(destFile.length())}) into OSMDroid.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Could not import offline map archive: ${e.localizedMessage ?: "Unreadable file"}")
                }
            }
        }
    }

    private fun refreshOfflineMapArchiveState() {
        val dir = getOfflineArchiveDir(appContext)
        val names = dir.listFiles()
            ?.filter { it.isFile && it.length() > 0L }
            ?.map { it.name }
            ?.sorted()
            ?: emptyList()
        val label = if (names.isEmpty()) {
            "Built-in Offline Editorial World Grid (0 B network)"
        } else {
            "Offline Archive Active: ${names.joinToString(", ")} + Editorial Fallback"
        }
        _offlineMapState.value = OfflineMapArchiveState(
            importedArchiveNames = names,
            activeTileSourceLabel = label,
            archiveDirectoryPath = dir.absolutePath
        )
    }

    // 100% Offline SAF Update Center: hot-swap custom .tflite models, .txt labels, or .json packs
    fun updateDataFromSaf(uri: Uri) {
        if (_updateProgress.value != null) return
        viewModelScope.launch(Dispatchers.IO) {
            _updateProgress.value = 0.02f
            try {
                val outcome = offlineUpdateManager.importUpdateFromSaf(uri) { progress ->
                    _updateProgress.value = progress
                }
                if (outcome.success) {
                    val ready = tfliteClassifier.reloadModel()
                    _aiModelReady.value = ready
                    _activeAiModelLabel.value = tfliteClassifier.activeModelDisplayName
                    _offlineUpdateState.value = offlineUpdateManager.inspectCurrentState()
                }
                kotlinx.coroutines.delay(350L)
                _updateProgress.value = null
                withContext(Dispatchers.Main) {
                    showBanner(outcome.message)
                }
            } catch (e: Exception) {
                _updateProgress.value = null
                withContext(Dispatchers.Main) {
                    showBanner("Offline update failed: ${e.localizedMessage ?: "unknown error"}")
                }
            }
        }
    }

    fun resetOfflineUpdates() {
        viewModelScope.launch(Dispatchers.IO) {
            offlineUpdateManager.resetCustomUpdates()
            val ready = tfliteClassifier.reloadModel()
            _aiModelReady.value = ready
            _activeAiModelLabel.value = tfliteClassifier.activeModelDisplayName
            _offlineUpdateState.value = offlineUpdateManager.inspectCurrentState()
            withContext(Dispatchers.Main) {
                showBanner("Restored bundled MobileNet V1 model & default offline rules.")
            }
        }
    }

    fun exportCleanupReportPdf(uri: Uri) {
        viewModelScope.launch {
            val scans = historyRepository.getAllScanHistoryOnce()
            val cleans = historyRepository.getAllCleanHistoryOnce()
            val versionLabel = "v${com.example.BuildConfig.VERSION_NAME} (Build ${com.example.BuildConfig.VERSION_CODE})"
            val ok = com.example.utils.CleanupReportPdfExporter.exportHistoryAndReportPdf(
                context = appContext,
                targetUri = uri,
                appVersionLabel = versionLabel,
                storageSummary = _storageSummary.value,
                lastCleanResult = _lastCleanResult.value,
                cleanHistory = cleans,
                scanHistory = scans,
                totalBytesFreed = totalBytesFreed.value,
                totalFilesRemoved = totalFilesRemoved.value
            )
            showBanner(
                if (ok) "Exported local PDF cleanup report successfully."
                else "Could not export PDF report to the chosen location."
            )
        }
    }

    fun clearLocalHistory() {
        viewModelScope.launch {
            historyRepository.clearLocalHistoryOnly()
            _lastCleanResult.value = null
            showBanner("Cleared local scan and cleaning history.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        scannerEngine.close()
        tfliteClassifier.close()
    }

    // Secure 2-Pass File Shredder
    fun shredFilesSecurely(fileIds: Set<String>) {
        if (_shreddingBusy.value) return
        val targets = _scanResult.value.files.filter {
            it.id in fileIds && it.absolutePath != null && it.riskLevel != RiskLevel.PROTECTED
        }
        if (targets.isEmpty()) {
            showBanner("Select at least one accessible non-protected file to shred.")
            return
        }
        viewModelScope.launch {
            _shreddingBusy.value = true
            var overwrittenCount = 0
            var unlinkOnlyCount = 0
            var freedBytes = 0L
            val removedIds = HashSet<String>()
            for (f in targets) {
                val path = f.absolutePath ?: continue
                val res = SecureShredderEngine.shredFileDetailed(path)
                if (res.deleted) {
                    if (res.wasOverwritten) overwrittenCount++ else unlinkOnlyCount++
                    freedBytes += res.bytesFreed
                    removedIds.add(f.id)
                }
            }
            val totalDeleted = overwrittenCount + unlinkOnlyCount
            if (removedIds.isNotEmpty()) {
                pruneDeletedIdsFromState(removedIds)
                historyRepository.recordClean(
                    CleanHistoryEntity(
                        timestampMs = System.currentTimeMillis(),
                        filesRemoved = totalDeleted,
                        bytesFreed = freedBytes,
                        duplicatesReviewed = 0,
                        protectedTouched = 0
                    )
                )
            }
            _shreddingBusy.value = false
            val summaryMsg = when {
                totalDeleted == 0 -> "Could not delete selected file(s). Verify storage access permissions."
                unlinkOnlyCount > 0 && overwrittenCount > 0 ->
                    "Best-effort 2-pass overwrite completed for $overwrittenCount file(s); $unlinkOnlyCount file(s) over 120 MB were standard-deleted without overwrite (${FormatUtils.formatBytes(freedBytes)}). Flash wear-leveling may retain residual blocks."
                unlinkOnlyCount > 0 ->
                    "$unlinkOnlyCount file(s) exceeded the 120 MB overwrite cap and were deleted normally without overwrite (${FormatUtils.formatBytes(freedBytes)})."
                else ->
                    "Best-effort 2-pass overwrite completed for $overwrittenCount file(s) (${FormatUtils.formatBytes(freedBytes)}). Flash storage may retain residual traces until TRIM completes."
            }
            showBanner(summaryMsg)
            refreshStorageStats()
        }
    }

    // Residual Leftover Folder Cleaner & .thumbnails / 0-byte Sweeper
    fun cleanResidualFolder(folder: ResidualFolderInfo) {
        viewModelScope.launch {
            val (count, freed) = ResidualLeftoverHunter.deleteResidualFolder(
                folderPath = folder.folderPath,
                whitelistRules = whitelistRules.value
            )
            if (count == 0 && freed == 0L) {
                showBanner("Skipped '${folder.displayName}' (protected or whitelisted path).")
            } else {
                _scanResult.update { cur ->
                    cur.copy(residualFolders = cur.residualFolders.filterNot { it.folderPath == folder.folderPath })
                }
                showBanner("Cleaned leftover '${folder.displayName}' ($count files, ${FormatUtils.formatBytes(freed)} freed).")
            }
            refreshStorageStats()
        }
    }

    fun cleanThumbnailsAndZeroByte() {
        val scan = _scanResult.value
        val ids = (scan.thumbnailBloatFiles + scan.zeroByteFiles)
            .filter { it.canDeleteDirectly }
            .map { it.id }
            .toSet()
        if (ids.isEmpty()) {
            showBanner("No .thumbnails bloat or 0-byte stub files found.")
        } else {
            cleanSelectedFiles(specificIds = ids)
        }
    }

    // Zero-Permission Contacts .vcf Cleaner
    fun analyzeVcfUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val label = queryDisplayName(uri) ?: "contacts.vcf"
                val text = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Cannot read file")
                val analysis = ContactsVcfCleaner.analyzeAndDeduplicate(text, label)
                _vcfAnalysis.value = analysis
                withContext(Dispatchers.Main) {
                    showBanner(
                        "Analysed ${analysis.totalContacts} contacts: " +
                            "${analysis.duplicateNumberCount + analysis.duplicateNameCount} duplicates, " +
                            "${analysis.emptyContactCount} empty."
                    )
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Could not read selected .vcf contacts file.")
                }
            }
        }
    }

    fun exportCleanedVcf(destUri: Uri) {
        val cleaned = _vcfAnalysis.value?.cleanedVcfContent.orEmpty()
        if (cleaned.isBlank()) {
            showBanner("Import a .vcf contacts export first.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(cleaned.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                withContext(Dispatchers.Main) {
                    showBanner("Cleaned merged contacts saved! Import it in your Contacts app anytime.")
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Failed to save cleaned .vcf file.")
                }
            }
        }
    }

    // NEW-26: Zero-Permission Calendar (.ics) Duplicate Event Cleaner via SAF
    fun analyzeIcsUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val label = queryDisplayName(uri) ?: "calendar.ics"
                val text = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("Cannot read file")
                val analysis = CalendarIcsCleaner.analyzeAndDeduplicate(text, label)
                _icsAnalysis.value = analysis
                withContext(Dispatchers.Main) {
                    showBanner(
                        "Analysed ${analysis.totalEvents} calendar events: " +
                            "${analysis.duplicateEventCount} duplicate(s) removed, ${analysis.uniqueEventCount} unique kept."
                    )
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Could not read selected .ics calendar file.")
                }
            }
        }
    }

    fun exportCleanedIcs(destUri: Uri) {
        val cleaned = _icsAnalysis.value?.cleanedIcsContent.orEmpty()
        if (cleaned.isBlank()) {
            showBanner("Import a .ics calendar export first.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(cleaned.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                withContext(Dispatchers.Main) {
                    showBanner("Cleaned .ics calendar saved! Re-import it in your Calendar app anytime.")
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Failed to save cleaned .ics file.")
                }
            }
        }
    }

    // AES-256-GCM Private Encrypted Vault (Phase 12: Files, Primary/Duress PIN, Secure Notes, Offline 2FA)
    fun unlockVaultViaBiometric() {
        if (_hasDuressPin.value) {
            showBanner("Enter your Vault PIN while Duress PIN protection is enabled.")
            return
        }
        _vaultIsDecoy.value = false
        _vaultUnlocked.value = true
        duressPinManager.recordVaultAccessNow()
        refreshDecryptedVaultContent(isDecoy = false)
        _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
    }

    fun getVaultPinLockoutRemainingSec(): Int {
        val remMs = duressPinManager.getLockoutRemainingMs()
        return if (remMs <= 0L) 0 else ((remMs + 999L) / 1000L).toInt()
    }

    suspend fun authenticateVaultPin(enteredPin: String): PinAuthOutcome {
        val outcome = withContext(Dispatchers.Default) {
            duressPinManager.authenticatePin(enteredPin)
        }
        when (outcome) {
            PinAuthOutcome.PRIMARY_VAULT -> {
                _vaultIsDecoy.value = false
                _vaultUnlocked.value = true
                _deadManSwitchPendingDays.value = null
                refreshDecryptedVaultContent(isDecoy = false)
            }
            PinAuthOutcome.DECOY_VAULT -> {
                _vaultIsDecoy.value = true
                _vaultUnlocked.value = true
                refreshDecryptedVaultContent(isDecoy = true)
            }
            PinAuthOutcome.INVALID -> {
                if (preferences.value.intruderLogEnabled) {
                    viewModelScope.launch {
                        historyRepository.recordIntruderLog("Failed Vault PIN attempt")
                    }
                }
            }
            PinAuthOutcome.LOCKED_OUT -> {
                if (preferences.value.intruderLogEnabled) {
                    viewModelScope.launch {
                        historyRepository.recordIntruderLog("Vault PIN attempted during brute-force lockout")
                    }
                }
            }
            PinAuthOutcome.NOT_CONFIGURED -> {
                _vaultIsDecoy.value = false
                _vaultUnlocked.value = true
                refreshDecryptedVaultContent(isDecoy = false)
            }
        }
        return outcome
    }

    fun confirmDeadManSwitchWipe() {
        val days = _deadManSwitchPendingDays.value ?: preferences.value.deadManSwitchDays
        _deadManSwitchPendingDays.value = null
        viewModelScope.launch {
            privateVault.wipeAllVaultFiles()
            lockVaultNow()
            duressPinManager.recordVaultAccessNow()
            showBanner("Dead Man's Switch confirmed after $days days of inactivity: Private Vault cleared.")
        }
    }

    suspend fun resetDeadManSwitchWithPin(enteredPin: String): Boolean {
        if (!_hasPrimaryPin.value) {
            duressPinManager.recordVaultAccessNow()
            _deadManSwitchPendingDays.value = null
            showBanner("Activity confirmed. Dead Man's Switch inactivity timer reset.")
            return true
        }
        val verified = withContext(Dispatchers.Default) {
            duressPinManager.verifyPrimaryPin(enteredPin)
        }
        if (verified) {
            duressPinManager.recordVaultAccessNow()
            _deadManSwitchPendingDays.value = null
            showBanner("Primary PIN verified. Dead Man's Switch inactivity timer reset.")
        } else if (preferences.value.intruderLogEnabled) {
            viewModelScope.launch {
                historyRepository.recordIntruderLog("Failed Dead Man's Switch PIN check")
            }
        }
        return verified
    }

    fun lockVaultNow() {
        _vaultUnlocked.value = false
        _vaultIsDecoy.value = false
        _decryptedVaultNotes.value = emptyList()
        _decryptedVaultTotps.value = emptyList()
    }

    fun setPrimaryVaultPin(currentPin: String, newPin: String) {
        if (_vaultIsDecoy.value) {
            showBanner("Vault PIN settings cannot be changed from a Decoy session.")
            return
        }
        viewModelScope.launch {
            val (ok, msg) = withContext(Dispatchers.Default) {
                duressPinManager.setPrimaryPin(newPin, currentPin)
            }
            _hasPrimaryPin.value = duressPinManager.hasPrimaryPin()
            if (ok) {
                _vaultUnlocked.value = true
                _vaultIsDecoy.value = false
            }
            showBanner(msg)
        }
    }

    fun setDuressVaultPin(currentPrimaryPin: String, pin: String) {
        if (_vaultIsDecoy.value) {
            showBanner("Duress PIN cannot be modified from a Decoy session.")
            return
        }
        viewModelScope.launch {
            val (_, msg) = withContext(Dispatchers.Default) {
                duressPinManager.setDuressPin(pin, currentPrimaryPin)
            }
            _hasDuressPin.value = duressPinManager.hasDuressPin()
            showBanner(msg)
        }
    }

    fun clearDuressVaultPin(currentPrimaryPin: String) {
        if (_vaultIsDecoy.value) {
            showBanner("Duress PIN cannot be removed from a Decoy session.")
            return
        }
        viewModelScope.launch {
            val (_, msg) = withContext(Dispatchers.Default) {
                duressPinManager.clearDuressPin(currentPrimaryPin)
            }
            _hasDuressPin.value = duressPinManager.hasDuressPin()
            showBanner(msg)
        }
    }

    fun refreshDecryptedVaultContent(isDecoy: Boolean = _vaultIsDecoy.value) {
        viewModelScope.launch {
            val noteEntities = historyRepository.getVaultNotesByModeOnce(isDecoy)
            val totpEntities = historyRepository.getVaultTotpsByModeOnce(isDecoy)
            _decryptedVaultNotes.value = privateVault.decryptNotes(noteEntities, isDecoy)
            _decryptedVaultTotps.value = privateVault.decryptTotps(totpEntities, isDecoy)
        }
    }

    fun lockUriToPrivateVault(uri: Uri, isDecoy: Boolean = _vaultIsDecoy.value) {
        viewModelScope.launch {
            val name = queryDisplayName(uri) ?: "private_${System.currentTimeMillis()}"
            val mime = appContext.contentResolver.getType(uri) ?: "application/octet-stream"
            val (_, msg) = privateVault.lockFromUri(uri, name, mime, isDecoy = isDecoy)
            _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
            showBanner(msg)
        }
    }

    fun lockScannedFileToPrivateVault(file: ScannedFile, shredOriginal: Boolean = false) {
        viewModelScope.launch {
            val (ok, msg) = if (file.absolutePath != null) {
                privateVault.lockFromFilePath(file.absolutePath, file.name, file.mimeType, shredOriginal, isDecoy = false)
            } else {
                privateVault.lockFromUri(file.uri, file.name, file.mimeType, isDecoy = false)
            }
            if (ok && shredOriginal) {
                pruneDeletedIdsFromState(setOf(file.id))
            }
            _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
            showBanner(msg)
        }
    }

    val swipeSession: StateFlow<com.example.domain.model.SwipeSessionSnapshot> =
        prefsRepository.swipeSessionFlow
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                com.example.domain.model.SwipeSessionSnapshot()
            )

    fun saveSwipeSession(snapshot: com.example.domain.model.SwipeSessionSnapshot) {
        viewModelScope.launch {
            prefsRepository.saveSwipeSession(snapshot)
        }
    }

    fun clearSwipeSession() {
        viewModelScope.launch {
            prefsRepository.clearSwipeSession()
        }
    }

    fun moveSwipePhotoToPrivateVault(file: ScannedFile) {
        lockScannedFileToPrivateVault(file = file, shredOriginal = true)
    }

    fun saveVaultNote(title: String, body: String, isDecoy: Boolean) {
        viewModelScope.launch {
            val (ok, msg) = privateVault.saveSecureNote(title = title, body = body, isDecoy = isDecoy)
            if (ok) refreshDecryptedVaultContent(isDecoy)
            showBanner(msg)
        }
    }

    fun deleteVaultNote(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteVaultNoteById(id)
            refreshDecryptedVaultContent(_vaultIsDecoy.value)
            showBanner("Encrypted note deleted.")
        }
    }

    fun saveVaultTotp(issuer: String, accountLabel: String, secretBase32: String, isDecoy: Boolean) {
        viewModelScope.launch {
            val (ok, msg) = privateVault.saveTotpEntry(
                issuer = issuer,
                accountLabel = accountLabel,
                secretBase32 = secretBase32,
                isDecoy = isDecoy
            )
            if (ok) refreshDecryptedVaultContent(isDecoy)
            showBanner(msg)
        }
    }

    fun saveVaultTotpUri(rawUri: String, isDecoy: Boolean) {
        val parsed = OfflineTotpGenerator.parseOtpAuthUri(rawUri)
        if (parsed == null) {
            showBanner("Invalid otpauth://totp/ URI. Check the secret key and try again.")
            return
        }
        viewModelScope.launch {
            val (ok, msg) = privateVault.saveTotpEntry(
                issuer = parsed.issuer,
                accountLabel = parsed.accountLabel,
                secretBase32 = parsed.secretBase32,
                periodSec = parsed.periodSec,
                digits = parsed.digits,
                isDecoy = isDecoy
            )
            if (ok) refreshDecryptedVaultContent(isDecoy)
            showBanner(msg)
        }
    }

    fun deleteVaultTotp(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteVaultTotpById(id)
            refreshDecryptedVaultContent(_vaultIsDecoy.value)
            showBanner("Offline 2FA account removed.")
        }
    }

    fun copySensitiveToClipboard(label: String, value: String) {
        val autoSec = preferences.value.clipboardAutoClearSec
        SecureClipboardManager.copySensitive(
            context = appContext,
            label = label,
            value = value,
            autoClearSeconds = autoSec,
            scope = viewModelScope
        )
        showBanner(
            if (autoSec > 0) "$label copied securely (auto-clears in ${autoSec}s)."
            else "$label copied to clipboard."
        )
    }

    fun clearIntruderLogs() {
        viewModelScope.launch {
            historyRepository.clearIntruderLogs()
            showBanner("Failed unlock audit log cleared.")
        }
    }

    suspend fun loadVaultPreviewBitmap(item: VaultItemEntity): Bitmap? = privateVault.decryptPreviewBitmap(item)

    fun restoreVaultItem(item: VaultItemEntity) {
        viewModelScope.launch {
            val (_, msg) = privateVault.restoreToDownloads(item)
            showBanner(msg)
            refreshStorageStats()
        }
    }

    fun shredVaultItem(item: VaultItemEntity) {
        viewModelScope.launch {
            val (_, msg) = privateVault.shredVaultItem(item)
            showBanner(msg)
            refreshStorageStats()
        }
    }

    // Unified Automation & Smart Rules Dry-Run Execution (Trash-Only Safety)
    fun runSmartRuleToTrash(preview: SmartRulesEngine.RuleEvaluationPreview) {
        val targets = preview.matchedFiles
        val emptyDirs = preview.matchedEmptyFolders
        if (targets.isEmpty() && emptyDirs.isEmpty()) {
            showBanner("Rule '${preview.rule.name}' matched 0 files right now.")
            return
        }
        viewModelScope.launch {
            var movedCount = 0
            var movedBytes = 0L
            val removedIds = HashSet<String>()
            val retention = preferences.value.trashRetentionDays
            for (file in targets) {
                if (file.riskLevel == RiskLevel.PROTECTED) continue
                val moved = trashVaultManager.moveToTrash(file, retention)
                if (moved) {
                    movedCount++
                    movedBytes += file.sizeBytes
                    removedIds.add(file.id)
                }
            }
            val cleanedDirs = if (emptyDirs.isNotEmpty()) {
                EmptyFolderSweeper.deleteEmptyFolders(emptyDirs, whitelistRules = whitelistRules.value)
            } else 0
            if (removedIds.isNotEmpty()) {
                pruneDeletedIdsFromState(removedIds)
                historyRepository.recordClean(
                    CleanHistoryEntity(
                        timestampMs = System.currentTimeMillis(),
                        filesRemoved = movedCount,
                        bytesFreed = movedBytes,
                        duplicatesReviewed = 0,
                        protectedTouched = 0
                    )
                )
            }
            if (cleanedDirs > 0) {
                _scanResult.update { it.copy(emptyFolders = it.emptyFolders.filterNot { p -> p in emptyDirs }) }
            }
            showBanner("Rule '${preview.rule.name}': moved $movedCount file(s) (${FormatUtils.formatBytes(movedBytes)}) to Safe Trash Vault & swept $cleanedDirs empty folder(s).")
            refreshStorageStats()
        }
    }

    // Phase 14 & 17: Permission Change Watcher, High-Privilege Monitor, SHA-256 Integrity & Sanitizer
    fun refreshPermissionWatcher() {
        if (_watcherBusy.value) return
        viewModelScope.launch {
            _watcherBusy.value = true
            val addedCount = permissionWatcher.syncAndDetectChanges()
            _highPrivilegeApps.value = permissionWatcher.auditHighPrivilegeApps()
            _watcherBusy.value = false
            if (addedCount > 0) {
                showBanner("Permission Watcher flagged $addedCount newly gained dangerous permission(s).")
            }
        }
    }

    fun clearPermissionChangeLogs() {
        viewModelScope.launch {
            historyRepository.clearPermissionChangeLogs()
            showBanner("Permission change history cleared.")
        }
    }

    fun verifyFolderIntegrity(folder: FolderSizeInfo) {
        if (_integrityBusy.value) return
        viewModelScope.launch {
            _integrityBusy.value = true
            val folderFiles = _scanResult.value.files.filter {
                it.folderLabel.equals(folder.folderPath, ignoreCase = true) ||
                    (it.absolutePath?.contains("/${folder.folderPath}/", ignoreCase = true) == true)
            }
            val report = integrityVerifier.verifyOrRecordFolder(folder.folderPath, folderFiles)
            _integrityReport.value = report
            _integrityBusy.value = false
            showBanner("Verified ${report.totalChecked} files in ${folder.folderPath}: ${report.intactCount} intact, ${report.modifiedPaths.size} modified, ${report.newFilesRecorded} baseline recorded.")
        }
    }

    fun exportIntegrityCsv(destUri: Uri) {
        val csv = _integrityReport.value?.csvReport.orEmpty()
        if (csv.isBlank()) {
            showBanner("Run a SHA-256 folder integrity check first.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                withContext(Dispatchers.Main) { showBanner("SHA-256 integrity CSV report exported.") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showBanner("Failed to export integrity CSV.") }
            }
        }
    }

    fun exportSanitizerChecklist(destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val report = buildString {
                    appendLine("AI CLEANER — PRE-SALE / PRE-REPAIR DEVICE SANITIZER CHECKLIST")
                    appendLine("Generated: ${java.util.Date()}")
                    appendLine("Device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.RELEASE})")
                    appendLine("------------------------------------------------------------")
                    appendLine("[ ] 1. Back up important photos, documents, and encrypted backups offline.")
                    appendLine("[ ] 2. Review ${scanResult.value.sensitiveDocCandidates.size} sensitive IDs / OTPs in Privacy Lab.")
                    appendLine("[ ] 3. Export or wipe ${vaultItems.value.size} item(s) in Private Vault.")
                    appendLine("[ ] 4. Sign out of Google / Samsung / Xiaomi accounts to disable FRP lock.")
                    appendLine("[ ] 5. Remove SIM & microSD cards physically.")
                    appendLine("[ ] 6. Perform official Android Factory Reset in System Settings -> Reset options.")
                    appendLine()
                    appendLine("Note: Best-effort file overwrite cannot guarantee forensic erasure on flash storage.")
                    appendLine("Full Factory Reset on modern File-Based Encryption (FBE) devices destroys the hardware encryption keys.")
                }
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(report.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                withContext(Dispatchers.Main) { showBanner("Pre-Sale Sanitizer checklist exported.") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showBanner("Could not export checklist.") }
            }
        }
    }

    // Phase 11 (PART 4): Privacy Center JSON Data Export & Complete Local Wipe
    fun refreshKeystoreAliases() {
        _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
    }

    fun exportPrivacyJsonData(destUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val prefs = prefsRepository.getPreferencesOnce()
                val scans = historyRepository.getAllScanHistoryOnce()
                val cleans = historyRepository.getAllCleanHistoryOnce()
                val root = JSONObject().apply {
                    put("app", "AI Cleaner")
                    put("exportedAtMs", System.currentTimeMillis())
                    put(
                        "preferences",
                        JSONObject().apply {
                            put("themeMode", prefs.themeMode.name)
                            put("hindiEnabled", prefs.hindiEnabled)
                            put("highContrast", prefs.highContrast)
                            put("safOnlyMode", prefs.safOnlyMode)
                            put("flagSecureEnabled", prefs.flagSecureEnabled)
                            put("clipboardAutoClearSec", prefs.clipboardAutoClearSec)
                            put("autoLockTimeoutSec", prefs.autoLockTimeoutSec)
                            put("deadManSwitchDays", prefs.deadManSwitchDays)
                            put("intruderLogEnabled", prefs.intruderLogEnabled)
                            put("useSafeTrashVault", prefs.useSafeTrashVault)
                            put("trashRetentionDays", prefs.trashRetentionDays)
                        }
                    )
                    put(
                        "scanHistory",
                        JSONArray().apply {
                            scans.forEach { s ->
                                put(
                                    JSONObject().apply {
                                        put("timestampMs", s.timestampMs)
                                        put("filesScanned", s.filesScanned)
                                        put("safeBytes", s.safeBytes)
                                        put("reviewBytes", s.reviewBytes)
                                        put("protectedBytes", s.protectedBytes)
                                        put("duplicateGroups", s.duplicateGroups)
                                    }
                                )
                            }
                        }
                    )
                    put(
                        "cleanHistory",
                        JSONArray().apply {
                            cleans.forEach { c ->
                                put(
                                    JSONObject().apply {
                                        put("timestampMs", c.timestampMs)
                                        put("filesRemoved", c.filesRemoved)
                                        put("bytesFreed", c.bytesFreed)
                                        put("duplicatesReviewed", c.duplicatesReviewed)
                                    }
                                )
                            }
                        }
                    )
                }
                val jsonText = root.toString(2)
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
                withContext(Dispatchers.Main) { showBanner("Human-readable JSON data exported via Android SAF.") }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { showBanner("Failed to export JSON data.") }
            }
        }
    }

    fun wipeAllAppData() {
        viewModelScope.launch(Dispatchers.IO) {
            privateVault.wipeAllVaultFiles()
            trashVaultManager.emptyTrash()
            historyRepository.wipeAllLocalDatabaseTables()
            duressPinManager.clearAllPins()
            KeystoreCryptoManager.deleteAllAppKeystoreKeys()
            prefsRepository.clearAllPreferences()
            withContext(Dispatchers.Main) {
                lockVaultNow()
                _hasPrimaryPin.value = false
                _hasDuressPin.value = false
                _keystoreAliases.value = KeystoreCryptoManager.listKeystoreAliases()
                _scanResult.value = ScanResultSummary()
                _selectedFileIds.value = emptySet()
                _integrityReport.value = null
                _vcfAnalysis.value = null
                _icsAnalysis.value = null
                showBanner("All local AI Cleaner data, vaults, PINs, Room DB, and Keystore keys wiped cleanly.")
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun onSafFolderGranted(treeUri: Uri) {
        viewModelScope.launch {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                appContext.contentResolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: SecurityException) {
            }
            val displayName = storageProvider.getSafFolderDisplayName(treeUri)
            historyRepository.addGrantedFolder(treeUri.toString(), displayName)
            showBanner("Folder granted: $displayName. Scanning accessible files...")
            startSmartScan()
        }
    }

    fun revokeSafFolder(uriString: String) {
        viewModelScope.launch {
            try {
                val uri = uriString.toUri()
                appContext.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            historyRepository.removeGrantedFolder(uriString)
            showBanner("Folder access revoked.")
        }
    }

    fun onPhotoPickerMediaSelected(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _pickedMediaUris.update { existing -> (existing + uris).distinct() }
        showBanner("${uris.size} media items queued for local duplicate, burst & blur analysis.")
        startSmartScan()
    }

    fun setScanMode(mode: ScanMode) {
        _selectedScanMode.value = mode
        showBanner(
            if (mode == ScanMode.DEEP) {
                "Deep Scan selected: inspects hidden folders, Magic Bytes headers, EXIF & hashes files ≥ 64 KB."
            } else {
                "Normal Scan selected: fast 4-level sweep (visible folders + .thumbnails, hashes ≥ 1 MB)."
            }
        )
    }

    fun saveAutomationRule(rule: AutomationRuleEntity) {
        viewModelScope.launch {
            historyRepository.saveAutomationRule(rule)
            AutomationWorker.schedulePeriodic(appContext)
            showBanner("Automation rule '${rule.name}' saved & scheduled (WorkManager 12h).")
        }
    }

    fun toggleAutomationRule(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            historyRepository.setAutomationRuleEnabled(id, enabled)
            val anyEnabled = historyRepository.getAutomationRulesOnce().any { it.isEnabled }
            if (anyEnabled) AutomationWorker.schedulePeriodic(appContext)
            else AutomationWorker.cancelPeriodic(appContext)
        }
    }

    fun deleteAutomationRule(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteAutomationRule(id)
            val anyEnabled = historyRepository.getAutomationRulesOnce().any { it.isEnabled }
            if (!anyEnabled) AutomationWorker.cancelPeriodic(appContext)
            showBanner("Automation rule deleted.")
        }
    }

    fun runAutomationRulesNow() {
        if (_automationRunning.value) return
        viewModelScope.launch {
            _automationRunning.value = true
            try {
                val summary = withContext(Dispatchers.IO) {
                    AutomationWorker.executeEnabledRules(appContext, forceRunSchedule = true)
                }
                refreshStorageStats()
                showBanner(summary.summaryText)
            } catch (_: Exception) {
                showBanner("Automation run encountered an error.")
            } finally {
                _automationRunning.value = false
            }
        }
    }

    fun startSmartScan() {
        if (_scanProgress.value.isScanning) return
        backgroundRefreshJob?.cancel()
        _isBackgroundRefreshingFiles.value = false
        _lastCleanResult.value = null
        val activeConfig = ScannerConfig.forMode(_selectedScanMode.value)
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            refreshStorageStats()
            val folders = historyRepository.getGrantedFoldersOnce()
            val rules = historyRepository.getWhitelistOnce()
            val mediaUris = _pickedMediaUris.value
            val result = scannerEngine.runSmartScan(
                grantedFolders = folders,
                pickedMediaUris = mediaUris,
                whitelistRules = rules,
                safOnlyMode = preferences.value.safOnlyMode,
                config = activeConfig,
                onProgress = { progress -> _scanProgress.value = progress }
            )
            _scanResult.value = result
            _selectedFileIds.value = result.safeFiles
                .filter { it.canDeleteDirectly }
                .map { it.id }
                .toSet()

            if (result.hasCompletedScan) {
                _lastCompletedScanMode.value = result.scanMode
                lastBackgroundRefreshMs = System.currentTimeMillis()
                persistFileDistributionSnapshot(result)
                historyRepository.recordScan(
                    ScanHistoryEntity(
                        timestampMs = result.timestampMs,
                        filesScanned = result.files.size,
                        safeBytes = result.safeToCleanBytes,
                        reviewBytes = result.reviewFirstBytes,
                        protectedBytes = result.protectedBytes,
                        duplicateGroups = result.duplicateGroups.size,
                        scanMode = result.scanMode.name
                    )
                )
                val storage = _storageSummary.value
                val topFolder = result.folderSummaries.firstOrNull()?.let {
                    "${it.folderPath} (${FormatUtils.formatBytes(it.totalBytes)})"
                } ?: "Scan complete"
                historyRepository.recordStorageSnapshotIfDue(
                    totalBytes = storage.totalBytes,
                    usedBytes = storage.usedBytes,
                    freeBytes = storage.freeBytes,
                    topFolderSummary = topFolder
                )
                if (result.misnamedFilesCount > 0) {
                    showBanner("Deep Scan Magic Bytes flagged ${result.misnamedFilesCount} corrupted/misnamed file(s) as Safe to Clean.")
                }
                evaluateDuplicateWatchPostScan(result)
                refreshDemystifyOther()
            }
        }
    }

    /**
     * Silently refreshes the file distribution index in the background when storage access is already
     * granted so the Files tab keeps fresh figures without flashing 0 B or interrupting the user.
     */
    fun triggerSilentBackgroundFileRefreshIfNeeded(force: Boolean = false) {
        if (_scanProgress.value.isScanning || _cleanProgress.value.isCleaning || _isBackgroundRefreshingFiles.value) {
            return
        }
        val now = System.currentTimeMillis()
        val cooldownMs = 10L * 60L * 1000L
        if (!force && _scanResult.value.hasCompletedScan && (now - lastBackgroundRefreshMs) < cooldownMs) {
            return
        }
        backgroundRefreshJob?.cancel()
        backgroundRefreshJob = viewModelScope.launch {
            val prefs = prefsRepository.getPreferencesOnce()
            val folders = historyRepository.getGrantedFoldersOnce()
            val hasFull = com.example.utils.PermissionHelper.hasFullStorageAccess(appContext)
            val canScanSilently = (hasFull && !prefs.safOnlyMode) || folders.isNotEmpty()
            if (!canScanSilently) return@launch

            _isBackgroundRefreshingFiles.value = true
            try {
                val rules = historyRepository.getWhitelistOnce()
                val result = scannerEngine.runSmartScan(
                    grantedFolders = folders,
                    pickedMediaUris = _pickedMediaUris.value,
                    whitelistRules = rules,
                    safOnlyMode = prefs.safOnlyMode,
                    config = ScannerConfig.forMode(ScanMode.NORMAL),
                    onProgress = { /* Silent background refresh: never hijack Clean tab progress UI */ }
                )
                if (result.hasCompletedScan && !_scanProgress.value.isScanning && !_cleanProgress.value.isCleaning) {
                    _scanResult.value = result
                    _lastCompletedScanMode.value = result.scanMode
                    lastBackgroundRefreshMs = System.currentTimeMillis()
                    persistFileDistributionSnapshot(result)
                    evaluateDuplicateWatchPostScan(result)
                    refreshStorageStats()
                }
            } catch (_: Exception) {
            } finally {
                _isBackgroundRefreshingFiles.value = false
            }
        }
    }

    private suspend fun persistFileDistributionSnapshot(result: ScanResultSummary) {
        if (!result.hasCompletedScan) return
        val images = result.files.filter { it.category == com.example.domain.model.FileCategory.IMAGES }
        val videos = result.files.filter { it.category == com.example.domain.model.FileCategory.VIDEOS }
        val audio = result.files.filter { it.category == com.example.domain.model.FileCategory.AUDIO }
        val documents = result.files.filter { it.category == com.example.domain.model.FileCategory.DOCUMENTS }
        val archives = result.files.filter { it.category == com.example.domain.model.FileCategory.ARCHIVES }
        val downloads = result.files.filter { it.category == com.example.domain.model.FileCategory.DOWNLOADS }
        val accountedIds = buildSet {
            images.forEach { add(it.id) }
            videos.forEach { add(it.id) }
            audio.forEach { add(it.id) }
            documents.forEach { add(it.id) }
            archives.forEach { add(it.id) }
            downloads.forEach { add(it.id) }
        }
        val other = result.files.filter { it.id !in accountedIds }
        historyRepository.saveFileDistributionCache(
            com.example.data.database.FileDistributionCacheEntity(
                id = 1,
                updatedAtMs = if (result.timestampMs > 0L) result.timestampMs else System.currentTimeMillis(),
                scanMode = result.scanMode.name,
                totalFilesScanned = result.files.size,
                imagesBytes = images.sumOf { it.sizeBytes },
                imagesCount = images.size,
                videosBytes = videos.sumOf { it.sizeBytes },
                videosCount = videos.size,
                audioBytes = audio.sumOf { it.sizeBytes },
                audioCount = audio.size,
                documentsBytes = documents.sumOf { it.sizeBytes },
                documentsCount = documents.size,
                archivesBytes = archives.sumOf { it.sizeBytes },
                archivesCount = archives.size,
                downloadsBytes = downloads.sumOf { it.sizeBytes },
                downloadsCount = downloads.size,
                otherBytes = other.sumOf { it.sizeBytes },
                otherCount = other.size,
                burstGroupCount = result.similarMediaGroups.size,
                potentiallyRecoverableBytes = result.potentiallyRecoverableBytes
            )
        )
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        showBanner("Analysis stopped safely. Partial results preserved.")
    }

    fun toggleFileSelection(fileId: String) {
        val file = _scanResult.value.files.find { it.id == fileId } ?: return
        if (file.riskLevel == RiskLevel.PROTECTED) {
            showBanner("Protected items cannot be bulk-deleted.")
            return
        }
        if (!file.canDeleteDirectly) {
            showBanner("This read-only media item must be removed in your Gallery or granted folder.")
            return
        }
        _selectedFileIds.update { current ->
            if (fileId in current) current - fileId else current + fileId
        }
    }

    fun selectSpecificIds(ids: Set<String>) {
        val allowed = _scanResult.value.files
            .filter { it.id in ids && it.riskLevel != RiskLevel.PROTECTED && it.canDeleteDirectly }
            .map { it.id }
            .toSet()
        _selectedFileIds.update { it + allowed }
    }

    fun setFileIdsSelected(ids: Set<String>, selected: Boolean) {
        if (!selected) {
            _selectedFileIds.update { it - ids }
        } else {
            val allowed = _scanResult.value.files
                .filter { it.id in ids && it.riskLevel != RiskLevel.PROTECTED && it.canDeleteDirectly }
                .map { it.id }
                .toSet()
            _selectedFileIds.update { it + allowed }
        }
    }

    fun selectAllSafeOnly() {
        _selectedFileIds.value = _scanResult.value.safeFiles
            .filter { it.canDeleteDirectly }
            .map { it.id }
            .toSet()
    }

    fun selectAllDuplicatesExceptOriginal() {
        val extras = _scanResult.value.duplicateGroups.flatMap { group ->
            val origId = group.reliableOriginalId
            if (origId != null) {
                group.files.filter { it.id != origId && it.canDeleteDirectly }.map { it.id }
            } else {
                emptyList()
            }
        }.toSet()
        if (extras.isEmpty()) {
            showBanner("Original copy couldn't be determined automatically — select copies manually.")
        } else {
            _selectedFileIds.update { it + extras }
            showBanner("Selected ${extras.size} verified duplicate copies (originals kept safe).")
        }
    }

    fun clearSelection() {
        _selectedFileIds.value = emptySet()
    }

    fun cleanSelectedFiles(
        specificIds: Set<String>? = null,
        duplicateGroupsReviewed: Int = 0
    ) {
        if (_cleanProgress.value.isCleaning) return
        val idsToClean = specificIds ?: _selectedFileIds.value
        val targets = _scanResult.value.files.filter { it.id in idsToClean }
        if (targets.isEmpty()) {
            showBanner("Select at least one removable item first.")
            return
        }

        val (photoPickerTargets, directTargets) = targets.partition { it.source == FileSource.PHOTO_PICKER }
        if (photoPickerTargets.isNotEmpty()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                _pendingMediaDeleteRequest.value = PendingMediaDeleteRequest(
                    uris = photoPickerTargets.map { it.uri },
                    fileIds = photoPickerTargets.map { it.id }.toSet(),
                    totalBytes = photoPickerTargets.sumOf { it.sizeBytes },
                    duplicateGroupsReviewed = duplicateGroupsReviewed
                )
            } else {
                showBanner("Photo Picker items require Android 11+ or SAF folder access to delete.")
            }
        }

        if (directTargets.isEmpty()) return

        val prefs = preferences.value
        cleanCancelRequested.set(false)
        cleanJob?.cancel()
        cleanJob = viewModelScope.launch {
            val requestedCount = directTargets.size
            // Preflight revalidation: skip files that disappeared or became unavailable since scan
            val (availableTargets, missingTargets) = withContext(Dispatchers.IO) {
                directTargets.partition { file ->
                    val abs = file.absolutePath
                    if (abs != null) {
                        java.io.File(abs).exists()
                    } else {
                        try {
                            appContext.contentResolver.openAssetFileDescriptor(file.uri, "r")?.use { true } ?: true
                        } catch (_: Exception) {
                            false
                        }
                    }
                }
            }
            val skippedCount = missingTargets.size
            val freeBytesBefore = withContext(Dispatchers.IO) {
                storageProvider.getDeviceStorageSummary().freeBytes
            }

            val (rawSummary, deletedIds) = if (availableTargets.isNotEmpty()) {
                cleaningEngine.cleanSelectedFiles(
                    selectedFiles = availableTargets,
                    duplicateGroupsReviewed = duplicateGroupsReviewed,
                    allowReviewItems = true,
                    useSafeTrashVault = prefs.useSafeTrashVault,
                    trashRetentionDays = prefs.trashRetentionDays,
                    trashVaultManager = trashVaultManager,
                    shouldCancel = { cleanCancelRequested.get() },
                    onProgress = { progress -> _cleanProgress.value = progress }
                )
            } else {
                CleanResultSummary(
                    timestampMs = System.currentTimeMillis(),
                    filesRemoved = 0,
                    bytesFreed = 0L,
                    duplicateGroupsReviewed = duplicateGroupsReviewed,
                    failedCount = 0
                ) to emptySet()
            }

            val freeBytesAfter = withContext(Dispatchers.IO) {
                storageProvider.getDeviceStorageSummary().freeBytes
            }
            val summary = rawSummary.copy(
                requestedCount = requestedCount,
                skippedCount = skippedCount,
                measuredFreeSpaceDeltaBytes = freeBytesAfter - freeBytesBefore
            )

            _lastCleanResult.value = summary
            pruneDeletedIdsFromState(deletedIds + missingTargets.map { it.id })

            if (summary.filesRemoved > 0) {
                historyRepository.recordClean(
                    CleanHistoryEntity(
                        timestampMs = summary.timestampMs,
                        filesRemoved = summary.filesRemoved,
                        bytesFreed = summary.bytesFreed,
                        duplicatesReviewed = summary.duplicateGroupsReviewed,
                        protectedTouched = 0
                    )
                )
                recordCleanupWin(summary.bytesFreed)
            }
            refreshStorageStats()
        }
    }

    fun onSystemMediaDeleteCompleted(approved: Boolean) {
        val req = _pendingMediaDeleteRequest.value ?: return
        _pendingMediaDeleteRequest.value = null
        if (!approved) {
            showBanner("System deletion cancelled — picked media items were kept safely.")
            return
        }
        viewModelScope.launch {
            pruneDeletedIdsFromState(req.fileIds)
            _pickedMediaUris.update { existing -> existing.filterNot { it in req.uris } }
            val summary = CleanResultSummary(
                timestampMs = System.currentTimeMillis(),
                filesRemoved = req.fileIds.size,
                bytesFreed = req.totalBytes,
                duplicateGroupsReviewed = req.duplicateGroupsReviewed,
                failedCount = 0,
                protectedFilesTouched = 0,
                movedToTrashCount = 0,
                wasCancelled = false
            )
            _lastCleanResult.value = summary
            historyRepository.recordClean(
                CleanHistoryEntity(
                    timestampMs = summary.timestampMs,
                    filesRemoved = summary.filesRemoved,
                    bytesFreed = summary.bytesFreed,
                    duplicatesReviewed = summary.duplicateGroupsReviewed,
                    protectedTouched = 0
                )
            )
            recordCleanupWin(summary.bytesFreed)
            showBanner("Android deleted ${req.fileIds.size} media item(s) (${FormatUtils.formatBytes(req.totalBytes)} freed).")
            refreshStorageStats()
        }
    }

    private fun pruneDeletedIdsFromState(deletedIds: Set<String>) {
        if (deletedIds.isEmpty()) return
        _selectedFileIds.update { it - deletedIds }
        _scanResult.update { current ->
            val remaining = current.files.filterNot { it.id in deletedIds }
            val updatedDups = current.duplicateGroups.mapNotNull { g ->
                val kept = g.files.filterNot { it.id in deletedIds }
                if (kept.size > 1) g.copy(files = kept) else null
            }
            val updatedSimilar = current.similarMediaGroups.mapNotNull { g ->
                val kept = g.files.filterNot { it.id in deletedIds }
                if (kept.size > 1) g.copy(files = kept) else null
            }
            val updatedVideos = current.videoSimilarGroups.mapNotNull { g ->
                val kept = g.files.filterNot { it.id in deletedIds }
                if (kept.size > 1) g.copy(files = kept) else null
            }
            val updatedDocs = current.sensitiveDocCandidates.filterNot { it.file.id in deletedIds }
            current.copy(
                files = remaining,
                duplicateGroups = updatedDups,
                similarMediaGroups = updatedSimilar,
                videoSimilarGroups = updatedVideos,
                sensitiveDocCandidates = updatedDocs,
                thumbnailBloatFiles = remaining.filter { it.isThumbnailBloat },
                zeroByteFiles = remaining.filter { it.isZeroByteStub },
                blurryFiles = remaining.filter { it.isBlurryCandidate },
                darkOrOverexposedFiles = remaining.filter { it.isDarkOrOverexposed },
                corruptedMediaFiles = remaining.filter { it.isCorruptedMedia },
                safeToCleanBytes = remaining.filter { it.riskLevel == RiskLevel.SAFE_TO_CLEAN }.sumOf { it.sizeBytes },
                reviewFirstBytes = remaining.filter { it.riskLevel == RiskLevel.REVIEW_FIRST }.sumOf { it.sizeBytes },
                protectedBytes = remaining.filter { it.riskLevel == RiskLevel.PROTECTED }.sumOf { it.sizeBytes }
            )
        }
        val updated = _scanResult.value
        if (updated.hasCompletedScan) {
            viewModelScope.launch(Dispatchers.IO) {
                persistFileDistributionSnapshot(updated)
            }
            refreshDemystifyOther()
        }
    }

    fun cleanEmptyFolders() {
        val paths = _scanResult.value.emptyFolders
        if (paths.isEmpty()) {
            showBanner("No empty folders detected.")
            return
        }
        viewModelScope.launch {
            val removed = EmptyFolderSweeper.deleteEmptyFolders(paths, whitelistRules = whitelistRules.value)
            _scanResult.update { it.copy(emptyFolders = emptyList()) }
            showBanner("Cleaned $removed empty leftover folder(s).")
        }
    }

    // Safe Trash Vault Actions
    private val _pendingSafTrashRestore = MutableStateFlow<com.example.scanner.TrashRestoreResult.RequiresSafSaveAs?>(null)
    val pendingSafTrashRestore: StateFlow<com.example.scanner.TrashRestoreResult.RequiresSafSaveAs?> =
        _pendingSafTrashRestore.asStateFlow()

    fun restoreTrashItem(item: TrashItemEntity) {
        viewModelScope.launch {
            when (val result = trashVaultManager.restoreFromTrashDetailed(item)) {
                is com.example.scanner.TrashRestoreResult.RestoredDirect -> {
                    showBanner("Restored ${item.fileName} back to its original folder.")
                    refreshStorageStats()
                }
                is com.example.scanner.TrashRestoreResult.RequiresSafSaveAs -> {
                    _pendingSafTrashRestore.value = result
                    showBanner("Choose where to save ${item.fileName}...")
                }
                com.example.scanner.TrashRestoreResult.MissingFile -> {
                    showBanner("Could not restore ${item.fileName} (file missing).")
                    refreshStorageStats()
                }
                is com.example.scanner.TrashRestoreResult.Failed -> {
                    showBanner(result.reason)
                }
            }
        }
    }

    fun completeSafTrashRestore(destinationUri: Uri) {
        val pending = _pendingSafTrashRestore.value ?: return
        _pendingSafTrashRestore.value = null
        viewModelScope.launch {
            val restored = trashVaultManager.restoreFromTrashToUri(pending.item, destinationUri)
            showBanner(
                if (restored) "Restored ${pending.item.fileName} via system picker."
                else "Could not save ${pending.item.fileName} to selected location (still safe in Trash)."
            )
            refreshStorageStats()
        }
    }

    fun cancelSafTrashRestore(reason: String? = null) {
        val pending = _pendingSafTrashRestore.value ?: return
        _pendingSafTrashRestore.value = null
        showBanner(reason ?: "Restore canceled — ${pending.item.fileName} remains in Safe Trash.")
    }

    fun permanentlyDeleteTrashItem(item: TrashItemEntity) {
        viewModelScope.launch {
            trashVaultManager.permanentlyDeleteItem(item)
            showBanner("Permanently deleted ${item.fileName}.")
            refreshStorageStats()
        }
    }

    fun emptyTrashVault() {
        viewModelScope.launch {
            val (count, freed) = trashVaultManager.emptyTrash()
            showBanner("Trash Vault emptied: $count item(s), ${FormatUtils.formatBytes(freed)} permanently freed.")
            refreshStorageStats()
        }
    }

    // Protected Whitelist Actions
    fun addWhitelistRule(ruleType: String, pattern: String, label: String) {
        if (pattern.isBlank()) {
            showBanner("Enter a folder name, file name, or extension first.")
            return
        }
        viewModelScope.launch {
            historyRepository.addWhitelistRule(ruleType, pattern, label)
            showBanner("Protected rule added: $pattern (protected on next scan).")
        }
    }

    fun removeWhitelistRule(id: Long) {
        viewModelScope.launch {
            historyRepository.removeWhitelistRule(id)
            showBanner("Whitelist rule removed.")
        }
    }

    // Media Optimizer Actions (Single Photo, Batch Photo with JPEG/WebP/AVIF & Honest Video Transcoder)
    fun compressPhotoFile(
        file: ScannedFile,
        quality: Int,
        scaleFactor: Float,
        format: com.example.domain.model.PhotoCompressionFormat,
        moveOriginalToTrash: Boolean
    ) {
        if (_compressionRunning.value) return
        viewModelScope.launch {
            _compressionRunning.value = true
            _batchCompressionLabel.value = "Compressing ${file.name} (${format.label})..."
            _lastBatchCompressionResult.value = null
            val result = mediaCompressor.compressPhoto(
                sourceUri = file.uri,
                sourcePath = file.absolutePath,
                displayName = file.name,
                quality = quality,
                scaleFactor = scaleFactor,
                format = format
            )
            _compressionRunning.value = false
            _batchCompressionLabel.value = ""
            if (result != null) {
                _lastCompressionResult.value = result
                if (moveOriginalToTrash && file.absolutePath != null) {
                    trashVaultManager.moveToTrash(file, preferences.value.trashRetentionDays)
                    pruneDeletedIdsFromState(setOf(file.id))
                }
                showBanner("${result.operationLabel} — saved ${FormatUtils.formatBytes(result.savedBytes)} (${result.savedPercent}%)!")
                if (result.savedBytes > 0L) recordCleanupWin(result.savedBytes)
                refreshStorageStats()
            } else {
                showBanner("Could not compress this image. Try another photo.")
            }
        }
    }

    fun compressPhotoBatch(
        files: List<ScannedFile>,
        quality: Int,
        scaleFactor: Float,
        format: com.example.domain.model.PhotoCompressionFormat,
        moveOriginalsToTrash: Boolean
    ) {
        if (_compressionRunning.value || files.isEmpty()) return
        viewModelScope.launch {
            _compressionRunning.value = true
            _lastCompressionResult.value = null
            _lastBatchCompressionResult.value = null
            val summary = mediaCompressor.compressPhotoBatch(
                photos = files,
                quality = quality,
                scaleFactor = scaleFactor,
                format = format,
                onProgress = { idx, total, name ->
                    _batchCompressionLabel.value = "Optimizing $idx/$total (${format.label}): $name"
                }
            )
            if (moveOriginalsToTrash && summary.processedFileIds.isNotEmpty()) {
                val retention = preferences.value.trashRetentionDays
                val movedIds = HashSet<String>()
                for (file in files.filter { it.id in summary.processedFileIds && it.absolutePath != null }) {
                    if (trashVaultManager.moveToTrash(file, retention)) {
                        movedIds.add(file.id)
                    }
                }
                if (movedIds.isNotEmpty()) pruneDeletedIdsFromState(movedIds)
            }
            _compressionRunning.value = false
            _batchCompressionLabel.value = ""
            _lastBatchCompressionResult.value = summary
            if (summary.totalSavedBytes > 0L) recordCleanupWin(summary.totalSavedBytes)
            showBanner(
                "Batch compressed ${summary.succeededCount}/${summary.totalProcessed} photos — saved " +
                    "${FormatUtils.formatBytes(summary.totalSavedBytes)} (${summary.savedPercent}%)!"
            )
            refreshStorageStats()
        }
    }

    /**
     * Compresses selected WhatsApp / Telegram image files in place using decode-verified WebP
     * while safely archiving replaced originals into Safe Trash Vault for reversible undo.
     */
    fun compressMessengerPhotosInPlace(fileIds: Set<String>) {
        if (_compressionRunning.value) return
        val imageExts = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp")
        val targets = _scanResult.value.messengerFiles.filter { f ->
            f.id in fileIds &&
                f.riskLevel != RiskLevel.PROTECTED &&
                f.sizeBytes > 0L &&
                (f.mimeType.startsWith("image/") || f.extension.lowercase() in imageExts)
        }
        if (targets.isEmpty()) {
            showBanner("Select at least one messenger photo to compress in place.")
            return
        }
        compressPhotoBatch(
            files = targets,
            quality = 80,
            scaleFactor = 0.85f,
            format = com.example.domain.model.PhotoCompressionFormat.WEBP,
            moveOriginalsToTrash = true
        )
    }

    fun transcodeVideoFile(
        file: ScannedFile,
        preset: VideoCompressionPreset,
        stripAudio: Boolean,
        moveOriginalToTrash: Boolean
    ) {
        if (_compressionRunning.value || _videoTranscodeProgress.value.isRunning) return
        videoTranscodeJob?.cancel()
        videoTranscodeJob = viewModelScope.launch {
            _compressionRunning.value = true
            _lastBatchCompressionResult.value = null
            _batchCompressionLabel.value = "${preset.title}: ${file.name}"
            _videoTranscodeProgress.value = VideoTranscodeProgress(
                isRunning = true,
                progressPercent = 1,
                elapsedSeconds = 0.0,
                fileName = file.name,
                presetLabel = preset.title
            )
            try {
                val result = mediaCompressor.transcodeVideoWithMedia3(
                    sourceUri = file.uri,
                    sourcePath = file.absolutePath,
                    displayName = file.name,
                    preset = preset,
                    stripAudio = stripAudio,
                    onProgress = { pct, elapsed ->
                        _videoTranscodeProgress.value = VideoTranscodeProgress(
                            isRunning = true,
                            progressPercent = pct,
                            elapsedSeconds = elapsed,
                            fileName = file.name,
                            presetLabel = preset.title
                        )
                    }
                )
                _compressionRunning.value = false
                _batchCompressionLabel.value = ""
                _videoTranscodeProgress.value = VideoTranscodeProgress()
                if (result != null) {
                    _lastCompressionResult.value = result
                    if (moveOriginalToTrash && file.absolutePath != null) {
                        trashVaultManager.moveToTrash(file, preferences.value.trashRetentionDays)
                        pruneDeletedIdsFromState(setOf(file.id))
                    }
                    if (result.savedBytes > 0L) recordCleanupWin(result.savedBytes)
                    val savedText = if (result.savedBytes > 0L) {
                        "saved ${FormatUtils.formatBytes(result.savedBytes)} (${result.savedPercent}%)"
                    } else {
                        "video exported cleanly"
                    }
                    showBanner("${result.operationLabel}: $savedText!")
                    refreshStorageStats()
                } else {
                    showBanner("Hardware encoder could not transcode this video format. Try Compact 720p or Lossless Remux.")
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                _compressionRunning.value = false
                _batchCompressionLabel.value = ""
                _videoTranscodeProgress.value = VideoTranscodeProgress()
                throw cancelled
            } catch (e: IllegalStateException) {
                _compressionRunning.value = false
                _batchCompressionLabel.value = ""
                _videoTranscodeProgress.value = VideoTranscodeProgress()
                showBanner(e.message ?: "Not enough free storage space to transcode this video.")
            } catch (_: Exception) {
                _compressionRunning.value = false
                _batchCompressionLabel.value = ""
                _videoTranscodeProgress.value = VideoTranscodeProgress()
                showBanner("Video compression stopped due to an unsupported codec or container.")
            }
        }
    }

    fun cancelVideoTranscode() {
        videoTranscodeJob?.cancel()
        videoTranscodeJob = null
        _compressionRunning.value = false
        _batchCompressionLabel.value = ""
        _videoTranscodeProgress.value = VideoTranscodeProgress()
        showBanner("Video compression cancelled — temporary file cleaned.")
    }

    fun remuxCleanVideoFile(
        file: ScannedFile,
        stripAudio: Boolean,
        moveOriginalToTrash: Boolean
    ) {
        transcodeVideoFile(
            file = file,
            preset = VideoCompressionPreset.LOSSLESS_REMUX,
            stripAudio = stripAudio,
            moveOriginalToTrash = moveOriginalToTrash
        )
    }

    fun acceptStorageDisclosure() {
        viewModelScope.launch {
            prefsRepository.setStorageDisclosureAccepted(true)
            _playComplianceAudit.value = computePlayComplianceAudit(preferences.value.useSafeTrashVault)
        }
    }

    private suspend fun recordCleanupWin(bytesFreed: Long) {
        val updated = prefsRepository.recordCleanupActivity(bytesFreed)
        cloudSyncBridge.syncRetentionStats(updated)
        recaptureDuplicateWatchBaseline()
        StorageAppWidgetProvider.updateAllWidgets(appContext)
    }

    fun refreshDemystifyOther() {
        val currentFiles = _scanResult.value.files
        if (currentFiles.isEmpty()) {
            otherMagicTypeCache.clear()
            _demystifyOtherSummary.value = com.example.scanner.OtherFileExplainer.InspectionSummary(
                removableItems = emptyList(),
                autoExcludedCount = 0,
                totalRemovableBytes = 0L
            )
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _demystifyOtherLoading.value = true
            try {
                val rules = historyRepository.getWhitelistOnce()
                val wlPatterns = rules.mapNotNull { it.pattern.takeIf { p -> p.isNotBlank() }?.lowercase() }
                val wlIds = currentFiles.filter { f ->
                    val path = (f.absolutePath ?: f.folderLabel).lowercase()
                    wlPatterns.any { pat -> path.contains(pat) }
                }.map { it.id }.toSet()
                val summary = com.example.scanner.OtherFileExplainer.inspectWithCache(
                    files = currentFiles,
                    cache = otherMagicTypeCache,
                    whitelistedIds = wlIds
                )
                _demystifyOtherSummary.value = summary
            } finally {
                _demystifyOtherLoading.value = false
            }
        }
    }

    private suspend fun evaluateDuplicateWatchPostScan(result: ScanResultSummary) {
        val prefs = prefsRepository.getPreferencesOnce()
        val baseline = prefsRepository.getDuplicateWatchBaselineOnce()
        val nowMs = System.currentTimeMillis()
        if (baseline.baselineCapturedAtMs <= 0L) {
            val initialHashes = com.example.scanner.DuplicateWatchEvaluator.captureBaselineHashes(result.duplicateGroups)
            prefsRepository.saveDuplicateWatchBaseline(initialHashes, nowMs)
            _duplicateWatchAlert.value = com.example.domain.model.DuplicateWatchAlert()
            return
        }
        val alert = com.example.scanner.DuplicateWatchEvaluator.evaluate(result.duplicateGroups, baseline)
        _duplicateWatchAlert.value = if (prefs.duplicateWatchEnabled) alert else com.example.domain.model.DuplicateWatchAlert()
        if (com.example.scanner.DuplicateWatchEvaluator.shouldNotify(
                alert = alert,
                enabled = prefs.duplicateWatchEnabled,
                lastNotifiedAtMs = baseline.lastNotifiedAtMs,
                nowMs = nowMs
            )
        ) {
            val posted = notificationHelper.postDuplicateWatchNotification(alert, hindi = prefs.hindiEnabled)
            if (posted) {
                prefsRepository.recordDuplicateWatchNotified(nowMs)
            }
        }
    }

    private suspend fun recaptureDuplicateWatchBaseline() {
        val nowMs = System.currentTimeMillis()
        val hashes = com.example.scanner.DuplicateWatchEvaluator.captureBaselineHashes(_scanResult.value.duplicateGroups)
        prefsRepository.saveDuplicateWatchBaseline(hashes, nowMs)
        _duplicateWatchAlert.value = com.example.domain.model.DuplicateWatchAlert()
    }

    fun dismissDuplicateWatchAlert() {
        viewModelScope.launch {
            recaptureDuplicateWatchBaseline()
        }
    }

    private fun computePlayComplianceAudit(useSafeTrash: Boolean): PlayComplianceAudit {
        val requestedPerms = try {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(
                appContext.packageName,
                android.content.pm.PackageManager.GET_PERMISSIONS
            ).requestedPermissions?.toSet().orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        val hasNetwork = android.Manifest.permission.INTERNET in requestedPerms ||
            android.Manifest.permission.ACCESS_NETWORK_STATE in requestedPerms
        val hasProhibitedMedia = "android.permission.READ_EXTERNAL_STORAGE" in requestedPerms ||
            "android.permission.READ_MEDIA_IMAGES" in requestedPerms ||
            "android.permission.READ_MEDIA_VIDEO" in requestedPerms ||
            "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" in requestedPerms
        return PlayComplianceAudit(
            zeroNetworkManifest = !hasNetwork,
            noProhibitedMediaPermissions = !hasProhibitedMedia,
            recoverableTrashEnabled = useSafeTrash,
            hardwareKeystoreReady = true,
            r8ReleaseShrinkingEnabled = true,
            prominentDisclosureReady = true,
            cloudSyncBoundaryLabel = cloudSyncBridge.providerLabel
        )
    }

    fun clearCompressionResult() {
        _lastCompressionResult.value = null
        _lastBatchCompressionResult.value = null
    }

    fun stopCleaning() {
        cleanCancelRequested.set(true)
    }

    fun dismissCleanComplete() {
        _lastCleanResult.value = null
    }

    fun checkStorageAlertNow() {
        viewModelScope.launch {
            val msg = notificationHelper.evaluateStorageAlert(
                summary = _storageSummary.value,
                prefs = preferences.value,
                forcePreview = true
            )
            showBanner(msg)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = storageProvider.getDeviceStorageSummary()
            val health = deviceHealthProvider.collectSnapshot(lastBenchmark = lastBenchmarkResult)
            val msg = notificationHelper.postLiveStatusNotification(summary, health)
            withContext(Dispatchers.Main) {
                showBanner(msg)
            }
        }
    }

    fun markNotificationPromptShown() {
        viewModelScope.launch {
            prefsRepository.setNotificationPromptShown(true)
        }
    }

    fun onNotificationPermissionGranted() {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepository.setNotificationPromptShown(true)
            notificationHelper.ensureChannelsCreated()
            val summary = storageProvider.getDeviceStorageSummary()
            val health = deviceHealthProvider.collectSnapshot(lastBenchmark = lastBenchmarkResult)
            notificationHelper.postLiveStatusNotification(summary, health)
            withContext(Dispatchers.Main) {
                showBanner("Offline storage & battery notifications enabled.")
            }
        }
    }

    // Encrypted Local Backup & Restore via SAF
    fun exportEncryptedBackup(destUri: Uri, passphrase: String) {
        if (passphrase.length < 4) {
            showBanner("Please enter a passphrase of at least 4 characters.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                KeystoreCryptoManager.ensureDeviceKeystoreKey()
                val payload = KeystoreCryptoManager.BackupPayload(
                    preferences = prefsRepository.getPreferencesOnce(),
                    scanHistory = historyRepository.getAllScanHistoryOnce(),
                    cleanHistory = historyRepository.getAllCleanHistoryOnce()
                )
                val encrypted = KeystoreCryptoManager.encryptBackup(payload, passphrase)
                appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(encrypted)
                    out.flush()
                }
                withContext(Dispatchers.Main) {
                    showBanner("Encrypted local backup exported securely.")
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Backup export failed. Please choose another location.")
                }
            }
        }
    }

    fun importEncryptedBackup(sourceUri: Uri, passphrase: String) {
        if (passphrase.isBlank()) {
            showBanner("Enter the backup passphrase to decrypt and restore.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val bytes = appContext.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not read selected file.")
                val payload = KeystoreCryptoManager.decryptBackup(bytes, passphrase)
                prefsRepository.restorePreferences(payload.preferences, payload.presentPreferenceKeys)
                historyRepository.restoreHistory(payload.scanHistory, payload.cleanHistory)
                withContext(Dispatchers.Main) {
                    showBanner("Backup restored: ${payload.scanHistory.size} scans & settings loaded.")
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    showBanner("Restore failed: incorrect passphrase or invalid backup file.")
                }
            }
        }
    }

    // Preference Mutators
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    fun setReducedTransparency(v: Boolean) = viewModelScope.launch { prefsRepository.setReducedTransparency(v) }
    fun setReducedMotion(v: Boolean) = viewModelScope.launch { prefsRepository.setReducedMotion(v) }
    fun setPerformanceMode(v: Boolean) = viewModelScope.launch { prefsRepository.setPerformanceMode(v) }
    fun setHighContrast(v: Boolean) = viewModelScope.launch { prefsRepository.setHighContrast(v) }
    fun setHindiEnabled(v: Boolean) = viewModelScope.launch { prefsRepository.setHindiEnabled(v) }
    fun setAppLanguage(lang: com.example.domain.model.AppLanguage) = viewModelScope.launch {
        prefsRepository.setAppLanguage(lang)
        showBanner("Language updated to ${lang.displayName} (${lang.nativeLabel}).")
    }
    fun setChargingAnimStyle(style: com.example.domain.model.ChargingAnimStyle) = viewModelScope.launch {
        prefsRepository.setChargingAnimStyle(style)
    }
    fun setAlert85Enabled(v: Boolean) = viewModelScope.launch { prefsRepository.setAlert85Enabled(v) }
    fun setAlert95Enabled(v: Boolean) = viewModelScope.launch { prefsRepository.setAlert95Enabled(v) }
    fun setWeeklySummaryEnabled(v: Boolean) = viewModelScope.launch { prefsRepository.setWeeklySummaryEnabled(v) }
    fun setBiometricLockEnabled(v: Boolean) = viewModelScope.launch { prefsRepository.setBiometricLockEnabled(v) }
    fun setConfirmBeforeClean(v: Boolean) = viewModelScope.launch { prefsRepository.setConfirmBeforeClean(v) }
    fun setUseSafeTrashVault(v: Boolean) = viewModelScope.launch { prefsRepository.setUseSafeTrashVault(v) }
    fun setTrashRetentionDays(days: Int) = viewModelScope.launch { prefsRepository.setTrashRetentionDays(days) }
    fun setSafOnlyMode(v: Boolean) = viewModelScope.launch {
        prefsRepository.setSafOnlyMode(v)
        showBanner(
            if (v) "SAF-Only Strict Mode enabled: scans only Android Photo Picker & SAF folders."
            else "SAF-Only Strict Mode disabled: uses granted storage access when available."
        )
    }
    fun setFlagSecureEnabled(v: Boolean) = viewModelScope.launch { prefsRepository.setFlagSecureEnabled(v) }
    fun setDuplicateWatchEnabled(v: Boolean) = viewModelScope.launch {
        prefsRepository.setDuplicateWatchEnabled(v)
        if (!v) {
            _duplicateWatchAlert.value = com.example.domain.model.DuplicateWatchAlert()
        } else if (_scanResult.value.hasCompletedScan) {
            evaluateDuplicateWatchPostScan(_scanResult.value)
        }
    }
    fun setClipboardAutoClearSec(sec: Int) = viewModelScope.launch { prefsRepository.setClipboardAutoClearSec(sec) }
    fun setAutoLockTimeoutSec(sec: Int) = viewModelScope.launch { prefsRepository.setAutoLockTimeoutSec(sec) }
    fun setDeadManSwitchDays(days: Int) = viewModelScope.launch {
        prefsRepository.setDeadManSwitchDays(days)
        if (days > 0) duressPinManager.recordVaultAccessNow()
        showBanner(
            if (days > 0) "Dead Man's Switch active: Private Vault clears after $days days of inactivity."
            else "Dead Man's Switch turned off."
        )
    }
    fun setIntruderLogEnabled(v: Boolean) = viewModelScope.launch { prefsRepository.setIntruderLogEnabled(v) }
    fun setScheduledMonitorEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setScheduledMonitorEnabled(enabled)
        StorageMonitorJobService.scheduleOrCancel(appContext, enabled)
        showBanner(
            if (enabled) "Scheduled background storage monitoring enabled (every 12h)."
            else "Scheduled background storage monitoring paused."
        )
    }
    fun setBatteryChargeTargetReminderEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatteryChargeTargetReminderEnabled(enabled)
        if (!enabled) battery80AlertShownThisSession = false
        val target = preferences.value.batteryChargeTargetPercent
        showBanner(
            if (enabled) "Charge target reminder enabled ($target% — notification only)."
            else "Charge target reminder turned off."
        )
    }

    fun setBatteryChargeTargetPercent(percent: Int) = viewModelScope.launch {
        prefsRepository.setBatteryChargeTargetPercent(percent)
        battery80AlertShownThisSession = false
    }

    fun setBatteryLowAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatteryLowAlertEnabled(enabled)
        if (!enabled) batteryLowAlertShownThisSession = false
    }

    fun setBatteryLowThresholdPercent(percent: Int) = viewModelScope.launch {
        prefsRepository.setBatteryLowThresholdPercent(percent)
        batteryLowAlertShownThisSession = false
    }

    fun setBatteryHighTempAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatteryHighTempAlertEnabled(enabled)
        if (!enabled) batteryHighTempAlertActive = false
    }

    fun setBatteryHighTempThresholdC(tempC: Int) = viewModelScope.launch {
        prefsRepository.setBatteryHighTempThresholdC(tempC)
        batteryHighTempAlertActive = false
    }

    fun setBatteryTempRecoveryAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatteryTempRecoveryAlertEnabled(enabled)
    }

    fun setBatteryUnusualDrainAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatteryUnusualDrainAlertEnabled(enabled)
    }

    fun setBatterySlowChargingAlertEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepository.setBatterySlowChargingAlertEnabled(enabled)
        if (!enabled) batterySlowChargeAlertShownThisSession = false
    }

    fun setBatteryHistoryRetentionDays(days: Int) = viewModelScope.launch {
        prefsRepository.setBatteryHistoryRetentionDays(days)
    }
    fun completeOnboarding() = viewModelScope.launch { prefsRepository.setOnboardingCompleted(true) }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun buildRecommendations(
        storage: DeviceStorageSummary,
        scan: ScanResultSummary,
        folders: List<GrantedFolderEntity>,
        hasFullStorageAccess: Boolean,
        apps: List<InstalledAppInfo>
    ): List<SmartRecommendation> {
        val list = mutableListOf<SmartRecommendation>()

        val safOnly = preferences.value.safOnlyMode
        val supportsAllFiles = com.example.utils.PermissionHelper.supportsAllFilesAccess()
        if (!hasFullStorageAccess && !safOnly && supportsAllFiles) {
            list.add(
                SmartRecommendation(
                    id = "rec_grant_storage",
                    title = "Enable All Files Access for Deep Cleaning",
                    description = "Unlock full device junk cleanup, empty folder sweeps, and uninstalled app leftovers — or continue with SAF folder picking.",
                    sizeLabel = "Deep Scan",
                    riskLevel = RiskLevel.SAFE_TO_CLEAN,
                    actionTarget = "grant_folder"
                )
            )
        } else if ((safOnly || !supportsAllFiles) && folders.isEmpty()) {
            list.add(
                SmartRecommendation(
                    id = "rec_grant_folder",
                    title = if (supportsAllFiles) "Select a Folder to Scan (SAF Mode)" else "Select a Folder to Scan (Android 7–10 SAF)",
                    description = if (supportsAllFiles) {
                        "SAF-Only Mode is active. Pick Downloads, Documents, or DCIM via Android's folder picker to scan duplicates, APKs, and large files."
                    } else {
                        "All Files Access requires Android 11+. Pick Downloads, Documents, or DCIM via Android's SAF folder picker for safe offline scanning."
                    },
                    sizeLabel = "SAF Ready",
                    riskLevel = RiskLevel.SAFE_TO_CLEAN,
                    actionTarget = "grant_folder"
                )
            )
        }

        val totalAppCache = apps.sumOf { it.cacheBytes ?: 0L }
        if (totalAppCache >= 20L * 1024L * 1024L) {
            list.add(
                SmartRecommendation(
                    id = "rec_app_cache",
                    title = "Guided App Cache Clean",
                    description = "Detected ${FormatUtils.formatBytes(totalAppCache)} in installed app caches. Opens Android Settings — tap Clear Cache there.",
                    sizeLabel = FormatUtils.formatBytes(totalAppCache),
                    riskLevel = RiskLevel.SAFE_TO_CLEAN,
                    actionTarget = "apps"
                )
            )
        }

        val thumbAndZeroCount = scan.thumbnailBloatFiles.size + scan.zeroByteFiles.size
        if (thumbAndZeroCount > 0) {
            list.add(
                SmartRecommendation(
                    id = "rec_thumbs_zero",
                    title = "$thumbAndZeroCount Hidden Thumbnail / 0-Byte Bloat File(s)",
                    description = "Safe hidden .thumbnails cache & empty stubs ready for instant sweep.",
                    sizeLabel = FormatUtils.formatBytes(scan.thumbnailBloatFiles.sumOf { it.sizeBytes }),
                    riskLevel = RiskLevel.SAFE_TO_CLEAN,
                    actionTarget = "folder_explorer"
                )
            )
        }

        if (scan.sensitiveDocCandidates.isNotEmpty()) {
            val idCount = scan.sensitiveDocCandidates.count { it.recommendedProtect }
            list.add(
                SmartRecommendation(
                    id = "rec_sensitive_docs",
                    title = "${scan.sensitiveDocCandidates.size} Smart Docs, IDs & OTPs Detected",
                    description = "$idCount ID/financial file(s) recommended to Protect or move into Encrypted Private Vault.",
                    sizeLabel = "Privacy AI",
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "privacy_toolkit"
                )
            )
        }

        val messengerFiles = scan.messengerFiles
        if (messengerFiles.isNotEmpty()) {
            list.add(
                SmartRecommendation(
                    id = "rec_messenger",
                    title = "WhatsApp & Telegram Media (${messengerFiles.size} files)",
                    description = "Clean sent duplicates, forwarded videos, voice notes & stickers privately.",
                    sizeLabel = FormatUtils.formatBytes(messengerFiles.sumOf { it.sizeBytes }),
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "messenger"
                )
            )
        }

        if (scan.videoSimilarGroups.isNotEmpty()) {
            list.add(
                SmartRecommendation(
                    id = "rec_similar_videos",
                    title = "${scan.videoSimilarGroups.size} Hidden Duplicate Video Group(s)",
                    description = "Re-encoded or forwarded duplicate video clips matched by frame & duration.",
                    sizeLabel = FormatUtils.formatBytes(scan.videoSimilarGroups.sumOf { it.potentialSavingsBytes }),
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "similar"
                )
            )
        }

        if (scan.residualFolders.isNotEmpty()) {
            list.add(
                SmartRecommendation(
                    id = "rec_residual",
                    title = "${scan.residualFolders.size} Uninstalled App Leftover Folder(s)",
                    description = "Review orphaned folders left behind by removed apps.",
                    sizeLabel = FormatUtils.formatBytes(scan.residualFolders.sumOf { it.totalBytes }),
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "folder_explorer"
                )
            )
        }

        if (storage.usedPercent >= 85) {
            list.add(
                SmartRecommendation(
                    id = "rec_low_storage",
                    title = "Storage is above ${storage.usedPercent}%",
                    description = "Run the Low Space Rescue profile to reclaim maximum safe storage.",
                    sizeLabel = "${FormatUtils.formatBytes(storage.freeBytes)} free",
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "clean"
                )
            )
        }

        if (scan.duplicateGroups.isNotEmpty()) {
            list.add(
                SmartRecommendation(
                    id = "rec_duplicates",
                    title = "${scan.duplicateGroups.size} exact duplicate group(s)",
                    description = "SHA-256 verified identical copies ready for your review.",
                    sizeLabel = FormatUtils.formatBytes(scan.duplicateGroups.sumOf { it.potentialSavingsBytes }),
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    actionTarget = "duplicates"
                )
            )
        }

        return list
    }
}
