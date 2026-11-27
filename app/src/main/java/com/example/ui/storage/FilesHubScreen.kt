package com.example.ui.storage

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.example.data.database.GrantedFolderEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScanResultSummary
import com.example.ui.components.GlassCTA
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.components.nativeSurfaceTile
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class FileHubCategoryTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Files by Google-Inspired Native Browse Hub:
 * - Clean TopAppBar + pill-shaped search bar
 * - Flat 2-column category grid with plain 24dp icons (zero squircle boxes)
 * - Grouped storage & management rows (Folder Explorer, Apps, Clutter Hub, Safe Trash)
 * - Recent files grouped list when indexed
 */
@Composable
fun FilesHubScreen(
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary,
    installedApps: List<InstalledAppInfo>,
    grantedFolders: List<GrantedFolderEntity>,
    hasFullStorageAccess: Boolean,
    trashItemCount: Int = 0,
    hindi: Boolean,
    onOpenSearch: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenVideoCleaner: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onOpenDuplicates: () -> Unit = {},
    onOpenSimilarMedia: () -> Unit = {},
    onOpenSwipeReview: () -> Unit = {},
    onOpenCompressor: () -> Unit = {},
    onOpenClutterHub: () -> Unit = {},
    onOpenTrashVault: () -> Unit = {},
    onOpenFolderExplorer: () -> Unit,
    onOpenAppsManager: () -> Unit,
    onGrantFolder: () -> Unit,
    onPickPhotos: () -> Unit,
    onRunSmartScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    val images = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.IMAGES } }
    val videos = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.VIDEOS } }
    val audio = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.AUDIO } }
    val documents = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.DOCUMENTS } }
    val downloads = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.DOWNLOADS } }
    val archives = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.ARCHIVES } }
    val largeFiles = remember(scanResult.files) {
        scanResult.files.filter { it.sizeBytes >= 20L * 1024L * 1024L }.sortedByDescending { it.sizeBytes }
    }
    val recentFiles = remember(scanResult.files) {
        scanResult.files.sortedByDescending { it.lastModifiedMs }.take(6)
    }

    val scanned = scanResult.hasCompletedScan
    val categoryTiles = remember(
        scanned, images.size, videos.size, audio.size, documents.size,
        downloads.size, archives.size, largeFiles.size, scanResult.duplicateGroups.size, palette
    ) {
        listOf(
            FileHubCategoryTile(
                title = "Images",
                subtitle = if (scanned) "${images.size} • ${FormatUtils.formatBytes(images.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.Image,
                tint = palette.primary,
                testTag = "files_hub_images",
                onClick = { onOpenCategory(FileCategory.IMAGES) }
            ),
            FileHubCategoryTile(
                title = "Videos",
                subtitle = if (scanned) "${videos.size} • ${FormatUtils.formatBytes(videos.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.VideoLibrary,
                tint = palette.secondary,
                testTag = "files_hub_videos",
                onClick = onOpenVideoCleaner
            ),
            FileHubCategoryTile(
                title = "Audio",
                subtitle = if (scanned) "${audio.size} • ${FormatUtils.formatBytes(audio.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.AudioFile,
                tint = palette.success,
                testTag = "files_hub_audio",
                onClick = { onOpenCategory(FileCategory.AUDIO) }
            ),
            FileHubCategoryTile(
                title = "Documents",
                subtitle = if (scanned) "${documents.size} • ${FormatUtils.formatBytes(documents.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.Description,
                tint = palette.warning,
                testTag = "files_hub_docs",
                onClick = { onOpenCategory(FileCategory.DOCUMENTS) }
            ),
            FileHubCategoryTile(
                title = "Downloads",
                subtitle = if (scanned) "${downloads.size} • ${FormatUtils.formatBytes(downloads.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.Download,
                tint = palette.primary,
                testTag = "files_hub_downloads",
                onClick = onOpenDownloads
            ),
            FileHubCategoryTile(
                title = "APKs & Archives",
                subtitle = if (scanned) "${archives.size} • ${FormatUtils.formatBytes(archives.sumOf { it.sizeBytes })}" else "Not scanned yet",
                icon = Icons.Outlined.FolderZip,
                tint = palette.danger,
                testTag = "files_hub_archives",
                onClick = { onOpenCategory(FileCategory.ARCHIVES) }
            ),
            FileHubCategoryTile(
                title = "Duplicates",
                subtitle = if (scanned) "${scanResult.duplicateGroups.size} group(s)" else "Not scanned yet",
                icon = Icons.Outlined.FileCopy,
                tint = palette.primary,
                testTag = "files_hub_duplicates",
                onClick = onOpenDuplicates
            ),
            FileHubCategoryTile(
                title = "Large Files",
                subtitle = if (scanned) "${largeFiles.size} files ≥ 20 MB" else "Not scanned yet",
                icon = Icons.Outlined.Storage,
                tint = palette.warning,
                testTag = "files_hub_large",
                onClick = onOpenLargeFiles
            )
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Files", "फ़ाइल्स", hindi),
            subtitle = if (scanned) {
                "${scanResult.files.size} accessible files • ${FormatUtils.formatBytes(storageSummary.freeBytes)} free"
            } else {
                "${FormatUtils.formatBytes(storageSummary.freeBytes)} free of ${FormatUtils.formatBytes(storageSummary.totalBytes)}"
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
                // Pill-shaped Material 3 Search Bar (Unified M3 / Liquid Glass surface)
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .nativeSurfaceTile(cornerRadius = 100.dp)
                            .clickable(onClick = onOpenSearch)
                            .padding(horizontal = 16.dp)
                            .testTag("files_hub_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search files",
                            tint = palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = FormatUtils.bilingual("Search files, folders, APKs…", "फ़ाइलें, फ़ोल्डर, APK खोजें…", hindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Pattern 3: Visual Storage Distribution Strip (CCleaner Storage Analyzer clarity)
                if (scanned) {
                    item {
                        val mediaBytes = remember(images, videos) {
                            images.sumOf { it.sizeBytes } + videos.sumOf { it.sizeBytes }
                        }
                        val docsBytes = remember(documents, downloads, archives) {
                            documents.sumOf { it.sizeBytes } + downloads.sumOf { it.sizeBytes } + archives.sumOf { it.sizeBytes }
                        }
                        val audioBytes = remember(audio) { audio.sumOf { it.sizeBytes } }
                        val otherBytes = (storageSummary.usedBytes - mediaBytes - docsBytes - audioBytes).coerceAtLeast(0L)
                        val segments = remember(mediaBytes, docsBytes, audioBytes, otherBytes, palette) {
                            listOf(
                                StorageBarSegment("Media", mediaBytes, palette.secondary),
                                StorageBarSegment("Docs", docsBytes, palette.warning),
                                StorageBarSegment("Audio", audioBytes, palette.primary),
                                StorageBarSegment("Other", otherBytes, palette.textMuted.copy(alpha = 0.45f))
                            )
                        }
                        NativeGroupedSection(modifier = Modifier.testTag("files_storage_distribution_card")) {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${FormatUtils.formatBytes(storageSummary.usedBytes)} used of ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${storageSummary.usedPercent}%",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (storageSummary.usedPercent >= 85) palette.warning else palette.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                SegmentedStorageBar(
                                    segments = segments,
                                    usedFraction = storageSummary.usedPercent / 100f,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }

                // CCleaner-Style Photo & Media Analyzer Card (when scanned) or Scan Prompt (before scan)
                if (scanned) {
                    item {
                        val similarCount = scanResult.similarMediaGroups.size
                        val similarBytes = remember(scanResult.similarMediaGroups) {
                            scanResult.similarMediaGroups.sumOf { g ->
                                g.files.filter { it.id != g.bestPickFileId }.sumOf { it.sizeBytes }
                            }
                        }
                        val videoTotalBytes = remember(videos) { videos.sumOf { it.sizeBytes } }
                        NativeGroupedSection(modifier = Modifier.testTag("files_media_analyzer_card")) {
                            NativeListRow(
                                title = FormatUtils.bilingual("Photo & Media Analyzer", "फ़ोटो और मीडिया एनालाइज़र", hindi),
                                subtitle = if (similarCount > 0) {
                                    "$similarCount burst/similar group(s) • ${FormatUtils.formatBytes(similarBytes)} reviewable"
                                } else {
                                    "${images.size} photos • ${videos.size} videos (${FormatUtils.formatBytes(videoTotalBytes)})"
                                },
                                icon = Icons.Outlined.PhotoLibrary,
                                iconTint = palette.primary,
                                badgeLabel = if (similarCount > 0) "Review" else "Clean",
                                badgeColor = if (similarCount > 0) palette.warning else palette.primary,
                                onClick = onOpenSimilarMedia,
                                testTagName = "files_open_media_analyzer_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Swipe-to-Clean Photo Studio", "स्वाइप-टू-क्लीन स्टूडियो", hindi),
                                subtitle = "Fast swipe left/right gallery triage with undo & Safe Trash",
                                icon = Icons.Rounded.Swipe,
                                iconTint = palette.secondary,
                                badgeLabel = "Studio",
                                badgeColor = palette.secondary,
                                onClick = onOpenSwipeReview,
                                testTagName = "files_open_swipe_studio_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Hardware Video Compressor", "हार्डवेयर वीडियो कंप्रेसर", hindi),
                                subtitle = "Shrink 4K/1080p videos 50–75% with Jetpack Media3",
                                icon = Icons.Rounded.Compress,
                                iconTint = palette.primary,
                                badgeLabel = "Media3",
                                badgeColor = palette.primary,
                                onClick = onOpenCompressor,
                                testTagName = "files_open_video_compressor_btn"
                            )
                        }
                    }
                } else {
                    item {
                        NativeGroupedSection {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Index accessible files locally",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Run a quick local scan or pick folders via Android SAF to see counts, sizes, and recent items.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                GlassCTA(
                                    text = "Scan Accessible Files",
                                    icon = Icons.Outlined.CleaningServices,
                                    onClick = onRunSmartScan,
                                    testTagName = "files_hub_run_scan_btn"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = onGrantFolder,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("files_hub_saf_btn")
                                    ) {
                                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Select Folder")
                                    }
                                    OutlinedButton(
                                        onClick = onPickPhotos,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("files_hub_picker_btn")
                                    ) {
                                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Photo Picker")
                                    }
                                }
                            }
                        }
                    }
                }

                // 2-Column Flat Category Grid
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Categories", "श्रेणियां", hindi))
                }

                items(categoryTiles.chunked(2)) { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { tile ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .nativeSurfaceTile(cornerRadius = 16.dp)
                                    .clickable(onClick = tile.onClick)
                                    .padding(horizontal = 14.dp, vertical = 14.dp)
                                    .testTag(tile.testTag)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "${tile.title}, ${tile.subtitle}"
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tile.tint.copy(alpha = if (palette.isDark) 0.16f else 0.11f))
                                ) {
                                    Icon(
                                        imageVector = tile.icon,
                                        contentDescription = null,
                                        tint = tile.tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Storage & Apps Management Section
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Storage & apps", "स्टोरेज और ऐप्स", hindi))
                }

                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Internal Storage Explorer", "इंटरनल स्टोरेज एक्सप्लोरर", hindi),
                            subtitle = if (hasFullStorageAccess) {
                                "Browse shared folders, empty dirs & leftover files"
                            } else {
                                "${grantedFolders.size} selected folder(s) via Android SAF"
                            },
                            icon = Icons.Outlined.FolderOpen,
                            iconTint = palette.primary,
                            onClick = onOpenFolderExplorer,
                            testTagName = "files_hub_folders"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Installed Apps & Guided Cache", "इंस्टॉल ऐप्स और गाइडेड कैश", hindi),
                            subtitle = "${installedApps.size} apps • Opens Android Settings to clear cache",
                            icon = Icons.Outlined.Apps,
                            iconTint = palette.primary,
                            onClick = onOpenAppsManager,
                            testTagName = "files_hub_open_apps_card"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Clutter Hub", "क्लटर हब", hindi),
                            subtitle = "Review screenshots, voice notes & archives in shared folders",
                            icon = Icons.Outlined.CleaningServices,
                            iconTint = palette.warning,
                            onClick = onOpenClutterHub,
                            testTagName = "files_hub_clutter"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Safe Trash", "सेफ़ ट्रैश", hindi),
                            subtitle = if (trashItemCount > 0) "$trashItemCount item(s) waiting for restore or purge" else "Reversible holding bin for cleaned files",
                            icon = Icons.Outlined.RestoreFromTrash,
                            iconTint = palette.warning,
                            trailingText = if (trashItemCount > 0) "$trashItemCount" else null,
                            onClick = onOpenTrashVault,
                            testTagName = "files_hub_trash"
                        )
                    }
                }

                // Recently Modified Files
                if (recentFiles.isNotEmpty()) {
                    item {
                        NativeSectionHeader(FormatUtils.bilingual("Recently modified", "हाल की फ़ाइलें", hindi))
                    }
                    item {
                        NativeGroupedSection {
                            recentFiles.forEachIndexed { idx, file ->
                                NativeListRow(
                                    title = file.name,
                                    subtitle = "${file.folderLabel} • ${FormatUtils.formatTimestamp(file.lastModifiedMs)}",
                                    icon = Icons.Outlined.InsertDriveFile,
                                    iconTint = palette.textMuted,
                                    trailingText = FormatUtils.formatBytes(file.sizeBytes),
                                    showChevron = false,
                                    onClick = { onOpenCategory(file.category) }
                                )
                                if (idx < recentFiles.lastIndex) {
                                    NativeInsetDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
