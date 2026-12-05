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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.MessengerApp
import com.example.domain.model.MessengerMediaKind
import com.example.domain.model.ScannedFile
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.storage.ScannedFileRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

enum class MessengerAgeFilter(
    val minAgeDays: Int,
    val labelEn: String,
    val labelHi: String
) {
    ALL(0, "All Ages", "सभी"),
    DAYS_30(30, "30d+", "30+ दिन"),
    DAYS_90(90, "90d+", "90+ दिन"),
    DAYS_180(180, "180d+", "180+ दिन")
}

object MessengerFilterHelper {
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp")

    fun filterByAge(
        files: List<ScannedFile>,
        ageFilter: MessengerAgeFilter,
        nowMs: Long = System.currentTimeMillis()
    ): List<ScannedFile> {
        if (ageFilter == MessengerAgeFilter.ALL) return files
        val cutoffMs = nowMs - (ageFilter.minAgeDays.toLong() * DAY_MS)
        return files.filter { file ->
            file.lastModifiedMs > 0L && file.lastModifiedMs <= cutoffMs
        }
    }

    fun isCompressiblePhoto(file: ScannedFile): Boolean {
        return file.sizeBytes > 0L &&
            (file.mimeType.startsWith("image/") || file.extension.lowercase() in IMAGE_EXTS)
    }
}

/**
 * Dedicated WhatsApp, WhatsApp Business & Telegram Media Cleaner.
 * Groups Sent Media (usually redundant copies), Received Media, Voice Notes,
 * Documents, and Stickers/Statuses with age filters (All / 30d+ / 90d+ / 180d+)
 * and one-tap Compress-in-Place for aging photos.
 */
