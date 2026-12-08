package com.example.navigation

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.AiCoreState
import com.example.domain.model.FileCategory
import com.example.security.BiometricLockHelper
import com.example.ui.apps.AppPrivacyAuditScreen
import com.example.ui.apps.AppsOverviewScreen
import com.example.ui.apps.AppsScreen
import com.example.ui.automation.AutomationCenterScreen
import com.example.ui.clean.CleanScreen
import com.example.ui.clean.DownloadsCleanerScreen
import com.example.ui.clean.DuplicateFinderScreen
import com.example.ui.clean.MediaCompressorScreen
import com.example.ui.clean.MessengerCleanerScreen
import com.example.ui.clean.SimilarMediaScreen
import com.example.ui.clean.SmartClutterHubScreen
import com.example.ui.clean.SwipeReviewScreen
import com.example.ui.clean.TrashVaultScreen
import com.example.ui.clean.VideoCleanerScreen
import com.example.ui.components.AICore
import com.example.ui.components.BottomNavDestination
import com.example.ui.components.GlassBottomBar
import com.example.ui.components.GlassCTA
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassCard
import com.example.ui.diagnostics.ChargingAnimationScreen
import com.example.ui.diagnostics.DeviceHealthScreen
import com.example.ui.diagnostics.HardwareLabScreen
import com.example.ui.diagnostics.MemoryInspectorScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.MediaOverviewScreen
import com.example.ui.home.SleepModeScreen
import com.example.ui.home.SmartTipsScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.privacy.PrivacyCenterScreen
import com.example.ui.rules.SmartRulesScreen
import com.example.ui.search.SearchScreen
import com.example.ui.security.LinkAndPayloadLabScreen
import com.example.ui.security.SecurityAuditSanitizerScreen
import com.example.ui.settings.AboutScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.WhitelistScreen
import com.example.ui.state.CleanerViewModel
import com.example.ui.storage.CategoryDetailScreen
import com.example.ui.storage.CleaningHistoryScreen
import com.example.ui.storage.DemystifyOtherScreen
import com.example.ui.storage.FilesHubScreen
import com.example.ui.storage.FolderExplorerScreen
import com.example.ui.storage.StorageAgingScreen
import com.example.ui.storage.StorageScreen
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassInput
import com.example.ui.liquidglass.GlassLensNavRail
import com.example.ui.liquidglass.GlassToast
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.tools.PrivacyToolkitScreen
import com.example.ui.tools.ToolsScreen
import com.example.ui.tools.WidgetStudioScreen
import com.example.ui.vault.PrivateVaultScreen
import com.example.utils.PermissionHelper

object CleanerRoutes {
    const val HOME = "home"
    const val STORAGE = "storage"
    const val CLEAN = "clean"
    const val APPS = "apps"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val DUPLICATES = "duplicates"
    const val SIMILAR = "similar"
    const val DOWNLOADS = "downloads"
    const val LARGE_FILES = "large_files"
    const val MESSENGER = "messenger"
    const val COMPRESSOR = "compressor"
    const val TRASH_VAULT = "trash_vault"
    const val PRIVATE_VAULT = "private_vault"
    const val PRIVACY_TOOLKIT = "privacy_toolkit"
    const val APP_PRIVACY_AUDIT = "app_privacy_audit"
    const val SWIPE_REVIEW = "swipe_review"
    const val FOLDER_EXPLORER = "folder_explorer"
    const val WHITELIST = "whitelist"
    const val DEVICE_HEALTH = "device_health"
    const val MEMORY_INSPECTOR = "memory_inspector"
    const val PRIVACY_CENTER = "privacy_center"
    const val SMART_RULES = "smart_rules"
    const val SECURITY_AUDIT = "security_audit"
    const val FILE_AGING = "file_aging"
    const val CHARGING_STUDIO = "charging_studio"
    const val HARDWARE_LAB = "hardware_lab"
    const val CLUTTER_HUB = "clutter_hub"
    const val THREAT_LAB = "threat_lab"
    const val AUTOMATION_CENTER = "automation_center"
    const val FILES = "files"
    const val TOOLS = "tools"
    const val ABOUT = "about"
    const val VIDEO_CLEANER = "video_cleaner"
    const val CLEANING_HISTORY = "cleaning_history"
    const val APPS_OVERVIEW = "apps_overview"
    const val SLEEP_MODE = "sleep_mode"
    const val SMART_TIPS = "smart_tips"
    const val MEDIA_OVERVIEW = "media_overview"
    const val DEMYSTIFY_OTHER = "demystify_other"
    const val WIDGET_STUDIO = "widget_studio"
    const val APPS_FILTERED = "apps_filtered/{filterName}"
    const val CATEGORY_DETAIL = "category/{catName}"

    fun categoryRoute(category: FileCategory): String = "category/${category.name}"
    fun appsFilteredRoute(filterName: String): String = "apps_filtered/$filterName"

    /**
     * Strict allowlist of public launcher-shortcut and home-screen widget destinations
     * permitted via external launch intent extras. Private/sensitive screens and arbitrary
     * strings are rejected at both Activity ingress and NavHost.
     */
    val ALLOWED_EXTERNAL_SHORTCUT_ROUTES: Set<String> = setOf(
        CLEAN,
        CHARGING_STUDIO,
        DEVICE_HEALTH,
        TRASH_VAULT,
        HARDWARE_LAB,
        THREAT_LAB,
        SWIPE_REVIEW
    )

    fun resolveAllowedExternalRoute(rawRoute: String?): String? {
        val candidate = rawRoute?.trim()?.takeIf { it.isNotEmpty() && it.length <= 64 } ?: return null
        return candidate.takeIf { it in ALLOWED_EXTERNAL_SHORTCUT_ROUTES }
    }
}

