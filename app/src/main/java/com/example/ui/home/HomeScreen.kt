package com.example.ui.home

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Tab 1 — Home (Storage Overview — OriginOS 7 Optical Frosted Glass Blueprint, Fig 1):
 * - Top bar: "Storage" + single outline Search icon
 * - 1 Hero Frosted Card: Dual thin-stroke rings (Storage + Memory), 3-segment bar, 1 solid sky-blue CTA
 * - 1 REVIEW grouped frosted sheet: Sensitive files + Messaging media
 * - Zero duplicate tiles, zero streak/gamification clutter, zero tips feeds.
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
    val docsAndDownloadsBytes = remember(scanResult.files) {
        scanResult.files
            .filter {
                it.category == FileCategory.DOCUMENTS ||
                    it.category == FileCategory.DOWNLOADS ||
                    it.category == FileCategory.ARCHIVES ||
                    it.category == FileCategory.AUDIO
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Hero Frosted Card: Storage Ring + Memory Ring + 3-Segment Bar + Single Primary CTA
                item {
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
                        }
                    }
                }

                // 2. REVIEW Section — Single Grouped Frosted Sheet (2 Items, Monochrome Icons, 0.5dp Hairline)
                item {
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
