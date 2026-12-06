package com.example.ui.search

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScannedFile
import com.example.ui.components.GlassCategoryCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassSearch
import com.example.ui.storage.ScannedFileRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

@Composable
fun SearchScreen(
    scannedFiles: List<ScannedFile>,
    installedApps: List<InstalledAppInfo>,
    selectedFileIds: Set<String>,
    hindi: Boolean,
    onBack: () -> Unit,
    onToggleFile: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var query by remember { mutableStateOf("") }
    val searchLayers = remember { listOf("All", "Files", "Apps", "APKs", "Media") }
    var selectedLayerIndex by remember { mutableIntStateOf(0) }

    val matchedFiles = remember(scannedFiles, query, selectedLayerIndex) {
        if (query.isBlank() || selectedLayerIndex == 2) emptyList()
        else scannedFiles.filter { file ->
            val layerMatch = when (selectedLayerIndex) {
                3 -> file.extension.equals("apk", ignoreCase = true) ||
                    file.extension.equals("xapk", ignoreCase = true) ||
                    file.extension.equals("apks", ignoreCase = true) ||
                    file.category == FileCategory.ARCHIVES
                4 -> file.category == FileCategory.IMAGES || file.category == FileCategory.VIDEOS || file.category == FileCategory.AUDIO
                else -> true
            }
            layerMatch && (
                file.name.contains(query, ignoreCase = true) ||
                    file.folderLabel.contains(query, ignoreCase = true) ||
                    file.extension.contains(query, ignoreCase = true)
                )
        }.take(30)
    }

    val matchedApps = remember(installedApps, query, selectedLayerIndex) {
        if (query.isBlank() || (selectedLayerIndex != 0 && selectedLayerIndex != 2)) emptyList()
        else installedApps.filter {
            it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }.take(20)
    }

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
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTagName = "search_back_btn"
                )
                Spacer(modifier = Modifier.width(12.dp))
                GlassSearch(
                    query = query,
                    onQueryChange = { query = it },
                    layers = searchLayers,
                    selectedLayerIndex = selectedLayerIndex,
                    onSelectLayer = { selectedLayerIndex = it },
                    placeholder = "Search scanned files, APKs, apps…",
                    testTagName = "global_search_input",
                    modifier = Modifier.weight(1f)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (query.isBlank()) {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp) {
                            Text(
                                text = "Instant Local Search",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Type a file name, extension (e.g. apk, pdf, mp4), folder, or app name. All searching runs 100% locally on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                } else if (matchedFiles.isEmpty() && matchedApps.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp) {
                            Text(
                                text = "No matches for \"$query\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                } else {
                    if (matchedApps.isNotEmpty()) {
                        item {
                            Text(
                                text = "Installed Apps (${matchedApps.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.primary
                            )
                        }
                        items(matchedApps, key = { it.packageName }) { app ->
                            GlassCategoryCard(
                                title = app.appName,
                                sizeLabel = FormatUtils.formatBytes(app.apkSizeBytes),
                                countLabel = app.packageName,
                                icon = Icons.Rounded.Apps,
                                accentColor = palette.primary,
                                onClick = { onOpenAppInfo(app.packageName) }
                            )
                        }
                    }

                    if (matchedFiles.isNotEmpty()) {
                        item {
                            Text(
                                text = "Scanned Files (${matchedFiles.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.secondary
                            )
                        }
                        items(matchedFiles, key = { it.id }) { file ->
                            ScannedFileRowCard(
                                file = file,
                                selected = file.id in selectedFileIds,
                                hindi = hindi,
                                onToggle = { onToggleFile(file.id) },
                                onPreview = { onToggleFile(file.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