private val MainNavDestinations = listOf(
    BottomNavDestination(
        route = CleanerRoutes.HOME,
        labelEn = "Home",
        labelHi = "होम",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    BottomNavDestination(
        route = CleanerRoutes.CLEAN,
        labelEn = "Clean",
        labelHi = "क्लीन",
        selectedIcon = Icons.Rounded.CleaningServices,
        unselectedIcon = Icons.Outlined.CleaningServices
    ),
    BottomNavDestination(
        route = CleanerRoutes.FILES,
        labelEn = "Files",
        labelHi = "फ़ाइल्स",
        selectedIcon = Icons.Rounded.Folder,
        unselectedIcon = Icons.Outlined.Folder
    ),
    BottomNavDestination(
        route = CleanerRoutes.TOOLS,
        labelEn = "Tools",
        labelHi = "टूल्स",
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView
    ),
    BottomNavDestination(
        route = CleanerRoutes.SETTINGS,
        labelEn = "Settings",
        labelHi = "सेटिंग्स",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

@Composable
fun CleanerAppRoot(
    viewModel: CleanerViewModel,
    launchScanImmediately: Boolean = false,
    initialRoute: String? = null,
    sharedLinkText: String? = null,
    launchEventId: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalGlassPalette.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val storageSummary by viewModel.storageSummary.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val scanResult by viewModel.scanResult.collectAsStateWithLifecycle()
    val cleanProgress by viewModel.cleanProgress.collectAsStateWithLifecycle()
    val lastCleanResult by viewModel.lastCleanResult.collectAsStateWithLifecycle()
    val selectedFileIds by viewModel.selectedFileIds.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
    val permissionAudit by viewModel.permissionAudit.collectAsStateWithLifecycle()
    val permissionAuditLoading by viewModel.permissionAuditLoading.collectAsStateWithLifecycle()
    val aiCoreState by viewModel.aiCoreState.collectAsStateWithLifecycle()
    val recommendations by viewModel.recommendations.collectAsStateWithLifecycle()
    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val cleanHistory by viewModel.cleanHistory.collectAsStateWithLifecycle()
    val grantedFolders by viewModel.grantedFolders.collectAsStateWithLifecycle()
    val trashItems by viewModel.trashItems.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val whitelistRules by viewModel.whitelistRules.collectAsStateWithLifecycle()
    val storageSnapshots by viewModel.storageSnapshots.collectAsStateWithLifecycle()
    val totalBytesFreed by viewModel.totalBytesFreed.collectAsStateWithLifecycle()
    val totalFilesRemoved by viewModel.totalFilesRemoved.collectAsStateWithLifecycle()
    val retentionStats by viewModel.retentionStats.collectAsStateWithLifecycle()
    val playComplianceAudit by viewModel.playComplianceAudit.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val hasStorageAccess by viewModel.hasStorageAccess.collectAsStateWithLifecycle()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsStateWithLifecycle()
    val appsUsageOverview by viewModel.appsUsageOverview.collectAsStateWithLifecycle()
    val selectedUsageTimeframe by viewModel.selectedUsageTimeframe.collectAsStateWithLifecycle()
    val earliestAppSnapshotMs by viewModel.earliestAppSnapshotMs.collectAsStateWithLifecycle()
    val cacheClearSession by viewModel.cacheClearSession.collectAsStateWithLifecycle()
    val deviceHealth by viewModel.deviceHealth.collectAsStateWithLifecycle()
    val benchmarkProgress by viewModel.benchmarkProgress.collectAsStateWithLifecycle()
    val compressionRunning by viewModel.compressionRunning.collectAsStateWithLifecycle()
    val batchCompressionLabel by viewModel.batchCompressionLabel.collectAsStateWithLifecycle()
    val videoTranscodeProgress by viewModel.videoTranscodeProgress.collectAsStateWithLifecycle()
    val lastCompressionResult by viewModel.lastCompressionResult.collectAsStateWithLifecycle()
    val lastBatchCompressionResult by viewModel.lastBatchCompressionResult.collectAsStateWithLifecycle()
    val pendingMediaDeleteRequest by viewModel.pendingMediaDeleteRequest.collectAsStateWithLifecycle()
    val exifSummaries by viewModel.exifSummaries.collectAsStateWithLifecycle()
    val vcfAnalysis by viewModel.vcfAnalysis.collectAsStateWithLifecycle()
    val icsAnalysis by viewModel.icsAnalysis.collectAsStateWithLifecycle()
    val shreddingBusy by viewModel.shreddingBusy.collectAsStateWithLifecycle()
    val storageForecast by viewModel.storageForecast.collectAsStateWithLifecycle()
    val permissionChangeLogs by viewModel.permissionChangeLogs.collectAsStateWithLifecycle()
    val highPrivilegeApps by viewModel.highPrivilegeApps.collectAsStateWithLifecycle()
    val watcherBusy by viewModel.watcherBusy.collectAsStateWithLifecycle()
    val integrityReport by viewModel.integrityReport.collectAsStateWithLifecycle()
    val integrityBusy by viewModel.integrityBusy.collectAsStateWithLifecycle()
    val intruderLogs by viewModel.intruderLogs.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val vaultIsDecoy by viewModel.vaultIsDecoy.collectAsStateWithLifecycle()
    val decryptedVaultNotes by viewModel.decryptedVaultNotes.collectAsStateWithLifecycle()
    val decryptedVaultTotps by viewModel.decryptedVaultTotps.collectAsStateWithLifecycle()
    val hasPrimaryPin by viewModel.hasPrimaryPin.collectAsStateWithLifecycle()
    val hasDuressPin by viewModel.hasDuressPin.collectAsStateWithLifecycle()
    val swipeSession by viewModel.swipeSession.collectAsStateWithLifecycle()
    val pendingSafTrashRestore by viewModel.pendingSafTrashRestore.collectAsStateWithLifecycle()
    val keystoreAliases by viewModel.keystoreAliases.collectAsStateWithLifecycle()
    val batteryTelemetryHistory by viewModel.batteryTelemetryHistory.collectAsStateWithLifecycle()
    val chargingSessions by viewModel.chargingSessions.collectAsStateWithLifecycle()
    val fileDistributionCache by viewModel.fileDistributionCache.collectAsStateWithLifecycle()
    val isBackgroundRefreshingFiles by viewModel.isBackgroundRefreshingFiles.collectAsStateWithLifecycle()
    val lastCompletedScanMode by viewModel.lastCompletedScanMode.collectAsStateWithLifecycle()
    val memoryTrimResult by viewModel.memoryTrimResult.collectAsStateWithLifecycle()
    val memoryTrimBusy by viewModel.memoryTrimBusy.collectAsStateWithLifecycle()
    val appGrowthDeltas by viewModel.appGrowthDeltas.collectAsStateWithLifecycle()
    val apkSignatureReports by viewModel.apkSignatureReports.collectAsStateWithLifecycle()
    val signaturesBusy by viewModel.signaturesBusy.collectAsStateWithLifecycle()
    val payloadFindings by viewModel.payloadFindings.collectAsStateWithLifecycle()
    val payloadsBusy by viewModel.payloadsBusy.collectAsStateWithLifecycle()
    val pendingSharedLink by viewModel.pendingSharedLink.collectAsStateWithLifecycle()
    val selectedScanMode by viewModel.selectedScanMode.collectAsStateWithLifecycle()
    val automationRules by viewModel.automationRules.collectAsStateWithLifecycle()
    val automationRunning by viewModel.automationRunning.collectAsStateWithLifecycle()
    val aiModelReady by viewModel.aiModelReady.collectAsStateWithLifecycle()
    val activeAiModelLabel by viewModel.activeAiModelLabel.collectAsStateWithLifecycle()
    val offlineUpdateState by viewModel.offlineUpdateState.collectAsStateWithLifecycle()
    val updateProgress by viewModel.updateProgress.collectAsStateWithLifecycle()
    val offlineMapState by viewModel.offlineMapState.collectAsStateWithLifecycle()

    val deadManSwitchPendingDays by viewModel.deadManSwitchPendingDays.collectAsStateWithLifecycle()
    val duplicateWatchAlert by viewModel.duplicateWatchAlert.collectAsStateWithLifecycle()
    val demystifyOtherSummary by viewModel.demystifyOtherSummary.collectAsStateWithLifecycle()
    val demystifyOtherLoading by viewModel.demystifyOtherLoading.collectAsStateWithLifecycle()
    val preEditBackups by viewModel.preEditBackups.collectAsStateWithLifecycle()
    val heavyForgottenApps by viewModel.heavyForgottenApps.collectAsStateWithLifecycle()
    val honestMotivation by viewModel.honestMotivation.collectAsStateWithLifecycle()
    val navCoroutineScope = rememberCoroutineScope()

    val totalAppCacheBytes = remember(installedApps) { installedApps.sumOf { it.cacheBytes ?: 0L } }
    val trashTotalBytes = remember(trashItems) { trashItems.sumOf { it.sizeBytes } }

    var pendingBackupPassphrase by remember { mutableStateOf("") }
    var pendingVaultIsDecoy by remember { mutableStateOf(false) }
    var notifPermissionGranted by remember {
        mutableStateOf(viewModel.notificationHelper.hasNotificationPermission())
    }
    var isBiometricUnlocked by remember { mutableStateOf(false) }
    var lastAppBackgroundedMs by remember { mutableLongStateOf(0L) }
    var pendingBiometricEnable by remember { mutableStateOf(false) }
    var showStoragePermissionDialog by remember { mutableStateOf(false) }
    var handledWidgetLaunch by remember { mutableStateOf(false) }
    var lastHandledLaunchEventId by remember { mutableIntStateOf(0) }

    val legacyAppCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isBiometricUnlocked = true
            if (pendingBiometricEnable) {
                pendingBiometricEnable = false
                viewModel.setBiometricLockEnabled(true)
                viewModel.showBanner("App Lock enabled.")
            }
        } else {
            pendingBiometricEnable = false
            viewModel.showBanner("Authentication canceled.")
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    notifPermissionGranted = viewModel.notificationHelper.hasNotificationPermission()
                    if (preferences.biometricLockEnabled && isBiometricUnlocked && lastAppBackgroundedMs > 0L) {
                        val timeoutSec = preferences.autoLockTimeoutSec
                        val elapsedMs = System.currentTimeMillis() - lastAppBackgroundedMs
                        if (timeoutSec == 0 || (timeoutSec > 0 && elapsedMs >= timeoutSec * 1000L)) {
                            isBiometricUnlocked = false
                        }
                    }
                    lastAppBackgroundedMs = 0L
                    viewModel.onAppResumed()
                }
                Lifecycle.Event.ON_STOP -> {
                    lastAppBackgroundedMs = System.currentTimeMillis()
                    if (preferences.biometricLockEnabled && preferences.autoLockTimeoutSec == 0) {
                        isBiometricUnlocked = false
                    }
                    viewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) viewModel.onSafFolderGranted(uri)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.onPhotoPickerMediaSelected(uris)
    }

    val vaultPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.lockUriToPrivateVault(uri, isDecoy = pendingVaultIsDecoy)
    }

    val mediaDeleteRequestLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { res ->
        viewModel.onSystemMediaDeleteCompleted(approved = res.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingMediaDeleteRequest) {
        val req = pendingMediaDeleteRequest ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && req.uris.isNotEmpty()) {
            try {
                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, req.uris)
                mediaDeleteRequestLauncher.launch(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            } catch (_: Exception) {
                viewModel.onSystemMediaDeleteCompleted(approved = false)
                viewModel.showBanner("Could not launch Android MediaStore delete prompt for selected items.")
            }
        } else {
            viewModel.onSystemMediaDeleteCompleted(approved = false)
        }
    }

    val vaultDocumentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.lockUriToPrivateVault(uri, isDecoy = pendingVaultIsDecoy)
    }

    val importVcfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.analyzeVcfUri(uri)
    }

    val exportVcfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-vcard")
    ) { uri ->
        if (uri != null) viewModel.exportCleanedVcf(uri)
    }

    val importIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.analyzeIcsUri(uri)
    }

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) viewModel.exportCleanedIcs(uri)
    }

    val importOfflineMapLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importOfflineMapArchive(uri)
    }

    val importOfflineUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.updateDataFromSaf(uri)
    }

    val exportPdfReportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportCleanupReportPdf(uri)
    }

    val exportPrivacyJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportPrivacyJsonData(uri)
    }

    val exportIntegrityCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportIntegrityCsv(uri)
    }

    val exportSanitizerChecklistLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) viewModel.exportSanitizerChecklist(uri)
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && pendingBackupPassphrase.isNotBlank()) {
            viewModel.exportEncryptedBackup(uri, pendingBackupPassphrase)
            pendingBackupPassphrase = ""
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && pendingBackupPassphrase.isNotBlank()) {
            viewModel.importEncryptedBackup(uri, pendingBackupPassphrase)
            pendingBackupPassphrase = ""
        }
    }

    val safTrashRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) {
            viewModel.completeSafTrashRestore(uri)
        } else {
            viewModel.cancelSafTrashRestore()
        }
    }

    LaunchedEffect(pendingSafTrashRestore) {
        val pending = pendingSafTrashRestore ?: return@LaunchedEffect
        try {
            safTrashRestoreLauncher.launch(pending.suggestedFileName)
        } catch (_: Exception) {
            viewModel.cancelSafTrashRestore("Could not open Android Save As picker (file remains safe in Trash).")
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
        if (granted) {
            viewModel.onNotificationPermissionGranted()
        } else {
            viewModel.markNotificationPromptShown()
            viewModel.showBanner("Notifications denied. You can enable them anytime in Settings → Notifications.")
        }
    }

    fun openAllFilesAccessSettingsNow() {
        try {
            context.startActivity(PermissionHelper.createManageAllFilesIntent(context))
        } catch (_: Exception) {
            try {
                context.startActivity(PermissionHelper.createFallbackAllFilesIntent())
            } catch (_: Exception) {
                viewModel.showBanner("Open Android Settings → Special app access → All files access → Enable AI Cleaner.")
            }
        }
    }

    fun requestFullStorageAccessNow() {
        if (!PermissionHelper.supportsAllFilesAccess()) {
            viewModel.showBanner("All Files Access requires Android 11+. Select a folder safely via SAF.")
            safFolderLauncher.launch(null)
            return
        }
        if (hasStorageAccess) {
            openAllFilesAccessSettingsNow()
        } else {
            showStoragePermissionDialog = true
        }
    }

    fun requestUsageAccessNow() {
        try {
            context.startActivity(PermissionHelper.createUsageAccessIntent(context))
        } catch (_: Exception) {
            viewModel.showBanner("Open Android Settings → Usage Access → Enable AI Cleaner.")
        }
    }

    fun openNotificationHistoryNow() {
        try {
            context.startActivity(PermissionHelper.createNotificationHistorySettingsIntent())
        } catch (_: Exception) {
            try {
                context.startActivity(PermissionHelper.createAllAppsNotificationSettingsIntent())
                viewModel.showBanner("Opened Android App Notification Settings.")
            } catch (_: Exception) {
                viewModel.showBanner("Open Android Settings → Notifications → Notification History.")
            }
        }
    }

    fun openAppNotificationSettingsNow(packageName: String) {
        try {
            context.startActivity(PermissionHelper.createAppNotificationSettingsIntent(packageName))
        } catch (_: Exception) {
            try {
                context.startActivity(viewModel.appManager.createAppInfoIntent(packageName))
            } catch (_: Exception) {
                viewModel.showBanner("Could not open notification settings for this app.")
            }
        }
    }

    fun requestNotificationPermissionOrOpenSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!notifPermissionGranted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openAppNotificationSettingsNow(context.packageName)
            }
        } else {
            notifPermissionGranted = true
            viewModel.onNotificationPermissionGranted()
        }
    }

    fun openBatteryUsageNow() {
        try {
            context.startActivity(PermissionHelper.createBatteryUsageIntent())
        } catch (_: Exception) {
            try {
                context.startActivity(PermissionHelper.createBatterySaverSettingsIntent())
            } catch (_: Exception) {
                viewModel.showBanner("Open Android Settings → Battery to inspect per-app battery usage.")
            }
        }
    }

    fun openBatterySaverNow() {
        try {
            context.startActivity(PermissionHelper.createBatterySaverSettingsIntent())
        } catch (_: Exception) {
            viewModel.showBanner("Open Android Settings → Battery → Battery Saver.")
        }
    }

    fun triggerSmartScanWithPermissionCheck() {
        if (!hasStorageAccess && grantedFolders.isEmpty() && !preferences.safOnlyMode) {
            showStoragePermissionDialog = true
        } else {
            viewModel.startSmartScan()
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (preferences.biometricLockEnabled && !isBiometricUnlocked && BiometricLockHelper.isDeviceSecurityAvailable(context)) {
        BiometricLockGate(
            onUnlockClick = {
                if (BiometricLockHelper.requiresLegacyCredentialFallback()) {
                    val intent = BiometricLockHelper.createDeviceCredentialIntent(
                        context = context,
                        title = "Unlock AI Cleaner",
                        subtitle = "Verify your screen lock to access your local storage dashboard."
                    )
                    if (intent != null) {
                        legacyAppCredentialLauncher.launch(intent)
                    } else {
                        viewModel.showBanner("Device credential prompt unavailable.")
                    }
                } else {
                    BiometricLockHelper.authenticate(
                        context = context,
                        onSuccess = { isBiometricUnlocked = true },
                        onError = { err -> viewModel.showBanner(err) }
                    )
                }
            }
        )
        return
    }

    if (!preferences.onboardingCompleted) {
        OnboardingScreen(
            onSkipToHome = {
                viewModel.completeOnboarding()
            },
            onGrantFolderAndStart = {
                viewModel.completeOnboarding()
                showStoragePermissionDialog = true
            },
            onRunFirstScan = {
                viewModel.completeOnboarding()
                safFolderLauncher.launch(null)
            }
        )
        return
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: CleanerRoutes.HOME
    val mainRoutes = remember { MainNavDestinations.map { it.route }.toSet() }
    val showMainNav = currentRoute in mainRoutes

    // Intent-driven navigation & widget scans run strictly AFTER App Lock and Onboarding gates,
    // once NavHost is composed, with defense-in-depth allowlist validation.
    LaunchedEffect(launchScanImmediately) {
        if (launchScanImmediately && !handledWidgetLaunch) {
            handledWidgetLaunch = true
            runCatching {
                navController.navigate(CleanerRoutes.CLEAN) { launchSingleTop = true }
            }
            triggerSmartScanWithPermissionCheck()
        }
    }

    LaunchedEffect(launchEventId, initialRoute, sharedLinkText) {
        if (launchEventId <= lastHandledLaunchEventId) return@LaunchedEffect
        val incomingLink = sharedLinkText?.takeIf { it.isNotBlank() }
        val allowedRoute = CleanerRoutes.resolveAllowedExternalRoute(initialRoute)
        if (incomingLink != null) {
            lastHandledLaunchEventId = launchEventId
            viewModel.setPendingSharedLink(incomingLink)
            runCatching {
                navController.navigate(CleanerRoutes.THREAT_LAB) { launchSingleTop = true }
            }
        } else if (allowedRoute != null) {
            lastHandledLaunchEventId = launchEventId
            runCatching {
                navController.navigate(allowedRoute) { launchSingleTop = true }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(CleanerRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchPhotoPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
        )
    }

    val glassConfig = LocalGlassConfig.current
    val useLiquidGlassChrome = palette.isLiquidGlass && !glassConfig.effectiveReducedTransparency

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        LiquidGlassBackground {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail && showMainNav) {
                    if (useLiquidGlassChrome) {
                        GlassLensNavRail(
                            destinations = MainNavDestinations,
                            currentRoute = currentRoute,
                            hindi = preferences.hindiEnabled,
                            onSelect = { navigateTopLevel(it) }
                        )
                    } else {
                        NavigationRail(
                            containerColor = palette.navBarSurface,
                            modifier = Modifier.fillMaxHeight().statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            MainNavDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.labelEn
                                        )
                                    },
                                    label = { Text(if (preferences.hindiEnabled) dest.labelHi else dest.labelEn) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = palette.onPrimaryContainer,
                                        selectedTextColor = palette.primary,
                                        indicatorColor = palette.primaryContainer,
                                        unselectedIconColor = palette.textMuted,
                                        unselectedTextColor = palette.textMuted
                                    )
                                )
                            }
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            GlassToast(
                                message = data.visuals.message,
                                actionLabel = data.visuals.actionLabel,
                                onAction = if (data.visuals.actionLabel != null) {
                                    { data.performAction() }
                                } else null
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail && showMainNav) {
                            GlassBottomBar(
                                destinations = MainNavDestinations,
                                currentRoute = currentRoute,
                                hindi = preferences.hindiEnabled,
                                onSelect = { navigateTopLevel(it) }
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = CleanerRoutes.HOME,
                        enterTransition = {
                            fadeIn(tween(160, easing = FastOutSlowInEasing))
                        },
                        exitTransition = {
                            fadeOut(tween(140, easing = FastOutSlowInEasing))
                        },
                        popEnterTransition = {
                            fadeIn(tween(160, easing = FastOutSlowInEasing))
                        },
                        popExitTransition = {
                            fadeOut(tween(140, easing = FastOutSlowInEasing))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        composable(CleanerRoutes.HOME) {
                            HomeScreen(
                                storageSummary = storageSummary,
                                deviceHealth = deviceHealth,
                                scanProgress = scanProgress,
                                scanResult = scanResult,
                                installedApps = installedApps,
                                aiCoreState = aiCoreState,
                                recommendations = recommendations,
                                latestScan = scanHistory.firstOrNull(),
                                latestClean = cleanHistory.firstOrNull(),
                                totalBytesFreed = totalBytesFreed,
                                totalFilesRemoved = totalFilesRemoved,
                                retentionStats = retentionStats,
                                trashItemCount = trashItems.size,
                                vaultItemCount = vaultItems.size,
                                totalAppCacheBytes = totalAppCacheBytes,
                                hindi = preferences.hindiEnabled,
                                appLanguage = preferences.appLanguage,
                                onOpenSearch = { navController.navigate(CleanerRoutes.SEARCH) },
                                onOpenSettings = { navigateTopLevel(CleanerRoutes.SETTINGS) },
                                onOpenStorage = { navController.navigate(CleanerRoutes.STORAGE) },
                                onOpenMemoryInspector = {
                                    viewModel.refreshDeviceHealth(forceLogSample = false)
                                    viewModel.refreshAppsUsageOverview()
                                    navController.navigate(CleanerRoutes.MEMORY_INSPECTOR)
                                },
                                onSmartCleanClick = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    if (!scanResult.hasCompletedScan && !scanProgress.isScanning) {
                                        triggerSmartScanWithPermissionCheck()
                                    }
                                },
                                onScanForCleanupsClick = {
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onStopScanClick = { viewModel.stopScan() },
                                onOpenSleepMode = { navController.navigate(CleanerRoutes.SLEEP_MODE) },
                                onOpenTips = { navController.navigate(CleanerRoutes.SMART_TIPS) },
                                onOpenMediaOverview = { navController.navigate(CleanerRoutes.MEDIA_OVERVIEW) },
                                onOpenAppsOverview = {
                                    viewModel.refreshAppsUsageOverview()
                                    navController.navigate(CleanerRoutes.APPS_OVERVIEW)
                                },
                                onOpenSwipeReview = { navController.navigate(CleanerRoutes.SWIPE_REVIEW) },
                                onOpenCategory = { cat -> navController.navigate(CleanerRoutes.categoryRoute(cat)) },
                                onOpenFolderTreemapDrilldown = { _ -> navController.navigate(CleanerRoutes.FOLDER_EXPLORER) },
                                onOpenFileAging = { navController.navigate(CleanerRoutes.FILE_AGING) },
                                onOpenClutterHub = { navController.navigate(CleanerRoutes.CLUTTER_HUB) },
                                onOpenThreatLab = { navController.navigate(CleanerRoutes.THREAT_LAB) },
                                onOpenChargingStudio = { navController.navigate(CleanerRoutes.CHARGING_STUDIO) },
                                onOpenHardwareLab = { navController.navigate(CleanerRoutes.HARDWARE_LAB) },
                                onOpenJunk = { navController.navigate(CleanerRoutes.categoryRoute(FileCategory.JUNK)) },
                                onOpenDuplicates = { navController.navigate(CleanerRoutes.DUPLICATES) },
                                onOpenSimilar = { navController.navigate(CleanerRoutes.SIMILAR) },
                                onOpenLargeFiles = { navController.navigate(CleanerRoutes.LARGE_FILES) },
                                onOpenDownloads = { navController.navigate(CleanerRoutes.DOWNLOADS) },
                                onOpenOneTapCache = { navController.navigate(CleanerRoutes.APPS) },
                                onOpenMessenger = { navController.navigate(CleanerRoutes.MESSENGER) },
                                onOpenCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenTrashVault = { navController.navigate(CleanerRoutes.TRASH_VAULT) },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onOpenPrivacyToolkit = { navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT) },
                                onOpenDeviceHealth = { navController.navigate(CleanerRoutes.DEVICE_HEALTH) },
                                onOpenCleaningHistory = { navController.navigate(CleanerRoutes.CLEANING_HISTORY) },
                                onRecommendationClick = { rec ->
                                    when {
                                        rec.actionTarget == "request_storage_permission" -> requestFullStorageAccessNow()
                                        rec.actionTarget == "grant_folder" -> safFolderLauncher.launch(null)
                                        rec.actionTarget == "apps" -> navController.navigate(CleanerRoutes.APPS)
                                        rec.actionTarget == "messenger" -> navController.navigate(CleanerRoutes.MESSENGER)
                                        rec.actionTarget == "folder_explorer" -> navController.navigate(CleanerRoutes.FOLDER_EXPLORER)
                                        rec.actionTarget == "privacy_toolkit" -> navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT)
                                        rec.actionTarget == "similar" -> navController.navigate(CleanerRoutes.SIMILAR)
                                        rec.actionTarget == "clean" -> {
                                            navigateTopLevel(CleanerRoutes.CLEAN)
                                            triggerSmartScanWithPermissionCheck()
                                        }
                                        rec.actionTarget == "downloads" -> navController.navigate(CleanerRoutes.DOWNLOADS)
                                        rec.actionTarget == "duplicates" -> navController.navigate(CleanerRoutes.DUPLICATES)
                                        rec.actionTarget.startsWith("category:") -> navController.navigate(CleanerRoutes.LARGE_FILES)
                                    }
                                },
                                honestMotivation = honestMotivation,
                                duplicateWatchAlert = duplicateWatchAlert,
                                onDismissDuplicateWatch = { viewModel.dismissDuplicateWatchAlert() }
                            )
                        }

                        composable(CleanerRoutes.TOOLS) {
                            ToolsScreen(
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                vaultItemCount = vaultItems.size,
                                automationRuleCount = automationRules.size,
                                hindi = preferences.hindiEnabled,
                                onOpenStorageInsights = { navController.navigate(CleanerRoutes.STORAGE) },
                                onOpenCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenFileAging = { navController.navigate(CleanerRoutes.FILE_AGING) },
                                onOpenClutterHub = { navController.navigate(CleanerRoutes.CLUTTER_HUB) },
                                onOpenDeviceHealth = { navController.navigate(CleanerRoutes.DEVICE_HEALTH) },
                                onOpenChargingStudio = { navController.navigate(CleanerRoutes.CHARGING_STUDIO) },
                                onOpenHardwareLab = { navController.navigate(CleanerRoutes.HARDWARE_LAB) },
                                onOpenSecurityAudit = { navController.navigate(CleanerRoutes.SECURITY_AUDIT) },
                                onOpenPrivacyToolkit = { navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT) },
                                onOpenThreatLab = { navController.navigate(CleanerRoutes.THREAT_LAB) },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onOpenAutomationCenter = { navController.navigate(CleanerRoutes.AUTOMATION_CENTER) },
                                onOpenCleaningHistory = { navController.navigate(CleanerRoutes.CLEANING_HISTORY) },
                                onOpenWidgetStudio = { navController.navigate(CleanerRoutes.WIDGET_STUDIO) },
                                onOpenSearch = { navController.navigate(CleanerRoutes.SEARCH) }
                            )
                        }

                        composable(CleanerRoutes.WIDGET_STUDIO) {
                            WidgetStudioScreen(
                                storageSummary = storageSummary,
                                deviceHealth = deviceHealth,
                                retentionStats = retentionStats,
                                preferences = preferences,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onShowMessage = { viewModel.showBanner(it) }
                            )
                        }

                        composable(CleanerRoutes.STORAGE) {
                            StorageScreen(
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                installedApps = installedApps,
                                grantedFolders = grantedFolders,
                                hasFullStorageAccess = hasStorageAccess,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onSmartCleanClick = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    if (!scanResult.hasCompletedScan && !scanProgress.isScanning) {
                                        triggerSmartScanWithPermissionCheck()
                                    }
                                },
                                onRequestFullStorageAccess = { requestFullStorageAccessNow() },
                                onGrantFolderClick = { safFolderLauncher.launch(null) },
                                onPickPhotosClick = { launchPhotoPicker() },
                                onOpenApps = { navController.navigate(CleanerRoutes.APPS) },
                                onOpenFolderExplorer = { navController.navigate(CleanerRoutes.FOLDER_EXPLORER) },
                                onOpenCategory = { cat -> navController.navigate(CleanerRoutes.categoryRoute(cat)) },
                                onOpenDemystifyOther = { navController.navigate(CleanerRoutes.DEMYSTIFY_OTHER) },
                                forecastReport = storageForecast,
                                storageSnapshots = storageSnapshots
                            )
                        }

                        composable(CleanerRoutes.FILES) {
                            FilesHubScreen(
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                installedApps = installedApps,
                                grantedFolders = grantedFolders,
                                hasFullStorageAccess = hasStorageAccess,
                                trashItemCount = trashItems.size,
                                hindi = preferences.hindiEnabled,
                                onOpenSearch = { navController.navigate(CleanerRoutes.SEARCH) },
                                onOpenCategory = { cat -> navController.navigate(CleanerRoutes.categoryRoute(cat)) },
                                onOpenVideoCleaner = { navController.navigate(CleanerRoutes.VIDEO_CLEANER) },
                                onOpenDownloads = { navController.navigate(CleanerRoutes.DOWNLOADS) },
                                onOpenLargeFiles = { navController.navigate(CleanerRoutes.LARGE_FILES) },
                                onOpenDuplicates = { navController.navigate(CleanerRoutes.DUPLICATES) },
                                onOpenSimilarMedia = { navController.navigate(CleanerRoutes.SIMILAR) },
                                onOpenSwipeReview = { navController.navigate(CleanerRoutes.SWIPE_REVIEW) },
                                onOpenCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenClutterHub = { navController.navigate(CleanerRoutes.CLUTTER_HUB) },
                                onOpenTrashVault = { navController.navigate(CleanerRoutes.TRASH_VAULT) },
                                onOpenFolderExplorer = { navController.navigate(CleanerRoutes.FOLDER_EXPLORER) },
                                onOpenAppsManager = { navController.navigate(CleanerRoutes.APPS) },
                                onGrantFolder = { safFolderLauncher.launch(null) },
                                onPickPhotos = { launchPhotoPicker() },
                                onRunSmartScan = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                cachedDistribution = fileDistributionCache,
                                isBackgroundRefreshing = isBackgroundRefreshingFiles,
                                onBackgroundRefresh = { viewModel.triggerSilentBackgroundFileRefreshIfNeeded() }
                            )
                        }

                        composable(CleanerRoutes.CLEAN) {
                            CleanScreen(
                                storageSummary = storageSummary,
                                installedApps = installedApps,
                                aiCoreState = aiCoreState,
                                scanProgress = scanProgress,
                                scanResult = scanResult,
                                cleanProgress = cleanProgress,
                                lastCleanResult = lastCleanResult,
                                selectedFileIds = selectedFileIds,
                                trashItemCount = trashItems.size,
                                trashTotalBytes = trashTotalBytes,
                                vaultItemCount = vaultItems.size,
                                totalAppCacheBytes = totalAppCacheBytes,
                                useSafeTrashVault = preferences.useSafeTrashVault,
                                confirmBeforeClean = preferences.confirmBeforeClean,
                                hindi = preferences.hindiEnabled,
                                onStartScan = { triggerSmartScanWithPermissionCheck() },
                                onStopScan = { viewModel.stopScan() },
                                onApplyProfile = { profile -> viewModel.applyCleaningProfile(profile) },
                                onToggleFile = { viewModel.toggleFileSelection(it) },
                                onToggleCategoryFiles = { ids, selected -> viewModel.setFileIdsSelected(ids, selected) },
                                onClearSelection = { viewModel.clearSelection() },
                                onSelectSafeOnly = { viewModel.selectAllSafeOnly() },
                                onCleanSelected = { viewModel.cleanSelectedFiles() },
                                onCleanEmptyFolders = { viewModel.cleanEmptyFolders() },
                                onStopCleaning = { viewModel.stopCleaning() },
                                onDismissCleanComplete = { viewModel.dismissCleanComplete() },
                                onOpenOneTapAppCache = { navController.navigate(CleanerRoutes.APPS) },
                                onOpenMessenger = { navController.navigate(CleanerRoutes.MESSENGER) },
                                onOpenCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenSwipeReview = { navController.navigate(CleanerRoutes.SWIPE_REVIEW) },
                                onOpenTrashVault = { navController.navigate(CleanerRoutes.TRASH_VAULT) },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onOpenPrivacyToolkit = { navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT) },
                                onOpenAppPrivacyAudit = { navController.navigate(CleanerRoutes.APP_PRIVACY_AUDIT) },
                                onOpenFolderExplorer = { navController.navigate(CleanerRoutes.FOLDER_EXPLORER) },
                                onOpenDuplicates = { navController.navigate(CleanerRoutes.DUPLICATES) },
                                onOpenSimilarMedia = { navController.navigate(CleanerRoutes.SIMILAR) },
                                onOpenDownloads = { navController.navigate(CleanerRoutes.DOWNLOADS) },
                                onOpenLargeFiles = { navController.navigate(CleanerRoutes.LARGE_FILES) },
                                onGrantFolder = { safFolderLauncher.launch(null) },
                                onPickPhotos = { launchPhotoPicker() },
                                selectedScanMode = selectedScanMode,
                                lastCompletedScanMode = lastCompletedScanMode,
                                onSelectScanMode = { viewModel.setScanMode(it) },
                                onOpenAutomationCenter = { navController.navigate(CleanerRoutes.AUTOMATION_CENTER) },
                                onExportCleanupReportPdf = {
                                    exportPdfReportLauncher.launch("AI_Cleaner_Report_${System.currentTimeMillis()}.pdf")
                                },
                                onOpenVideoCleaner = { navController.navigate(CleanerRoutes.VIDEO_CLEANER) },
                                preEditBackups = preEditBackups,
                                whitelistRules = whitelistRules,
                                trashRetentionDays = preferences.trashRetentionDays,
                                onOpenDemystifyOther = { navController.navigate(CleanerRoutes.DEMYSTIFY_OTHER) },
                                aiModelReady = aiModelReady
                            )
                        }

                        composable(CleanerRoutes.APPS) {
                            AppsScreen(
                                apps = installedApps,
                                appGrowthDeltas = appGrowthDeltas,
                                isLoading = appsLoading,
                                hasUsageAccess = hasUsageAccess,
                                cacheClearSession = cacheClearSession,
                                hindi = preferences.hindiEnabled,
                                getAppIconBitmap = { pkg -> viewModel.getAppIconBitmap(pkg) },
                                onRefresh = { viewModel.loadInstalledApps() },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onOpenStorageSettings = { viewModel.openAndroidStorageSettings() },
                                onOpenGuidedAppCache = { pkg, name -> viewModel.openGuidedAppCache(pkg, name) },
                                onStartGuidedCacheQueue = { viewModel.startGuidedCacheQueue() },
                                onAdvanceGuidedCacheQueue = { cleared -> viewModel.advanceGuidedCacheQueue(cleared) },
                                onStopGuidedCacheQueue = { viewModel.stopGuidedCacheQueue() },
                                onOpenPrivacyAudit = { navController.navigate(CleanerRoutes.APP_PRIVACY_AUDIT) },
                                onOpenThreatLab = { navController.navigate(CleanerRoutes.THREAT_LAB) },
                                onExtractApk = { app -> viewModel.extractAppApk(app) },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Info.")
                                    }
                                },
                                onUninstallApp = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createUninstallIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not launch uninstall prompt.")
                                    }
                                },
                                onArchiveApp = { app -> viewModel.archiveApp(app) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = CleanerRoutes.APPS_FILTERED,
                            arguments = listOf(navArgument("filterName") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val filterName = backStackEntry.arguments?.getString("filterName")
                            AppsScreen(
                                apps = installedApps,
                                appGrowthDeltas = appGrowthDeltas,
                                isLoading = appsLoading,
                                hasUsageAccess = hasUsageAccess,
                                cacheClearSession = cacheClearSession,
                                hindi = preferences.hindiEnabled,
                                getAppIconBitmap = { pkg -> viewModel.getAppIconBitmap(pkg) },
                                onRefresh = { viewModel.loadInstalledApps() },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onOpenStorageSettings = { viewModel.openAndroidStorageSettings() },
                                onOpenGuidedAppCache = { pkg, name -> viewModel.openGuidedAppCache(pkg, name) },
                                onStartGuidedCacheQueue = { viewModel.startGuidedCacheQueue() },
                                onAdvanceGuidedCacheQueue = { cleared -> viewModel.advanceGuidedCacheQueue(cleared) },
                                onStopGuidedCacheQueue = { viewModel.stopGuidedCacheQueue() },
                                onOpenPrivacyAudit = { navController.navigate(CleanerRoutes.APP_PRIVACY_AUDIT) },
                                onOpenThreatLab = { navController.navigate(CleanerRoutes.THREAT_LAB) },
                                onExtractApk = { app -> viewModel.extractAppApk(app) },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Info.")
                                    }
                                },
                                onUninstallApp = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createUninstallIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not launch uninstall prompt.")
                                    }
                                },
                                onArchiveApp = { app -> viewModel.archiveApp(app) },
                                onBack = { navController.popBackStack() },
                                initialFilterName = filterName
                            )
                        }

                        composable(CleanerRoutes.APPS_OVERVIEW) {
                            AppsOverviewScreen(
                                storageSummary = storageSummary,
                                installedApps = installedApps,
                                usageOverview = appsUsageOverview,
                                selectedTimeframe = selectedUsageTimeframe,
                                appGrowthDeltas = appGrowthDeltas,
                                earliestSnapshotMs = earliestAppSnapshotMs,
                                hasUsageAccess = hasUsageAccess,
                                hindi = preferences.hindiEnabled,
                                loadAppIcon = { pkg -> viewModel.getAppIconBitmap(pkg) },
                                onBack = { navController.popBackStack() },
                                onSelectTimeframe = { tf -> viewModel.setUsageTimeframe(tf) },
                                onOpenAppsFiltered = { filter ->
                                    navController.navigate(CleanerRoutes.appsFilteredRoute(filter))
                                },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onOpenNotificationHistory = { openNotificationHistoryNow() },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Info.")
                                    }
                                },
                                onUninstallApp = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createUninstallIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not launch uninstall prompt.")
                                    }
                                },
                                onArchiveApp = { app -> viewModel.archiveApp(app) },
                                onOpenAppNotificationSettings = { pkg -> openAppNotificationSettingsNow(pkg) },
                                onOpenBatteryUsageSettings = { openBatteryUsageNow() }
                            )
                        }

                        composable(CleanerRoutes.SLEEP_MODE) {
                            SleepModeScreen(
                                installedApps = installedApps,
                                hasUsageAccess = hasUsageAccess,
                                hindi = preferences.hindiEnabled,
                                loadAppIcon = { pkg -> viewModel.getAppIconBitmap(pkg) },
                                onBack = { navController.popBackStack() },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Info.")
                                    }
                                },
                                onOpenBatterySaver = { openBatterySaverNow() },
                                onOpenBatteryUsage = { openBatteryUsageNow() }
                            )
                        }

                        composable(CleanerRoutes.SMART_TIPS) {
                            SmartTipsScreen(
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                installedApps = installedApps,
                                recommendations = recommendations,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRunSmartScan = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onRecommendationClick = { rec ->
                                    when {
                                        rec.actionTarget == "request_storage_permission" -> requestFullStorageAccessNow()
                                        rec.actionTarget == "grant_folder" -> safFolderLauncher.launch(null)
                                        rec.actionTarget == "apps" -> navController.navigate(CleanerRoutes.APPS_OVERVIEW)
                                        rec.actionTarget == "messenger" -> navController.navigate(CleanerRoutes.MESSENGER)
                                        rec.actionTarget == "folder_explorer" -> navController.navigate(CleanerRoutes.FOLDER_EXPLORER)
                                        rec.actionTarget == "privacy_toolkit" -> navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT)
                                        rec.actionTarget == "similar" -> navController.navigate(CleanerRoutes.SIMILAR)
                                        rec.actionTarget == "clean" -> {
                                            navigateTopLevel(CleanerRoutes.CLEAN)
                                            triggerSmartScanWithPermissionCheck()
                                        }
                                        rec.actionTarget == "downloads" -> navController.navigate(CleanerRoutes.DOWNLOADS)
                                        rec.actionTarget == "duplicates" -> navController.navigate(CleanerRoutes.DUPLICATES)
                                        rec.actionTarget.startsWith("category:") -> navController.navigate(CleanerRoutes.LARGE_FILES)
                                    }
                                },
                                onOpenAppsOverview = {
                                    viewModel.refreshAppsUsageOverview()
                                    navController.navigate(CleanerRoutes.APPS_OVERVIEW)
                                },
                                onOpenDuplicates = { navController.navigate(CleanerRoutes.DUPLICATES) },
                                onOpenVideoCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenLargeFiles = { navController.navigate(CleanerRoutes.LARGE_FILES) },
                                onOpenClean = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                }
                            )
                        }

                        composable(CleanerRoutes.MEDIA_OVERVIEW) {
                            MediaOverviewScreen(
                                scanResult = scanResult,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRunSmartScan = {
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onOpenCategory = { cat -> navController.navigate(CleanerRoutes.categoryRoute(cat)) },
                                onOpenVideoCleaner = { navController.navigate(CleanerRoutes.VIDEO_CLEANER) },
                                onOpenSwipeReview = { navController.navigate(CleanerRoutes.SWIPE_REVIEW) },
                                onOpenCompressor = { navController.navigate(CleanerRoutes.COMPRESSOR) },
                                onOpenDuplicates = { navController.navigate(CleanerRoutes.DUPLICATES) },
                                onOpenSimilarMedia = { navController.navigate(CleanerRoutes.SIMILAR) }
                            )
                        }

                        composable(CleanerRoutes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                grantedFolders = grantedFolders,
                                storageSummary = storageSummary,
                                whitelistCount = whitelistRules.size,
                                trashItemCount = trashItems.size,
                                vaultItemCount = vaultItems.size,
                                hasFullStorageAccess = hasStorageAccess,
                                hasUsageAccess = hasUsageAccess,
                                hasNotificationPermission = notifPermissionGranted,
                                isBiometricAvailable = BiometricLockHelper.isDeviceSecurityAvailable(context),
                                onSelectTheme = { viewModel.setThemeMode(it) },
                                onToggleReducedTransparency = { viewModel.setReducedTransparency(it) },
                                onToggleReducedMotion = { viewModel.setReducedMotion(it) },
                                onTogglePerformanceMode = { viewModel.setPerformanceMode(it) },
                                onToggleHighContrast = { viewModel.setHighContrast(it) },
                                onToggleHindi = { viewModel.setHindiEnabled(it) },
                                onSelectLanguage = { viewModel.setAppLanguage(it) },
                                onToggleAlert85 = { viewModel.setAlert85Enabled(it) },
                                onToggleAlert95 = { viewModel.setAlert95Enabled(it) },
                                onToggleWeeklySummary = { viewModel.setWeeklySummaryEnabled(it) },
                                onToggleScheduledMonitor = { viewModel.setScheduledMonitorEnabled(it) },
                                onToggleDuplicateWatch = { viewModel.setDuplicateWatchEnabled(it) },
                                onRequestFullStorageAccess = { requestFullStorageAccessNow() },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onRequestNotificationPermission = {
                                    requestNotificationPermissionOrOpenSettings()
                                },
                                onCheckStorageAlertNow = {
                                    if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.checkStorageAlertNow()
                                    }
                                },
                                onSendTestNotification = {
                                    if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.sendTestNotification()
                                    }
                                },
                                onOpenWidgetStudio = { navController.navigate(CleanerRoutes.WIDGET_STUDIO) },
                                onToggleBiometricLock = { enable ->
                                    if (enable) {
                                        if (BiometricLockHelper.requiresLegacyCredentialFallback()) {
                                            val intent = BiometricLockHelper.createDeviceCredentialIntent(
                                                context = context,
                                                title = "Enable App Lock",
                                                subtitle = "Confirm your screen lock to protect AI Cleaner"
                                            )
                                            if (intent != null) {
                                                pendingBiometricEnable = true
                                                legacyAppCredentialLauncher.launch(intent)
                                            } else {
                                                viewModel.showBanner("No device screen lock configured.")
                                            }
                                        } else {
                                            BiometricLockHelper.authenticate(
                                                context = context,
                                                title = "Enable Biometric App Lock",
                                                subtitle = "Confirm your identity to protect AI Cleaner",
                                                onSuccess = {
                                                    isBiometricUnlocked = true
                                                    viewModel.setBiometricLockEnabled(true)
                                                    viewModel.showBanner("Biometric App Lock enabled.")
                                                },
                                                onError = { err -> viewModel.showBanner(err) }
                                            )
                                        }
                                    } else {
                                        viewModel.setBiometricLockEnabled(false)
                                    }
                                },
                                onToggleConfirmBeforeClean = { viewModel.setConfirmBeforeClean(it) },
                                onToggleSafeTrashVault = { viewModel.setUseSafeTrashVault(it) },
                                onSelectTrashRetentionDays = { viewModel.setTrashRetentionDays(it) },
                                onOpenPrivacyCenter = {
                                    viewModel.refreshKeystoreAliases()
                                    navController.navigate(CleanerRoutes.PRIVACY_CENTER)
                                },
                                onOpenSmartRules = { navController.navigate(CleanerRoutes.SMART_RULES) },
                                onOpenAutomationCenter = { navController.navigate(CleanerRoutes.AUTOMATION_CENTER) },
                                onOpenSecurityAudit = { navController.navigate(CleanerRoutes.SECURITY_AUDIT) },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onOpenTrashVault = { navController.navigate(CleanerRoutes.TRASH_VAULT) },
                                onOpenWhitelist = { navController.navigate(CleanerRoutes.WHITELIST) },
                                onOpenDeviceHealth = { navController.navigate(CleanerRoutes.DEVICE_HEALTH) },
                                onGrantFolder = { safFolderLauncher.launch(null) },
                                onRevokeFolder = { viewModel.revokeSafFolder(it) },
                                onStartEncryptedExport = { passphrase ->
                                    pendingBackupPassphrase = passphrase
                                    exportBackupLauncher.launch("ai_cleaner_backup.enc")
                                },
                                onStartEncryptedImport = { passphrase ->
                                    pendingBackupPassphrase = passphrase
                                    importBackupLauncher.launch(arrayOf("*/*"))
                                },
                                activeAiModelLabel = activeAiModelLabel,
                                offlineUpdateState = offlineUpdateState,
                                updateProgress = updateProgress,
                                onImportOfflineUpdate = {
                                    importOfflineUpdateLauncher.launch(
                                        arrayOf("application/octet-stream", "application/json", "text/plain", "*/*")
                                    )
                                },
                                onResetOfflineUpdates = { viewModel.resetOfflineUpdates() },
                                onOpenAbout = { navController.navigate(CleanerRoutes.ABOUT) },
                                onOpenCleaningHistory = { navController.navigate(CleanerRoutes.CLEANING_HISTORY) }
                            )
                        }

                        composable(CleanerRoutes.ABOUT) {
                            AboutScreen(
                                onBack = { navController.popBackStack() },
                                onOpenPrivacyCenter = {
                                    viewModel.refreshKeystoreAliases()
                                    navController.navigate(CleanerRoutes.PRIVACY_CENTER)
                                },
                                onOpenCleaningHistory = { navController.navigate(CleanerRoutes.CLEANING_HISTORY) }
                            )
                        }

                        composable(CleanerRoutes.DEMYSTIFY_OTHER) {
                            LaunchedEffect(scanResult.files) {
                                viewModel.refreshDemystifyOther()
                            }
                            DemystifyOtherScreen(
                                summary = demystifyOtherSummary,
                                isLoading = demystifyOtherLoading,
                                useSafeTrashVault = preferences.useSafeTrashVault,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefresh = { viewModel.refreshDemystifyOther() },
                                onRunSmartScan = {
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onProtectFile = { file ->
                                    viewModel.addWhitelistRule("FILE", file.name, "Protected Other File")
                                    viewModel.refreshDemystifyOther()
                                },
                                onCleanSelectedIds = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.VIDEO_CLEANER) {
                            VideoCleanerScreen(
                                allFiles = scanResult.files,
                                videoSimilarGroups = scanResult.videoSimilarGroups,
                                useSafeTrashVault = preferences.useSafeTrashVault,
                                onBack = { navController.popBackStack() },
                                onRunSmartScan = {
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onCleanSelectedIds = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.CLEANING_HISTORY) {
                            CleaningHistoryScreen(
                                cleanHistory = cleanHistory,
                                scanHistory = scanHistory,
                                totalBytesFreed = totalBytesFreed,
                                totalFilesRemoved = totalFilesRemoved,
                                onBack = { navController.popBackStack() },
                                onExportPdfReport = {
                                    exportPdfReportLauncher.launch("AI_Cleaner_Report_${System.currentTimeMillis()}.pdf")
                                },
                                onClearLocalHistory = { viewModel.clearLocalHistory() }
                            )
                        }

                        composable(CleanerRoutes.PRIVACY_CENTER) {
                            PrivacyCenterScreen(
                                preferences = preferences,
                                hasFullStorageAccess = hasStorageAccess,
                                hasUsageAccess = hasUsageAccess,
                                hasNotificationPermission = notifPermissionGranted,
                                isBiometricAvailable = BiometricLockHelper.isDeviceSecurityAvailable(context),
                                hasPrimaryPin = hasPrimaryPin,
                                hasDuressPin = hasDuressPin,
                                keystoreAliases = keystoreAliases,
                                playComplianceAudit = playComplianceAudit,
                                onBack = { navController.popBackStack() },
                                onManageStoragePermission = { requestFullStorageAccessNow() },
                                onManageUsagePermission = { requestUsageAccessNow() },
                                onManageNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notifPermissionGranted = true
                                    }
                                },
                                onOpenAppSystemSettings = {
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(context.packageName))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Info.")
                                    }
                                },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onToggleSafOnlyMode = { viewModel.setSafOnlyMode(it) },
                                onToggleFlagSecure = { viewModel.setFlagSecureEnabled(it) },
                                onSelectClipboardAutoClearSec = { viewModel.setClipboardAutoClearSec(it) },
                                onSelectAutoLockTimeoutSec = { viewModel.setAutoLockTimeoutSec(it) },
                                onSelectDeadManSwitchDays = { viewModel.setDeadManSwitchDays(it) },
                                onToggleIntruderLog = { viewModel.setIntruderLogEnabled(it) },
                                onExportJsonData = { exportPrivacyJsonLauncher.launch("ai_cleaner_data_export.json") },
                                onWipeAllAppData = { viewModel.wipeAllAppData() }
                            )
                        }

                        composable(CleanerRoutes.SMART_RULES) {
                            SmartRulesScreen(
                                rules = automationRules,
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                snapshots = storageSnapshots,
                                forecastReport = storageForecast,
                                automationRunning = automationRunning,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onSaveRule = { viewModel.saveAutomationRule(it) },
                                onToggleRule = { id, enabled -> viewModel.toggleAutomationRule(id, enabled) },
                                onDeleteRule = { viewModel.deleteAutomationRule(it) },
                                onRunEnabledNow = { viewModel.runAutomationRulesNow() },
                                onRunRuleToTrash = { preview -> viewModel.runSmartRuleToTrash(preview) }
                            )
                        }

                        composable(CleanerRoutes.SECURITY_AUDIT) {
                            SecurityAuditSanitizerScreen(
                                permissionChangeLogs = permissionChangeLogs,
                                highPrivilegeApps = highPrivilegeApps,
                                watcherBusy = watcherBusy,
                                scanResult = scanResult,
                                vaultItemCount = vaultItems.size,
                                integrityReport = integrityReport,
                                integrityBusy = integrityBusy,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefreshWatcher = { viewModel.refreshPermissionWatcher() },
                                onClearChangeLogs = { viewModel.clearPermissionChangeLogs() },
                                onOpenAppSettings = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Settings.")
                                    }
                                },
                                onVerifyFolderIntegrity = { folder -> viewModel.verifyFolderIntegrity(folder) },
                                onExportIntegrityCsv = { exportIntegrityCsvLauncher.launch("sha256_integrity_report.csv") },
                                onOpenPrivacyToolkit = { navController.navigate(CleanerRoutes.PRIVACY_TOOLKIT) },
                                onOpenPrivateVault = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onOpenAppsManager = { navController.navigate(CleanerRoutes.APPS) },
                                onOpenAndroidResetSettings = {
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_PRIVACY_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(
                                                Intent(Settings.ACTION_SETTINGS).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        } catch (_: Exception) {
                                            viewModel.showBanner("Open Android Settings → System → Reset options.")
                                        }
                                    }
                                },
                                onExportSanitizerChecklist = { exportSanitizerChecklistLauncher.launch("device_sanitizer_checklist.txt") }
                            )
                        }

                        composable(CleanerRoutes.PRIVACY_TOOLKIT) {
                            PrivacyToolkitScreen(
                                sensitiveDocs = scanResult.sensitiveDocCandidates,
                                allFiles = scanResult.files,
                                exifSummaries = exifSummaries,
                                offlineMapState = offlineMapState,
                                vcfAnalysis = vcfAnalysis,
                                icsAnalysis = icsAnalysis,
                                shreddingBusy = shreddingBusy,
                                flagSecureEnabled = preferences.flagSecureEnabled,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onProtectDocRule = { file ->
                                    viewModel.addWhitelistRule("FILE", file.name, "Protected ID/Doc")
                                },
                                onMoveDocToPrivateVault = { file ->
                                    viewModel.lockScannedFileToPrivateVault(file, shredOriginal = false)
                                },
                                onCleanOtpOrReceipts = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                },
                                onInspectJpegExif = { photos -> viewModel.inspectExifForPhotos(photos) },
                                onScrubExif = { file, overwrite -> viewModel.scrubExifForFile(file, overwrite) },
                                onImportOfflineMapArchive = { importOfflineMapLauncher.launch(arrayOf("*/*")) },
                                onShredFiles = { ids -> viewModel.shredFilesSecurely(ids) },
                                onImportVcf = { importVcfLauncher.launch(arrayOf("text/x-vcard", "text/vcard", "*/*")) },
                                onExportCleanedVcf = { exportVcfLauncher.launch("cleaned_contacts.vcf") },
                                onImportIcs = { importIcsLauncher.launch(arrayOf("text/calendar", "*/*")) },
                                onExportCleanedIcs = { exportIcsLauncher.launch("cleaned_calendar.ics") }
                            )
                        }

                        composable(CleanerRoutes.FILE_AGING) {
                            StorageAgingScreen(
                                allFiles = scanResult.files,
                                selectedIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onStartScan = {
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                    triggerSmartScanWithPermissionCheck()
                                },
                                onToggleFile = { viewModel.toggleFileSelection(it) },
                                onSelectForgottenIds = { ids -> viewModel.selectSpecificIds(ids) },
                                onCleanSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.PRIVATE_VAULT) {
                            PrivateVaultScreen(
                                vaultItems = vaultItems,
                                decryptedNotes = decryptedVaultNotes,
                                decryptedTotps = decryptedVaultTotps,
                                intruderLogs = intruderLogs,
                                isUnlocked = vaultUnlocked,
                                isDecoySession = vaultIsDecoy,
                                hasPrimaryPin = hasPrimaryPin,
                                hasDuressPin = hasDuressPin,
                                flagSecureEnabled = preferences.flagSecureEnabled,
                                clipboardAutoClearSec = preferences.clipboardAutoClearSec,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onUnlockViaBiometric = { viewModel.unlockVaultViaBiometric() },
                                onAuthenticatePin = { pin -> viewModel.authenticateVaultPin(pin) },
                                onGetLockoutRemainingSec = { viewModel.getVaultPinLockoutRemainingSec() },
                                onLockNow = { viewModel.lockVaultNow() },
                                onSetPrimaryPin = { currentPin, newPin -> viewModel.setPrimaryVaultPin(currentPin, newPin) },
                                onSetDuressPin = { currentPrimaryPin, pin -> viewModel.setDuressVaultPin(currentPrimaryPin, pin) },
                                onClearDuressPin = { currentPrimaryPin -> viewModel.clearDuressVaultPin(currentPrimaryPin) },
                                onAddMediaToVault = { isDecoy ->
                                    pendingVaultIsDecoy = isDecoy
                                    vaultPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onAddDocumentToVault = { isDecoy ->
                                    pendingVaultIsDecoy = isDecoy
                                    vaultDocumentPickerLauncher.launch(arrayOf("*/*"))
                                },
                                onLoadPreview = { item -> viewModel.loadVaultPreviewBitmap(item) },
                                onRestoreItem = { item -> viewModel.restoreVaultItem(item) },
                                onShredItem = { item -> viewModel.shredVaultItem(item) },
                                onSaveNote = { title, body, isDecoy -> viewModel.saveVaultNote(title, body, isDecoy) },
                                onDeleteNote = { id -> viewModel.deleteVaultNote(id) },
                                onSaveTotp = { issuer, acct, secret, isDecoy -> viewModel.saveVaultTotp(issuer, acct, secret, isDecoy) },
                                onSaveTotpUri = { uri, isDecoy -> viewModel.saveVaultTotpUri(uri, isDecoy) },
                                onDeleteTotp = { id -> viewModel.deleteVaultTotp(id) },
                                onCopySensitive = { label, value -> viewModel.copySensitiveToClipboard(label, value) },
                                onClearIntruderLogs = { viewModel.clearIntruderLogs() }
                            )
                        }

                        composable(CleanerRoutes.APP_PRIVACY_AUDIT) {
                            AppPrivacyAuditScreen(
                                auditList = permissionAudit,
                                isLoading = permissionAuditLoading,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefresh = { viewModel.loadPermissionAudit() },
                                onOpenAppPermissions = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open Android App Permissions.")
                                    }
                                }
                            )
                        }

                        composable(CleanerRoutes.SEARCH) {
                            SearchScreen(
                                scannedFiles = scanResult.files,
                                installedApps = installedApps,
                                selectedFileIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleFile = { viewModel.toggleFileSelection(it) },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(viewModel.appManager.createAppInfoIntent(pkg))
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Could not open App Info.")
                                    }
                                }
                            )
                        }

                        composable(CleanerRoutes.DUPLICATES) {
                            DuplicateFinderScreen(
                                duplicateGroups = scanResult.duplicateGroups,
                                similarGroups = scanResult.similarMediaGroups,
                                selectedFileIds = selectedFileIds,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onSelectAllExceptOriginal = { viewModel.selectAllDuplicatesExceptOriginal() },
                                onSelectSpecificIds = { ids -> viewModel.selectSpecificIds(ids) },
                                onDeleteSelected = { ids, groups ->
                                    viewModel.cleanSelectedFiles(specificIds = ids, duplicateGroupsReviewed = groups)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                },
                                onGrantFolder = {
                                    if (!hasStorageAccess) requestFullStorageAccessNow()
                                    else safFolderLauncher.launch(null)
                                },
                                onPickPhotos = { launchPhotoPicker() }
                            )
                        }

                        composable(CleanerRoutes.SIMILAR) {
                            SimilarMediaScreen(
                                similarGroups = scanResult.similarMediaGroups,
                                videoSimilarGroups = scanResult.videoSimilarGroups,
                                blurryFiles = scanResult.blurryFiles,
                                darkOrOverexposedFiles = scanResult.darkOrOverexposedFiles,
                                screenshots = scanResult.files.filter { it.isScreenshot },
                                onBack = { navController.popBackStack() },
                                onPickPhotos = { launchPhotoPicker() },
                                onOpenSwipeReview = { navController.navigate(CleanerRoutes.SWIPE_REVIEW) },
                                onCleanExtraVideoCopies = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.DOWNLOADS) {
                            DownloadsCleanerScreen(
                                allFiles = scanResult.files,
                                selectedIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onSelectObsoleteApks = { ids -> viewModel.selectSpecificIds(ids) },
                                onDeleteSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                },
                                onGrantFolder = {
                                    if (!hasStorageAccess) requestFullStorageAccessNow()
                                    else safFolderLauncher.launch(null)
                                }
                            )
                        }

                        composable(CleanerRoutes.MESSENGER) {
                            MessengerCleanerScreen(
                                messengerFiles = scanResult.messengerFiles,
                                selectedIds = selectedFileIds,
                                useSafeTrashVault = preferences.useSafeTrashVault,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onSelectSentMedia = { ids -> viewModel.selectSpecificIds(ids) },
                                onDeleteSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                },
                                onGrantStorageOrScan = {
                                    if (!hasStorageAccess) requestFullStorageAccessNow()
                                    else {
                                        navController.popBackStack()
                                        navigateTopLevel(CleanerRoutes.CLEAN)
                                        viewModel.startSmartScan()
                                    }
                                },
                                isCompressing = compressionRunning,
                                compressionProgressLabel = batchCompressionLabel,
                                onCompressPhotosInPlace = { ids -> viewModel.compressMessengerPhotosInPlace(ids) }
                            )
                        }

                        composable(CleanerRoutes.COMPRESSOR) {
                            MediaCompressorScreen(
                                scannedFiles = scanResult.files,
                                isRunning = compressionRunning,
                                batchProgressLabel = batchCompressionLabel,
                                videoTranscodeProgress = videoTranscodeProgress,
                                lastResult = lastCompressionResult,
                                lastBatchResult = lastBatchCompressionResult,
                                hasAv1Encoder = viewModel.hasAv1Encoder,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onPickMedia = { launchPhotoPicker() },
                                onCompressPhoto = { file, quality, scale, format, replaceTrash ->
                                    viewModel.compressPhotoFile(file, quality, scale, format, replaceTrash)
                                },
                                onCompressPhotoBatch = { files, quality, scale, format, replaceTrash ->
                                    viewModel.compressPhotoBatch(files, quality, scale, format, replaceTrash)
                                },
                                onTranscodeVideo = { file, preset, stripAudio, replaceTrash ->
                                    viewModel.transcodeVideoFile(file, preset, stripAudio, replaceTrash)
                                },
                                onCancelVideoTranscode = { viewModel.cancelVideoTranscode() },
                                onRemuxCleanVideo = { file, stripAudio, replaceTrash ->
                                    viewModel.remuxCleanVideoFile(file, stripAudio, replaceTrash)
                                },
                                onClearResult = { viewModel.clearCompressionResult() }
                            )
                        }

                        composable(CleanerRoutes.TRASH_VAULT) {
                            TrashVaultScreen(
                                trashItems = trashItems,
                                messengerFiles = scanResult.messengerFiles,
                                selectedFileIds = selectedFileIds,
                                retentionDays = preferences.trashRetentionDays,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRestoreItem = { viewModel.restoreTrashItem(it) },
                                onDeleteItemPermanently = { viewModel.permanentlyDeleteTrashItem(it) },
                                onEmptyTrash = { viewModel.emptyTrashVault() },
                                onToggleMessengerFile = { viewModel.toggleFileSelection(it) },
                                onCleanMessengerIds = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.SWIPE_REVIEW) {
                            SwipeReviewScreen(
                                allFiles = scanResult.files,
                                hindi = preferences.hindiEnabled,
                                aiModelReady = aiModelReady,
                                hasVaultPinConfigured = hasPrimaryPin,
                                savedSession = swipeSession,
                                onSaveSession = { viewModel.saveSwipeSession(it) },
                                onClearSession = { viewModel.clearSwipeSession() },
                                onMoveToPrivateVault = { photo -> viewModel.moveSwipePhotoToPrivateVault(photo) },
                                onOpenPrivateVaultSetup = { navController.navigate(CleanerRoutes.PRIVATE_VAULT) },
                                onClassifyPhoto = { photo -> viewModel.classifyPhotoOnDemand(photo) },
                                onPickPhotos = { launchPhotoPicker() },
                                onBack = { navController.popBackStack() },
                                onCommitTrashQueue = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.FOLDER_EXPLORER) {
                            FolderExplorerScreen(
                                folderSummaries = scanResult.folderSummaries,
                                storageSnapshots = storageSnapshots,
                                emptyFolders = scanResult.emptyFolders,
                                residualFolders = scanResult.residualFolders,
                                thumbnailBloatFiles = scanResult.thumbnailBloatFiles,
                                zeroByteFiles = scanResult.zeroByteFiles,
                                corruptedFiles = scanResult.corruptedMediaFiles,
                                hasUsageAccess = hasUsageAccess,
                                storageUsedBytes = storageSummary.usedBytes,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onOpenDemystifyOther = { navController.navigate(CleanerRoutes.DEMYSTIFY_OTHER) },
                                onRequestUsageAccess = { requestUsageAccessNow() },
                                onCleanEmptyFolders = { viewModel.cleanEmptyFolders() },
                                onCleanResidualFolder = { folder -> viewModel.cleanResidualFolder(folder) },
                                onCleanThumbnailsAndZeroByte = { viewModel.cleanThumbnailsAndZeroByte() },
                                onCleanCorruptedFiles = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.WHITELIST) {
                            WhitelistScreen(
                                rules = whitelistRules,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onAddRule = { type, pattern, label -> viewModel.addWhitelistRule(type, pattern, label) },
                                onRemoveRule = { viewModel.removeWhitelistRule(it) }
                            )
                        }

                        composable(CleanerRoutes.DEVICE_HEALTH) {
                            DeviceHealthScreen(
                                report = deviceHealth,
                                benchmarkProgress = benchmarkProgress,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefresh = { viewModel.refreshDeviceHealth(forceLogSample = false) },
                                onRunBenchmark = { viewModel.runStorageBenchmark() },
                                onCancelBenchmark = { viewModel.cancelStorageBenchmark() },
                                onOpenHardwareLab = { navController.navigate(CleanerRoutes.HARDWARE_LAB) },
                                onOpenDeveloperSettings = {
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Open Android Settings → System → Developer options.")
                                    }
                                }
                            )
                        }

                        composable(CleanerRoutes.MEMORY_INSPECTOR) {
                            MemoryInspectorScreen(
                                deviceHealth = deviceHealth,
                                installedApps = installedApps,
                                usageOverview = appsUsageOverview,
                                hasUsageAccess = hasUsageAccess,
                                memoryTrimResult = memoryTrimResult,
                                memoryTrimBusy = memoryTrimBusy,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefresh = {
                                    viewModel.refreshDeviceHealth(forceLogSample = false)
                                    viewModel.refreshAppsUsageOverview()
                                },
                                onTrimBackgroundMemory = { viewModel.trimBackgroundMemoryProcesses() },
                                onOpenUsageAccessSettings = { requestUsageAccessNow() },
                                onOpenAppInfo = { pkg ->
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = android.net.Uri.parse("package:$pkg")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    } catch (_: Exception) {
                                        viewModel.showBanner("Open Android Settings → Apps to force stop this app.")
                                    }
                                }
                            )
                        }

                        composable(CleanerRoutes.CHARGING_STUDIO) {
                            ChargingAnimationScreen(
                                report = deviceHealth,
                                preferences = preferences,
                                animStyle = preferences.chargingAnimStyle,
                                batteryHistory = batteryTelemetryHistory,
                                chargingSessions = chargingSessions,
                                usageOverview = appsUsageOverview,
                                hasUsageAccess = hasUsageAccess,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onRefreshLive = { viewModel.refreshDeviceHealth(forceLogSample = false) },
                                onSelectAnimStyle = { viewModel.setChargingAnimStyle(it) },
                                onToggleBattery80LimitAlert = { viewModel.setBatteryChargeTargetReminderEnabled(it) },
                                onSelectChargeTargetPercent = { viewModel.setBatteryChargeTargetPercent(it) },
                                onToggleLowAlert = { viewModel.setBatteryLowAlertEnabled(it) },
                                onSelectLowThresholdPercent = { viewModel.setBatteryLowThresholdPercent(it) },
                                onToggleHighTempAlert = { viewModel.setBatteryHighTempAlertEnabled(it) },
                                onSetHighTempThresholdC = { viewModel.setBatteryHighTempThresholdC(it) },
                                onToggleTempRecoveryAlert = { viewModel.setBatteryTempRecoveryAlertEnabled(it) },
                                onToggleUnusualDrainAlert = { viewModel.setBatteryUnusualDrainAlertEnabled(it) },
                                onToggleSlowChargingAlert = { viewModel.setBatterySlowChargingAlertEnabled(it) },
                                onSelectRetentionDays = { viewModel.setBatteryHistoryRetentionDays(it) },
                                onOpenUsageAccessSettings = { requestUsageAccessNow() },
                                onLogSampleNow = { viewModel.refreshDeviceHealth(forceLogSample = true) },
                                onClearHistory = { viewModel.clearBatteryTelemetryHistory() }
                            )
                        }

                        composable(CleanerRoutes.HARDWARE_LAB) {
                            HardwareLabScreen(
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(CleanerRoutes.CLUTTER_HUB) {
                            SmartClutterHubScreen(
                                allFiles = scanResult.files,
                                selectedIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onSelectBatchIds = { ids -> viewModel.selectSpecificIds(ids) },
                                onDeleteSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(CleanerRoutes.THREAT_LAB) {
                            LinkAndPayloadLabScreen(
                                sharedLinkInitial = pendingSharedLink,
                                apkSignatureReports = apkSignatureReports,
                                signaturesBusy = signaturesBusy,
                                payloadFindings = payloadFindings,
                                payloadsBusy = payloadsBusy,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onCopyText = { label, value -> viewModel.copySensitiveToClipboard(label, value) },
                                onRunSignatureVerify = { viewModel.runApkSignatureVerification() },
                                onRunPayloadScan = { viewModel.runHiddenPayloadScan() },
                                onClearSharedLink = { viewModel.clearPendingSharedLink() }
                            )
                        }

                        composable(CleanerRoutes.AUTOMATION_CENTER) {
                            AutomationCenterScreen(
                                rules = automationRules,
                                storageSummary = storageSummary,
                                scanResult = scanResult,
                                snapshots = storageSnapshots,
                                forecastReport = storageForecast,
                                automationRunning = automationRunning,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onCreateRule = { viewModel.saveAutomationRule(it) },
                                onToggleRule = { id, enabled -> viewModel.toggleAutomationRule(id, enabled) },
                                onDeleteRule = { id -> viewModel.deleteAutomationRule(id) },
                                onRunEnabledNow = { viewModel.runAutomationRulesNow() },
                                onRunRuleToTrash = { preview -> viewModel.runSmartRuleToTrash(preview) }
                            )
                        }

                        composable(CleanerRoutes.LARGE_FILES) {
                            CategoryDetailScreen(
                                title = "Large Files (> 20 MB)",
                                category = null,
                                largeFilesOnly = true,
                                allFiles = scanResult.files,
                                selectedIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onDeleteSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }

                        composable(
                            route = CleanerRoutes.CATEGORY_DETAIL,
                            arguments = listOf(navArgument("catName") { type = NavType.StringType })
                        ) { entry ->
                            val catName = entry.arguments?.getString("catName") ?: FileCategory.OTHER.name
                            val category = FileCategory.entries.find { it.name == catName } ?: FileCategory.OTHER
                            CategoryDetailScreen(
                                title = if (preferences.hindiEnabled) category.labelHi else category.labelEn,
                                category = category,
                                largeFilesOnly = false,
                                allFiles = scanResult.files,
                                selectedIds = selectedFileIds,
                                hindi = preferences.hindiEnabled,
                                onBack = { navController.popBackStack() },
                                onToggleSelect = { viewModel.toggleFileSelection(it) },
                                onDeleteSelected = { ids ->
                                    viewModel.cleanSelectedFiles(specificIds = ids)
                                    navController.popBackStack()
                                    navigateTopLevel(CleanerRoutes.CLEAN)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showStoragePermissionDialog) {
        val supportsAllFiles = PermissionHelper.supportsAllFilesAccess()
        GlassDialog(
            onDismissRequest = { showStoragePermissionDialog = false },
            title = "All Files Access Disclosure",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI Cleaner requests All Files Access (MANAGE_EXTERNAL_STORAGE) to scan shared device storage locally for junk files, exact duplicates, obsolete APKs, empty folders, and uninstalled app leftovers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "• 100% Offline: Zero INTERNET permission — your files and metadata never leave your phone.\n" +
                            "• Review Before Deleting: Personal media is never auto-deleted, and Safe Trash Vault keeps removed files recoverable.\n" +
                            "• Optional SAF Fallback: Prefer folder-only access? Choose 'Use SAF Folder' below or enable SAF-Only Mode anytime in Privacy Center.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
        ) {
            GlassDialogAction(
                text = "Use SAF Folder",
                onClick = {
                    showStoragePermissionDialog = false
                    safFolderLauncher.launch(null)
                },
                testTagName = "disclosure_saf_fallback_btn"
            )
            GlassDialogAction(
                text = if (supportsAllFiles) "Allow All Files" else "Select Folder",
                variant = GlassDialogActionVariant.SOLID,
                onClick = {
                    showStoragePermissionDialog = false
                    viewModel.acceptStorageDisclosure()
                    if (supportsAllFiles) {
                        openAllFilesAccessSettingsNow()
                    } else {
                        safFolderLauncher.launch(null)
                    }
                },
                testTagName = "disclosure_allow_all_files_btn"
            )
        }
    }

    val expiredDays = deadManSwitchPendingDays
    if (expiredDays != null) {
        var confirmPinInput by remember(expiredDays) { mutableStateOf("") }
        var confirmPinError by remember(expiredDays) { mutableStateOf<String?>(null) }
        var checkingPin by remember(expiredDays) { mutableStateOf(false) }

        GlassDialog(
            onDismissRequest = { /* Require explicit user confirmation or PIN reset */ },
            title = "Dead Man's Switch Triggered",
            iconTint = palette.danger,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your Private Vault has been inactive for at least $expiredDays day(s). To protect against accidental loss from travel or clock changes, confirm below before wiping vault files, notes, and 2FA codes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    if (hasPrimaryPin) {
                        GlassInput(
                            value = confirmPinInput,
                            onValueChange = {
                                if (it.length <= 12 && it.all(Char::isDigit)) {
                                    confirmPinInput = it
                                    confirmPinError = null
                                }
                            },
                            placeholder = "Enter Primary PIN to keep vault",
                            errorMessage = confirmPinError,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            testTagName = "deadman_pin_input"
                        )
                    } else if (confirmPinError != null) {
                        Text(
                            text = confirmPinError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.danger
                        )
                    }
                }
            }
        ) {
            GlassDialogAction(
                text = "Wipe Vault Now",
                variant = GlassDialogActionVariant.DESTRUCTIVE,
                enabled = !checkingPin,
                onClick = { viewModel.confirmDeadManSwitchWipe() },
                testTagName = "deadman_confirm_wipe_btn"
            )
            GlassDialogAction(
                text = if (hasPrimaryPin) "Verify & Keep" else "Keep Vault",
                variant = GlassDialogActionVariant.SOLID,
                enabled = !checkingPin,
                onClick = {
                    checkingPin = true
                    navCoroutineScope.launch {
                        val ok = viewModel.resetDeadManSwitchWithPin(confirmPinInput)
                        checkingPin = false
                        if (!ok) {
                            confirmPinError = "Incorrect Primary PIN."
                        }
                    }
                },
                testTagName = "deadman_reset_btn"
            )
        }
    }

    // Proactive Home-launch offline notification permission prompt (Android 13+, shown once cleanly)
    val shouldShowHomeNotifPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        currentRoute == CleanerRoutes.HOME &&
        preferences.onboardingCompleted &&
        !preferences.notificationPromptShown &&
        !notifPermissionGranted &&
        !showStoragePermissionDialog &&
        expiredDays == null

    if (shouldShowHomeNotifPrompt) {
        GlassDialog(
            onDismissRequest = { viewModel.markNotificationPromptShown() },
            title = if (preferences.hindiEnabled) "ऑफ़लाइन अलर्ट चालू करें" else "Enable Offline Alerts",
            description = if (preferences.hindiEnabled) {
                "स्टोरेज 85%/95% चेतावनी, 80% चार्ज लक्ष्य, बैटरी तापमान और लो-बैटरी अलर्ट के लिए सूचना अनुमति दें। 100% ऑफ़लाइन और बिना इंटरनेट के।"
            } else {
                "Allow notifications for local storage threshold alerts (85% / 95%), battery charge-target reminders (80%), thermal safety warnings, and low-battery alerts. 100% offline with zero internet access."
            },
            icon = Icons.Rounded.NotificationsActive,
            iconTint = palette.primary
        ) {
            GlassDialogAction(
                text = if (preferences.hindiEnabled) "अभी नहीं" else "Not now",
                onClick = { viewModel.markNotificationPromptShown() },
                testTagName = "home_notif_prompt_dismiss_btn"
            )
            GlassDialogAction(
                text = if (preferences.hindiEnabled) "अनुमति दें" else "Enable notifications",
                variant = GlassDialogActionVariant.SOLID,
                onClick = {
                    viewModel.markNotificationPromptShown()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                testTagName = "home_notif_prompt_allow_btn"
            )
        }
    }
}

@Composable
private fun BiometricLockGate(onUnlockClick: () -> Unit) {
    val palette = LocalGlassPalette.current
    LiquidGlassBackground {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().padding(24.dp)
        ) {
            LiquidGlassCard(cornerRadius = 28.dp, elevated = true) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AICore(state = AiCoreState.IDLE, size = 124.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("AI Cleaner Locked", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Verify your identity to access your local storage dashboard.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    Spacer(modifier = Modifier.height(20.dp))
                    GlassCTA(
                        text = "Unlock with Biometrics",
                        icon = Icons.Rounded.Fingerprint,
                        onClick = onUnlockClick,
                        testTagName = "biometric_unlock_btn"
                    )
                }
            }
        }
    }
}