@Composable
fun MessengerCleanerScreen(
    messengerFiles: List<ScannedFile>,
    selectedIds: Set<String>,
    useSafeTrashVault: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectSentMedia: (Set<String>) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit,
    onGrantStorageOrScan: () -> Unit,
    isCompressing: Boolean = false,
    compressionProgressLabel: String = "",
    onCompressPhotosInPlace: (Set<String>) -> Unit = {}
) {
    val palette = LocalGlassPalette.current
    var selectedApp by remember { mutableStateOf<MessengerApp?>(null) } // null = All
    var selectedKind by remember { mutableStateOf<MessengerMediaKind?>(null) } // null = All
    var selectedAge by remember { mutableStateOf(MessengerAgeFilter.ALL) }
    var showConfirm by remember { mutableStateOf(false) }

    val ageFilteredAll = remember(messengerFiles, selectedAge) {
        MessengerFilterHelper.filterByAge(messengerFiles, selectedAge)
    }

    val filtered = remember(ageFilteredAll, selectedApp, selectedKind) {
        ageFilteredAll.filter { f ->
            (selectedApp == null || f.messengerApp == selectedApp) &&
                (selectedKind == null || f.messengerKind == selectedKind)
        }.sortedByDescending { it.sizeBytes }
    }

    val sentFiles = remember(filtered) {
        filtered.filter { it.messengerKind == MessengerMediaKind.SENT_MEDIA && it.canDeleteDirectly }
    }
    val compressibleFilteredPhotos = remember(filtered) {
        filtered.filter { MessengerFilterHelper.isCompressiblePhoto(it) }
    }
    val selectedVisible = filtered.filter { it.id in selectedIds }
    val selectedBytes = selectedVisible.sumOf { it.sizeBytes }
    val selectedCompressiblePhotos = remember(selectedVisible) {
        selectedVisible.filter { MessengerFilterHelper.isCompressiblePhoto(it) }
    }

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
                    testTagName = "messenger_back_btn"
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual("WhatsApp & Telegram", "व्हाट्सएप और टेलीग्राम", hindi),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${filtered.size} media files • ${FormatUtils.formatBytes(filtered.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.success
                    )
                }
            }

            if (isCompressing) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.glassElevated)
                        .border(0.5.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                        .testTag("messenger_compression_progress")
                ) {
                    Text(
                        text = compressionProgressLabel.ifBlank {
                            FormatUtils.bilingual("Compressing messenger photos in place…", "फ़ोटो संपीड़ित हो रही हैं…", hindi)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        color = palette.primary,
                        trackColor = palette.glassBorder,
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }

            // Summary metrics
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                GlassMetricCard(
                    label = "Sent Copies",
                    value = FormatUtils.formatBytes(sentFiles.sumOf { it.sizeBytes }),
                    subtitle = "${sentFiles.size} files",
                    accentColor = palette.warning,
                    modifier = Modifier.weight(1f)
                )
                GlassMetricCard(
                    label = "Voice & Audio",
                    value = FormatUtils.formatBytes(
                        filtered.filter { it.messengerKind == MessengerMediaKind.VOICE_NOTES }.sumOf { it.sizeBytes }
                    ),
                    subtitle = "${filtered.count { it.messengerKind == MessengerMediaKind.VOICE_NOTES }} clips",
                    accentColor = palette.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // App filter chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                FilterChip(
                    selected = selectedApp == null,
                    onClick = { selectedApp = null },
                    label = { Text("All Messengers") }
                )
                MessengerApp.entries.forEach { app ->
                    val count = ageFilteredAll.count { it.messengerApp == app }
                    FilterChip(
                        selected = selectedApp == app,
                        onClick = { selectedApp = app },
                        label = { Text("${app.displayName} ($count)") },
                        modifier = Modifier.testTag("messenger_app_${app.name.lowercase()}")
                    )
                }
            }

            // Age filter chips (All / 30d+ / 90d+ / 180d+)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 2.dp)
            ) {
                MessengerAgeFilter.entries.forEach { age ->
                    FilterChip(
                        selected = selectedAge == age,
                        onClick = { selectedAge = age },
                        label = { Text(FormatUtils.bilingual(age.labelEn, age.labelHi, hindi)) },
                        modifier = Modifier.testTag("messenger_age_${age.name.lowercase()}")
                    )
                }
            }

            // Media kind chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 2.dp)
            ) {
                FilterChip(
                    selected = selectedKind == null,
                    onClick = { selectedKind = null },
                    label = { Text("All Types") }
                )
                MessengerMediaKind.entries.forEach { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind.displayName) }
                    )
                }
            }

            // Quick-action bar: Select Sent Copies + Compress Filtered Photos in Place
            if (sentFiles.isNotEmpty() || compressibleFilteredPhotos.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    if (sentFiles.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onSelectSentMedia(sentFiles.map { it.id }.toSet()) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("messenger_select_sent_btn")
                        ) {
                            Text(
                                text = FormatUtils.bilingual("Sent (${sentFiles.size})", "भेजे (${sentFiles.size})", hindi),
                                color = palette.warning,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (compressibleFilteredPhotos.isNotEmpty()) {
                        OutlinedButton(
                            enabled = !isCompressing,
                            onClick = {
                                val targetIds = if (selectedCompressiblePhotos.isNotEmpty()) {
                                    selectedCompressiblePhotos.map { it.id }.toSet()
                                } else {
                                    compressibleFilteredPhotos.take(30).map { it.id }.toSet()
                                }
                                onCompressPhotosInPlace(targetIds)
                            },
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("messenger_compress_in_place_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compress,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val targetCount = if (selectedCompressiblePhotos.isNotEmpty()) {
                                selectedCompressiblePhotos.size
                            } else {
                                compressibleFilteredPhotos.size.coerceAtMost(30)
                            }
                            Text(
                                text = FormatUtils.bilingual(
                                    "Compress ($targetCount)",
                                    "कंप्रेस ($targetCount)",
                                    hindi
                                ),
                                color = palette.primary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(
                                icon = Icons.AutoMirrored.Rounded.Chat,
                                tint = palette.success,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = if (selectedAge != MessengerAgeFilter.ALL && messengerFiles.isNotEmpty()) {
                                    FormatUtils.bilingual("No Media Older Than ${selectedAge.labelEn}", "${selectedAge.labelHi} से पुरानी मीडिया नहीं", hindi)
                                } else {
                                    FormatUtils.bilingual("No Messenger Media Found", "कोई मैसेंजर मीडिया नहीं मिला", hindi)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (selectedAge != MessengerAgeFilter.ALL && messengerFiles.isNotEmpty()) {
                                "Try switching back to All Ages or a shorter threshold to inspect newer WhatsApp and Telegram media."
                            } else {
                                "Grant Full Device Storage Access and run Smart Scan to discover WhatsApp, WhatsApp Business, and Telegram Sent/Received videos, voice notes, stickers & documents."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                if (selectedAge != MessengerAgeFilter.ALL && messengerFiles.isNotEmpty()) {
                                    selectedAge = MessengerAgeFilter.ALL
                                } else {
                                    onGrantStorageOrScan()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (selectedAge != MessengerAgeFilter.ALL && messengerFiles.isNotEmpty()) {
                                    "Show All Ages"
                                } else {
                                    "Scan Messenger Folders"
                                },
                                color = palette.primary
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { file ->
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

            if (selectedVisible.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.navBarSurface)
                        .border(0.8.dp, palette.glassBorder)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    GlassCTA(
                        text = if (useSafeTrashVault) {
                            "Move ${selectedVisible.size} to Trash • ${FormatUtils.formatBytes(selectedBytes)}"
                        } else {
                            "Delete ${selectedVisible.size} Item(s) • ${FormatUtils.formatBytes(selectedBytes)}"
                        },
                        icon = Icons.Rounded.DeleteOutline,
                        isDanger = !useSafeTrashVault,
                        onClick = { showConfirm = true },
                        testTagName = "messenger_clean_btn"
                    )
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(if (useSafeTrashVault) "Move Messenger Media to Safe Trash?" else "Delete Messenger Media?") },
            text = {
                Text(
                    if (useSafeTrashVault) {
                        "Move ${selectedVisible.size} selected file(s) (${FormatUtils.formatBytes(selectedBytes)}) to Safe Trash Vault? You can restore them anytime before auto-expiry."
                    } else {
                        "Permanently delete ${selectedVisible.size} selected file(s) (${FormatUtils.formatBytes(selectedBytes)})?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        onDeleteSelected(selectedVisible.map { it.id }.toSet())
                    }
                ) {
                    Text(if (useSafeTrashVault) "Move to Trash" else "Delete", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
