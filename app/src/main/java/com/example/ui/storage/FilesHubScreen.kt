package com.example.ui.storage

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.FileDistributionCacheEntity
import com.example.data.database.GrantedFolderEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScanResultSummary
import com.example.ui.components.FileDistributionDonutCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassIconWell
import com.example.ui.components.NativeTopBar
import com.example.ui.components.nativeSurfaceTile
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMediumStyle
import com.example.utils.FormatUtils

private data class FilesCategoryTileData(
    val title: String,
    val metric: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Tab 3 — Files (Media & Category Browser — Optical Frosted Glass Layout):
 * - Top bar: "Files", subtitle "X GB free", outline folder explorer button
 * - Full-width frosted search capsule ("Search files and folders")
 * - 2-Up compact frosted media cards: Photo triage + Compress video
 * - Uniform 2x3 frosted category grid: Images, Videos, Audio, Documents, APKs, Safe Trash
 * - Zero Clutter Hub duplicate, zero Installed Apps duplicate, zero Media3/SAF jargon.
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
    cachedDistribution: FileDistributionCacheEntity? = null,
    isBackgroundRefreshing: Boolean = false,
    onBackgroundRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val scanned = scanResult.hasCompletedScan
    val hasCache = !scanned && cachedDistribution != null && cachedDistribution.updatedAtMs > 0L

    LaunchedEffect(Unit) {
        onBackgroundRefresh()
    }

    val images = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.IMAGES } }
    val videos = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.VIDEOS } }
    val audio = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.AUDIO } }
    val documents = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.DOCUMENTS } }
    val archives = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.ARCHIVES } }
    val burstCount = if (scanned) scanResult.similarMediaGroups.size else (cachedDistribution?.burstGroupCount ?: 0)

    fun formatCategoryMetric(liveList: List<com.example.domain.model.ScannedFile>, cachedBytes: Long, cachedCount: Int): String {
        return when {
            scanned -> "${FormatUtils.formatBytes(liveList.sumOf { it.sizeBytes })} · ${liveList.size}"
            hasCache -> "${FormatUtils.formatBytes(cachedBytes)} · $cachedCount"
            isBackgroundRefreshing -> "Refreshing…"
            else -> "0 items"
        }
    }

    val categoryTiles = remember(scanned, hasCache, isBackgroundRefreshing, images, videos, audio, documents, archives, cachedDistribution, trashItemCount) {
        listOf(
            FilesCategoryTileData(
                title = "Images",
                metric = formatCategoryMetric(images, cachedDistribution?.imagesBytes ?: 0L, cachedDistribution?.imagesCount ?: 0),
                icon = Icons.Outlined.Image,
                testTag = "files_hub_images",
                onClick = { onOpenCategory(FileCategory.IMAGES) }
            ),
            FilesCategoryTileData(
                title = "Videos",
                metric = formatCategoryMetric(videos, cachedDistribution?.videosBytes ?: 0L, cachedDistribution?.videosCount ?: 0),
                icon = Icons.Outlined.VideoLibrary,
                testTag = "files_hub_videos",
                onClick = onOpenVideoCleaner
            ),
            FilesCategoryTileData(
                title = "Audio",
                metric = formatCategoryMetric(audio, cachedDistribution?.audioBytes ?: 0L, cachedDistribution?.audioCount ?: 0),
                icon = Icons.Outlined.AudioFile,
                testTag = "files_hub_audio",
                onClick = { onOpenCategory(FileCategory.AUDIO) }
            ),
            FilesCategoryTileData(
                title = "Documents",
                metric = formatCategoryMetric(documents, cachedDistribution?.documentsBytes ?: 0L, cachedDistribution?.documentsCount ?: 0),
                icon = Icons.Outlined.Description,
                testTag = "files_hub_docs",
                onClick = { onOpenCategory(FileCategory.DOCUMENTS) }
            ),
            FilesCategoryTileData(
                title = "APKs",
                metric = formatCategoryMetric(archives, cachedDistribution?.archivesBytes ?: 0L, cachedDistribution?.archivesCount ?: 0),
                icon = Icons.Outlined.Android,
                testTag = "files_hub_archives",
                onClick = { onOpenCategory(FileCategory.ARCHIVES) }
            ),
            FilesCategoryTileData(
                title = "Safe Trash",
                metric = "$trashItemCount items",
                icon = Icons.Outlined.RestoreFromTrash,
                testTag = "files_hub_trash",
                onClick = onOpenTrashVault
            )
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Files", "फ़ाइल्स", hindi),
            subtitle = "${FormatUtils.formatBytes(storageSummary.freeBytes)} ${FormatUtils.bilingual("free", "खाली", hindi)}",
            actions = {
                GlassIconButton(
                    icon = Icons.Outlined.FolderOpen,
                    contentDescription = "Browse folders",
                    onClick = onOpenFolderExplorer,
                    testTagName = "files_hub_folders"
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Full-Width Frosted Search Capsule
                item(key = "files_search_capsule") {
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
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search files",
                            tint = palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = FormatUtils.bilingual("Search files and folders", "फ़ाइलें और फ़ोल्डर खोजें", hindi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. 2-Up Compact Frosted Media Action Cards (Photo triage + Compress video)
                item(key = "files_media_actions") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilesCompactMediaCard(
                            title = FormatUtils.bilingual("Photo triage", "फ़ोटो ट्राइएज", hindi),
                            subtitle = if (burstCount > 0) {
                                "$burstCount burst groups"
                            } else {
                                FormatUtils.bilingual("3-way swipe review", "3-वे स्वाइप रिव्यू", hindi)
                            },
                            icon = Icons.Outlined.PhotoLibrary,
                            testTag = "files_open_swipe_studio_btn",
                            onClick = onOpenSwipeReview,
                            modifier = Modifier.weight(1f)
                        )
                        FilesCompactMediaCard(
                            title = FormatUtils.bilingual("Compress video", "वीडियो कंप्रेस", hindi),
                            subtitle = FormatUtils.bilingual("Save space on device", "डिवाइस पर जगह बचाएं", hindi),
                            icon = Icons.Outlined.Videocam,
                            testTag = "files_open_video_compressor_btn",
                            onClick = onOpenCompressor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3. Uniform 2x3 Frosted Category Grid (6 Tiles, 36dp GlassIconWell, Mono metrics)
                items(categoryTiles.chunked(2)) { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { tile ->
                            FilesCategoryTile(
                                tile = tile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // 4. Interactive File Distribution Donut Chart below the 2x3 Bento Grid
                item(key = "files_distribution_donut") {
                    FileDistributionDonutCard(
                        scanResult = scanResult,
                        hindi = hindi,
                        onOpenCategory = onOpenCategory,
                        onOpenVideoCleaner = onOpenVideoCleaner,
                        onOpenFolderExplorer = onOpenFolderExplorer,
                        onRunSmartScan = onRunSmartScan,
                        cachedDistribution = cachedDistribution,
                        isBackgroundRefreshing = isBackgroundRefreshing
                    )
                }
            }
        }
    }
}

@Composable
private fun FilesCompactMediaCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(124.dp)
            .nativeSurfaceTile(cornerRadius = 20.dp)
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag)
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
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilesCategoryTile(
    tile: FilesCategoryTileData,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(118.dp)
            .nativeSurfaceTile(cornerRadius = 20.dp)
            .clickable(onClick = tile.onClick)
            .padding(16.dp)
            .testTag(tile.testTag)
    ) {
        GlassIconWell(
            icon = tile.icon,
            tint = palette.primary,
            containerSize = 36.dp,
            iconSize = 18.dp
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tile.metric,
                style = MonoMediumStyle,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
