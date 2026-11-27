package com.example.ui.clean

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiCoreState
import com.example.domain.model.CleanProgressState
import com.example.domain.model.CleanResultSummary
import com.example.domain.model.CleaningProfile
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanMode
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.ScannedFile
import com.example.domain.model.ScannerConfig
import com.example.scanner.FileClassifier
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassScanPanel
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.StickyCleanBottomBar
import com.example.ui.storage.ScannedFileRowCard
import com.example.ui.theme.EditorialMonoFamily
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class CleanChecklistGroup(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val files: List<ScannedFile>,
    val onOpenDetail: () -> Unit
)

/**
 * CCleaner & SD Maid SE-Inspired Clean Screen:
 * - Clean TopAppBar with Rescan button
 * - Compact scan control card (Quick vs Deep scan, honest progress, zero decorative orbs)
 * - Expandable checklist categories with direct checkboxes & inline file inspection
 * - Truthful Guided App Cache row (explicitly opens Android App Settings)
 * - Sticky bottom bar ("Clean selected • X MB") with reversible Trash vs Permanent Delete confirmation
 */
@Composable
fun CleanScreen(
    storageSummary: DeviceStorageSummary,
    installedApps: List<InstalledAppInfo>,
    aiCoreState: AiCoreState,
    scanProgress: ScanProgressState,
    scanResult: ScanResultSummary,
    cleanProgress: CleanProgressState,
    lastCleanResult: CleanResultSummary?,
    selectedFileIds: Set<String>,
    trashItemCount: Int,
    trashTotalBytes: Long,
    vaultItemCount: Int,
    totalAppCacheBytes: Long,
    useSafeTrashVault: Boolean,
    confirmBeforeClean: Boolean,
    hindi: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onApplyProfile: (CleaningProfile) -> Unit,
    onToggleFile: (String) -> Unit,
    onToggleCategoryFiles: (Set<String>, Boolean) -> Unit = { ids, _ -> ids.forEach(onToggleFile) },
    onClearSelection: () -> Unit = {},
    onSelectSafeOnly: () -> Unit,
    onCleanSelected: () -> Unit,
    onCleanEmptyFolders: () -> Unit,
    onStopCleaning: () -> Unit,
    onDismissCleanComplete: () -> Unit,
    onOpenOneTapAppCache: () -> Unit,
    onOpenMessenger: () -> Unit,
    onOpenCompressor: () -> Unit,
    onOpenSwipeReview: () -> Unit,
    onOpenTrashVault: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenPrivacyToolkit: () -> Unit,
    onOpenAppPrivacyAudit: () -> Unit,
    onOpenFolderExplorer: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenSimilarMedia: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onGrantFolder: () -> Unit,
    onPickPhotos: () -> Unit,
    selectedScanMode: ScanMode = ScanMode.NORMAL,
    onSelectScanMode: (ScanMode) -> Unit = {},
    onOpenAutomationCenter: () -> Unit = {},
    onExportCleanupReportPdf: () -> Unit = {},
    onOpenVideoCleaner: () -> Unit = {},
    aiModelReady: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var activeRiskFilter by remember { mutableStateOf(RiskLevel.SAFE_TO_CLEAN) }
    var filterAiTaggedOnly by remember { mutableStateOf(false) }
    var showCleanConfirmDialog by remember { mutableStateOf(false) }
    var showAdvancedDetails by remember { mutableStateOf(false) }
    var showAllFilesSection by remember { mutableStateOf(false) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    val selectedFiles = remember(scanResult.files, selectedFileIds) {
        scanResult.files.filter { it.id in selectedFileIds }
    }
    val selectedTotalBytes = remember(selectedFiles) { selectedFiles.sumOf { it.sizeBytes } }

    val safeJunkFiles = remember(scanResult.safeFiles) {
        scanResult.safeFiles.filter { it.canDeleteDirectly }
    }
    val duplicateExtraFiles = remember(scanResult.duplicateGroups) {
        scanResult.duplicateGroups.flatMap { group ->
            val keepId = group.reliableOriginalId ?: group.files.firstOrNull()?.id
            group.files.filter { it.id != keepId && it.canDeleteDirectly }
        }
    }
    val apkFiles = remember(scanResult.files) {
        scanResult.files.filter { it.extension.equals("apk", ignoreCase = true) && it.canDeleteDirectly }
    }
    val largeFiles = remember(scanResult.files) {
        scanResult.files
            .filter { it.sizeBytes >= FileClassifier.LARGE_FILE_THRESHOLD_BYTES && it.canDeleteDirectly }
            .sortedByDescending { it.sizeBytes }
    }
    val downloadsFiles = remember(scanResult.files) {
        scanResult.files.filter { it.category == FileCategory.DOWNLOADS && it.canDeleteDirectly }
    }
    val emptyFoldersCount = scanResult.emptyFolders.size
    val videoFilesCount = remember(scanResult.files) { scanResult.files.count { it.category == FileCategory.VIDEOS } }
    val videoBytes = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.VIDEOS }.sumOf { it.sizeBytes } }
    val aiTaggedCount = remember(scanResult.files) { scanResult.files.count { !it.aiLabel.isNullOrBlank() } }

    val checklistGroups = remember(
        safeJunkFiles, duplicateExtraFiles, apkFiles, largeFiles, downloadsFiles, palette
    ) {
        listOf(
            CleanChecklistGroup(
                id = "safe_junk",
                title = "Temporary & residual junk",
                subtitle = "Safe clutter, logs & thumbnail caches",
                icon = Icons.Outlined.DeleteSweep,
                tint = palette.success,
                files = safeJunkFiles,
                onOpenDetail = onOpenFolderExplorer
            ),
            CleanChecklistGroup(
                id = "duplicates",
                title = "Duplicate copies",
                subtitle = "Exact byte-verified copies (originals kept safe)",
                icon = Icons.Outlined.FileCopy,
                tint = palette.primary,
                files = duplicateExtraFiles,
                onOpenDetail = onOpenDuplicates
            ),
            CleanChecklistGroup(
                id = "apks",
                title = "Leftover APK installers",
                subtitle = "Android installer packages in accessible storage",
                icon = Icons.Outlined.Android,
                tint = palette.warning,
                files = apkFiles,
                onOpenDetail = onOpenDownloads
            ),
            CleanChecklistGroup(
                id = "large_files",
                title = "Large files (≥ 20 MB)",
                subtitle = "Review largest videos and archives before removing",
                icon = Icons.Outlined.Storage,
                tint = palette.warning,
                files = largeFiles,
                onOpenDetail = onOpenLargeFiles
            ),
            CleanChecklistGroup(
                id = "downloads",
                title = "Downloads",
                subtitle = "Files inside your Downloads folder",
                icon = Icons.Outlined.Download,
                tint = palette.primary,
                files = downloadsFiles,
                onOpenDetail = onOpenDownloads
            )
        )
    }

    val showStickyBar = scanResult.hasCompletedScan && !scanProgress.isScanning && !cleanProgress.isCleaning && lastCleanResult == null

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Clean", "क्लीन", hindi),
            subtitle = "${storageSummary.usedPercent}% used • ${FormatUtils.formatBytes(storageSummary.freeBytes)} free",
            actions = {
                if (!scanProgress.isScanning && !cleanProgress.isCleaning) {
                    IconButton(
                        onClick = onStartScan,
                        modifier = Modifier.testTag("clean_rescan_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan storage",
                            tint = palette.primary
                        )
                    }
                }
            }
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Compact Scan Control & Status Card (Zero Sci-Fi Orbs)
                item {
                    val activeConfig = remember(selectedScanMode) { ScannerConfig.forMode(selectedScanMode) }
                    NativeGroupedSection {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // CCleaner 3-Step Workflow Stepper: 1. Analyze -> 2. Review -> 3. Finish
                            val currentStep = when {
                                lastCleanResult != null -> 3
                                cleanProgress.isCleaning -> 3
                                scanResult.hasCompletedScan && !scanProgress.isScanning -> 2
                                else -> 1
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("clean_workflow_stepper")
                            ) {
                                CleanWorkflowStepChip(
                                    stepNumber = 1,
                                    label = FormatUtils.bilingual("Analyze", "जाँचें", hindi),
                                    active = currentStep == 1,
                                    completed = currentStep > 1,
                                    modifier = Modifier.weight(1f)
                                )
                                CleanWorkflowStepChip(
                                    stepNumber = 2,
                                    label = FormatUtils.bilingual("Review", "समीक्षा", hindi),
                                    active = currentStep == 2,
                                    completed = currentStep > 2,
                                    modifier = Modifier.weight(1f)
                                )
                                CleanWorkflowStepChip(
                                    stepNumber = 3,
                                    label = FormatUtils.bilingual("Finish", "पूरा", hindi),
                                    active = currentStep == 3,
                                    completed = lastCleanResult != null,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                ) {
                                    Text(
                                        text = when {
                                            scanProgress.isScanning -> FormatUtils.bilingual("Analyzing storage…", "फ़ाइलें जाँची जा रही हैं…", hindi)
                                            cleanProgress.isCleaning -> FormatUtils.bilingual("Finishing cleanup…", "चुनी गई फ़ाइलें साफ़ हो रही हैं…", hindi)
                                            lastCleanResult != null -> FormatUtils.bilingual("Cleaning complete", "क्लीनिंग पूरी हुई", hindi)
                                            scanResult.hasCompletedScan && scanResult.potentiallyRecoverableBytes == 0L -> FormatUtils.bilingual("All clear — 0 B clutter", "स्टोरेज बिल्कुल साफ़ है", hindi)
                                            scanResult.hasCompletedScan -> "${FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes)} ${FormatUtils.bilingual("reclaimable", "समीक्षा योग्य", hindi)}"
                                            else -> FormatUtils.bilingual("Ready to analyze", "स्कैन के लिए तैयार", hindi)
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = palette.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = when {
                                            scanProgress.isScanning -> "${scanProgress.filesChecked} accessible files checked locally"
                                            cleanProgress.isCleaning -> "${cleanProgress.processedCount} of ${cleanProgress.totalToClean} processed • ${FormatUtils.formatBytes(cleanProgress.freedBytesSoFar)}"
                                            lastCleanResult != null -> "Verified locally • ${lastCleanResult.filesRemoved} item(s) processed"
                                            scanResult.hasCompletedScan -> "${scanResult.files.size} files indexed • ${if (useSafeTrashVault) "Safe Trash on" else "Direct delete"}"
                                            else -> "Scans shared media, Downloads & selected folders offline."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Clean Quick vs Deep Scan Toggle
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.glassElevated)
                                    .padding(3.dp)
                            ) {
                                ScanMode.entries.forEach { mode ->
                                    val isSelected = selectedScanMode == mode
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) palette.glassSurface else Color.Transparent)
                                            .border(
                                                width = if (isSelected) 1.dp else 0.dp,
                                                color = if (isSelected) palette.glassBorder else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = !scanProgress.isScanning && !cleanProgress.isCleaning) {
                                                onSelectScanMode(mode)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 8.dp)
                                            .testTag("scan_mode_${mode.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = if (mode == ScanMode.DEEP) Icons.Rounded.Security else Icons.Rounded.Bolt,
                                            contentDescription = mode.labelEn,
                                            tint = if (isSelected) palette.primary else palette.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (hindi) mode.labelHi else mode.labelEn,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) palette.textPrimary else palette.textMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (selectedScanMode == ScanMode.DEEP) {
                                    "Deep Scan checks nested folders, thumbnails, file headers & photo EXIF metadata."
                                } else {
                                    "Quick Scan checks Downloads, large files, residual junk & duplicates."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )

                            if (scanResult.hasCompletedScan && scanResult.misnamedFilesCount > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.warning.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("clean_misnamed_badge")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = "Misnamed files",
                                        tint = palette.warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Found ${scanResult.misnamedFilesCount} misnamed or corrupted file(s) ready for review.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.warning
                                    )
                                }
                            }

                            when {
                                scanProgress.isScanning -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    GlassScanPanel(progress = scanProgress, hindi = hindi, onStopAnalysis = onStopScan)
                                }
                                cleanProgress.isCleaning -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    val fraction = if (cleanProgress.totalToClean > 0) {
                                        cleanProgress.processedCount.toFloat() / cleanProgress.totalToClean.toFloat()
                                    } else 0f
                                    LinearProgressIndicator(
                                        progress = { fraction.coerceIn(0f, 1f) },
                                        color = palette.primary,
                                        trackColor = palette.glassElevated,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    GlassCTA(
                                        text = "Stop cleaning",
                                        icon = Icons.Rounded.Stop,
                                        isDanger = true,
                                        onClick = onStopCleaning,
                                        testTagName = "stop_cleaning_btn"
                                    )
                                }
                                lastCleanResult != null -> {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    CleanupReportPanel(
                                        result = lastCleanResult,
                                        onOpenTrash = onOpenTrashVault,
                                        onExportPdf = onExportCleanupReportPdf,
                                        onDone = onDismissCleanComplete
                                    )
                                }
                                !scanResult.hasCompletedScan -> {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    GlassCTA(
                                        text = FormatUtils.bilingual("Start Smart Scan", "स्मार्ट स्कैन शुरू करें", hindi),
                                        icon = Icons.Outlined.CleaningServices,
                                        onClick = onStartScan,
                                        testTagName = "clean_start_scan_btn"
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = onGrantFolder,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Select Folder")
                                        }
                                        OutlinedButton(
                                            onClick = onPickPhotos,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Photo Picker")
                                        }
                                    }
                                }
                            }

                            // Collapsed-by-default Advanced details
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = palette.glassBorder)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showAdvancedDetails = !showAdvancedDetails }
                                    .testTag("clean_advanced_details_toggle")
                            ) {
                                Text(
                                    text = "Scan coverage & details",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textMuted
                                )
                                Icon(
                                    imageVector = if (showAdvancedDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showAdvancedDetails) "Collapse details" else "Expand details",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            AnimatedVisibility(visible = showAdvancedDetails) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.glassElevated)
                                        .padding(12.dp)
                                        .testTag("clean_tflite_status_chip")
                                ) {
                                    Text(
                                        text = "Depth ${activeConfig.maxDepth} • " +
                                            (if (activeConfig.includeHiddenFiles) "Hidden + Magic Bytes + EXIF" else "Visible + .thumbnails") +
                                            " • Hash ≥ ${FormatUtils.formatBytes(activeConfig.minSizeForHashing)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = EditorialMonoFamily),
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = if (aiModelReady) {
                                            if (aiTaggedCount > 0) "On-device TFLite MobileNet V1 • $aiTaggedCount photo(s) tagged offline"
                                            else "On-device TFLite MobileNet V1 ready (offline)"
                                        } else {
                                            "On-device photo tagging ready"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                    if (scanResult.hasCompletedScan) {
                                        val elapsedSec = if (scanResult.elapsedDurationMs > 0L) {
                                            "%.1fs".format(scanResult.elapsedDurationMs / 1000.0)
                                        } else "< 1s"
                                        Text(
                                            text = "Last run: ${scanResult.scanMode.labelEn} ($elapsedSec, ${scanResult.files.size} files). ${scanResult.coverageSummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                            modifier = Modifier.testTag("clean_scan_coverage_card")
                                        )
                                        scanResult.skippedCategoriesNote?.takeIf { it.isNotBlank() }?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1B. Pattern 3: Calm Zero-Clutter Confirmation Card (Never fabricate minor cache alarms)
                if (scanResult.hasCompletedScan && !scanProgress.isScanning && !cleanProgress.isCleaning && lastCleanResult == null && scanResult.potentiallyRecoverableBytes == 0L) {
                    item {
                        NativeGroupedSection(modifier = Modifier.testTag("clean_zero_clutter_card")) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "No clutter found",
                                    tint = palette.success,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = FormatUtils.bilingual("No duplicate or junk clutter found", "कोई अनावश्यक या डुप्लिकेट फ़ाइल नहीं मिली", hindi),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Your accessible folders look tidy. Try Swipe Studio or Video Compressor to reclaim space from personal media voluntarily.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Quick Selection Preset Chips (when scanned)
                if (scanResult.hasCompletedScan && !scanProgress.isScanning && !cleanProgress.isCleaning) {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedFiles.isNotEmpty() && selectedFiles.all { it.riskLevel == RiskLevel.SAFE_TO_CLEAN },
                                onClick = onSelectSafeOnly,
                                label = { Text("Select safe only") },
                                modifier = Modifier.testTag("clean_select_safe_chip")
                            )
                            if (selectedFiles.isNotEmpty()) {
                                FilterChip(
                                    selected = false,
                                    onClick = onClearSelection,
                                    label = { Text("Clear (${selectedFiles.size})") },
                                    modifier = Modifier.testTag("clean_clear_selection_chip")
                                )
                            }
                            CleaningProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onApplyProfile(profile) },
                                    label = { Text(profile.title) },
                                    modifier = Modifier.testTag("profile_${profile.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // 3. CCleaner-Style Expandable Category Checklist
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Cleanup checklist", "क्लीनअप चेकलिस्ट", hindi))
                }

                item {
                    NativeGroupedSection(modifier = Modifier.animateContentSize()) {
                        checklistGroups.forEachIndexed { index, group ->
                            val groupIds = remember(group.files) { group.files.map { it.id }.toSet() }
                            val selectedInGroup = remember(groupIds, selectedFileIds) {
                                groupIds.count { it in selectedFileIds }
                            }
                            val allSelected = groupIds.isNotEmpty() && selectedInGroup == groupIds.size
                            val totalBytes = remember(group.files) { group.files.sumOf { it.sizeBytes } }
                            val isExpanded = expandedGroups[group.id] == true

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        if (group.files.isNotEmpty()) {
                                            expandedGroups[group.id] = !isExpanded
                                        } else {
                                            group.onOpenDetail()
                                        }
                                    }
                                    .padding(start = 8.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                                    .testTag("clean_checklist_${group.id}")
                            ) {
                                Checkbox(
                                    checked = allSelected,
                                    enabled = groupIds.isNotEmpty(),
                                    onCheckedChange = { checked ->
                                        onToggleCategoryFiles(groupIds, checked)
                                    },
                                    modifier = Modifier.testTag("clean_checkbox_${group.id}")
                                )
                                Icon(
                                    imageVector = group.icon,
                                    contentDescription = null,
                                    tint = group.tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (scanResult.hasCompletedScan) {
                                            if (group.files.isEmpty()) "0 items found"
                                            else "$selectedInGroup of ${group.files.size} selected"
                                        } else {
                                            group.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                if (scanResult.hasCompletedScan && totalBytes > 0L) {
                                    Text(
                                        text = FormatUtils.formatBytes(totalBytes),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selectedInGroup > 0) palette.primary else palette.textPrimary
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded && group.files.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(palette.glassElevated.copy(alpha = 0.6f))
                                ) {
                                    group.files.take(10).forEach { file ->
                                        val isChecked = file.id in selectedFileIds
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleFile(file.id) }
                                                .padding(start = 24.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { onToggleFile(file.id) }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = file.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = file.folderLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = FormatUtils.formatBytes(file.sizeBytes),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        TextButton(onClick = group.onOpenDetail) {
                                            Text(
                                                text = if (group.files.size > 10) "View all ${group.files.size} items" else "Inspect in detail",
                                                color = palette.primary
                                            )
                                        }
                                    }
                                }
                            }

                            if (index < checklistGroups.lastIndex) {
                                NativeInsetDivider(startIndent = 56.dp)
                            }
                        }
                    }
                }

                // 4. Guided & Special Cleanup Actions (Truthful Android Platform Actions)
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Guided & folder actions", "गाइडेड और फ़ोल्डर एक्शन", hindi))
                }

                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Guided App Cache", "गाइडेड ऐप कैश", hindi),
                            subtitle = if (totalAppCacheBytes > 0L) {
                                "${FormatUtils.formatBytes(totalAppCacheBytes)} estimated • Opens Android App Info to tap Clear cache"
                            } else {
                                "Android restricts silent cache clearing — opens App Info step-by-step"
                            },
                            icon = Icons.Outlined.Apps,
                            iconTint = palette.primary,
                            badgeLabel = "Opens Settings",
                            badgeColor = palette.primary,
                            onClick = onOpenOneTapAppCache,
                            testTagName = "deep_clean_rarely_used_apps"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Empty folders ($emptyFoldersCount)",
                            subtitle = if (emptyFoldersCount > 0) {
                                "$emptyFoldersCount empty 0-file folders — tap to clear now"
                            } else {
                                "Checks shared storage for directories containing no files"
                            },
                            icon = Icons.Outlined.FolderOff,
                            iconTint = palette.warning,
                            trailingText = if (emptyFoldersCount > 0) "Clear" else null,
                            trailingTextColor = palette.primary,
                            onClick = {
                                if (emptyFoldersCount > 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCleanEmptyFolders()
                                } else {
                                    onOpenFolderExplorer()
                                }
                            },
                            testTagName = "deep_clean_empty_folders"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Video Cleaner ($videoFilesCount)",
                            subtitle = if (videoFilesCount > 0) {
                                "${FormatUtils.formatBytes(videoBytes)} — sort by size, duration or resolution"
                            } else {
                                "Review large recordings before removing them"
                            },
                            icon = Icons.Outlined.VideoLibrary,
                            iconTint = palette.secondary,
                            onClick = onOpenVideoCleaner,
                            testTagName = "deep_clean_video_cleaner"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Similar & blurry photos",
                            subtitle = "Compare burst photos and swipe to review before deleting",
                            icon = Icons.Outlined.PhotoLibrary,
                            iconTint = palette.primary,
                            onClick = onOpenSimilarMedia,
                            testTagName = "deep_clean_duplicate_photos"
                        )
                    }
                }

                // 5. Optional Expandable All Scanned Files by Risk Tier
                if (scanResult.hasCompletedScan && scanResult.files.isNotEmpty()) {
                    val aiTaggedFilesCount = scanResult.files.count { !it.aiLabel.isNullOrBlank() }
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAllFilesSection = !showAllFilesSection }
                                .padding(vertical = 4.dp)
                        ) {
                            NativeSectionHeader("Browse indexed files (${scanResult.files.size})")
                            TextButton(onClick = { showAllFilesSection = !showAllFilesSection }) {
                                Text(if (showAllFilesSection) "Hide" else "Show all")
                            }
                        }
                    }

                    if (showAllFilesSection) {
                        item {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                RiskLevel.entries.forEach { risk ->
                                    val count = scanResult.files.count { it.riskLevel == risk }
                                    val riskIcon = when (risk) {
                                        RiskLevel.SAFE_TO_CLEAN -> Icons.Rounded.CheckCircle
                                        RiskLevel.REVIEW_FIRST -> Icons.Rounded.Visibility
                                        RiskLevel.PROTECTED -> Icons.Rounded.Shield
                                    }
                                    FilterChip(
                                        selected = !filterAiTaggedOnly && activeRiskFilter == risk,
                                        onClick = {
                                            filterAiTaggedOnly = false
                                            activeRiskFilter = risk
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = riskIcon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("${risk.labelEn} ($count)") }
                                    )
                                }
                                if (aiTaggedFilesCount > 0) {
                                    FilterChip(
                                        selected = filterAiTaggedOnly,
                                        onClick = { filterAiTaggedOnly = !filterAiTaggedOnly },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("AI-Tagged ($aiTaggedFilesCount)") },
                                        modifier = Modifier.testTag("clean_filter_ai_tagged")
                                    )
                                }
                            }
                        }

                        val filtered = if (filterAiTaggedOnly) {
                            scanResult.files.filter { !it.aiLabel.isNullOrBlank() }.take(40)
                        } else {
                            scanResult.files.filter { it.riskLevel == activeRiskFilter }.take(40)
                        }
                        items(filtered, key = { it.id }) { file ->
                            ScannedFileRowCard(
                                file = file,
                                selected = file.id in selectedFileIds,
                                hindi = hindi,
                                onToggle = { onToggleFile(file.id) },
                                onPreview = { onToggleFile(file.id) }
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom Clean Bar docked cleanly above NavigationBar
        if (showStickyBar) {
            StickyCleanBottomBar(
                selectedCount = selectedFiles.size,
                selectedBytes = selectedTotalBytes,
                useSafeTrash = useSafeTrashVault,
                enabled = selectedFiles.isNotEmpty(),
                onCleanClick = {
                    if (confirmBeforeClean) showCleanConfirmDialog = true
                    else onCleanSelected()
                }
            )
        }
    }

    if (showCleanConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCleanConfirmDialog = false },
            title = {
                Text(
                    text = if (useSafeTrashVault) "Move selected items to Safe Trash?" else "Delete selected items permanently?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (useSafeTrashVault) {
                            "${selectedFiles.size} selected item(s) (${FormatUtils.formatBytes(selectedTotalBytes)}) will be moved to AI Cleaner Safe Trash."
                        } else {
                            "${selectedFiles.size} selected item(s) (${FormatUtils.formatBytes(selectedTotalBytes)}) will be permanently deleted from storage and cannot be undone."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = if (useSafeTrashVault) {
                            "You can restore them from Safe Trash anytime. Disk space is freed once Trash is emptied. Protected files are never touched."
                        } else {
                            "Protected files and whitelisted folders are excluded. You can turn on Safe Trash in Settings for reversible cleanup."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showCleanConfirmDialog = false
                        onCleanSelected()
                    }
                ) {
                    Text(
                        text = if (useSafeTrashVault) "Move to Trash" else "Delete permanently",
                        color = if (useSafeTrashVault) palette.primary else palette.danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CleanWorkflowStepChip(
    stepNumber: Int,
    label: String,
    active: Boolean,
    completed: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val bgColor = when {
        active -> palette.primaryContainer
        completed -> palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.08f)
        else -> palette.glassElevated
    }
    val fgColor = when {
        active -> palette.onPrimaryContainer
        completed -> palette.primary
        else -> palette.textMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = if (completed && !active) "✓ $label" else "$stepNumber. $label",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active || completed) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CleanupReportPanel(
    result: CleanResultSummary,
    onOpenTrash: () -> Unit,
    onExportPdf: () -> Unit,
    onDone: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.primaryContainer.copy(alpha = if (palette.isDark) 0.35f else 0.45f))
            .border(1.dp, palette.success.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(16.dp)
            .testTag("cleaning_complete_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Cleaning complete",
                tint = palette.success,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatBytes(result.bytesFreed),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "${result.filesRemoved} item(s) cleaned locally",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val requestedDisplay = if (result.requestedCount > 0) result.requestedCount else result.filesRemoved
            CleanupReportStatPill("Requested", "$requestedDisplay", palette.textPrimary, Modifier.weight(1f))
            CleanupReportStatPill("Done", "${result.filesRemoved}", palette.success, Modifier.weight(1f))
            CleanupReportStatPill("Skipped", "${result.skippedCount}", palette.warning, Modifier.weight(1f))
            CleanupReportStatPill("Failed", "${result.failedCount}", if (result.failedCount > 0) palette.danger else palette.textMuted, Modifier.weight(1f))
        }
        val measuredDelta = result.measuredFreeSpaceDeltaBytes
        val deltaText = when {
            measuredDelta != null && measuredDelta > 0L ->
                "+${FormatUtils.formatBytes(measuredDelta)} free space verified (Android StatFs)"
            result.movedToTrashCount > 0 ->
                "${result.movedToTrashCount} item(s) moved to Safe Trash — tap Safe Trash to restore or empty"
            else ->
                "Disk space change pending filesystem sync"
        }
        Text(
            text = deltaText,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.primary
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (result.movedToTrashCount > 0) {
                OutlinedButton(
                    onClick = onOpenTrash,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Safe Trash", color = palette.warning, maxLines = 1)
                }
            } else {
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clean_export_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PDF Report", color = palette.primary, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("clean_complete_done_btn")
            ) {
                Text("Done", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CleanupReportStatPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted
        )
    }
}
