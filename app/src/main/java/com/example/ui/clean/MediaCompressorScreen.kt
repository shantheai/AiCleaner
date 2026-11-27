package com.example.ui.clean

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.BatchCompressionSummary
import com.example.domain.model.CompressionResult
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Honest Local Media Optimizer:
 * - Tab 1 (Photos): Real JPEG / WebP single & batch photo compression with quality & scale controls.
 * - Tab 2 (Videos): Honest "Fast Remux & Metadata Clean" — losslessly repacks MP4 container,
 *   strips GPS/camera metadata atoms, and optionally removes audio track without faking re-encoding.
 */
@Composable
fun MediaCompressorScreen(
    scannedFiles: List<ScannedFile>,
    isRunning: Boolean,
    batchProgressLabel: String = "",
    lastResult: CompressionResult?,
    lastBatchResult: BatchCompressionSummary? = null,
    hindi: Boolean,
    onBack: () -> Unit,
    onPickMedia: () -> Unit,
    onCompressPhoto: (ScannedFile, Int, Float, Boolean, Boolean) -> Unit,
    onCompressPhotoBatch: (List<ScannedFile>, Int, Float, Boolean, Boolean) -> Unit,
    onRemuxCleanVideo: (ScannedFile, Boolean, Boolean) -> Unit,
    onClearResult: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Photos, 1 = Video Fast Remux
    var quality by remember { mutableFloatStateOf(78f) }
    var scaleFactor by remember { mutableFloatStateOf(0.85f) }
    var useWebP by remember { mutableStateOf(true) }
    var stripVideoAudio by remember { mutableStateOf(false) }
    var replaceOriginalViaTrash by remember { mutableStateOf(false) }

    val photoCandidates = remember(scannedFiles) {
        scannedFiles
            .filter { it.category == FileCategory.IMAGES && it.sizeBytes >= 300_000L }
            .sortedByDescending { it.sizeBytes }
            .take(40)
    }
    val videoCandidates = remember(scannedFiles) {
        scannedFiles
            .filter { it.category == FileCategory.VIDEOS && it.sizeBytes >= 1_000_000L }
            .sortedByDescending { it.sizeBytes }
            .take(30)
    }

    val activeList = if (modeTab == 0) photoCandidates else videoCandidates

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
                        testTagName = "compressor_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Media Optimizer", "मीडिया ऑप्टिमाइज़र", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Real Batch Photo Compression & Fast Lossless Video Remux",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            // Mode Tabs
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = modeTab == 0,
                        onClick = { modeTab = 0 },
                        label = { Text("Photo Compressor (${photoCandidates.size})") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("compressor_tab_photos")
                    )
                    FilterChip(
                        selected = modeTab == 1,
                        onClick = { modeTab = 1 },
                        label = { Text("Fast Video Remux (${videoCandidates.size})") },
                        leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("compressor_tab_videos")
                    )
                }
            }

            // Controls card
            item {
                LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.primary) {
                    if (modeTab == 0) {
                        Text(
                            text = "Photo Compression Quality: ${quality.toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Slider(
                            value = quality,
                            onValueChange = { quality = it },
                            valueRange = 40f..95f
                        )
                        Text(
                            text = "Resolution Scale: ${(scaleFactor * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Slider(
                            value = scaleFactor,
                            onValueChange = { scaleFactor = it },
                            valueRange = 0.4f..1.0f
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Export as modern WebP", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("Smaller file size than JPEG with crisp visual detail", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                            Switch(checked = useWebP, onCheckedChange = { useWebP = it })
                        }
                        if (photoCandidates.size >= 2) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val batchTargets = photoCandidates.take(10)
                            GlassCTA(
                                text = "Batch Optimize Top ${batchTargets.size} Heavy Photos",
                                icon = Icons.Rounded.AutoFixHigh,
                                enabled = !isRunning,
                                onClick = {
                                    onCompressPhotoBatch(
                                        batchTargets,
                                        quality.toInt(),
                                        scaleFactor,
                                        useWebP,
                                        replaceOriginalViaTrash
                                    )
                                },
                                testTagName = "compressor_batch_photos_btn"
                            )
                        }
                    } else {
                        Text(
                            text = "Remux / Fast Clean Video (Lossless Container Repack)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Repacks MP4 tracks losslessly without re-encoding pixels (0% quality loss, full duration preserved). Strips proprietary camera/GPS atoms & extra metadata tracks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Strip Audio Track (Mute Clip)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("Removes audio stream to save extra space on silent screen recordings", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                            Switch(checked = stripVideoAudio, onCheckedChange = { stripVideoAudio = it })
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Move original to Safe Trash after save", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text("Reversible via Trash Vault — off by default", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                        Switch(checked = replaceOriginalViaTrash, onCheckedChange = { replaceOriginalViaTrash = it })
                    }
                }
            }

            if (isRunning) {
                item {
                    LiquidGlassCard(cornerRadius = 20.dp, accentBorder = palette.secondary) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = palette.primary)
                            Text(
                                text = batchProgressLabel.ifBlank { "Processing locally on device..." },
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }

            if (lastBatchResult != null) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp, elevated = true, accentBorder = palette.success) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Batch Optimized ${lastBatchResult.succeededCount}/${lastBatchResult.totalProcessed} Photos (Saved ${lastBatchResult.savedPercent}%)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.success
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${FormatUtils.formatBytes(lastBatchResult.totalOriginalBytes)} → ${FormatUtils.formatBytes(lastBatchResult.totalCompressedBytes)} (saved ${FormatUtils.formatBytes(lastBatchResult.totalSavedBytes)})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onClearResult, modifier = Modifier.fillMaxWidth()) {
                            Text("Dismiss Summary", color = palette.primary)
                        }
                    }
                }
            } else if (lastResult != null) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp, elevated = true, accentBorder = palette.success) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${lastResult.operationLabel} • Saved ${lastResult.savedPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.success
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${FormatUtils.formatBytes(lastResult.originalBytes)} → ${FormatUtils.formatBytes(lastResult.compressedBytes)} (saved ${FormatUtils.formatBytes(lastResult.savedBytes)})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Saved to: ${lastResult.outputPath}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onClearResult, modifier = Modifier.fillMaxWidth()) {
                            Text("Dismiss Summary", color = palette.primary)
                        }
                    }
                }
            }

            if (activeList.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Compress, tint = palette.secondary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (modeTab == 0) "No large photos scanned yet" else "No large videos scanned yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Run a Smart Scan or pick media directly using Android Photo Picker to optimize photos or fast-remux videos offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassCTA(
                            text = "Pick Photos or Videos",
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = onPickMedia,
                            testTagName = "compressor_pick_media_btn"
                        )
                    }
                }
            } else {
                items(activeList, key = { it.id }) { file ->
                    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            if (file.category == FileCategory.IMAGES) {
                                AsyncImage(
                                    model = file.uri,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Glass3DIcon(icon = Icons.Rounded.VideoLibrary, tint = palette.accentMagenta, contentDescription = null)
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
                                Text(
                                    text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${file.folderLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                enabled = !isRunning,
                                onClick = {
                                    if (modeTab == 0) {
                                        onCompressPhoto(file, quality.toInt(), scaleFactor, useWebP, replaceOriginalViaTrash)
                                    } else {
                                        onRemuxCleanVideo(file, stripVideoAudio, replaceOriginalViaTrash)
                                    }
                                },
                                modifier = Modifier.testTag("compress_item_${file.id.hashCode()}")
                            ) {
                                Text(
                                    text = if (modeTab == 0) "Shrink" else "Remux",
                                    color = palette.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
