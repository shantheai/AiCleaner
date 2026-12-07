package com.example.ui.home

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.domain.model.AiCoreState
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.DuplicateWatchAlert
import com.example.domain.model.FileCategory
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.HonestMotivationSummary
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RetentionStats
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.SmartRecommendation
import com.example.scanner.DuplicateWatchEvaluator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ui.components.CircularGaugeMeter
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassIconWell
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.components.nativeSurfaceTile
import com.example.ui.liquidglass.GlassActionButton
import com.example.ui.liquidglass.GlassActionState
import com.example.ui.liquidglass.GlassBadge
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.BentoCoralBadge
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMediumStyle
import com.example.utils.FormatUtils

/**
 * Tab 1 — Home (Storage Overview + Repeatable Cleanup Scan + Conditional Duplicate Watch + 2x2 Quick-Hub Grid):
 * - Top bar: "Storage" + outline Search icon
 * - Hero Frosted Card: Storage & Memory rings, 3-segment bar, Primary Clean CTA + Repeatable "Scan for cleanups" pill + Honest-Motivation strip
 * - Conditional Duplicate Watch alert banner (shown only when new duplicates appear after baseline)
 * - Unified 2x2 Frosted Quick-Hub Grid (Sleep Mode, Tips, Media + X GB, Apps + Y GB)
 */
