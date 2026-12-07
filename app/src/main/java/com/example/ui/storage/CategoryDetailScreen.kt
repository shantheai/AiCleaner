package com.example.ui.storage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.FileCategory
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.scanner.FileClassifier
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassStatusChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassInput
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class SortOption(val label: String) {
    SIZE("Largest"),
    DATE("Newest"),
    NAME("Name")
}

private enum class AgeFilter(val label: String, val minDays: Long) {
    ALL("All", 0L),
    DAYS_30("> 30d", 30L),
    DAYS_90("> 90d", 90L),
    YEAR_1("> 1 yr", 365L)
}

@Composable
fun CategoryDetailScreen(
    title: String,
    category: FileCategory?,
    largeFilesOnly: Boolean,
    allFiles: List<ScannedFile>,
    selectedIds: Set<String>,
    hindi: Boolean,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(SortOption.SIZE) }
    var ageFilter by remember { mutableStateOf(AgeFilter.ALL) }
    var previewFile by remember { mutableStateOf<ScannedFile?>(null) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val filteredFiles = remember(allFiles, category, largeFilesOnly, searchQuery, sortOption, ageFilter) {
        allFiles.filter { file ->
            val catMatch = when {
                largeFilesOnly -> file.sizeBytes >= FileClassifier.LARGE_FILE_THRESHOLD_BYTES
                category == FileCategory.JUNK -> file.category == FileCategory.JUNK || file.riskLevel == RiskLevel.SAFE_TO_CLEAN
                category != null -> file.category == category
                else -> true
            }
            val queryMatch = searchQuery.isBlank() ||
                file.name.contains(searchQuery, ignoreCase = true) ||
                file.folderLabel.contains(searchQuery, ignoreCase = true)
            val ageDays = if (file.lastModifiedMs > 0L) (now - file.lastModifiedMs) / (1000L * 60 * 60 * 24) else 0L
            val ageMatch = ageFilter == AgeFilter.ALL || ageDays >= ageFilter.minDays
            catMatch && queryMatch && ageMatch
        }.let { list ->
            when (sortOption) {
                SortOption.SIZE -> list.sortedByDescending { it.sizeBytes }
                SortOption.DATE -> list.sortedByDescending { it.lastModifiedMs }
                SortOption.NAME -> list.sortedBy { it.name.lowercase() }
            }
        }
    }

    val selectedInView = filteredFiles.filter { it.id in selectedIds }
    val selectedBytes = selectedInView.sumOf { it.sizeBytes }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding()
        ) {
            // Top bar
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
                    testTagName = "category_back_btn"
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${filteredFiles.size} files • ${FormatUtils.formatBytes(filteredFiles.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // Search + Sort & Age filter chips
            GlassInput(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "Search in $title",
                leadingIcon = Icons.Rounded.Search,
                testTagName = "category_search_input",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                SortOption.entries.forEach { opt ->
                    GlassChip(
                        label = opt.label,
                        selected = sortOption == opt,
                        onClick = { sortOption = opt }
                    )
                }
                AgeFilter.entries.drop(1).forEach { af ->
                    GlassChip(
                        label = af.label,
                        selected = ageFilter == af,
                        onClick = { ageFilter = if (ageFilter == af) AgeFilter.ALL else af }
                    )
                }
            }

            if (filteredFiles.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    LiquidGlassCard(cornerRadius = 24.dp) {
                        Text(
                            text = "No files found in $title",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Run an AI Smart Scan or grant a folder (such as Downloads or DCIM) from Storage Analyzer to inspect files here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredFiles, key = { it.id }) { file ->
                        val isSelected = file.id in selectedIds
                        ScannedFileRowCard(
                            file = file,
                            selected = isSelected,
                            hindi = hindi,
                            onToggle = { onToggleSelect(file.id) },
                            onPreview = { previewFile = file }
                        )
                    }
                }
            }

            // Bottom selection bar when user has selected files
            if (selectedInView.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.navBarSurface)
                        .border(0.8.dp, palette.glassBorder)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GlassCTA(
                        text = "Delete ${selectedInView.size} (${FormatUtils.formatBytes(selectedBytes)})",
                        icon = Icons.Rounded.DeleteOutline,
                        isDanger = true,
                        onClick = { showConfirmDelete = true },
                        testTagName = "category_delete_selected_btn"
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
                    if (f.category == FileCategory.IMAGES || f.category == FileCategory.VIDEOS) {
                        AsyncImage(
                            model = f.uri,
                            contentDescription = "File preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    GlassStatusChip(riskLevel = f.riskLevel, hindi = hindi)
                    Text(
                        text = "Size: ${FormatUtils.formatBytes(f.sizeBytes)} • ${FormatUtils.formatAge(f.lastModifiedMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Location: ${f.folderLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Text(
                        text = "Why: ${f.reason} (${f.confidencePercent}% confidence)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            },
            actions = {
                GlassDialogAction(
                    text = "Close",
                    onClick = { previewFile = null },
                    variant = GlassDialogActionVariant.SOLID
                )
            }
        )
    }

    if (showConfirmDelete) {
        GlassDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = "Confirm Permanent Deletion",
            description = "Remove ${selectedInView.size} selected file(s) (${FormatUtils.formatBytes(selectedBytes)})? Protected files are never touched.",
            icon = Icons.Rounded.DeleteOutline,
            iconTint = palette.danger,
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { showConfirmDelete = false },
                    variant = GlassDialogActionVariant.DEFAULT
                )
                GlassDialogAction(
                    text = "Delete",
                    onClick = {
                        showConfirmDelete = false
                        onDeleteSelected(selectedInView.map { it.id }.toSet())
                    },
                    variant = GlassDialogActionVariant.DESTRUCTIVE
                )
            }
        )
    }
}

@Composable
fun ScannedFileRowCard(
    file: ScannedFile,
    selected: Boolean,
    hindi: Boolean,
    onToggle: () -> Unit,
    onPreview: () -> Unit
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        onClick = onPreview
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (file.category == FileCategory.IMAGES) {
                AsyncImage(
                    model = file.uri,
                    contentDescription = "Media thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.glassElevated)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.glassElevated)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                        contentDescription = null,
                        tint = palette.primary
                    )
                }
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
                Text(
                    text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${FormatUtils.formatAge(file.lastModifiedMs)} • ${file.folderLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassStatusChip(riskLevel = file.riskLevel, hindi = hindi)
                    Text(
                        text = "${file.confidencePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                if (!file.aiCategory.isNullOrBlank() || !file.aiLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val aiSummary = buildString {
                        append("AI: ")
                        append(file.aiCategory ?: file.aiLabel)
                        if (!file.aiLabel.isNullOrBlank() && file.aiLabel != file.aiCategory) {
                            append(" (${file.aiLabel})")
                        }
                        file.aiConfidencePercent?.let { append(" • $it%") }
                    }
                    Text(
                        text = aiSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.secondary.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = file.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (file.riskLevel != RiskLevel.PROTECTED && file.canDeleteDirectly) {
                GlassCheckbox(
                    checked = selected,
                    onCheckedChange = { onToggle() },
                    testTagName = "select_file_${file.id.hashCode()}"
                )
            }
        }
    }
}
