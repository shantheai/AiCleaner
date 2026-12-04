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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.domain.model.HeavyForgottenApp
import com.example.domain.model.HonestMotivationSummary
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RetentionStats
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.SmartRecommendation
import com.example.scanner.DuplicateWatchEvaluator
import com.example.ui.components.CircularGaugeMeter
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.components.nativeSurfaceTile
import com.example.ui.theme.BentoCoralBadge
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Tab 1 — Home (Storage Overview + Repeatable Cleanup Scan + 2x2 Quick-Hub Grid):
 * - Top bar: "Storage" + outline Search icon
 * - Hero Frosted Card: Storage & Memory rings, 3-segment bar, Primary Clean CTA + Repeatable "Scan for cleanups" pill
 * - Unified 2x2 Frosted Quick-Hub Grid (Sleep Mode, Tips, Media + X GB, Apps + Y GB)
 * - Review grouped frosted sheet (Sensitive files + Messaging media)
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
    heavyForgottenApps: List<HeavyForgottenApp> = emptyList(),
    hasUsageAccess: Boolean = false,
    onDismissDuplicateWatch: () -> Unit = {},
    onUninstallApp: (String) -> Unit = {},
    onOpenAppInfo: (String) -> Unit = {},
    onRequestUsageAccess: () -> Unit = {},
    onOpenDemystifyOther: () -> Unit = {},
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
    val messengerBytes = remember(scanResult.files) {
        scanResult.messengerFiles.sumOf { it.sizeBytes }
    }
    val sensitiveCount = scanResult.sensitiveDocCandidates.size

    val otherUsedBytes = (storageSummary.usedBytes - mediaBytes - docsAndDownloadsBytes).coerceAtLeast(0L)
    val barSegments = remember(mediaBytes, docsAndDownloadsBytes, otherUsedBytes, scanResult.hasCompletedScan, palette) {
        if (scanResult.hasCompletedScan && (mediaBytes > 0L || docsAndDownloadsBytes > 0L)) {
            listOf(
                StorageBarSegment("Media", mediaBytes, palette.primary),
                StorageBarSegment("Files", docsAndDownloadsBytes, palette.secondary),
                StorageBarSegment("System", otherUsedBytes, Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.35f))
            )
        } else {
            val used = storageSummary.usedBytes.coerceAtLeast(0L)
            if (used > 0L) {
                listOf(StorageBarSegment("Used", used, palette.primary))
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
                                .padding(horizontal = 18.dp, vertical = 20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularGaugeMeter(
                                    title = FormatUtils.bilingual("Storage", "स्टोरेज", hindi),
                                    percent = storageSummary.usedPercent,
                                    usedLabel = "${FormatUtils.formatBytes(storageSummary.usedBytes)} of ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                                    secondaryLabel = "",
                                    accentColor = palette.primary,
                                    onClick = onOpenStorage,
                                    testTagName = "home_storage_gauge",
                                    ringSize = 108.dp,
                                    modifier = Modifier.weight(1f)
                                )

                                if (hasRamTelemetry) {
                                    VerticalDivider(
                                        thickness = 0.5.dp,
                                        color = if (palette.isDark) Color.White.copy(alpha = 0.10f) else palette.glassBorder,
                                        modifier = Modifier
                                            .height(116.dp)
                                            .padding(horizontal = 4.dp)
                                    )
                                    CircularGaugeMeter(
                                        title = FormatUtils.bilingual("Memory", "मेमोरी", hindi),
                                        percent = ramUsedPercent,
                                        usedLabel = "${FormatUtils.formatBytes(usedRamBytes)} of ${FormatUtils.formatBytes(deviceHealth.totalRamBytes)}",
                                        secondaryLabel = "",
                                        accentColor = palette.secondary,
                                        onClick = onOpenMemoryInspector,
                                        testTagName = "home_ram_row",
                                        ringSize = 108.dp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            SegmentedStorageBar(
                                segments = barSegments,
                                usedFraction = storageSummary.usedPercent / 100f,
                                height = 8.dp
                            )

                            Spacer(modifier = Modifier.height(20.dp))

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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Secondary Repeatable Scan for Cleanups Pill (users can tap as many times as they want)
                            RepeatableScanPillButton(
                                scanProgress = scanProgress,
                                hasCompletedScan = scanResult.hasCompletedScan,
                                hindi = hindi,
                                onStartScan = onScanForCleanupsClick,
                                onStopScan = onStopScanClick
                            )

                            // Honest-Motivation Layer + Transparent Tagline
                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.glassBorder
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(palette.success.copy(alpha = 0.14f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("home_weekly_streak_pill")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = palette.success,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${honestMotivation.currentWeeklyStreak}w",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = palette.success
                                            )
                                        }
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
                                    IconButton(
                                        onClick = onDismissDuplicateWatch,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_duplicate_watch_dismiss")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = FormatUtils.bilingual("Dismiss duplicate alert", "अलर्ट बंद करें", hindi),
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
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
                                    TextButton(
                                        onClick = onOpenDuplicates,
                                        modifier = Modifier.testTag("home_duplicate_watch_review_btn")
                                    ) {
                                        Text(
                                            text = FormatUtils.bilingual("Review duplicates", "डुप्लीकेट देखें", hindi),
                                            color = palette.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Unified 2x2 Frosted Quick-Hub Grid below the Clean/Scan buttons (Screenshot 2 layout)
                item(key = "home_quick_hub_2x2") {
                    HomeQuickHubQuadrantGrid(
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

                // 2b. "Heavy + Forgotten" 90+ Day Unused Apps Card
                if (heavyForgottenApps.isNotEmpty() || !hasUsageAccess) {
                    item(key = "home_heavy_forgotten_apps") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                NativeSectionHeader(
                                    FormatUtils.bilingual("Heavy + Forgotten (90+ days)", "भारी और भुलाए गए ऐप्स (90+ दिन)", hindi)
                                )
                                if (heavyForgottenApps.isNotEmpty()) {
                                    TextButton(
                                        onClick = onOpenAppsOverview,
                                        modifier = Modifier.testTag("home_heavy_forgotten_see_all")
                                    ) {
                                        Text(
                                            text = FormatUtils.bilingual("See all", "सभी देखें", hindi),
                                            color = palette.primary,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                            NativeGroupedSection(modifier = Modifier.testTag("home_heavy_forgotten_card")) {
                                if (!hasUsageAccess && heavyForgottenApps.isEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.HourglassEmpty,
                                                contentDescription = null,
                                                tint = palette.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = FormatUtils.bilingual(
                                                    "Spot large apps untouched for 90+ days",
                                                    "90+ दिनों से उपयोग न किए गए बड़े ऐप्स पहचानें",
                                                    hindi
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = palette.textPrimary
                                            )
                                        }
                                        Text(
                                            text = FormatUtils.bilingual(
                                                "Grant optional Usage Access to rank forgotten apps by size and uninstall directly.",
                                                "साइज के अनुसार भुलाए गए ऐप्स देखने के लिए वैकल्पिक यूसेज एक्सेस दें।",
                                                hindi
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                        OutlinedButton(
                                            onClick = onRequestUsageAccess,
                                            modifier = Modifier.testTag("home_heavy_forgotten_grant_usage")
                                        ) {
                                            Text(
                                                text = FormatUtils.bilingual("Enable Usage Access", "यूसेज एक्सेस चालू करें", hindi),
                                                color = palette.primary
                                            )
                                        }
                                    }
                                } else {
                                    heavyForgottenApps.take(3).forEachIndexed { idx, item ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                                .testTag("home_heavy_forgotten_row_${item.app.packageName}")
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.app.appName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${item.daysUnused}d ${FormatUtils.bilingual("unused", "अप्रयुक्त", hindi)} · ${FormatUtils.formatBytes(item.app.totalReportedBytes)}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                    color = palette.textMuted
                                                )
                                            }
                                            IconButton(
                                                onClick = { onOpenAppInfo(item.app.packageName) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("home_forgotten_info_${item.app.packageName}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Info,
                                                    contentDescription = "App Info for ${item.app.appName}",
                                                    tint = palette.textMuted,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onUninstallApp(item.app.packageName) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("home_forgotten_uninstall_${item.app.packageName}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Uninstall ${item.app.appName}",
                                                    tint = palette.danger,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        if (idx < heavyForgottenApps.take(3).lastIndex) {
                                            NativeInsetDivider(startIndent = 14.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. REVIEW Section — Single Grouped Frosted Sheet (Demystify Other + Sensitive files + Messaging media)
                item(key = "home_review_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Review", "समीक्षा", hindi))
                        NativeGroupedSection(modifier = Modifier.testTag("home_review_sheet")) {
                            val otherFilesCount = scanResult.files.count { it.category == FileCategory.OTHER }
                            val otherBytes = scanResult.files
                                .filter { it.category == FileCategory.OTHER }
                                .sumOf { it.sizeBytes }
                            NativeListRow(
                                title = FormatUtils.bilingual("Demystify \"Other\"", "\"अन्य\" स्टोरेज समझें", hindi),
                                subtitle = if (scanResult.hasCompletedScan && otherFilesCount > 0) {
                                    FormatUtils.bilingual(
                                        "$otherFilesCount items • See true formats & why they exist",
                                        "$otherFilesCount फ़ाइलें • वास्तविक फ़ॉर्मेट और कारण देखें",
                                        hindi
                                    )
                                } else {
                                    FormatUtils.bilingual(
                                        "Inspect unknown files with binary header checks",
                                        "बाइनरी हेडर जांच से अज्ञात फ़ाइलें पहचानें",
                                        hindi
                                    )
                                },
                                icon = Icons.Outlined.FolderOpen,
                                iconTint = palette.textPrimary,
                                trailingText = if (scanResult.hasCompletedScan && otherBytes > 0L) {
                                    FormatUtils.formatBytes(otherBytes)
                                } else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenDemystifyOther,
                                testTagName = "home_review_demystify_other"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Sensitive files", "संवेदनशील फ़ाइलें", hindi),
                                subtitle = if (scanResult.hasCompletedScan) {
                                    if (sensitiveCount > 0) "$sensitiveCount items to protect" else "No sensitive items flagged"
                                } else {
                                    "Inspect IDs, receipts & screenshots"
                                },
                                icon = Icons.Outlined.Shield,
                                iconTint = palette.textPrimary,
                                trailingText = if (scanResult.hasCompletedScan && sensitiveCount > 0) "$sensitiveCount" else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenPrivacyToolkit,
                                testTagName = "home_review_sensitive"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Messaging media", "मैसेजिंग मीडिया", hindi),
                                subtitle = if (scanResult.hasCompletedScan) {
                                    if (messengerBytes > 0L) "${scanResult.messengerFiles.size} shared files" else "No shared clutter found"
                                } else {
                                    "Review shared photos & voice notes"
                                },
                                icon = Icons.Outlined.Forum,
                                iconTint = palette.textPrimary,
                                trailingText = if (scanResult.hasCompletedScan && messengerBytes > 0L) {
                                    FormatUtils.formatBytes(messengerBytes)
                                } else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenMessenger,
                                testTagName = "home_review_messaging"
                            )
                        }
                    }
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
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val pillShape = RoundedCornerShape(100.dp)
    val isScanning = scanProgress.isScanning
    val borderColor = if (isScanning) BentoCoralBadge.copy(alpha = 0.6f) else palette.glassBorder
    val bgColor = if (isScanning) {
        BentoCoralBadge.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
    } else {
        palette.glassElevated
    }

    val surfaceModifier = if (useGlass && !isScanning) {
        Modifier.deepLiquidGlassSurface(shape = pillShape, elevated = true)
    } else if (useGlass && isScanning) {
        Modifier.deepLiquidGlassSurface(shape = pillShape, elevated = true, accentBorder = BentoCoralBadge)
    } else {
        Modifier
            .clip(pillShape)
            .background(bgColor)
            .border(0.75.dp, borderColor, pillShape)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .then(surfaceModifier)
            .clickable(
                role = Role.Button,
                onClick = { if (isScanning) onStopScan() else onStartScan() }
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("home_scan_for_cleanups_btn")
            .semantics(mergeDescendants = true) {
                contentDescription = if (isScanning) {
                    "Scanning in progress, tap to stop"
                } else {
                    "Scan for cleanups"
                }
            }
    ) {
        if (isScanning) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = palette.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "${FormatUtils.bilingual("Scanning", "स्कैन हो रहा है", hindi)} · ${scanProgress.filesChecked} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = FormatUtils.bilingual("Stop scan", "स्कैन रोकें", hindi),
                tint = BentoCoralBadge,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = if (useGlass) palette.textPrimary else palette.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasCompletedScan) {
                    FormatUtils.bilingual("Scan again for cleanups", "क्लीनअप के लिए फिर से स्कैन करें", hindi)
                } else {
                    FormatUtils.bilingual("Scan for cleanups", "क्लीनअप के लिए स्कैन करें", hindi)
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 4 Separate Floating 2x2 Liquid Glass Bento Cards (Sleep Mode, Tips, Media + X GB, Apps + Y GB)
 * with 12dp breathing gaps and circular frosted icon orbs.
 */
@Composable
private fun HomeQuickHubQuadrantGrid(
    mediaSubtitle: String,
    appsSubtitle: String,
    hindi: Boolean,
    onOpenSleepMode: () -> Unit,
    onOpenTips: () -> Unit,
    onOpenMediaOverview: () -> Unit,
    onOpenAppsOverview: () -> Unit
) {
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
                subtitle = null,
                icon = Icons.Outlined.Speed,
                testTag = "home_quadrant_sleep_mode",
                onClick = onOpenSleepMode,
                modifier = Modifier.weight(1f)
            )
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Tips", "सुझाव", hindi),
                subtitle = null,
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
                icon = Icons.Outlined.PhotoLibrary,
                testTag = "home_quadrant_media",
                onClick = onOpenMediaOverview,
                modifier = Modifier.weight(1f)
            )
            HomeQuadrantTile(
                title = FormatUtils.bilingual("Apps", "ऐप्स", hindi),
                subtitle = appsSubtitle,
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
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency

    val iconOrbModifier = if (useGlass) {
        Modifier
            .size(54.dp)
            .deepLiquidGlassSurface(shape = CircleShape, elevated = true)
    } else {
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(palette.glassElevated)
            .border(0.75.dp, palette.glassBorder, CircleShape)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(if (subtitle != null) 142.dp else 132.dp)
            .nativeSurfaceTile(cornerRadius = 26.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {
                contentDescription = if (!subtitle.isNullOrBlank()) "$title, $subtitle" else title
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = iconOrbModifier
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
