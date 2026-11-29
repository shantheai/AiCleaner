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
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.domain.model.FileCategory
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RetentionStats
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.SmartRecommendation
import com.example.ui.components.CircularGaugeMeter
import com.example.ui.components.GlassCTA
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.theme.BentoCoralBadge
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
            val used = storageSummary.usedBytes.coerceAtLeast(1L)
            listOf(
                StorageBarSegment("Used", (used * 0.55).toLong(), palette.primary),
                StorageBarSegment("Apps", (used * 0.25).toLong(), palette.secondary),
                StorageBarSegment("System", (used * 0.20).toLong(), Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.30f))
            )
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
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search files",
                        tint = palette.textPrimary
                    )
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
                                        onClick = onOpenDeviceHealth,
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
                                height = 6.dp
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

                // 3. REVIEW Section — Single Grouped Frosted Sheet (Sensitive files + Messaging media)
                item(key = "home_review_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Review", "समीक्षा", hindi))
                        NativeGroupedSection(modifier = Modifier.testTag("home_review_sheet")) {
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
    val pillShape = RoundedCornerShape(100.dp)
    val isScanning = scanProgress.isScanning
    val borderColor = if (isScanning) BentoCoralBadge.copy(alpha = 0.6f) else palette.glassBorder
    val bgColor = if (isScanning) {
        BentoCoralBadge.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
    } else {
        palette.glassElevated
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(pillShape)
            .background(bgColor)
            .border(0.75.dp, borderColor, pillShape)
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
                tint = palette.primary,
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
 * Unified 2x2 Frosted Quadrant Hub matching Screenshot 2 (Sleep Mode, Tips, Media + X GB, Apps + Y GB),
 * layered cleanly in Ai Cleaner's Deep Liquid Glass surface system with 0.5dp cross-hairline dividers.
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
    val palette = LocalGlassPalette.current
    val dividerColor = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.glassBorder

    NativeGroupedSection(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_quick_hub_grid")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Row: Sleep Mode | Tips
            Row(
                verticalAlignment = Alignment.CenterVertically,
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
                VerticalDivider(
                    thickness = 0.5.dp,
                    color = dividerColor,
                    modifier = Modifier.height(132.dp)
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

            HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

            // Bottom Row: Media (+ X GB) | Apps (+ Y GB)
            Row(
                verticalAlignment = Alignment.CenterVertically,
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
                VerticalDivider(
                    thickness = 0.5.dp,
                    color = dividerColor,
                    modifier = Modifier.height(138.dp)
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
    val badgeBg = if (palette.isDark) Color.White.copy(alpha = 0.11f) else palette.glassElevated

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(if (subtitle != null) 138.dp else 132.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {
                contentDescription = if (!subtitle.isNullOrBlank()) "$title, $subtitle" else title
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(badgeBg)
                .border(0.5.dp, palette.glassBorder, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
