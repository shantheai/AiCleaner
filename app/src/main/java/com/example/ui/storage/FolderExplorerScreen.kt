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
import androidx.compose.material3.Text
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
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.rounded.Troubleshoot
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.ResidualFolderInfo
import com.example.domain.model.ScannedFile
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.AmbientAmber
import com.example.ui.theme.AmbientCobalt
import com.example.ui.theme.AmbientViolet
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMediumStyle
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
    storageUsedBytes: Long = 0L,
    hindi: Boolean,
    onBack: () -> Unit,
    onOpenDemystifyOther: () -> Unit = {},
    onRequestUsageAccess: () -> Unit = {},
    onCleanEmptyFolders: () -> Unit,
    onCleanResidualFolder: (ResidualFolderInfo) -> Unit,
    onCleanThumbnailsAndZeroByte: () -> Unit,
    onCleanCorruptedFiles: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val orderedSnapshots = storageSnapshots.reversed()
    var treemapPrefix by remember { mutableStateOf("") }
    val treemapNodes = remember(folderSummaries, treemapPrefix) {
        SquarifiedTreemapLayout.buildLevelNodes(folderSummaries, prefix = treemapPrefix, maxTiles = 14)
    }
    var selectedNodeId by remember(treemapPrefix) { mutableStateOf<String?>(null) }
    val selectedTreemapNode = remember(treemapNodes, selectedNodeId) {
        treemapNodes.firstOrNull { it.id == selectedNodeId } ?: treemapNodes.firstOrNull()
    }

    val totalFolderBytes = remember(folderSummaries) {
        folderSummaries.sumOf { it.totalBytes }.coerceAtLeast(1L)
    }
    val displayUsedBytes = if (storageUsedBytes > 0L) storageUsedBytes else totalFolderBytes
    val thumbZeroCount = thumbnailBloatFiles.size + zeroByteFiles.size
    val thumbZeroBytes = thumbnailBloatFiles.sumOf { it.sizeBytes }
    val pillShape = RoundedCornerShape(100.dp)

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Contextual Header: Back + Folder Explorer + mono used space + Inspect .dat pill
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTagName = "folder_explorer_back_btn"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FormatUtils.bilingual("Folder Explorer", "फ़ोल्डर एक्सप्लोरर", hindi),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${FormatUtils.formatBytes(displayUsedBytes)} ${FormatUtils.bilingual("used", "उपयोग किया गया", hindi)}",
                                style = MonoMediumStyle,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .deepLiquidGlassSurface(shape = pillShape, elevated = false)
                            .clickable(onClick = onOpenDemystifyOther)
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("folder_explorer_inspect_dat_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Troubleshoot,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = FormatUtils.bilingual("Inspect .dat", ".dat जांचें", hindi),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Frosted Breadcrumb Pill (Internal > All Folders [> active subpath])
            item {
                val segments = remember(treemapPrefix) {
                    treemapPrefix.split('/').filter { it.isNotBlank() }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .deepLiquidGlassSurface(shape = pillShape, elevated = false)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("treemap_breadcrumbs")
                ) {
                    Text(
                        text = FormatUtils.bilingual("Internal", "इंटरनल", hindi),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        modifier = Modifier
                            .clickable { treemapPrefix = "" }
                            .testTag("treemap_breadcrumb_root")
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = FormatUtils.bilingual("All Folders", "सभी फ़ोल्डर", hindi),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (segments.isEmpty()) palette.textPrimary else palette.textMuted,
                        modifier = Modifier.clickable { treemapPrefix = "" }
                    )
                    segments.forEachIndexed { idx, seg ->
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        val targetPrefix = segments.take(idx + 1).joinToString("/")
                        val isCurrent = idx == segments.lastIndex
                        Text(
                            text = seg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) palette.textPrimary else palette.primary,
                            modifier = Modifier.clickable(enabled = !isCurrent) { treemapPrefix = targetPrefix }
                        )
                    }
                }
            }

            // 1. Interactive Squarified Storage Treemap Sheet
            if (folderSummaries.isNotEmpty()) {
                item {
                    NativeGroupedSection {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("STORAGE TREEMAP", "स्टोरेज ट्रीमैप", hindi),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                Text(
                                    text = FormatUtils.bilingual("Tap tile to drill down", "खोलने के लिए टैप करें", hindi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }

                            SquarifiedTreemapCanvas(
                                nodes = treemapNodes,
                                totalLevelBytes = treemapNodes.sumOf { it.bytes }.coerceAtLeast(1L),
                                selectedNodeId = selectedTreemapNode?.id,
                                onSelectNode = { node ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (selectedNodeId == node.id && node.hasChildren) {
                                        treemapPrefix = node.fullPath
                                    } else {
                                        selectedNodeId = node.id
                                    }
                                }
                            )

                            selectedTreemapNode?.let { picked ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.iconWellBg)
                                        .border(1.dp, palette.dividerColor, RoundedCornerShape(16.dp))
                                        .padding(12.dp)
                                        .testTag("treemap_inspect_panel")
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = picked.fullPath,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val recPct = (picked.recoverableRatio * 100f).roundToInt()
                                        Text(
                                            text = "${FormatUtils.formatBytes(picked.bytes)} · ${picked.fileCount} files · ${FormatUtils.formatBytes(picked.recoverableBytes)} recoverable ($recPct%)",
                                            style = MonoMediumStyle,
                                            color = palette.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (picked.hasChildren) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        GlassButton(
                                            text = FormatUtils.bilingual("Open", "खोलें", hindi),
                                            onClick = { treemapPrefix = picked.fullPath },
                                            material = GlassMaterial.CLEAR,
                                            icon = Icons.Rounded.ZoomIn,
                                            contentColor = palette.primary,
                                            height = 44.dp,
                                            testTagName = "treemap_zoom_in_btn"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. TOP FOLDERS Grouped Frosted Sheet (matching folder_explorer.html)
            item {
                Column {
                    NativeSectionHeader(
                        title = FormatUtils.bilingual("Top folders", "शीर्ष फ़ोल्डर", hindi)
                    )
                    if (folderSummaries.isEmpty()) {
                        LiquidGlassCard(cornerRadius = 24.dp) {
                            Text(
                                text = FormatUtils.bilingual(
                                    "Run a Smart Scan to visualize folder-by-folder Treemap storage usage across your device.",
                                    "डिवाइस के सभी फ़ोल्डरों का ट्रीमैप देखने के लिए स्मार्ट स्कैन चलाएं।",
                                    hindi
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    } else {
                        NativeGroupedSection {
                            val topList = folderSummaries.take(20)
                            topList.forEachIndexed { idx, folder ->
                                val folderTint = when (idx % 3) {
                                    0 -> palette.primary
                                    1 -> palette.secondary
                                    else -> palette.accentMagenta
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { treemapPrefix = folder.folderPath }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = folderTint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.folderPath,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${FormatUtils.formatBytes(folder.totalBytes)} · ${folder.fileCount} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}",
                                            style = MonoMediumStyle,
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                NativeInsetDivider()
                            }
                            // Other (.dat / .bin) Magic Bytes Inspector Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onOpenDemystifyOther)
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("folder_explorer_other_magic_row")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderZip,
                                    contentDescription = null,
                                    tint = palette.accentMagenta,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = FormatUtils.bilingual("Other (.dat / .bin)", "अन्य (.dat / .bin)", hindi),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FormatUtils.bilingual("Magic Bytes ready", "मैजिक बाइट्स तैयार", hindi),
                                        style = MonoMediumStyle,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(20.dp)
                                )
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
                                Spacer(modifier = Modifier.height(6.dp))
                                GlassButton(
                                    text = FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi),
                                    onClick = onRequestUsageAccess,
                                    material = GlassMaterial.CLEAR,
                                    contentColor = palette.warning,
                                    height = 48.dp,
                                    testTagName = "residual_grant_usage_btn",
                                    modifier = Modifier.align(Alignment.End)
                                )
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
                                GlassButton(
                                    text = "Clean",
                                    onClick = { onCleanResidualFolder(res) },
                                    material = GlassMaterial.CLEAR,
                                    contentColor = palette.danger,
                                    height = 48.dp
                                )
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
                        GlassButton(
                            text = "Remove Corrupted Media",
                            onClick = { onCleanCorruptedFiles(corruptedFiles.map { it.id }.toSet()) },
                            material = GlassMaterial.CLEAR,
                            contentColor = palette.danger,
                            height = 48.dp,
                            testTagName = "clean_corrupted_media_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Lower utility cards kept clean above; TOP FOLDERS list is already rendered right below Treemap.
        }
    }
}

@Composable
private fun SquarifiedTreemapCanvas(
    nodes: List<TreemapNode>,
    totalLevelBytes: Long,
    selectedNodeId: String?,
    onSelectNode: (TreemapNode) -> Unit
) {
    val palette = LocalGlassPalette.current
    val density = LocalDensity.current
    val gapPx = with(density) { 8.dp.toPx() }
    val radiusPx = with(density) { 18.dp.toPx() }

    fun tileTint(index: Int): Color = when (index) {
        0 -> AmbientCobalt
        1 -> AmbientViolet
        2 -> AmbientAmber
        else -> palette.glassElevated
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(244.dp)
            .clip(RoundedCornerShape(18.dp))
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
                val tint = tileTint(idx)
                val isSelected = rect.node.id == selectedNodeId
                val isHeroTint = idx < 3

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (isHeroTint) {
                            listOf(
                                tint.copy(alpha = if (isSelected) 0.56f else 0.42f),
                                tint.copy(alpha = if (isSelected) 0.38f else 0.28f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.72f),
                                palette.glassSurface.copy(alpha = if (palette.isDark) 0.46f else 0.65f)
                            )
                        },
                        startY = drawTop,
                        endY = drawTop + drawH
                    ),
                    topLeft = Offset(drawLeft, drawTop),
                    size = Size(drawW, drawH),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )

                val borderColor = when {
                    isSelected -> palette.primary.copy(alpha = 0.85f)
                    idx == 0 -> palette.primary.copy(alpha = 0.50f)
                    else -> palette.glassBorder
                }
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(drawLeft, drawTop),
                    size = Size(drawW, drawH),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = Stroke(width = if (isSelected) 1.75.dp.toPx() else 1.dp.toPx())
                )
            }
        }

        // Crisp text overlays matching folder_explorer.html treemap tiles
        rects.forEachIndexed { idx, rect ->
            val tileWdp = with(density) { (rect.width - gapPx).toDp() }
            val tileHdp = with(density) { (rect.height - gapPx).toDp() }
            if (tileWdp >= 64.dp && tileHdp >= 44.dp) {
                val sharePct = ((rect.node.bytes.toDouble() / totalLevelBytes.toDouble()) * 100.0).roundToInt()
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
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = rect.node.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (idx == 0 && tileWdp >= 110.dp) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$sharePct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                maxLines = 1
                            )
                        }
                    }
                    if (tileHdp >= 56.dp) {
                        Column {
                            Text(
                                text = FormatUtils.formatBytes(rect.node.bytes),
                                style = MonoMediumStyle,
                                color = if (idx < 3) palette.textPrimary else palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (idx == 0 && tileHdp >= 96.dp && rect.node.recoverableBytes > 0L) {
                                Text(
                                    text = "${FormatUtils.formatBytes(rect.node.recoverableBytes)} recoverable",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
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
