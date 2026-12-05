package com.example.ui.clean

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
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
import com.example.domain.model.PreEditBackupCandidate
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanMode
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.ScannedFile
import com.example.data.database.WhitelistEntity
import com.example.domain.model.FileSource
import com.example.scanner.DryRunCleanupSimulator
import com.example.scanner.FileClassifier
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassScanPanel
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeTopBar
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import com.example.utils.HonestMotivationFormatter

private data class CleanChecklistGroup(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val files: List<ScannedFile>,
    val onOpenDetail: () -> Unit
)

/**
 * Tab 2 — Clean (Unified Scan & Checklist — Optical Frosted Glass Layout):
 * - Top bar: "Clean" + available/reclaimable subtitle + top-right frosted "Safe Trash" pill
 * - Clean 2-segment frosted toggle: Quick | Deep (single-line, zero icons)
 * - 1 unified frosted checklist sheet: Temporary junk (if found), Duplicates, Large files,
 *   Downloads, App cache (Guided), Empty folders — with monochrome 24dp icons & 0.5dp hairlines
 * - Single full-width sky-blue CTA pill docked above the floating navigation capsule
 * - Zero 3-step stepper, zero profile chip bars, zero developer jargon.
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
    lastCompletedScanMode: ScanMode? = null,
    onSelectScanMode: (ScanMode) -> Unit = {},
    onOpenAutomationCenter: () -> Unit = {},
    onExportCleanupReportPdf: () -> Unit = {},
    onOpenVideoCleaner: () -> Unit = {},
    preEditBackups: List<PreEditBackupCandidate> = emptyList(),
    whitelistRules: List<WhitelistEntity> = emptyList(),
    trashRetentionDays: Int = 15,
    onOpenDemystifyOther: () -> Unit = {},
    aiModelReady: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency

    var showCleanConfirmDialog by remember { mutableStateOf(false) }
    var showDryRunSheet by remember { mutableStateOf(false) }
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
    val largeFiles = remember(scanResult.files) {
        scanResult.files
            .filter { it.sizeBytes >= FileClassifier.LARGE_FILE_THRESHOLD_BYTES && it.canDeleteDirectly }
            .sortedByDescending { it.sizeBytes }
    }
    val downloadsFiles = remember(scanResult.files) {
        scanResult.files.filter { it.category == FileCategory.DOWNLOADS && it.canDeleteDirectly }
    }
    val emptyFoldersCount = scanResult.emptyFolders.size

    val checklistGroups = remember(safeJunkFiles, duplicateExtraFiles, largeFiles, downloadsFiles) {
        buildList {
            if (safeJunkFiles.isNotEmpty()) {
                add(
                    CleanChecklistGroup(
                        id = "safe_junk",
                        title = "Temporary junk",
                        icon = Icons.Outlined.DeleteSweep,
                        files = safeJunkFiles,
                        onOpenDetail = onOpenFolderExplorer
                    )
                )
            }
            add(
                CleanChecklistGroup(
                    id = "duplicates",
                    title = "Duplicates",
                    icon = Icons.Outlined.FileCopy,
                    files = duplicateExtraFiles,
                    onOpenDetail = onOpenDuplicates
                )
            )
            add(
                CleanChecklistGroup(
                    id = "large_files",
                    title = "Large files",
                    icon = Icons.Outlined.Storage,
                    files = largeFiles,
                    onOpenDetail = onOpenLargeFiles
                )
            )
            add(
                CleanChecklistGroup(
                    id = "downloads",
                    title = "Downloads",
                    icon = Icons.Outlined.Download,
                    files = downloadsFiles,
                    onOpenDetail = onOpenDownloads
                )
            )
        }
    }

    val topBarSubtitle = when {
        scanProgress.isScanning -> "${scanProgress.filesChecked} files checked"
        cleanProgress.isCleaning -> "${cleanProgress.processedCount} of ${cleanProgress.totalToClean} cleaned"
        scanResult.hasCompletedScan && scanResult.potentiallyRecoverableBytes > 0L ->
            "${FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes)} reclaimable"
        else -> "${FormatUtils.formatBytes(storageSummary.freeBytes)} available"
    }

    val pillShape = RoundedCornerShape(100.dp)

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Clean", "क्लीन", hindi),
            subtitle = topBarSubtitle,
            actions = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = FormatUtils.bilingual("Re-scan storage", "फिर से स्कैन करें", hindi),
                        onClick = {
                            if (!scanProgress.isScanning && !cleanProgress.isCleaning) {
                                onStartScan()
                            }
                        },
                        testTagName = "clean_topbar_rescan_btn"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .then(
                                if (useGlass) {
                                    Modifier.deepLiquidGlassSurface(shape = pillShape, elevated = true)
                                } else {
                                    Modifier
                                        .clip(pillShape)
                                        .background(palette.glassElevated)
                                        .border(0.5.dp, palette.glassBorder, pillShape)
                                }
                            )
                            .clickable(onClick = onOpenTrashVault)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("clean_safe_trash_pill")
                    ) {
                        Text(
                            text = if (trashItemCount > 0) "Safe Trash ($trashItemCount)" else "Safe Trash",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Recessed Frosted Liquid Glass 2-Segment Capsule: Quick | Deep + Contextual Re-scan Strip
                item {
                    val modes = ScanMode.entries
                    val modeSwitchedSinceLastScan = scanResult.hasCompletedScan &&
                        lastCompletedScanMode != null &&
                        selectedScanMode != lastCompletedScanMode &&
                        !scanProgress.isScanning &&
                        !cleanProgress.isCleaning
                    val targetModeLabel = if (selectedScanMode == ScanMode.DEEP) {
                        FormatUtils.bilingual("Deep", "डीप", hindi)
                    } else {
                        FormatUtils.bilingual("Quick", "क्विक", hindi)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassSegmentedControl(
                            options = modes.map { mode ->
                                if (mode == ScanMode.DEEP) {
                                    FormatUtils.bilingual("Deep", "डीप", hindi)
                                } else {
                                    FormatUtils.bilingual("Quick", "क्विक", hindi)
                                }
                            },
                            selectedIndex = modes.indexOf(selectedScanMode).coerceAtLeast(0),
                            enabled = !scanProgress.isScanning && !cleanProgress.isCleaning,
                            fullWidth = true,
                            testTags = modes.map { "scan_mode_${it.name.lowercase()}" },
                            onSelect = { idx -> onSelectScanMode(modes[idx]) }
                        )

                        AnimatedVisibility(visible = modeSwitchedSinceLastScan || (scanResult.hasCompletedScan && !scanProgress.isScanning && !cleanProgress.isCleaning)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (useGlass) {
                                            Modifier.deepLiquidGlassSurface(
                                                shape = RoundedCornerShape(18.dp),
                                                elevated = modeSwitchedSinceLastScan
                                            )
                                        } else {
                                            Modifier
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(palette.glassElevated)
                                                .border(0.5.dp, palette.glassBorder, RoundedCornerShape(18.dp))
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (modeSwitchedSinceLastScan) {
                                        FormatUtils.bilingual(
                                            "Switched to $targetModeLabel scan",
                                            "$targetModeLabel स्कैन चुना गया",
                                            hindi
                                        )
                                    } else {
                                        FormatUtils.bilingual(
                                            "Showing $targetModeLabel scan results",
                                            "$targetModeLabel स्कैन परिणाम",
                                            hindi
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (modeSwitchedSinceLastScan) palette.textPrimary else palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(pillShape)
                                        .background(
                                            if (modeSwitchedSinceLastScan) palette.primary else palette.primary.copy(alpha = 0.14f)
                                        )
                                        .clickable(onClick = onStartScan)
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                        .testTag("clean_mode_switch_rescan_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = if (modeSwitchedSinceLastScan) palette.onPrimaryButton else palette.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = FormatUtils.bilingual("Re-scan", "फिर से स्कैन", hindi),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (modeSwitchedSinceLastScan) palette.onPrimaryButton else palette.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                // 1b. Honest Scan Truncation or Restricted-Access Guidance Banner
                if (scanResult.hasCompletedScan && !scanProgress.isScanning && !cleanProgress.isCleaning &&
                    (scanResult.wasFileScanTruncated || scanResult.files.isEmpty())
                ) {
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.warning.copy(alpha = 0.12f))
                                .border(0.75.dp, palette.warning.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                                .padding(14.dp)
                                .testTag("clean_scan_coverage_notice")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = palette.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (scanResult.wasFileScanTruncated) {
                                        FormatUtils.bilingual(
                                            "Scan capped at ${scanResult.scannedFileCap ?: 25000} files",
                                            "${scanResult.scannedFileCap ?: 25000} फ़ाइलों पर स्कैन सीमित",
                                            hindi
                                        )
                                    } else {
                                        FormatUtils.bilingual(
                                            "Limited storage scope scanned",
                                            "सीमित स्टोरेज स्कैन किया गया",
                                            hindi
                                        )
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = scanResult.skippedCategoriesNote ?: scanResult.coverageSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            if (scanResult.files.isEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = onGrantFolder,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("clean_notice_grant_saf_btn")
                                    ) {
                                        Text(
                                            text = FormatUtils.bilingual("Select Folder (SAF)", "फ़ोल्डर चुनें (SAF)", hindi),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.primary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onPickPhotos,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("clean_notice_pick_photos_btn")
                                    ) {
                                        Text(
                                            text = FormatUtils.bilingual("Pick Photos", "फ़ोटो चुनें", hindi),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Active Progress or Completion Panel (shown ONLY when scanning, cleaning, or completed)
                if (scanProgress.isScanning || cleanProgress.isCleaning || lastCleanResult != null) {
                    item {
                        NativeGroupedSection {
                            Column(modifier = Modifier.padding(16.dp)) {
                                when {
                                    scanProgress.isScanning -> {
                                        GlassScanPanel(
                                            progress = scanProgress,
                                            hindi = hindi,
                                            onStopAnalysis = onStopScan
                                        )
                                    }
                                    cleanProgress.isCleaning -> {
                                        val fraction = if (cleanProgress.totalToClean > 0) {
                                            cleanProgress.processedCount.toFloat() / cleanProgress.totalToClean.toFloat()
                                        } else 0f
                                        Text(
                                            text = "Cleaning selected items…",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${cleanProgress.processedCount} of ${cleanProgress.totalToClean} processed • ${FormatUtils.formatBytes(cleanProgress.freedBytesSoFar)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = palette.textMuted
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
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
                                        CleanupReportPanel(
                                            result = lastCleanResult,
                                            onOpenTrash = onOpenTrashVault,
                                            onExportPdf = onExportCleanupReportPdf,
                                            onDone = onDismissCleanComplete
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Unified Checklist Sheet (ONE frosted surface, monochrome outline icons, 0.5dp hairlines)
                item {
                    NativeGroupedSection(modifier = Modifier.animateContentSize()) {
                        checklistGroups.forEach { group ->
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
                                    .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("clean_checklist_${group.id}")
                            ) {
                                Checkbox(
                                    checked = allSelected,
                                    enabled = groupIds.isNotEmpty(),
                                    onCheckedChange = { checked ->
                                        onToggleCategoryFiles(groupIds, checked)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.primary,
                                        checkmarkColor = palette.onPrimaryButton,
                                        uncheckedColor = palette.textMuted.copy(alpha = 0.70f),
                                        disabledUncheckedColor = palette.textMuted.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.testTag("clean_checkbox_${group.id}")
                                )
                                CleanChecklistIconBadge(
                                    icon = group.icon,
                                    useGlass = useGlass,
                                    tint = palette.textPrimary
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
                                    if (scanResult.hasCompletedScan && group.files.isNotEmpty()) {
                                        Text(
                                            text = "$selectedInGroup of ${group.files.size} selected",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (scanResult.hasCompletedScan) {
                                        FormatUtils.formatBytes(totalBytes)
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (selectedInGroup > 0) palette.primary else palette.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (group.files.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = isExpanded && group.files.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (palette.isDark) Color.White.copy(alpha = 0.03f) else palette.glassElevated.copy(alpha = 0.6f))
                                ) {
                                    group.files.take(8).forEach { file ->
                                        val isChecked = file.id in selectedFileIds
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable { onToggleFile(file.id) }
                                                .padding(start = 24.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { onToggleFile(file.id) },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = palette.primary,
                                                    checkmarkColor = palette.onPrimaryButton
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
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
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    if (group.files.size > 8) {
                                        Row(
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 12.dp, bottom = 4.dp)
                                        ) {
                                            TextButton(onClick = group.onOpenDetail) {
                                                Text(
                                                    text = "View all ${group.files.size}",
                                                    color = palette.primary,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            NativeInsetDivider(startIndent = 56.dp)
                        }

                        // App cache (Guided — opens Android App Info)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenOneTapAppCache)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("clean_checklist_app_cache")
                        ) {
                            CleanChecklistIconBadge(
                                icon = Icons.Outlined.Apps,
                                useGlass = useGlass,
                                tint = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "App cache",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (totalAppCacheBytes > 0L) FormatUtils.formatBytes(totalAppCacheBytes) else "Guided",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textMuted.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        NativeInsetDivider(startIndent = 56.dp)

                        // Empty folders
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    if (emptyFoldersCount > 0) onCleanEmptyFolders() else onOpenFolderExplorer()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("clean_checklist_empty_folders")
                        ) {
                            CleanChecklistIconBadge(
                                icon = Icons.Outlined.FolderOff,
                                useGlass = useGlass,
                                tint = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Empty folders",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (scanResult.hasCompletedScan) "$emptyFoldersCount" else "—",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textMuted.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Pre-Edit Backups (always REVIEW_FIRST — never auto-selected)
                        if (preEditBackups.isNotEmpty()) {
                            NativeInsetDivider(startIndent = 56.dp)
                            val backupIds = remember(preEditBackups) { preEditBackups.map { it.file.id }.toSet() }
                            val selectedBackups = remember(backupIds, selectedFileIds) { backupIds.count { it in selectedFileIds } }
                            val totalBackupBytes = remember(preEditBackups) { preEditBackups.sumOf { it.file.sizeBytes } }
                            val backupsExpanded = expandedGroups["pre_edit_backups"] == true

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { expandedGroups["pre_edit_backups"] = !backupsExpanded }
                                    .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                                    .testTag("clean_checklist_pre_edit_backups")
                            ) {
                                Checkbox(
                                    checked = backupIds.isNotEmpty() && selectedBackups == backupIds.size,
                                    onCheckedChange = { checked -> onToggleCategoryFiles(backupIds, checked) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.primary,
                                        checkmarkColor = palette.onPrimaryButton,
                                        uncheckedColor = palette.textMuted.copy(alpha = 0.70f)
                                    ),
                                    modifier = Modifier.testTag("clean_checkbox_pre_edit_backups")
                                )
                                CleanChecklistIconBadge(
                                    icon = Icons.Outlined.PhotoFilter,
                                    useGlass = useGlass,
                                    tint = palette.warning
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = FormatUtils.bilingual("Pre-edit photo backups", "एडिट से पहले के बैकअप", hindi),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FormatUtils.bilingual(
                                            "Review first • $selectedBackups of ${preEditBackups.size} selected",
                                            "पहले जांचें • ${preEditBackups.size} में से $selectedBackups चुनी गईं",
                                            hindi
                                        ),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = palette.warning,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = FormatUtils.formatBytes(totalBackupBytes),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (selectedBackups > 0) palette.primary else palette.textMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (backupsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (backupsExpanded) "Collapse Pre-edit backups" else "Expand Pre-edit backups",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            AnimatedVisibility(visible = backupsExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (palette.isDark) Color.White.copy(alpha = 0.03f) else palette.glassElevated.copy(alpha = 0.6f))
                                ) {
                                    preEditBackups.take(12).forEach { candidate ->
                                        val isChecked = candidate.file.id in selectedFileIds
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable { onToggleFile(candidate.file.id) }
                                                .padding(start = 24.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)
                                        ) {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { onToggleFile(candidate.file.id) },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = palette.primary,
                                                    checkmarkColor = palette.onPrimaryButton
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = candidate.file.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = candidate.detailText.ifBlank {
                                                        "${candidate.editorLabel} · ${if (hindi) candidate.matchKind.labelHi else candidate.matchKind.labelEn}"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.warning,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = FormatUtils.formatBytes(candidate.file.sizeBytes),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        NativeInsetDivider(startIndent = 56.dp)

                        // Demystify "Other" quick-entry row
                        val otherBytes = remember(scanResult.files) {
                            scanResult.files.filter { it.category == FileCategory.OTHER }.sumOf { it.sizeBytes }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenDemystifyOther)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("clean_checklist_demystify_other")
                        ) {
                            CleanChecklistIconBadge(
                                icon = Icons.Outlined.FolderOpen,
                                useGlass = useGlass,
                                tint = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual("Demystify \"Other\"", "\"अन्य\" स्टोरेज समझें", hindi),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = FormatUtils.bilingual("Inspect true formats & why they exist", "वास्तविक फ़ॉर्मेट और कारण जांचें", hindi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (scanResult.hasCompletedScan && otherBytes > 0L) FormatUtils.formatBytes(otherBytes) else "Inspect",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textMuted.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Single Full-Width Primary CTA Pill Docked Cleanly Above Floating Bottom Bar
        if (!scanProgress.isScanning && !cleanProgress.isCleaning && lastCleanResult == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(modifier = Modifier.widthIn(max = 720.dp)) {
                    when {
                        !scanResult.hasCompletedScan -> {
                            GlassCTA(
                                text = FormatUtils.bilingual("Scan storage", "स्टोरेज स्कैन करें", hindi),
                                onClick = onStartScan,
                                testTagName = "clean_start_scan_btn"
                            )
                        }
                        selectedFiles.isNotEmpty() -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { showDryRunSheet = true },
                                    shape = RoundedCornerShape(100.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("clean_dry_run_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Science,
                                        contentDescription = FormatUtils.bilingual("Simulate clean", "ड्राई-रन देखें", hindi),
                                        tint = palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = FormatUtils.bilingual("Dry Run", "ड्राई-रन", hindi),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                GlassCTA(
                                    text = "${FormatUtils.bilingual("Clean", "साफ़ करें", hindi)} · ${FormatUtils.formatBytes(selectedTotalBytes)}",
                                    isDanger = !useSafeTrashVault,
                                    onClick = {
                                        if (confirmBeforeClean) showCleanConfirmDialog = true
                                        else onCleanSelected()
                                    },
                                    testTagName = "clean_execute_smart_clean_btn",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        else -> {
                            GlassCTA(
                                text = FormatUtils.bilingual("Scan again", "फिर से स्कैन करें", hindi),
                                onClick = onStartScan,
                                testTagName = "clean_rescan_btn"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDryRunSheet) {
        val dryRunReport = remember(selectedFiles, useSafeTrashVault, trashRetentionDays, whitelistRules) {
            DryRunCleanupSimulator.simulate(
                selectedFiles = selectedFiles,
                useSafeTrashVault = useSafeTrashVault,
                trashRetentionDays = trashRetentionDays,
                whitelistRules = whitelistRules
            )
        }
        DryRunSimulatorSheet(
            report = dryRunReport,
            hindi = hindi,
            onDismiss = { showDryRunSheet = false },
            onProceedRealClean = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                showDryRunSheet = false
                onCleanSelected()
            }
        )
    }

    if (showCleanConfirmDialog) {
        val safeSelectedCount = selectedFiles.count { it.riskLevel == RiskLevel.SAFE_TO_CLEAN }
        val reviewSelectedCount = selectedFiles.size - safeSelectedCount
        val reversibleCount = if (useSafeTrashVault) {
            selectedFiles.count {
                (it.source == FileSource.EXTERNAL_STORAGE && it.absolutePath != null) ||
                    it.source == FileSource.SAF_FOLDER
            }
        } else 0
        val nonReversiblePickerOrCacheCount = selectedFiles.size - reversibleCount
        val permanentCount = nonReversiblePickerOrCacheCount

        AlertDialog(
            onDismissRequest = { showCleanConfirmDialog = false },
            title = {
                Text(
                    text = when {
                        reversibleCount > 0 && permanentCount == 0 -> "Move selected items to Safe Trash?"
                        reversibleCount > 0 && permanentCount > 0 -> "Move to Safe Trash & delete cache/picker items?"
                        else -> "Delete selected items permanently?"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (hindi) HonestMotivationFormatter.TAGLINE_HI else HonestMotivationFormatter.TAGLINE_EN,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primary,
                        modifier = Modifier.testTag("clean_confirm_tagline")
                    )
                    Text(
                        text = "${selectedFiles.size} item(s) selected · ${FormatUtils.formatBytes(selectedTotalBytes)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.glassElevated)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Reversible (Safe Trash): $reversibleCount item(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (reversibleCount > 0) palette.success else palette.textMuted
                        )
                        Text(
                            text = "Permanent / system-confirmed removal: $permanentCount item(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (permanentCount > 0) palette.danger else palette.textMuted
                        )
                        if (reviewSelectedCount > 0) {
                            Text(
                                text = "Includes $reviewSelectedCount item(s) marked for review ($safeSelectedCount safe)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.warning
                            )
                        }
                    }
                    Text(
                        text = when {
                            useSafeTrashVault && nonReversiblePickerOrCacheCount > 0 ->
                                "Storage & SAF files move to Safe Trash. However, $nonReversiblePickerOrCacheCount app cache or Photo Picker item(s) will be deleted directly or via Android's delete dialog."
                            useSafeTrashVault ->
                                "You can restore these files from Safe Trash before auto-purge. Disk space is freed once Safe Trash is emptied."
                            else ->
                                "These items will be permanently removed. Protected files and excluded folders are never touched."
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
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCleanConfirmDialog = false }) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
            }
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cleaning_complete_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Cleaning complete",
                tint = palette.success,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatBytes(result.bytesFreed),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.textPrimary
                )
                val subtitleParts = buildList {
                    add("${result.filesRemoved} item(s) cleaned")
                    if (result.skippedCount > 0) add("${result.skippedCount} already absent (skipped)")
                    if (result.failedCount > 0) add("${result.failedCount} could not be removed")
                }
                Text(
                    text = subtitleParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
        val measuredDelta = result.measuredFreeSpaceDeltaBytes
        val deltaText = when {
            measuredDelta != null && measuredDelta > 0L ->
                "Measured free-space delta: +${FormatUtils.formatBytes(measuredDelta)}"
            result.movedToTrashCount > 0 ->
                "${result.movedToTrashCount} item(s) moved to app-private Safe Trash (space frees when emptied)"
            result.skippedCount > 0 && result.filesRemoved == 0 ->
                "All selected items were already removed externally"
            else ->
                "Cleanup finished"
        }
        Text(
            text = deltaText,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.primary
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (result.movedToTrashCount > 0) {
                OutlinedButton(
                    onClick = onOpenTrash,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Safe Trash", color = palette.textPrimary, maxLines = 1, softWrap = false)
                }
            } else {
                OutlinedButton(
                    onClick = onExportPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clean_export_pdf_btn")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report", color = palette.primary, maxLines = 1, softWrap = false)
                }
            }
            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("clean_complete_done_btn")
            ) {
                Text("Done", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun CleanChecklistIconBadge(
    icon: ImageVector,
    useGlass: Boolean,
    tint: Color
) {
    if (useGlass) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .deepLiquidGlassSurface(shape = CircleShape, elevated = true)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
    } else {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(24.dp)
        )
    }
}