@Composable
fun HomeScreen(
    storageSummary: DeviceStorageSummary,
    deviceHealth: DeviceHealthReport = DeviceHealthReport(),
    scanProgress: ScanProgressState = ScanProgressState(),
    scanResult: ScanResultSummary,
    installedApps: List<InstalledAppInfo> = emptyList(),
    aiCoreState: AiCoreState,
    recommendations: List<SmartRecommendation>,
    latestScan: ScanHistoryEntity?,
    latestClean: CleanHistoryEntity?,
    totalBytesFreed: Long,
    totalFilesRemoved: Int,
    retentionStats: RetentionStats = RetentionStats(),
    trashItemCount: Int,
    vaultItemCount: Int,
    totalAppCacheBytes: Long,
    hindi: Boolean,
    appLanguage: com.example.domain.model.AppLanguage = com.example.domain.model.AppLanguage.ENGLISH,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenMemoryInspector: () -> Unit = {},
    onSmartCleanClick: () -> Unit,
    onScanForCleanupsClick: () -> Unit = {},
    onStopScanClick: () -> Unit = {},
    onOpenSleepMode: () -> Unit = {},
    onOpenTips: () -> Unit = {},
    onOpenMediaOverview: () -> Unit = {},
    onOpenAppsOverview: () -> Unit = {},
    onOpenSwipeReview: () -> Unit = {},
    onOpenCategory: (FileCategory) -> Unit,
    onOpenFolderTreemapDrilldown: (FolderSizeInfo) -> Unit,
    onOpenFileAging: () -> Unit,
    onOpenClutterHub: () -> Unit = {},
    onOpenThreatLab: () -> Unit = {},
    onOpenChargingStudio: () -> Unit = {},
    onOpenHardwareLab: () -> Unit = {},
    onOpenJunk: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenSimilar: () -> Unit = onOpenDuplicates,
    onOpenLargeFiles: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenOneTapCache: () -> Unit,
    onOpenMessenger: () -> Unit,
    onOpenCompressor: () -> Unit,
    onOpenTrashVault: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenPrivacyToolkit: () -> Unit,
    onOpenDeviceHealth: () -> Unit,
    onOpenCleaningHistory: () -> Unit = {},
    onRecommendationClick: (SmartRecommendation) -> Unit,
    honestMotivation: HonestMotivationSummary = HonestMotivationSummary(),
    duplicateWatchAlert: DuplicateWatchAlert = DuplicateWatchAlert(),
    onDismissDuplicateWatch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    val mediaBytes = remember(scanResult.files) {
        scanResult.files
            .filter {
                it.category == FileCategory.IMAGES ||
                    it.category == FileCategory.VIDEOS ||
                    it.category == FileCategory.AUDIO
            }
            .sumOf { it.sizeBytes }
    }
    val totalAppsBytes = remember(installedApps) {
        installedApps.sumOf { it.totalReportedBytes }
    }
    val docsAndDownloadsBytes = remember(scanResult.files) {
        scanResult.files
            .filter {
                it.category == FileCategory.DOCUMENTS ||
                    it.category == FileCategory.DOWNLOADS ||
                    it.category == FileCategory.ARCHIVES
            }
            .sumOf { it.sizeBytes }
    }

    val otherUsedBytes = (storageSummary.usedBytes - mediaBytes - docsAndDownloadsBytes).coerceAtLeast(0L)
    val barSegments = remember(mediaBytes, docsAndDownloadsBytes, otherUsedBytes, scanResult.hasCompletedScan, palette) {
        if (scanResult.hasCompletedScan && (mediaBytes > 0L || docsAndDownloadsBytes > 0L)) {
            listOf(
                StorageBarSegment("Media", mediaBytes, palette.primaryContainer),
                StorageBarSegment("Files", docsAndDownloadsBytes, palette.secondary),
                StorageBarSegment("System", otherUsedBytes, Color(0xFF8D90A0).copy(alpha = if (palette.isDark) 0.50f else 0.45f))
            )
        } else {
            val used = storageSummary.usedBytes.coerceAtLeast(0L)
            if (used > 0L) {
                listOf(StorageBarSegment("Used", used, palette.primaryContainer))
            } else {
                emptyList()
            }
        }
    }

    val hasRamTelemetry = deviceHealth.totalRamBytes > 0L
    val usedRamBytes = (deviceHealth.totalRamBytes - deviceHealth.availableRamBytes).coerceAtLeast(0L)
    val ramUsedPercent = if (hasRamTelemetry) {
        ((usedRamBytes.toDouble() / deviceHealth.totalRamBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Storage", "स्टोरेज", hindi),
            actions = {
                GlassIconButton(
                    icon = Icons.Outlined.Search,
                    contentDescription = "Search files",
                    onClick = onOpenSearch,
                    testTagName = "home_search_button"
                )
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Hero Frosted Card: Storage Ring + Memory Ring + 3-Segment Bar + Clean CTA + Repeatable Scan Pill
                item(key = "home_hero_card") {
                    NativeGroupedSection(
                        modifier = Modifier.testTag("home_storage_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularGaugeMeter(
                                    title = FormatUtils.bilingual("Storage", "स्टोरेज", hindi),
                                    percent = storageSummary.usedPercent,
                                    usedLabel = "${FormatUtils.formatBytes(storageSummary.usedBytes)} / ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                                    secondaryLabel = "",
                                    accentColor = palette.primaryContainer,
                                    onClick = onOpenStorage,
                                    testTagName = "home_storage_gauge",
                                    ringSize = 112.dp,
                                    modifier = Modifier.weight(1f)
                                )

                                if (hasRamTelemetry) {
                                    VerticalDivider(
                                        thickness = 1.dp,
                                        color = palette.dividerColor,
                                        modifier = Modifier
                                            .height(124.dp)
                                            .padding(horizontal = 4.dp)
                                    )
                                    CircularGaugeMeter(
                                        title = FormatUtils.bilingual("Memory", "मेमोरी", hindi),
                                        percent = ramUsedPercent,
                                        usedLabel = "${FormatUtils.formatBytes(usedRamBytes)} / ${FormatUtils.formatBytes(deviceHealth.totalRamBytes)}",
                                        secondaryLabel = "",
                                        accentColor = palette.secondary,
                                        onClick = onOpenMemoryInspector,
                                        testTagName = "home_ram_row",
                                        ringSize = 112.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            SegmentedStorageBar(
                                segments = barSegments,
                                usedFraction = storageSummary.usedPercent / 100f,
                                height = 10.dp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${FormatUtils.bilingual("Media", "मीडिया", hindi)} ${FormatUtils.formatBytes(mediaBytes)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.bilingual("Files", "फ़ाइलें", hindi)} ${FormatUtils.formatBytes(docsAndDownloadsBytes)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.bilingual("System", "सिस्टम", hindi)} ${FormatUtils.formatBytes(otherUsedBytes)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            val ctaText = if (scanResult.hasCompletedScan && scanResult.potentiallyRecoverableBytes > 0L) {
                                "${FormatUtils.bilingual("Clean", "क्लीन करें", hindi)} ${FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes)}"
                            } else {
                                FormatUtils.bilingual("Quick clean", "क्विक क्लीन", hindi)
                            }
                            GlassCTA(
                                text = ctaText,
                                onClick = onSmartCleanClick,
                                testTagName = "home_smart_clean_cta"
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Secondary Repeatable Scan for Cleanups Pill (users can tap as many times as they want)
                            RepeatableScanPillButton(
                                scanProgress = scanProgress,
                                hasCompletedScan = scanResult.hasCompletedScan,
                                hindi = hindi,
                                onStartScan = onScanForCleanupsClick,
                                onStopScan = onStopScanClick
                            )

                            // Honest-Motivation Layer + Transparent Tagline
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.dividerColor
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_honest_motivation_strip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (hindi) {
                                            honestMotivation.headlineHi.ifBlank { "अपनी पहली पारदर्शी सफाई के लिए तैयार" }
                                        } else {
                                            honestMotivation.headlineEn.ifBlank { "Ready for your first transparent clean" }
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (honestMotivation.currentWeeklyStreak > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        GlassBadge(
                                            text = "${honestMotivation.currentWeeklyStreak}w",
                                            material = GlassMaterial.TINTED,
                                            accentColor = palette.success,
                                            icon = Icons.Rounded.LocalFireDepartment,
                                            testTagName = "home_weekly_streak_pill"
                                        )
                                    }
                                }
                                val equivalentText = if (hindi) honestMotivation.equivalentHi else honestMotivation.equivalentEn
                                if (equivalentText.isNotBlank()) {
                                    Text(
                                        text = equivalentText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.primary
                                    )
                                }
                                Text(
                                    text = if (hindi) honestMotivation.taglineHi else honestMotivation.taglineEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.testTag("home_transparent_tagline")
                                )
                            }
                        }
                    }
                }

                // 1b. Duplicate Watch Post-Clean Alert Banner (when new duplicates appear after baseline)
                if (duplicateWatchAlert.hasNewDuplicates) {
                    item(key = "home_duplicate_watch_banner") {
                        NativeGroupedSection(
                            modifier = Modifier.testTag("home_duplicate_watch_banner")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FileCopy,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FormatUtils.bilingual("Duplicate Watch", "डुप्लीकेट वॉच", hindi),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassIconButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = FormatUtils.bilingual("Dismiss duplicate alert", "अलर्ट बंद करें", hindi),
                                        onClick = onDismissDuplicateWatch,
                                        tint = palette.textMuted,
                                        testTagName = "home_duplicate_watch_dismiss"
                                    )
                                }
                                Text(
                                    text = DuplicateWatchEvaluator.formatAlertMessage(
                                        alert = duplicateWatchAlert,
                                        formattedBytes = FormatUtils.formatBytes(duplicateWatchAlert.newDuplicateBytes),
                                        hindi = hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                                Row(
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    GlassButton(
                                        text = FormatUtils.bilingual("Review duplicates", "डुप्लीकेट देखें", hindi),
                                        onClick = onOpenDuplicates,
                                        material = GlassMaterial.CLEAR,
                                        contentColor = palette.primary,
                                        height = 48.dp,
                                        testTagName = "home_duplicate_watch_review_btn"
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Unified 2x2 Frosted Quick-Hub Bento Grid (exact home.html layout)
                item(key = "home_quick_hub_2x2") {
                    val tipsSubtitle = if (recommendations.isNotEmpty()) {
                        FormatUtils.bilingual(
                            "${recommendations.size} smart insights",
                            "${recommendations.size} स्मार्ट सुझाव",
                            hindi
                        )
                    } else {
                        FormatUtils.bilingual("Smart insights", "स्मार्ट सुझाव", hindi)
                    }
                    HomeQuickHubQuadrantGrid(
                        sleepSubtitle = FormatUtils.bilingual("Quiet background", "शांत बैकग्राउंड", hindi),
                        tipsSubtitle = tipsSubtitle,
                        mediaSubtitle = if (scanResult.hasCompletedScan && mediaBytes > 0L) {
                            "+ ${FormatUtils.formatBytes(mediaBytes)}"
                        } else if (scanResult.hasCompletedScan) {
                            "0 B"
                        } else {
                            FormatUtils.bilingual("Tap to inspect", "जांचने के लिए टैप करें", hindi)
                        },
                        appsSubtitle = if (totalAppsBytes > 0L) {
                            "+ ${FormatUtils.formatBytes(totalAppsBytes)}"
                        } else {
                            "${installedApps.size} ${FormatUtils.bilingual("apps", "ऐप्स", hindi)}"
                        },
                        hindi = hindi,
                        onOpenSleepMode = onOpenSleepMode,
                        onOpenTips = onOpenTips,
                        onOpenMediaOverview = onOpenMediaOverview,
                        onOpenAppsOverview = onOpenAppsOverview
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatableScanPillButton(
    scanProgress: ScanProgressState,
    hasCompletedScan: Boolean,
    hindi: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val isScanning = scanProgress.isScanning
    var wasScanning by remember { mutableStateOf(false) }
    var showScannedSuccess by remember { mutableStateOf(false) }

    LaunchedEffect(isScanning, hasCompletedScan) {
        if (isScanning) {
            wasScanning = true
            showScannedSuccess = false
        } else if (wasScanning && hasCompletedScan) {
            wasScanning = false
            showScannedSuccess = true
        } else {
            wasScanning = false
        }
    }

    val actionState = when {
        isScanning -> GlassActionState.PENDING
        showScannedSuccess -> GlassActionState.SUCCESS
        else -> GlassActionState.IDLE
    }

    val idleLabel = if (hasCompletedScan) {
        FormatUtils.bilingual("Scan again for cleanups", "क्लीनअप के लिए फिर से स्कैन करें", hindi)
    } else {
        FormatUtils.bilingual("Scan for cleanups", "क्लीनअप के लिए स्कैन करें", hindi)
    }
    val pendingLabel = "${FormatUtils.bilingual("Scanning", "स्कैन हो रहा है", hindi)} · ${scanProgress.filesChecked} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}"
    val successLabel = FormatUtils.bilingual("Scanned", "स्कैन पूरा हुआ", hindi)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        GlassActionButton(
            label = idleLabel,
            pendingLabel = pendingLabel,
            successLabel = successLabel,
            state = actionState,
            material = GlassMaterial.CLEAR,
            tintColor = if (isScanning) BentoCoralBadge.copy(alpha = 0.24f) else null,
            idleIcon = Icons.Outlined.Refresh,
            resetAfterMs = 2200L,
            onReset = { showScannedSuccess = false },
            onAction = {
                if (isScanning) onStopScan() else onStartScan()
            },
            testTagName = "home_scan_for_cleanups_btn",
            modifier = Modifier.weight(1f)
        )
        AnimatedVisibility(visible = isScanning) {
            GlassIconButton(
                icon = Icons.Rounded.Stop,
                contentDescription = FormatUtils.bilingual("Stop scan", "स्कैन रोकें", hindi),
                onClick = onStopScan,
                tint = BentoCoralBadge,
                testTagName = "home_stop_scan_btn"
            )
        }
    }
}

/**
 * 2x2 Frosted Liquid Glass Bento Cards matching home.html:
 * 20dp glass-bezel surface, left-aligned vertical layout, 40dp circular GlassIconWell with periwinkle icon,
 * titleMedium title, and bodySmall / Spline Sans Mono subtitle.
 */
@Composable
private fun HomeQuickHubQuadrantGrid(
    sleepSubtitle: String,
    tipsSubtitle: String,
    mediaSubtitle: String,
    appsSubtitle: String,
    hindi: Boolean,
    onOpenSleepMode: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenMediaOverview: () -> Unit,
    onOpenAppsOverview: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_hub_grid")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Sleep Mode", "स्लीप मोड", hindi),
                subtitle = sleepSubtitle,
                isMonoSubtitle = false,
                subtitleColor = palette.textMuted,
                icon = Icons.Outlined.Speed,
                testTag = "home_quadrant_sleep_mode",
                onClick = onOpenSleepMode,
                modifier = Modifier.weight(1f)
            )
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Tips", "सुझाव", hindi),
                subtitle = tipsSubtitle,
                isMonoSubtitle = false,
                subtitleColor = palette.textMuted,
                icon = Icons.Outlined.Lightbulb,
                testTag = "home_quadrant_tips",
                onClick = onOpenTips,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Media", "मीडिया", hindi),
                subtitle = mediaSubtitle,
                isMonoSubtitle = true,
                subtitleColor = palette.textMuted,
                icon = Icons.Outlined.PhotoLibrary,
                testTag = "home_quadrant_media",
                onClick = onOpenMediaOverview,
                modifier = Modifier.weight(1f)
            )
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Apps", "ऐप्स", hindi),
                subtitle = appsSubtitle,
                isMonoSubtitle = true,
                subtitleColor = palette.textPrimary,
                icon = Icons.Outlined.Layers,
                testTag = "home_quadrant_apps",
                onClick = onOpenAppsOverview,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HomeQuadrantTile(
    title: String,
    subtitle: String?,
    isMonoSubtitle: Boolean,
    subtitleColor: Color,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(126.dp)
            .nativeSurfaceTile(cornerRadius = 20.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {
                contentDescription = if (!subtitle.isNullOrBlank()) "$title, $subtitle" else title
            }
    ) {
        GlassIconWell(
            icon = icon,
            tint = palette.primary,
            containerSize = 40.dp,
            iconSize = 20.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = if (isMonoSubtitle) MonoMediumStyle else MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
