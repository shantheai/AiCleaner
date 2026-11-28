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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.domain.model.AiCoreState
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.RetentionStats
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.SmartRecommendation
import com.example.ui.components.CircularGaugeMeter
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassProgress
import com.example.ui.components.GlassStatusChip
import com.example.ui.components.HonestStatusPill
import com.example.ui.components.HonestStatusTone
import com.example.ui.components.LiquidGlassStorageSmartCard
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.components.StorageSmartCardAccent
import com.example.ui.components.StorageSmartCardData
import com.example.ui.components.StorageSmartCardLayout
import com.example.ui.components.nativeSurfaceTile
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * CCleaner-Inspired Home Dashboard:
 * - Crisp Light Emerald TopAppBar ("AI Cleaner", Search, Quick Scan)
 * - Hero Dual Circular Gauge Card: Storage (StatFs) + Memory RAM (ActivityManager) + Emerald Quick Clean CTA
 * - Actionable Optimization Tips card list derived from real local scan & system state
 * - 2x2 Core Utility Hub Grid (Media Analyzer, App Manager, Storage Map, Safe Trash)
 * - Flat grouped Storage Breakdown rows & Recent Activity footer
 */
@Composable
fun HomeScreen(
    storageSummary: DeviceStorageSummary,
    deviceHealth: DeviceHealthReport = DeviceHealthReport(),
    scanResult: ScanResultSummary,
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
            .filter { it.category == FileCategory.IMAGES || it.category == FileCategory.VIDEOS }
            .sumOf { it.sizeBytes }
    }
    val audioBytes = remember(scanResult.files) {
        scanResult.files.filter { it.category == FileCategory.AUDIO }.sumOf { it.sizeBytes }
    }
    val docsAndDownloadsBytes = remember(scanResult.files) {
        scanResult.files
            .filter { it.category == FileCategory.DOCUMENTS || it.category == FileCategory.DOWNLOADS || it.category == FileCategory.ARCHIVES }
            .sumOf { it.sizeBytes }
    }
    val downloadsFiles = remember(scanResult.files) {
        scanResult.files.filter { it.category == FileCategory.DOWNLOADS }
    }
    val largeFiles = remember(scanResult.files) {
        scanResult.files.filter { it.sizeBytes >= 20L * 1024L * 1024L }
    }
    val junkFiles = remember(scanResult.files) { scanResult.safeFiles }
    val dupSavings = remember(scanResult.duplicateGroups) {
        scanResult.duplicateGroups.sumOf { it.potentialSavingsBytes }
    }
    val similarSavings = remember(scanResult.similarMediaGroups) {
        scanResult.similarMediaGroups.sumOf { g ->
            g.files.filter { it.id != g.bestPickFileId }.sumOf { it.sizeBytes }
        }
    }

    val accountedBytes = mediaBytes + audioBytes + docsAndDownloadsBytes
    val otherUsedBytes = (storageSummary.usedBytes - accountedBytes).coerceAtLeast(0L)

    val barSegments = remember(mediaBytes, audioBytes, docsAndDownloadsBytes, otherUsedBytes, scanResult.hasCompletedScan, palette) {
        if (!scanResult.hasCompletedScan) {
            emptyList()
        } else {
            listOf(
                StorageBarSegment("Media", mediaBytes, palette.secondary),
                StorageBarSegment("Docs", docsAndDownloadsBytes, palette.warning),
                StorageBarSegment("Audio", audioBytes, palette.primary),
                StorageBarSegment("Other", otherUsedBytes, palette.textMuted.copy(alpha = 0.50f))
            )
        }
    }

    val hasRamTelemetry = deviceHealth.totalRamBytes > 0L
    val usedRamBytes = (deviceHealth.totalRamBytes - deviceHealth.availableRamBytes).coerceAtLeast(0L)
    val ramUsedPercent = if (hasRamTelemetry) {
        ((usedRamBytes.toDouble() / deviceHealth.totalRamBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    val topTips = remember(recommendations) { recommendations.take(3) }
    val hasHistory = latestScan != null || latestClean != null || totalBytesFreed > 0L

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = "AI Cleaner",
            actions = {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search files and apps",
                        tint = palette.textPrimary
                    )
                }
                IconButton(
                    onClick = onSmartCleanClick,
                    modifier = Modifier.testTag("home_quick_scan_icon")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Quick scan",
                        tint = palette.primary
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. CCleaner-Style Dual Circular Gauge Card (Storage + Live RAM) + Emerald Quick Clean CTA
                item {
                    NativeGroupedSection(
                        modifier = Modifier.testTag("home_storage_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            // Pattern 1: Calm Honest Status State Machine Header
                            val (statusLabel, statusTone) = when {
                                storageSummary.usedPercent >= 88 ->
                                    FormatUtils.bilingual("Storage running low", "स्टोरेज कम है", hindi) to HonestStatusTone.ATTENTION
                                scanResult.hasCompletedScan && scanResult.potentiallyRecoverableBytes > 0L ->
                                    "${FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes)} ${FormatUtils.bilingual("reclaimable", "समीक्षा योग्य", hindi)}" to HonestStatusTone.OPTIMIZATION_READY
                                scanResult.hasCompletedScan ->
                                    FormatUtils.bilingual("Storage verified clean", "स्टोरेज साफ़ है", hindi) to HonestStatusTone.HEALTHY
                                else ->
                                    FormatUtils.bilingual("Storage healthy", "स्टोरेज स्वस्थ है", hindi) to HonestStatusTone.HEALTHY
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                            ) {
                                HonestStatusPill(
                                    label = statusLabel,
                                    tone = statusTone,
                                    modifier = Modifier.testTag("home_honest_status_pill")
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = FormatUtils.bilingual("Offline", "ऑफ़लाइन", hindi),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularGaugeMeter(
                                    title = FormatUtils.bilingual("Storage", "स्टोरेज", hindi),
                                    percent = storageSummary.usedPercent,
                                    usedLabel = "${FormatUtils.formatBytes(storageSummary.usedBytes)} / ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                                    secondaryLabel = "${FormatUtils.formatBytes(storageSummary.freeBytes)} ${FormatUtils.bilingual("free", "खाली", hindi)}",
                                    accentColor = palette.secondary,
                                    onClick = onOpenStorage,
                                    testTagName = "home_storage_gauge",
                                    modifier = Modifier.weight(1f)
                                )

                                if (hasRamTelemetry) {
                                    VerticalDivider(
                                        thickness = 1.dp,
                                        color = palette.glassBorder,
                                        modifier = Modifier
                                            .height(124.dp)
                                            .padding(horizontal = 4.dp)
                                    )
                                    CircularGaugeMeter(
                                        title = FormatUtils.bilingual("Memory (RAM)", "मेमोरी (RAM)", hindi),
                                        percent = ramUsedPercent,
                                        usedLabel = "${FormatUtils.formatBytes(usedRamBytes)} / ${FormatUtils.formatBytes(deviceHealth.totalRamBytes)}",
                                        secondaryLabel = "${FormatUtils.formatBytes(deviceHealth.availableRamBytes)} ${FormatUtils.bilingual("avail.", "उपलब्ध", hindi)}",
                                        accentColor = palette.primary,
                                        onClick = onOpenDeviceHealth,
                                        testTagName = "home_ram_row",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            if (barSegments.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                SegmentedStorageBar(
                                    segments = barSegments,
                                    usedFraction = storageSummary.usedPercent / 100f,
                                    height = 8.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    StorageLegendDot("Media ${FormatUtils.formatBytes(mediaBytes)}", palette.secondary)
                                    StorageLegendDot("Docs ${FormatUtils.formatBytes(docsAndDownloadsBytes)}", palette.warning)
                                    StorageLegendDot("Audio", palette.primary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (latestScan != null) {
                                    "Last scan ${FormatUtils.formatTimestamp(latestScan.timestampMs)} • Tap either gauge for live diagnostics"
                                } else {
                                    "Real on-device StatFs & RAM telemetry • Tap either gauge for details"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = palette.glassBorder)

                        Box(modifier = Modifier.padding(16.dp)) {
                            GlassCTA(
                                text = if (scanResult.hasCompletedScan && scanResult.potentiallyRecoverableBytes > 0L) {
                                    "${FormatUtils.bilingual("Finish Cleaning", "क्लीन पूरा करें", hindi)} • ${FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes)}"
                                } else {
                                    FormatUtils.bilingual("Quick Clean", "क्विक क्लीन", hindi)
                                },
                                icon = Icons.Rounded.CleaningServices,
                                onClick = onSmartCleanClick,
                                testTagName = "home_smart_clean_cta"
                            )
                        }
                    }
                }

                // 1B. Cleanup Streak & Lifetime Milestone Strip
                item {
                    val effectiveLifetimeBytes = maxOf(totalBytesFreed, retentionStats.lifetimeBytesReclaimed)
                    val displayStats = retentionStats.copy(lifetimeBytesReclaimed = effectiveLifetimeBytes)
                    val nextGoal = displayStats.nextMilestone
                    NativeGroupedSection(
                        modifier = Modifier
                            .clickable(onClick = onOpenCleaningHistory)
                            .testTag("home_streak_milestone_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.14f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Cleanup streak",
                                            tint = palette.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (displayStats.currentWeeklyStreak > 0) {
                                                "${displayStats.currentWeeklyStreak}-Week Cleanup Streak • ${displayStats.currentMilestone.title}"
                                            } else {
                                                "Start Your Cleanup Streak • ${displayStats.currentMilestone.title}"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (effectiveLifetimeBytes > 0L) {
                                                "${FormatUtils.formatBytes(effectiveLifetimeBytes)} reclaimed lifetime • ${displayStats.totalSessionsCompleted} session(s)"
                                            } else {
                                                "Clean junk, swipe photos, or compress videos to unlock 100 MB & 1 GB milestones"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.primaryContainer)
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = displayStats.currentMilestone.badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.onPrimaryContainer
                                    )
                                }
                            }
                            if (nextGoal != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassProgress(
                                    progress = displayStats.progressToNextMilestone.coerceIn(0.03f, 1f),
                                    height = 7.dp
                                )
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Next milestone: ${nextGoal.title} (${nextGoal.badgeLabel})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "${(displayStats.progressToNextMilestone * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. CCleaner-Style Optimization Tips Feed (Real Scan & Permission Recommendations)
                if (topTips.isNotEmpty()) {
                    item {
                        NativeSectionHeader(FormatUtils.bilingual("Tips", "सुझाव", hindi))
                    }
                    item {
                        NativeGroupedSection {
                            topTips.forEachIndexed { idx, tip ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onRecommendationClick(tip) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("recommendation_${tip.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lightbulb,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tip.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tip.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    GlassStatusChip(
                                        riskLevel = tip.riskLevel,
                                        customLabel = tip.sizeLabel
                                    )
                                }
                                if (idx < topTips.lastIndex) {
                                    NativeInsetDivider()
                                }
                            }
                        }
                    }
                }

                // 3. CCleaner 2x2 Core Hub Grid (Media Analyzer, App Manager, Storage Overview, Safe Trash)
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Quick access", "त्वरित टूल्स", hindi))
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HomeHubTile(
                                title = FormatUtils.bilingual("Swipe Studio", "स्वाइप स्टूडियो", hindi),
                                metric = "Swipe photos fast",
                                icon = Icons.Rounded.Swipe,
                                iconTint = palette.primary,
                                onClick = onOpenSwipeReview,
                                testTagName = "home_tile_swipe_studio",
                                modifier = Modifier.weight(1f)
                            )
                            HomeHubTile(
                                title = FormatUtils.bilingual("Video Compressor", "वीडियो कंप्रेसर", hindi),
                                metric = "Media3 HD / HEVC",
                                icon = Icons.Rounded.VideoLibrary,
                                iconTint = palette.secondary,
                                onClick = onOpenCompressor,
                                testTagName = "home_tile_video_compressor",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HomeHubTile(
                                title = FormatUtils.bilingual("Media Analyzer", "मीडिया एनालाइज़र", hindi),
                                metric = if (scanResult.hasCompletedScan && similarSavings > 0L) {
                                    FormatUtils.formatBytes(similarSavings)
                                } else if (scanResult.hasCompletedScan) {
                                    "${scanResult.similarMediaGroups.size} burst group(s)"
                                } else {
                                    "Photos & bursts"
                                },
                                icon = Icons.Outlined.PhotoLibrary,
                                iconTint = palette.secondary,
                                onClick = onOpenSimilar,
                                testTagName = "home_row_similar",
                                modifier = Modifier.weight(1f)
                            )
                            HomeHubTile(
                                title = FormatUtils.bilingual("App Manager", "ऐप मैनेजर", hindi),
                                metric = if (totalAppCacheBytes > 0L) {
                                    "${FormatUtils.formatBytes(totalAppCacheBytes)} cache"
                                } else {
                                    "Guided cache"
                                },
                                icon = Icons.Outlined.Apps,
                                iconTint = palette.primary,
                                onClick = onOpenOneTapCache,
                                testTagName = "home_tool_one_tap_cache",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            HomeHubTile(
                                title = FormatUtils.bilingual("Storage Overview", "स्टोरेज ओवरव्यू", hindi),
                                metric = "${storageSummary.usedPercent}% used",
                                icon = Icons.Outlined.PieChart,
                                iconTint = palette.secondary,
                                onClick = onOpenStorage,
                                testTagName = "home_tile_storage_map",
                                modifier = Modifier.weight(1f)
                            )
                            HomeHubTile(
                                title = FormatUtils.bilingual("Safe Trash", "सेफ़ ट्रैश", hindi),
                                metric = if (trashItemCount > 0) "$trashItemCount recoverable" else "0 items",
                                icon = Icons.Outlined.RestoreFromTrash,
                                iconTint = palette.warning,
                                onClick = onOpenTrashVault,
                                testTagName = "home_tool_trash",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 4. Liquid Glass Storage Smart Cards — Cleanup Categories (Expanded Row Mode)
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Cleanup categories", "क्लीनअप श्रेणियां", hindi))
                }

                item {
                    val usedDenominator = storageSummary.usedBytes.coerceAtLeast(1L).toFloat()
                    val downloadsTotalBytes = remember(downloadsFiles) { downloadsFiles.sumOf { it.sizeBytes } }
                    val largeTotalBytes = remember(largeFiles) { largeFiles.sumOf { it.sizeBytes } }
                    val scanned = scanResult.hasCompletedScan

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassStorageSmartCard(
                            data = StorageSmartCardData(
                                title = FormatUtils.bilingual("Temporary & Residual Junk", "अस्थायी और जंक फ़ाइलें", hindi),
                                sizeLabel = if (scanned) FormatUtils.formatBytes(scanResult.safeToCleanBytes) else "",
                                subtitle = if (scanned) {
                                    "${junkFiles.size} safe item(s) ready to review"
                                } else {
                                    "Run Quick Clean to detect temporary clutter"
                                },
                                icon = Icons.Outlined.DeleteOutline,
                                accent = StorageSmartCardAccent.PRIMARY,
                                storageShareFraction = if (scanned) scanResult.safeToCleanBytes / usedDenominator else 0f,
                                reclaimableBadge = if (scanned && scanResult.safeToCleanBytes > 0L) "Safe" else null,
                                hasScanData = scanned,
                                testTag = "home_row_junk"
                            ),
                            layout = StorageSmartCardLayout.EXPANDED_ROW,
                            onClick = onSmartCleanClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LiquidGlassStorageSmartCard(
                            data = StorageSmartCardData(
                                title = FormatUtils.bilingual("Downloads", "डाउनलोड्स", hindi),
                                sizeLabel = if (scanned) FormatUtils.formatBytes(downloadsTotalBytes) else "",
                                subtitle = if (scanned) {
                                    "${downloadsFiles.size} file(s) in Downloads"
                                } else {
                                    "Inspect downloaded files & leftover APKs"
                                },
                                icon = Icons.Outlined.Download,
                                accent = StorageSmartCardAccent.SECONDARY,
                                storageShareFraction = if (scanned) downloadsTotalBytes / usedDenominator else 0f,
                                reclaimableBadge = if (scanned && downloadsFiles.isNotEmpty()) "Review" else null,
                                hasScanData = scanned,
                                testTag = "home_row_downloads"
                            ),
                            layout = StorageSmartCardLayout.EXPANDED_ROW,
                            onClick = onOpenDownloads,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LiquidGlassStorageSmartCard(
                            data = StorageSmartCardData(
                                title = FormatUtils.bilingual("Large Files", "बड़ी फ़ाइलें", hindi),
                                sizeLabel = if (scanned) FormatUtils.formatBytes(largeTotalBytes) else "",
                                subtitle = if (scanned) {
                                    "${largeFiles.size} file(s) over 20 MB"
                                } else {
                                    "Spot large videos, archives & recordings"
                                },
                                icon = Icons.Outlined.Storage,
                                accent = StorageSmartCardAccent.WARNING,
                                storageShareFraction = if (scanned) largeTotalBytes / usedDenominator else 0f,
                                reclaimableBadge = if (scanned && largeFiles.isNotEmpty()) "${largeFiles.size} large" else null,
                                hasScanData = scanned,
                                testTag = "home_row_large_files"
                            ),
                            layout = StorageSmartCardLayout.EXPANDED_ROW,
                            onClick = onOpenLargeFiles,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LiquidGlassStorageSmartCard(
                            data = StorageSmartCardData(
                                title = FormatUtils.bilingual("Duplicate Files", "डुप्लिकेट फ़ाइलें", hindi),
                                sizeLabel = if (scanned && dupSavings > 0L) FormatUtils.formatBytes(dupSavings) else if (scanned) "0 B" else "",
                                subtitle = if (scanned) {
                                    "${scanResult.duplicateGroups.size} exact duplicate group(s)"
                                } else {
                                    "Compare exact copies with original kept safe"
                                },
                                icon = Icons.Outlined.FileCopy,
                                accent = StorageSmartCardAccent.SECONDARY,
                                storageShareFraction = if (scanned) dupSavings / usedDenominator else 0f,
                                reclaimableBadge = if (scanned && dupSavings > 0L) "Save ${FormatUtils.formatBytes(dupSavings)}" else null,
                                hasScanData = scanned,
                                testTag = "home_row_duplicates"
                            ),
                            layout = StorageSmartCardLayout.EXPANDED_ROW,
                            onClick = onOpenDuplicates,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // 5. Conditional Recent Activity Footer
                if (hasHistory) {
                    item {
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Cleaning History", "क्लीनिंग हिस्ट्री", hindi),
                                subtitle = buildString {
                                    if (latestScan != null) {
                                        append("Last scan ")
                                        append(FormatUtils.formatTimestamp(latestScan.timestampMs))
                                    }
                                    if (totalBytesFreed > 0L) {
                                        if (isNotEmpty()) append(" • ")
                                        append("Freed ")
                                        append(FormatUtils.formatBytes(totalBytesFreed))
                                        val count = if (totalFilesRemoved > 0) totalFilesRemoved else (latestClean?.filesRemoved ?: 0)
                                        if (count > 0) append(" ($count items)")
                                    }
                                }.ifBlank { "View past scans and cleanup reports" },
                                icon = Icons.Outlined.History,
                                iconTint = palette.textMuted,
                                onClick = onOpenCleaningHistory,
                                testTagName = "home_cleaning_history_footer"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHubTile(
    title: String,
    metric: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .nativeSurfaceTile(cornerRadius = 16.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag(testTagName)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title, $metric"
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = if (palette.isDark) 0.16f else 0.11f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = metric,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StorageLegendDot(label: String, color: Color) {
    val palette = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1
        )
    }
}
