package com.example.ui.storage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt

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
    hasUsageAccess: Boolean = true,
    hindi: Boolean,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit = {},
    onCleanEmptyFolders: () -> Unit,
    onCleanResidualFolder: (ResidualFolderInfo) -> Unit,
    onCleanThumbnailsAndZeroByte: () -> Unit,
    onCleanCorruptedFiles: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val maxFolderBytes = folderSummaries.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
    val orderedSnapshots = storageSnapshots.reversed()
    var treemapPrefix by remember { mutableStateOf("") }
    val treemapNodes = remember(folderSummaries, treemapPrefix) {
        SquarifiedTreemapLayout.buildLevelNodes(folderSummaries, prefix = treemapPrefix, maxTiles = 14)
    }
    var selectedNodeId by remember(treemapPrefix) { mutableStateOf<String?>(null) }
    val selectedTreemapNode = remember(treemapNodes, selectedNodeId) {
        treemapNodes.firstOrNull { it.id == selectedNodeId } ?: treemapNodes.firstOrNull()
    }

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

            // 1. Interactive Squarified Compose Canvas Storage Treemap
            if (folderSummaries.isNotEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.secondary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Dashboard, tint = palette.secondary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual("Interactive Storage Treemap", "इंटरैक्टिव स्टोरेज ट्रीमैप", hindi),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Tile area = size · Color = recoverable clutter · Tap to inspect",
                                        "आकार = स्टोरेज · रंग = क्लीन करने योग्य · जांचने के लिए टैप करें",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        // Breadcrumb navigation bar when zoomed into subfolders
                        if (treemapPrefix.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val segments = treemapPrefix.split('/').filter { it.isNotBlank() }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("treemap_breadcrumbs")
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("All Storage", "सभी स्टोरेज", hindi),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.primary.copy(alpha = 0.14f))
                                        .clickable { treemapPrefix = "" }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("treemap_breadcrumb_root")
                                )
                                segments.forEachIndexed { idx, seg ->
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    val targetPrefix = segments.take(idx + 1).joinToString("/")
                                    val isCurrent = idx == segments.lastIndex
                                    Text(
                                        text = seg,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isCurrent) palette.textPrimary else palette.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isCurrent) palette.glassElevated else palette.primary.copy(alpha = 0.10f))
                                            .clickable(enabled = !isCurrent) { treemapPrefix = targetPrefix }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        SquarifiedTreemapCanvas(
                            nodes = treemapNodes,
                            selectedNodeId = selectedTreemapNode?.id,
                            onSelectNode = { node ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedNodeId = node.id
                            }
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Recoverable-ratio color legend
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TreemapLegendDot(color = palette.primary, label = FormatUtils.bilingual("Essential", "ज़रूरी", hindi))
                            TreemapLegendDot(color = palette.warning, label = FormatUtils.bilingual("Reviewable", "समीक्षा योग्य", hindi))
                            TreemapLegendDot(color = palette.danger, label = FormatUtils.bilingual("High clutter", "अधिक कचरा", hindi))
                        }

                        selectedTreemapNode?.let { picked ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.glassElevated)
                                    .border(0.5.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
                                    .testTag("treemap_inspect_panel")
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = picked.fullPath,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val recPct = (picked.recoverableRatio * 100f).roundToInt()
                                    Text(
                                        text = "${FormatUtils.formatBytes(picked.bytes)} • ${picked.fileCount} files • ${FormatUtils.formatBytes(picked.recoverableBytes)} reviewable ($recPct%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = palette.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (picked.hasChildren) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { treemapPrefix = picked.fullPath },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("treemap_zoom_in_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ZoomIn,
                                            contentDescription = "Zoom into folder",
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = FormatUtils.bilingual("Open", "खोलें", hindi),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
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
                        if (!hasUsageAccess) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.warning.copy(alpha = 0.10f))
                                    .border(1.dp, palette.warning.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("residual_visibility_notice")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        text = FormatUtils.bilingual(
                                            "Usage Access is off: Android may hide non-launcher apps from visibility checks. Review or whitelist folders before cleaning.",
                                            "यूसेज एक्सेस बंद है: एंड्रॉइड नॉन-लॉन्चर ऐप्स को छिपा सकता है। साफ़ करने से पहले फ़ोल्डर की जांच या व्हाइटलिस्ट करें।",
                                            hindi
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                                TextButton(
                                    onClick = onRequestUsageAccess,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .align(Alignment.End)
                                        .testTag("residual_grant_usage_btn")
                                ) {
                                    Text(
                                        text = FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.warning
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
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
private fun SquarifiedTreemapCanvas(
    nodes: List<TreemapNode>,
    selectedNodeId: String?,
    onSelectNode: (TreemapNode) -> Unit
) {
    val palette = LocalGlassPalette.current
    val density = LocalDensity.current
    val gapPx = with(density) { 4.dp.toPx() }
    val radiusPx = with(density) { 12.dp.toPx() }

    fun colorForNode(node: TreemapNode, index: Int): Color {
        return when {
            node.recoverableRatio >= 0.50f -> palette.danger
            node.recoverableRatio >= 0.15f -> palette.warning
            index % 2 == 0 -> palette.primary
            else -> palette.secondary
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassElevated.copy(alpha = 0.55f))
            .testTag("storage_treemap_canvas")
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val rects = remember(nodes, widthPx, heightPx) {
            SquarifiedTreemapLayout.compute(nodes, widthPx, heightPx)
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(rects) {
                    detectTapGestures { tapOffset ->
                        SquarifiedTreemapLayout.hitTest(rects, tapOffset.x, tapOffset.y)?.let { hit ->
                            onSelectNode(hit.node)
                        }
                    }
                }
        ) {
            rects.forEachIndexed { idx, rect ->
                val inset = gapPx / 2f
                val drawLeft = rect.left + inset
                val drawTop = rect.top + inset
                val drawW = (rect.width - gapPx).coerceAtLeast(2f)
                val drawH = (rect.height - gapPx).coerceAtLeast(2f)
                val tileColor = colorForNode(rect.node, idx)
                val isSelected = rect.node.id == selectedNodeId

                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            tileColor.copy(alpha = if (isSelected) 0.46f else 0.28f),
                            tileColor.copy(alpha = if (isSelected) 0.26f else 0.13f)
                        ),
                        start = Offset(drawLeft, drawTop),
                        end = Offset(drawLeft + drawW, drawTop + drawH)
                    ),
                    topLeft = Offset(drawLeft, drawTop),
                    size = Size(drawW, drawH),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )

                drawRoundRect(
                    color = if (isSelected) tileColor else tileColor.copy(alpha = 0.52f),
                    topLeft = Offset(drawLeft, drawTop),
                    size = Size(drawW, drawH),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = if (isSelected) 2.2.dp.toPx() else 1.dp.toPx())
                )
            }
        }

        // Crisp text overlays inside tiles large enough to display readable labels
        rects.forEachIndexed { idx, rect ->
            val tileWdp = with(density) { (rect.width - gapPx).toDp() }
            val tileHdp = with(density) { (rect.height - gapPx).toDp() }
            if (tileWdp >= 58.dp && tileHdp >= 40.dp) {
                val tileColor = colorForNode(rect.node, idx)
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (rect.left + gapPx / 2f).roundToInt(),
                                y = (rect.top + gapPx / 2f).roundToInt()
                            )
                        }
                        .size(width = tileWdp, height = tileHdp)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = rect.node.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tileHdp >= 50.dp) {
                        Text(
                            text = FormatUtils.formatBytes(rect.node.bytes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = tileColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TreemapLegendDot(color: Color, label: String) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
            softWrap = false
        )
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
