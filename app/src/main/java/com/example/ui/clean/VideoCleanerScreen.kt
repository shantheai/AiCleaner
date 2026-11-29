package com.example.ui.clean

import android.content.Context
import android.media.MediaMetadataRetriever
import androidx.core.net.toUri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.VideoSimilarGroup
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class VideoSortMode(val label: String) {
    SIZE_DESC("Largest"),
    DURATION_DESC("Longest"),
    DATE_DESC("Newest")
}

private data class VideoTechMetadata(
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0
) {
    val resolutionLabel: String?
        get() = if (width > 0 && height > 0) "${width}×${height}" else null

    val durationLabel: String?
        get() {
            if (durationMs <= 0L) return null
            val totalSec = durationMs / 1000L
            val hrs = totalSec / 3600L
            val mins = (totalSec % 3600L) / 60L
            val secs = totalSec % 60L
            return if (hrs > 0L) {
                String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
            } else {
                String.format(Locale.US, "%d:%02d", mins, secs)
            }
        }
}

/**
 * Master Spec §6.13 — Dedicated Video Cleaner Screen.
 * - Sorts videos by Size, Duration, or Date
 * - Extracts real duration & resolution off the main thread (`MediaMetadataRetriever`)
 * - Never auto-selects personal videos; requires explicit user selection and confirmation
 * - Surfaces optional duplicate/similar video groups (clearly marked intensive)
 */
