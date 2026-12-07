package com.example.ui.clean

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApkInstallStatus
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.storage.ScannedFileRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class DownloadsTab(val label: String) {
    APK("APK"),
    ZIP("ZIP"),
    DOCUMENTS("Documents"),
    VIDEOS("Videos"),
    OTHER("Other")
}

private enum class DownloadsAge(val label: String, val minDays: Long) {
    ALL("Any Age", 0L),
    D30("> 30 days", 30L),
    D90("> 90 days", 90L),
    Y1("> 1 year", 365L)
}

/**
 * Upgraded Downloads & APK Intelligence Screen:
 * - Shows ApkInstallStatus badges (Already Installed / Older Installer / Newer Update / Not Installed)
 * - 1-Tap Quick-Select Obsolete Installed APKs button
 */
@Composable
fun DownloadsCleanerScreen(
    allFiles: List<ScannedFile>,
    selectedIds: Set<String>,
    hindi: Boolean,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectObsoleteApks: (Set<String>) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit,
    onGrantFolder: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var selectedTab by remember { mutableStateOf(DownloadsTab.APK) }
    var ageFilter by remember { mutableStateOf(DownloadsAge.ALL) }
    var showConfirmDelete by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val filtered = remember(allFiles, selectedTab, ageFilter) {
        allFiles.filter { file ->
            val tabMatch = when (selectedTab) {
                DownloadsTab.APK -> file.extension in setOf("apk", "apks", "xapk")
                DownloadsTab.ZIP -> file.extension in setOf("zip", "rar", "7z", "tar", "gz", "xz")
                DownloadsTab.DOCUMENTS -> file.category == FileCategory.DOCUMENTS
                DownloadsTab.VIDEOS -> file.category == FileCategory.VIDEOS
                DownloadsTab.OTHER -> file.category == FileCategory.DOWNLOADS || file.category == FileCategory.JUNK || file.category == FileCategory.OTHER
            }
            val ageDays = if (file.lastModifiedMs > 0L) (now - file.lastModifiedMs) / (1000L * 60 * 60 * 24) else 0L
            val ageMatch = ageFilter == DownloadsAge.ALL || ageDays >= ageFilter.minDays
            tabMatch && ageMatch
        }.sortedByDescending { it.sizeBytes }
    }

    val obsoleteApks = remember(filtered) {
        filtered.filter {
            it.apkInstallStatus in setOf(ApkInstallStatus.ALREADY_INSTALLED, ApkInstallStatus.OLDER_VERSION) &&
                it.canDeleteDirectly
        }
    }

    val selectedInTab = filtered.filter { it.id in selectedIds }
    val selectedBytes = selectedInTab.sumOf { it.sizeBytes }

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
                    testTagName = "downloads_back_btn"
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Downloads & APK Analyzer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${filtered.size} items • ${FormatUtils.formatBytes(filtered.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.primary
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                DownloadsTab.entries.forEach { tab ->
                    GlassChip(
                        label = tab.label,
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        testTagName = "downloads_tab_${tab.name.lowercase()}"
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                DownloadsAge.entries.forEach { age ->
                    GlassChip(
                        label = age.label,
                        selected = ageFilter == age,
                        onClick = { ageFilter = age }
                    )
                }
            }

            if (selectedTab == DownloadsTab.APK && obsoleteApks.isNotEmpty()) {
                GlassButton(
                    text = "Select ${obsoleteApks.size} Already-Installed / Older APK(s) (${FormatUtils.formatBytes(obsoleteApks.sumOf { it.sizeBytes })})",
                    material = GlassMaterial.TINTED,
                    tintColor = palette.success,
                    contentColor = palette.success,
                    height = 46.dp,
                    onClick = { onSelectObsoleteApks(obsoleteApks.map { it.id }.toSet()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    testTagName = "downloads_select_obsolete_apks_btn"
                )
            }

            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    LiquidGlassCard(cornerRadius = 24.dp) {
                        Text(
                            text = "No ${selectedTab.label} items found",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Grant Full Device Storage Access so AI Cleaner can detect old APKs, compare installed versions, and scan ZIPs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            text = "Grant Storage / Downloads Folder",
                            icon = Icons.Rounded.FolderOpen,
                            contentColor = palette.primary,
                            height = 46.dp,
                            onClick = onGrantFolder,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { file ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (file.apkInstallStatus != null) {
                                val badgeColor = when (file.apkInstallStatus) {
                                    ApkInstallStatus.ALREADY_INSTALLED, ApkInstallStatus.OLDER_VERSION -> palette.success
                                    ApkInstallStatus.UPDATE_AVAILABLE -> palette.primary
                                    ApkInstallStatus.NOT_INSTALLED -> palette.warning
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(badgeColor.copy(alpha = 0.16f))
                                        .border(1.dp, badgeColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${file.apkInstallStatus.label} • v${file.apkVersionName.orEmpty()} (${file.apkPackageName.orEmpty()})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = badgeColor
                                    )
                                }
                            }
                            ScannedFileRowCard(
                                file = file,
                                selected = file.id in selectedIds,
                                hindi = hindi,
                                onToggle = { onToggleSelect(file.id) },
                                onPreview = { onToggleSelect(file.id) }
                            )
                        }
                    }
                }
            }

            if (selectedInTab.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.navBarSurface)
                        .border(0.8.dp, palette.glassBorder)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GlassCTA(
                        text = "Clean ${selectedInTab.size} Item(s) • ${FormatUtils.formatBytes(selectedBytes)}",
                        icon = Icons.Rounded.DeleteOutline,
                        isDanger = true,
                        onClick = { showConfirmDelete = true },
                        testTagName = "downloads_delete_selected_btn"
                    )
                }
            }
        }
    }

    if (showConfirmDelete) {
        GlassDialog(
            onDismissRequest = { showConfirmDelete = false },
            title = "Clean Selected Downloads?",
            description = "Clean ${selectedInTab.size} selected file(s) (${FormatUtils.formatBytes(selectedBytes)})?",
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { showConfirmDelete = false }
                )
                GlassDialogAction(
                    text = "Clean Now",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        showConfirmDelete = false
                        onDeleteSelected(selectedInTab.map { it.id }.toSet())
                    }
                )
            }
        )
    }
}
