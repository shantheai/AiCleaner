package com.example.ui.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.VideoLibrary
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.SimilarMediaGroup
import com.example.domain.model.VideoSimilarGroup
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassStatusChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Upgraded Similar, Burst Best-Pick, Hidden Duplicate Video Clips, Blurry & Dark/Overexposed Media Review Screen.
 */
@Composable
fun SimilarMediaScreen(
    similarGroups: List<SimilarMediaGroup>,
    videoSimilarGroups: List<VideoSimilarGroup>,
    blurryFiles: List<ScannedFile>,
    darkOrOverexposedFiles: List<ScannedFile>,
    screenshots: List<ScannedFile>,
    onBack: () -> Unit,
    onPickPhotos: () -> Unit,
    onOpenSwipeReview: () -> Unit,
    onCleanExtraVideoCopies: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    var previewFile by remember { mutableStateOf<ScannedFile?>(null) }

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
                        testTagName = "similar_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bursts, Videos & Blurry Media",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "AI Best Shot + Hidden Video Clip Matcher • Never auto-deleted",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            item {
                LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, accentBorder = palette.primary) {
                    Text(
                        text = "Interactive Photo Review & Zero-Permission Analysis",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Triage screenshots, blurry shots, and dark pocket photos fast with Swipe-to-Clean, or pick photos via Android's private Photo Picker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassCTA(
                        text = "Launch Swipe-to-Clean Review",
                        icon = Icons.Rounded.Swipe,
                        onClick = onOpenSwipeReview,
                        testTagName = "similar_launch_swipe_btn"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassButton(
                        text = "Pick Photos to Analyse Offline",
                        icon = Icons.Rounded.PhotoLibrary,
                        contentColor = palette.primary,
                        height = 48.dp,
                        onClick = onPickPhotos,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "similar_pick_photos_btn"
                    )
                }
            }

            // Hidden Duplicate & Re-Encoded Video Clips Section
            if (videoSimilarGroups.isNotEmpty()) {
                item {
                    Text(
                        text = "Hidden Duplicate & Forwarded Video Clips (${videoSimilarGroups.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                items(videoSimilarGroups, key = { it.groupId }) { vGroup ->
                    val extraIds = vGroup.files
                        .filter { it.id != vGroup.bestPickFileId && it.canDeleteDirectly }
                        .map { it.id }
                        .toSet()
                    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 14.dp, accentBorder = palette.warning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.VideoLibrary, tint = palette.warning, contentDescription = null, containerSize = 40.dp, iconSize = 20.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${vGroup.files.size} matching ${vGroup.durationSec}s clips • Save ${FormatUtils.formatBytes(vGroup.potentialSavingsBytes)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(vGroup.reason, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        vGroup.files.forEach { vf ->
                            val keep = vf.id == vGroup.bestPickFileId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Text(
                                    text = "${if (keep) "★ KEEP " else "• Copy "} ${vf.name}",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (keep) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (keep) palette.success else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = FormatUtils.formatBytes(vf.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        if (extraIds.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassButton(
                                text = "Clean ${extraIds.size} Extra Copy(s) (Keep Highest Quality)",
                                material = GlassMaterial.TINTED,
                                tintColor = palette.warning,
                                contentColor = palette.warning,
                                height = 46.dp,
                                onClick = { onCleanExtraVideoCopies(extraIds) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (similarGroups.isNotEmpty()) {
                item {
                    Text(
                        text = "Burst & Similar Photos (${similarGroups.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                items(similarGroups, key = { it.groupId }) { group ->
                    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
                        Text(
                            text = "${group.files.size} similar photos • ${FormatUtils.formatBytes(group.totalSizeBytes)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Text(
                            text = group.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(group.files, key = { it.id }) { file ->
                                val isBest = file.id == group.bestPickFileId
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box {
                                        AsyncImage(
                                            model = file.uri,
                                            contentDescription = file.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(96.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .then(
                                                    if (isBest) Modifier.border(2.dp, palette.success, RoundedCornerShape(14.dp))
                                                    else Modifier
                                                )
                                        )
                                        if (isBest) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopCenter)
                                                    .padding(top = 4.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(palette.success)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "BEST SHOT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = FormatUtils.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBest) palette.success else palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (blurryFiles.isNotEmpty()) {
                item {
                    Text(
                        text = "Blurry Photo Suggestions (${blurryFiles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                items(blurryFiles, key = { it.id }) { file ->
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = 12.dp,
                        onClick = { previewFile = file }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = file.uri,
                                contentDescription = "Blurry suggestion preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${file.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            }

            if (darkOrOverexposedFiles.isNotEmpty()) {
                item {
                    Text(
                        text = "Dark / Overexposed Pocket Shots (${darkOrOverexposedFiles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                items(darkOrOverexposedFiles.take(25), key = { "dark_${it.id}" }) { file ->
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = 12.dp,
                        onClick = { previewFile = file }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = file.uri,
                                contentDescription = "Dark or overexposed shot",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${file.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.warning
                                )
                            }
                        }
                    }
                }
            }

            if (screenshots.isNotEmpty()) {
                item {
                    Text(
                        text = "Screenshots Grouped (${screenshots.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                item {
                    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
                        Text(
                            text = "${screenshots.size} screenshot(s) • ${FormatUtils.formatBytes(screenshots.sumOf { it.sizeBytes })}",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(screenshots.take(20), key = { it.id }) { shot ->
                                AsyncImage(
                                    model = shot.uri,
                                    contentDescription = shot.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }

            if (similarGroups.isEmpty() && videoSimilarGroups.isEmpty() && blurryFiles.isEmpty() && darkOrOverexposedFiles.isEmpty() && screenshots.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp) {
                        Text(
                            text = "No similar photos, duplicate videos, dark, or blurry shots detected yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Run a Smart Scan or pick photos above to detect bursts with AI Best Shot, forwarded duplicate videos, blurry photos, dark pocket shots, and screenshots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            }
        }
    }

    previewFile?.let { f ->
        GlassDialog(
            onDismissRequest = { previewFile = null },
            title = f.name,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = f.uri,
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    GlassStatusChip(riskLevel = RiskLevel.REVIEW_FIRST)
                    Text(f.reason, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
            },
            actions = {
                GlassDialogAction(
                    text = "Close",
                    variant = GlassDialogActionVariant.SOLID,
                    onClick = { previewFile = null }
                )
            }
        )
    }
}