@Composable
fun VideoCleanerScreen(
    allFiles: List<ScannedFile>,
    videoSimilarGroups: List<VideoSimilarGroup>,
    useSafeTrashVault: Boolean,
    onBack: () -> Unit,
    onRunSmartScan: () -> Unit,
    onCleanSelectedIds: (Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current

    val videos = remember(allFiles) {
        allFiles.filter { it.category == FileCategory.VIDEOS }
    }
    var sortMode by remember { mutableStateOf(VideoSortMode.SIZE_DESC) }
    var largeOnly by remember { mutableStateOf(false) }
    var showSimilarOnly by remember { mutableStateOf(false) }
    var selectedIds by remember(videos) { mutableStateOf<Set<String>>(emptySet()) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val metadataById = remember { mutableStateMapOf<String, VideoTechMetadata>() }

    // Bounded background extraction of real duration & dimensions (never blocks main thread)
    LaunchedEffect(videos) {
        withContext(Dispatchers.IO) {
            videos.take(80).forEach { video ->
                if (!metadataById.containsKey(video.id)) {
                    val info = readVideoMetadataSafely(context, video)
                    withContext(Dispatchers.Main) {
                        metadataById[video.id] = info
                    }
                }
            }
        }
    }

    val displayedVideos = remember(videos, sortMode, largeOnly, metadataById.size) {
        val base = if (largeOnly) {
            videos.filter { it.sizeBytes >= 50L * 1024L * 1024L }
        } else {
            videos
        }
        when (sortMode) {
            VideoSortMode.SIZE_DESC -> base.sortedByDescending { it.sizeBytes }
            VideoSortMode.DURATION_DESC -> base.sortedByDescending { metadataById[it.id]?.durationMs ?: 0L }
            VideoSortMode.DATE_DESC -> base.sortedByDescending { it.lastModifiedMs }
        }
    }

    val selectedFiles = remember(videos, selectedIds) { videos.filter { it.id in selectedIds } }
    val selectedBytes = remember(selectedFiles) { selectedFiles.sumOf { it.sizeBytes } }
    val totalVideoBytes = remember(videos) { videos.sumOf { it.sizeBytes } }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "video_cleaner_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Video Cleaner",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${videos.size} videos • ${FormatUtils.formatBytes(totalVideoBytes)} total",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Sort & Filter Strip
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    VideoSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode && !showSimilarOnly,
                            onClick = {
                                showSimilarOnly = false
                                sortMode = mode
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("video_sort_${mode.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = largeOnly && !showSimilarOnly,
                        onClick = {
                            showSimilarOnly = false
                            largeOnly = !largeOnly
                        },
                        label = { Text("≥ 50 MB") },
                        modifier = Modifier.testTag("video_filter_large")
                    )
                    FilterChip(
                        selected = showSimilarOnly,
                        onClick = { showSimilarOnly = !showSimilarOnly },
                        label = { Text("Similar Clips (${videoSimilarGroups.size}) • Intensive") },
                        modifier = Modifier.testTag("video_filter_similar")
                    )
                }
            }

            // Empty State
            if (videos.isEmpty()) {
                item {
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(
                                icon = Icons.Rounded.VideoLibrary,
                                tint = palette.secondary,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No videos indexed yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Run a Smart Scan to inspect accessible videos with size, duration, and resolution details.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassCTA(
                            text = "Run Smart Scan",
                            onClick = onRunSmartScan,
                            testTagName = "video_cleaner_scan_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else if (showSimilarOnly) {
                if (videoSimilarGroups.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No duplicate or similar video groups detected",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Similar-video matching runs during Smart Scan and compares clip duration and metadata conservatively so personal recordings are never pre-selected.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                } else {
                    items(videoSimilarGroups, key = { it.groupId }) { group ->
                        LiquidGlassCard(
                            cornerRadius = 18.dp,
                            accentBorder = palette.warning,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${group.files.size} similar clips • Potential savings ${FormatUtils.formatBytes(group.potentialSavingsBytes)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = group.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            group.files.forEach { vid ->
                                val isBest = vid.id == group.bestPickFileId
                                val isSelected = vid.id in selectedIds
                                VideoRowItem(
                                    file = vid,
                                    metadata = metadataById[vid.id],
                                    isSelected = isSelected,
                                    badgeText = if (isBest) "Recommended Keep" else null,
                                    onToggle = {
                                        selectedIds = if (isSelected) selectedIds - vid.id else selectedIds + vid.id
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            } else {
                items(displayedVideos, key = { it.id }) { video ->
                    val isSelected = video.id in selectedIds
                    VideoRowItem(
                        file = video,
                        metadata = metadataById[video.id],
                        isSelected = isSelected,
                        badgeText = null,
                        onToggle = {
                            selectedIds = if (isSelected) selectedIds - video.id else selectedIds + video.id
                        }
                    )
                }
            }
        }

        // Bottom Selection Action Bar (only visible when user explicitly chooses videos)
        if (selectedIds.isNotEmpty()) {
            LiquidGlassCard(
                cornerRadius = 20.dp,
                elevated = true,
                accentBorder = palette.danger,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedIds.size} video(s) selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${FormatUtils.formatBytes(selectedBytes)} • ${if (useSafeTrashVault) "Moves to Safe Trash Vault" else "Permanent delete"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    GlassCTA(
                        text = if (useSafeTrashVault) "Move to Trash" else "Delete",
                        onClick = { showConfirmDialog = true },
                        testTagName = "video_cleaner_delete_btn"
                    )
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = {
                Text(
                    text = if (useSafeTrashVault) "Move ${selectedIds.size} Video(s) to Safe Trash?" else "Permanently Delete ${selectedIds.size} Video(s)?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = if (useSafeTrashVault) {
                        "Selected videos (${FormatUtils.formatBytes(selectedBytes)}) will be moved to Safe Trash Vault so you can restore them if needed."
                    } else {
                        "Selected videos (${FormatUtils.formatBytes(selectedBytes)}) will be permanently removed. Permanent deletion cannot be undone."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        val toClean = selectedIds
                        selectedIds = emptySet()
                        onCleanSelectedIds(toClean)
                    },
                    modifier = Modifier.testTag("video_cleaner_confirm_delete_btn")
                ) {
                    Text(if (useSafeTrashVault) "Move to Trash" else "Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VideoRowItem(
    file: ScannedFile,
    metadata: VideoTechMetadata?,
    isSelected: Boolean,
    badgeText: String?,
    onToggle: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    LiquidGlassCard(
        cornerRadius = 16.dp,
        accentBorder = if (isSelected) palette.primary else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.glassElevated)
                    .border(1.dp, palette.glassBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoFile,
                    contentDescription = null,
                    tint = palette.secondary,
                    modifier = Modifier.size(26.dp)
                )
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(file.absolutePath?.let { File(it) } ?: file.uri)
                        .size(200, 200)
                        .crossfade(true)
                        .build(),
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val techLine = buildList {
                    add(FormatUtils.formatBytes(file.sizeBytes))
                    metadata?.durationLabel?.let { add(it) }
                    metadata?.resolutionLabel?.let { add(it) }
                }.joinToString(" • ")
                Text(
                    text = techLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.primary
                )
                Text(
                    text = "${file.folderLabel} • ${FormatUtils.formatTimestamp(file.lastModifiedMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.success
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (isSelected) "Selected" else "Not selected",
                tint = if (isSelected) palette.primary else palette.textMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun readVideoMetadataSafely(context: Context, file: ScannedFile): VideoTechMetadata {
    val retriever = MediaMetadataRetriever()
    return try {
        val abs = file.absolutePath
        if (abs != null && File(abs).canRead()) {
            retriever.setDataSource(abs)
        } else {
            retriever.setDataSource(context, file.uriString.toUri())
        }
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        VideoTechMetadata(durationMs = durationMs, width = width, height = height)
    } catch (_: Throwable) {
        VideoTechMetadata()
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}
