package com.example.ui.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.DuplicateGroup
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.SimilarMediaGroup
import com.example.scanner.BestPhotoRanker
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class SmartDuplicateCluster(
    val id: String,
    val title: String,
    val subtitle: String,
    val files: List<ScannedFile>,
    val bestFileId: String?,
    val resolutionsByFileId: Map<String, String>,
    val scoresByFileId: Map<String, Int>,
    val potentialSavingsBytes: Long
)

/**
 * SCREEN 3: SMART DUPLICATE FINDER ("KEEP THE BEST" ALGORITHM)
 * - Compares exact SHA-256 duplicates AND visually similar burst/re-encoded photos using local
 *   ExifInterface metadata, pixel resolution, and sharpness scores (BestPhotoRanker).
 * - Side-by-side Liquid Glass comparison card: "Original (Keep)" vs "Duplicate (Delete)".
 * - 1-tap auto-selects lower-resolution/blurry copies while preserving the best original.
 */
@Composable
fun DuplicateFinderScreen(
    duplicateGroups: List<DuplicateGroup>,
    similarGroups: List<SimilarMediaGroup> = emptyList(),
    selectedFileIds: Set<String>,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllExceptOriginal: () -> Unit,
    onSelectSpecificIds: (Set<String>) -> Unit = {},
    onDeleteSelected: (Set<String>, Int) -> Unit,
    onGrantFolder: () -> Unit,
    onPickPhotos: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var previewFile by remember { mutableStateOf<ScannedFile?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    // Run local Keep-the-Best ranking across both exact duplicates and visually similar photos
    val smartClusters = remember(duplicateGroups, similarGroups) {
        val exact = duplicateGroups.map { group ->
            val ranking = BestPhotoRanker.rankPhotos(group.files)
            val bestId = group.reliableOriginalId ?: ranking.bestFileId
            SmartDuplicateCluster(
                id = "dup_${group.hash}",
                title = "Exact Match • ${group.files.size} copies",
                subtitle = ranking.reasonSummary.ifBlank { "SHA-256 ${group.hash.take(12)}…" },
                files = group.files,
                bestFileId = bestId,
                resolutionsByFileId = ranking.resolutionsByFileId,
                scoresByFileId = ranking.scoresByFileId,
                potentialSavingsBytes = group.potentialSavingsBytes
            )
        }
        val similar = similarGroups.map { group ->
            val ranking = BestPhotoRanker.rankPhotos(group.files)
            val bestId = ranking.bestFileId ?: group.bestPickFileId
            val savings = group.files.filter { it.id != bestId }.sumOf { it.sizeBytes }
            SmartDuplicateCluster(
                id = "sim_${group.groupId}",
                title = "Similar Photos • ${group.files.size} shots",
                subtitle = ranking.reasonSummary.ifBlank { group.reason },
                files = group.files,
                bestFileId = bestId,
                resolutionsByFileId = ranking.resolutionsByFileId,
                scoresByFileId = ranking.scoresByFileId,
                potentialSavingsBytes = savings
            )
        }
        exact + similar
    }

    val allClusterFiles = remember(smartClusters) { smartClusters.flatMap { it.files }.distinctBy { it.id } }
    val selectedDups = remember(allClusterFiles, selectedFileIds) { allClusterFiles.filter { it.id in selectedFileIds } }
    val selectedBytes = remember(selectedDups) { selectedDups.sumOf { it.sizeBytes } }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTagName = "dup_back_btn"
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart Duplicate Finder",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Keep the Best • ${smartClusters.size} group(s) ranked by resolution, EXIF & sharpness",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }
            }

            if (smartClusters.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    GlassButton(
                        text = "Auto-Select Lower-Res / Duplicates (Keep Best)",
                        icon = Icons.Rounded.AutoAwesome,
                        material = GlassMaterial.TINTED,
                        tintColor = palette.success,
                        contentColor = palette.success,
                        height = 48.dp,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            val autoDeleteIds = smartClusters.flatMap { c ->
                                c.files.filter { it.id != c.bestFileId && it.canDeleteDirectly }.map { it.id }
                            }.toSet()
                            if (autoDeleteIds.isNotEmpty()) {
                                onSelectSpecificIds(autoDeleteIds)
                            } else {
                                onSelectAllExceptOriginal()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "dup_select_except_original_btn"
                    )
                }
            }

            if (smartClusters.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    LiquidGlassCard(cornerRadius = 24.dp) {
                        Text(
                            text = "No duplicate or redundant photos found",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant a folder (like DCIM or Downloads) or pick photos via Android Photo Picker to compare resolutions, sharpness, and EXIF locally.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(
                                text = "Grant Folder",
                                icon = Icons.Rounded.FolderOpen,
                                contentColor = palette.primary,
                                height = 46.dp,
                                onClick = onGrantFolder,
                                modifier = Modifier.weight(1f)
                            )
                            GlassButton(
                                text = "Pick Photos",
                                icon = Icons.Rounded.PhotoLibrary,
                                contentColor = palette.secondary,
                                height = 46.dp,
                                onClick = onPickPhotos,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(smartClusters, key = { it.id }) { cluster ->
                        val original = cluster.files.firstOrNull { it.id == cluster.bestFileId } ?: cluster.files.first()
                        val duplicates = cluster.files.filter { it.id != original.id }
                        val primaryDup = duplicates.firstOrNull()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = 24.dp, accentGlow = palette.primary)
                                .padding(16.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = cluster.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Save ${FormatUtils.formatBytes(cluster.potentialSavingsBytes)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.success
                                )
                            }
                            Text(
                                text = cluster.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // SIDE-BY-SIDE COMPARISON: Original (Keep) vs Duplicate (Delete)
                            if (primaryDup != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    SideBySidePhotoPane(
                                        file = original,
                                        badgeLabel = "Original (Keep)",
                                        badgeColor = palette.success,
                                        resolutionLabel = cluster.resolutionsByFileId[original.id],
                                        isSelectedForDelete = original.id in selectedFileIds,
                                        isKeepPane = true,
                                        onPreview = { previewFile = original },
                                        onToggle = { onToggleSelect(original.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SideBySidePhotoPane(
                                        file = primaryDup,
                                        badgeLabel = "Duplicate (Delete)",
                                        badgeColor = palette.danger,
                                        resolutionLabel = cluster.resolutionsByFileId[primaryDup.id],
                                        isSelectedForDelete = primaryDup.id in selectedFileIds,
                                        isKeepPane = false,
                                        onPreview = { previewFile = primaryDup },
                                        onToggle = { onToggleSelect(primaryDup.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // Additional duplicate copies if cluster has >2 files
                            val extraCopies = duplicates.drop(1)
                            if (extraCopies.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                extraCopies.forEach { extra ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { previewFile = extra }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = extra.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${FormatUtils.formatBytes(extra.sizeBytes)} • ${cluster.resolutionsByFileId[extra.id] ?: extra.folderLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                        GlassCheckbox(
                                            checked = extra.id in selectedFileIds,
                                            enabled = extra.canDeleteDirectly,
                                            onCheckedChange = { onToggleSelect(extra.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedDups.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GlassCTA(
                        text = "Delete ${selectedDups.size} Duplicate(s) • Save ${FormatUtils.formatBytes(selectedBytes)}",
                        icon = Icons.Rounded.DeleteOutline,
                        isDanger = true,
                        onClick = { showConfirmDelete = true },
                        testTagName = "dup_delete_selected_btn"
                    )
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
                    if (f.category == FileCategory.IMAGES) {
                        AsyncImage(
                            model = f.uri,
                            contentDescription = f.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Text(
                        text = "Size: ${FormatUtils.formatBytes(f.sizeBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Folder: ${f.folderLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    if (f.sharpnessScore != null) {
                        Text(
                            text = "Sharpness Score: ${"%.1f".format(f.sharpnessScore)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.primary
                        )
                    }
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

    if (showConfirmDelete) {
        GlassDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = "Delete ${selectedDups.size} Duplicate Copy(ies)?",
            description = "This will clean ${FormatUtils.formatBytes(selectedBytes)} while keeping your best originals safe.",
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { showConfirmDelete = false }
                )
                GlassDialogAction(
                    text = "Confirm Delete",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        showConfirmDelete = false
                        onDeleteSelected(selectedDups.map { it.id }.toSet(), smartClusters.size)
                    }
                )
            }
        )
    }
}

@Composable
private fun SideBySidePhotoPane(
    file: ScannedFile,
    badgeLabel: String,
    badgeColor: Color,
    resolutionLabel: String?,
    isSelectedForDelete: Boolean,
    isKeepPane: Boolean,
    onPreview: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.glassSurface.copy(alpha = 0.72f))
            .border(
                width = if (isSelectedForDelete || isKeepPane) 1.4.dp else 0.8.dp,
                color = if (isKeepPane) badgeColor.copy(alpha = 0.65f) else if (isSelectedForDelete) badgeColor else palette.glassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onPreview() }
            .padding(10.dp)
    ) {
        // Top status pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = badgeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isKeepPane) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Keep Original",
                    tint = badgeColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.glassElevated)
        ) {
            if (file.category == FileCategory.IMAGES) {
                AsyncImage(
                    model = file.uri,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = file.name,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = buildString {
                append(FormatUtils.formatBytes(file.sizeBytes))
                if (!resolutionLabel.isNullOrBlank()) append(" • $resolutionLabel")
                if (file.isBlurryCandidate) append(" • Blurry")
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!isKeepPane) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = file.canDeleteDirectly) { onToggle() }
            ) {
                GlassCheckbox(
                    checked = isSelectedForDelete,
                    enabled = file.canDeleteDirectly,
                    onCheckedChange = { onToggle() }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSelectedForDelete) "Marked to delete" else "Tap to select",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelectedForDelete) badgeColor else palette.textMuted
                )
            }
        }
    }
}
