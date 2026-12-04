package com.example.ui.clean

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import com.example.domain.model.PhotoCompressionFormat
import com.example.domain.model.ScannedFile
import com.example.domain.model.VideoCompressionPreset
import com.example.domain.model.VideoTranscodeProgress
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Local On-Device Media Optimizer:
 * - Tab 1 (Photos): Real JPEG / WebP single & batch photo compression with quality & scale controls.
 * - Tab 2 (Hardware Video Compressor): Genuine Jetpack Media3 Transformer hardware transcoding
 *   (Balanced 1080p H.264, Compact 720p H.264, High Efficiency HEVC, or Lossless Remux) with live
 *   progress, elapsed time, cancel button, and Before vs. After savings breakdown.
 */
@Composable
fun MediaCompressorScreen(
    scannedFiles: List<ScannedFile>,
    isRunning: Boolean,
    batchProgressLabel: String = "",
    videoTranscodeProgress: VideoTranscodeProgress = VideoTranscodeProgress(),
    lastResult: CompressionResult?,
    lastBatchResult: BatchCompressionSummary? = null,
    hasAv1Encoder: Boolean = false,
    hindi: Boolean,
    onBack: () -> Unit,
    onPickMedia: () -> Unit,
    onCompressPhoto: (ScannedFile, Int, Float, PhotoCompressionFormat, Boolean) -> Unit,
    onCompressPhotoBatch: (List<ScannedFile>, Int, Float, PhotoCompressionFormat, Boolean) -> Unit,
    onTranscodeVideo: (ScannedFile, VideoCompressionPreset, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onCancelVideoTranscode: () -> Unit = {},
    onRemuxCleanVideo: (ScannedFile, Boolean, Boolean) -> Unit,
    onClearResult: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Photos, 1 = Hardware Video Compressor
    var quality by remember { mutableFloatStateOf(78f) }
    var scaleFactor by remember { mutableFloatStateOf(0.85f) }
    var selectedFormat by remember { mutableStateOf(PhotoCompressionFormat.WEBP) }
    var selectedVideoPreset by remember { mutableStateOf(VideoCompressionPreset.BALANCED_1080P) }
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
                            text = "Photo Compression & Jetpack Media3 Hardware Video Transcoder",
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
                        label = { Text("Photos (${photoCandidates.size})") },
                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("compressor_tab_photos")
                    )
                    FilterChip(
                        selected = modeTab == 1,
                        onClick = { modeTab = 1 },
                        label = { Text("Video Compressor (${videoCandidates.size})") },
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
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = FormatUtils.bilingual("Output Format", "आउटपुट फ़ॉर्मेट", hindi),
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                PhotoCompressionFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = selectedFormat == fmt,
                                        onClick = { selectedFormat = fmt },
                                        label = {
                                            Text(
                                                text = if (fmt == PhotoCompressionFormat.AVIF && !hasAv1Encoder) {
                                                    "AVIF (Auto)"
                                                } else {
                                                    fmt.label
                                                },
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("format_tier_${fmt.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = when (selectedFormat) {
                                    PhotoCompressionFormat.JPEG -> FormatUtils.bilingual(
                                        "Universal JPEG compatibility across all devices and galleries",
                                        "सभी डिवाइस और गैलरी में सार्वभौमिक JPEG संगतता",
                                        hindi
                                    )
                                    PhotoCompressionFormat.WEBP -> FormatUtils.bilingual(
                                        "Modern WebP — smaller than JPEG with crisp detail",
                                        "आधुनिक WebP — स्पष्ट विवरण के साथ JPEG से छोटा",
                                        hindi
                                    )
                                    PhotoCompressionFormat.AVIF -> if (hasAv1Encoder) {
                                        FormatUtils.bilingual(
                                            "AVIF (Supported device) • Up to 30–50% smaller with automatic decode verification",
                                            "AVIF (समर्थित डिवाइस) • स्वचालित डिकोड सत्यापन के साथ 30–50% तक छोटा",
                                            hindi
                                        )
                                    } else {
                                        FormatUtils.bilingual(
                                            "AVIF requires Android 14+ with AV1 encoder — automatically falls back to WebP on this device",
                                            "AVIF के लिए Android 14+ और AV1 एन्कोडर आवश्यक है — इस डिवाइस पर स्वचालित रूप से WebP उपयोग होगा",
                                            hindi
                                        )
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedFormat == PhotoCompressionFormat.AVIF && hasAv1Encoder) palette.primary else palette.textMuted
                            )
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
                                        selectedFormat,
                                        replaceOriginalViaTrash
                                    )
                                },
                                testTagName = "compressor_batch_photos_btn"
                            )
                        }
                    } else {
                        Text(
                            text = "Hardware Video Transcoding (Jetpack Media3)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Re-encodes heavy 4K/1080p videos on-device using hardware codecs to reclaim gigabytes without deleting memories.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Preset Radio List
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            VideoCompressionPreset.entries.forEach { preset ->
                                val selected = selectedVideoPreset == preset
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) palette.primary.copy(alpha = 0.12f)
                                            else palette.glassElevated.copy(alpha = 0.55f)
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) palette.primary else palette.glassBorder,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable(enabled = !isRunning) { selectedVideoPreset = preset }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .testTag("video_preset_${preset.id}")
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { if (!isRunning) selectedVideoPreset = preset }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (preset == VideoCompressionPreset.BALANCED_1080P) "${preset.title} (Recommended)" else preset.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) palette.primary else palette.textPrimary
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Mute Audio Track", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("Removes audio stream for silent screen recordings or B-roll", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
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

            // Live Video Transcode Progress Card with Cancel Button
            if (videoTranscodeProgress.isRunning) {
                item {
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        elevated = true,
                        accentBorder = palette.primary,
                        modifier = Modifier.testTag("video_transcode_progress_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${videoTranscodeProgress.presetLabel} • Hardware Encoding",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primary
                                )
                                Text(
                                    text = videoTranscodeProgress.fileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${videoTranscodeProgress.progressPercent}% • ${"%.1f".format(videoTranscodeProgress.elapsedSeconds)}s",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassProgress(progress = (videoTranscodeProgress.progressPercent / 100f).coerceIn(0.03f, 1f))
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onCancelVideoTranscode,
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("video_transcode_cancel_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel compression", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel Video Compression", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (isRunning) {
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
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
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
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        elevated = true,
                        accentBorder = palette.success,
                        modifier = Modifier.testTag("compressor_savings_summary_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${lastResult.operationLabel} • Saved ${lastResult.savedPercent}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.success
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.glassElevated.copy(alpha = 0.7f))
                                    .padding(10.dp)
                            ) {
                                Text("Before", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                Text(
                                    text = FormatUtils.formatBytes(lastResult.originalBytes),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.textPrimary
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.success.copy(alpha = 0.14f))
                                    .padding(10.dp)
                            ) {
                                Text("After (-${lastResult.savedPercent}%)", style = MaterialTheme.typography.labelSmall, color = palette.success)
                                Text(
                                    text = FormatUtils.formatBytes(lastResult.compressedBytes),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.success
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Saved ${FormatUtils.formatBytes(lastResult.savedBytes)} • ${lastResult.outputPath}",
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
                            text = "Run a Smart Scan or pick photos and videos directly using zero-permission Android Photo Picker to compress them locally on device.",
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
                                Glass3DIcon(icon = Icons.Rounded.VideoLibrary, tint = palette.secondary, contentDescription = null)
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
                                        onCompressPhoto(file, quality.toInt(), scaleFactor, selectedFormat, replaceOriginalViaTrash)
                                    } else if (selectedVideoPreset.isLosslessRemux) {
                                        onRemuxCleanVideo(file, stripVideoAudio, replaceOriginalViaTrash)
                                    } else {
                                        onTranscodeVideo(file, selectedVideoPreset, stripVideoAudio, replaceOriginalViaTrash)
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("compress_item_${file.id.hashCode()}")
                            ) {
                                Text(
                                    text = if (modeTab == 0) "Shrink" else if (selectedVideoPreset.isLosslessRemux) "Remux" else "Compress",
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
