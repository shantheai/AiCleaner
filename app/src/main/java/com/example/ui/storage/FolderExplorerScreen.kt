package com.example.ui.storage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.ResidualFolderInfo
import com.example.domain.model.ScannedFile
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Interactive Treemap Storage Map + Storage Growth Timeline +
 * Residual App Leftover Hunter + .thumbnails/0-Byte Stubs + Empty Folders & Corrupted Media Sweeper.
 */
@Composable
fun FolderExplorerScreen(
    folderSummaries: List<FolderSizeInfo>,
    storageSnapshots: List<StorageSnapshotEntity>,
    emptyFolders: List<String>,
    residualFolders: List<ResidualFolderInfo>,
    thumbnailBloatFiles: List<ScannedFile>,
    zeroByteFiles: List<ScannedFile>,
    corruptedFiles: List<ScannedFile>,
    hindi: Boolean,
    onBack: () -> Unit,
    onCleanEmptyFolders: () -> Unit,
    onCleanResidualFolder: (ResidualFolderInfo) -> Unit,
    onCleanThumbnailsAndZeroByte: () -> Unit,
    onCleanCorruptedFiles: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val maxFolderBytes = folderSummaries.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
    val orderedSnapshots = storageSnapshots.reversed()
    var selectedTreemapFolder by remember { mutableStateOf<FolderSizeInfo?>(null) }

    val thumbZeroCount = thumbnailBloatFiles.size + zeroByteFiles.size
    val thumbZeroBytes = thumbnailBloatFiles.sumOf { it.sizeBytes }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "folder_explorer_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Treemap & Folder Lab", "ट्रीमैप और फ़ोल्डर लैब", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${folderSummaries.size} folders • ${residualFolders.size} leftovers • $thumbZeroCount thumb/0B bloat",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            // 1. Interactive Proportional Liquid Glass Treemap Storage Map
            if (folderSummaries.isNotEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.secondary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Dashboard, tint = palette.secondary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Interactive Treemap Storage Map", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    text = "Proportional blocks of your largest folders — tap any tile to inspect",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        InteractiveTreemapGrid(
                            folders = folderSummaries.take(6),
                            selectedFolder = selectedTreemapFolder,
                            onSelect = { selectedTreemapFolder = it }
                        )
                        selectedTreemapFolder?.let { picked ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Selected: ${picked.folderPath} — ${FormatUtils.formatBytes(picked.totalBytes)} (${picked.fileCount} files • ${FormatUtils.formatBytes(picked.recoverableBytes)} reviewable)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primary
                            )
                        }
                    }
                }
            }

            // 2. Hidden .thumbnails Bloat & 0-Byte Stubs Sweeper
            item {
                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    accentBorder = if (thumbZeroCount > 0) palette.primary else palette.success
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.DeleteSweep, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hidden .thumbnails & 0-Byte Bloat", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "${thumbnailBloatFiles.size} thumbnail cache (${FormatUtils.formatBytes(thumbZeroBytes)}) • ${zeroByteFiles.size} zero-byte stub(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    if (thumbZeroCount > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassCTA(
                            text = "Sweep $thumbZeroCount Bloat / 0-Byte Item(s)",
                            icon = Icons.Rounded.CleaningServices,
                            onClick = onCleanThumbnailsAndZeroByte,
                            testTagName = "sweep_thumbs_zero_btn"
                        )
                    }
                }
            }

            // 3. Residual Uninstalled App Leftover Hunter
            if (residualFolders.isNotEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.warning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Inventory2, tint = palette.warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Uninstalled App Leftovers (${residualFolders.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    text = "Folders matching packages no longer installed on your device (review before cleaning).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        residualFolders.forEach { res ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${res.fileCount} files • ${FormatUtils.formatBytes(res.totalBytes)} • ${res.suspectedPackage}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.warning,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(onClick = { onCleanResidualFolder(res) }) {
                                    Text("Clean", color = palette.danger)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Storage Growth Timeline Chart
            item {
                LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.primary) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.AutoMirrored.Rounded.ShowChart, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Storage Growth Timeline", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("${orderedSnapshots.size} local snapshot(s) tracked on device", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    StorageGrowthCanvas(
                        snapshots = orderedSnapshots,
                        lineColor = palette.primary,
                        fillColor = palette.primary.copy(alpha = 0.22f),
                        gridColor = palette.textMuted.copy(alpha = 0.22f)
                    )
                    if (orderedSnapshots.size >= 2) {
                        val deltaBytes = orderedSnapshots.last().usedBytes - orderedSnapshots.first().usedBytes
                        val prefix = if (deltaBytes >= 0) "+" else "-"
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Net change across tracked period: $prefix${FormatUtils.formatBytes(kotlin.math.abs(deltaBytes))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (deltaBytes > 0) palette.warning else palette.success
                        )
                    }
                }
            }

            // 5. Empty Folders & Corrupted Media Sweeper
            item {
                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    accentBorder = if (emptyFolders.isNotEmpty() || corruptedFiles.isNotEmpty()) palette.warning else palette.success
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.FolderOff, tint = palette.warning, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Empty Folders & Corrupted Media", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("${emptyFolders.size} empty folder(s) • ${corruptedFiles.size} unreadable image(s)", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }

                    if (emptyFolders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        emptyFolders.take(4).forEach { path ->
                            Text("• ${path.substringAfter("/0/", path)}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassCTA(
                            text = "Sweep ${emptyFolders.size} Empty Folder(s)",
                            icon = Icons.Rounded.CleaningServices,
                            onClick = onCleanEmptyFolders,
                            testTagName = "sweep_empty_folders_btn"
                        )
                    }

                    if (corruptedFiles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.BrokenImage, tint = palette.danger, contentDescription = null, containerSize = 36.dp, iconSize = 18.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "${corruptedFiles.size} corrupted image(s) (${FormatUtils.formatBytes(corruptedFiles.sumOf { it.sizeBytes })})",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.danger
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onCleanCorruptedFiles(corruptedFiles.map { it.id }.toSet()) },
                            modifier = Modifier.fillMaxWidth().testTag("clean_corrupted_media_btn")
                        ) {
                            Text("Remove Corrupted Media", color = palette.danger, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 6. Largest Folders List
            item {
                Text(
                    text = FormatUtils.bilingual("Largest Folders on Phone", "फ़ोन के सबसे बड़े फ़ोल्डर", hindi),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }

            if (folderSummaries.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp) {
                        Text(
                            text = "Run a Smart Scan to visualize folder-by-folder Treemap storage usage across your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else {
                items(folderSummaries.take(40), key = { it.folderPath }) { folder ->
                    val fraction = (folder.totalBytes.toFloat() / maxFolderBytes.toFloat()).coerceIn(0.03f, 1f)
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Glass3DIcon(icon = Icons.Rounded.Folder, tint = palette.primary, contentDescription = null, containerSize = 38.dp, iconSize = 19.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder.folderPath, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${folder.fileCount} files • ${FormatUtils.formatBytes(folder.recoverableBytes)} reviewable", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                            Text(FormatUtils.formatBytes(folder.totalBytes), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassProgress(progress = fraction, height = 7.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveTreemapGrid(
    folders: List<FolderSizeInfo>,
    selectedFolder: FolderSizeInfo?,
    onSelect: (FolderSizeInfo) -> Unit
) {
    val palette = LocalGlassPalette.current
    val tileColors = listOf(
        palette.primary,
        palette.secondary,
        palette.success,
        palette.warning,
        palette.accentMagenta,
        palette.danger
    )
    val topRow = folders.take(2)
    val bottomRow = folders.drop(2).take(4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        if (topRow.isNotEmpty()) {
            val sumTop = topRow.sumOf { it.totalBytes.coerceAtLeast(1L) }.toFloat()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(92.dp)) {
                topRow.forEachIndexed { idx, folder ->
                    val w = (folder.totalBytes.coerceAtLeast(1L).toFloat() / sumTop).coerceIn(0.28f, 0.72f)
                    TreemapTile(
                        folder = folder,
                        color = tileColors[idx % tileColors.size],
                        selected = selectedFolder?.folderPath == folder.folderPath,
                        onClick = { onSelect(folder) },
                        modifier = Modifier.weight(w).fillMaxHeight()
                    )
                }
            }
        }
        if (bottomRow.isNotEmpty()) {
            val sumBot = bottomRow.sumOf { it.totalBytes.coerceAtLeast(1L) }.toFloat()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(76.dp)) {
                bottomRow.forEachIndexed { idx, folder ->
                    val w = (folder.totalBytes.coerceAtLeast(1L).toFloat() / sumBot).coerceIn(0.18f, 0.50f)
                    TreemapTile(
                        folder = folder,
                        color = tileColors[(idx + 2) % tileColors.size],
                        selected = selectedFolder?.folderPath == folder.folderPath,
                        onClick = { onSelect(folder) },
                        modifier = Modifier.weight(w).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun TreemapTile(
    folder: FolderSizeInfo,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        color.copy(alpha = if (selected) 0.42f else 0.24f),
                        color.copy(alpha = if (selected) 0.22f else 0.10f)
                    )
                )
            )
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) color else color.copy(alpha = 0.45f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
            Text(
                text = folder.folderPath.substringAfterLast('/'),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = FormatUtils.formatBytes(folder.totalBytes),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StorageGrowthCanvas(
    snapshots: List<StorageSnapshotEntity>,
    lineColor: Color,
    fillColor: Color,
    gridColor: Color
) {
    Canvas(modifier = Modifier.fillMaxWidth().height(124.dp)) {
        val w = size.width
        val h = size.height
        val pad = 12.dp.toPx()

        for (i in 0..3) {
            val y = pad + (h - pad * 2f) * (i / 3f)
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
        }

        if (snapshots.isEmpty()) return@Canvas

        val values = snapshots.map { s ->
            if (s.totalBytes > 0L) (s.usedBytes.toFloat() / s.totalBytes.toFloat()).coerceIn(0f, 1f) else 0.5f
        }
        val minVal = (values.minOrNull() ?: 0f).coerceAtMost(0.9f)
        val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(minVal + 0.08f)

        val points = if (values.size == 1) {
            val y = h - pad - ((values[0] - minVal) / (maxVal - minVal)) * (h - pad * 2f)
            listOf(Offset(pad, y), Offset(w - pad, y))
        } else {
            values.mapIndexed { index, v ->
                val x = pad + (index.toFloat() / (values.size - 1).toFloat()) * (w - pad * 2f)
                val y = h - pad - ((v - minVal) / (maxVal - minVal)) * (h - pad * 2f)
                Offset(x, y)
            }
        }

        val linePath = Path().apply {
            points.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        val areaPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, h - pad)
            lineTo(points.first().x, h - pad)
            close()
        }

        drawPath(path = areaPath, brush = Brush.verticalGradient(colors = listOf(fillColor, Color.Transparent)))
        drawPath(path = linePath, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        points.forEach { pt -> drawCircle(color = lineColor, radius = 4.dp.toPx(), center = pt) }
    }
}
