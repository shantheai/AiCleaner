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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScannedFile
import com.example.ui.components.GlassCategoryCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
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

    val matchedFiles = remember(scannedFiles, query) {
        if (query.isBlank()) emptyList()
        else scannedFiles.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.folderLabel.contains(query, ignoreCase = true) ||
                it.extension.contains(query, ignoreCase = true)
        }.take(30)
    }

    val matchedApps = remember(installedApps, query) {
        if (query.isBlank()) emptyList()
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
                verticalAlignment = Alignment.CenterVertically,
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search scanned files, APKs, apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("global_search_input")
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
