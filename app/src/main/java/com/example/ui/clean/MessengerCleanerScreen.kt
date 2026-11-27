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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

/**
 * Dedicated WhatsApp, WhatsApp Business & Telegram Media Cleaner.
 * Groups Sent Media (usually redundant copies), Received Media, Voice Notes,
 * Documents, and Stickers/Statuses for explicit user review.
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
    onGrantStorageOrScan: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var selectedApp by remember { mutableStateOf<MessengerApp?>(null) } // null = All
    var selectedKind by remember { mutableStateOf<MessengerMediaKind?>(null) } // null = All
    var showConfirm by remember { mutableStateOf(false) }

    val filtered = remember(messengerFiles, selectedApp, selectedKind) {
        messengerFiles.filter { f ->
            (selectedApp == null || f.messengerApp == selectedApp) &&
                (selectedKind == null || f.messengerKind == selectedKind)
        }.sortedByDescending { it.sizeBytes }
    }

    val sentFiles = remember(messengerFiles) {
        messengerFiles.filter { it.messengerKind == MessengerMediaKind.SENT_MEDIA && it.canDeleteDirectly }
    }
    val selectedVisible = filtered.filter { it.id in selectedIds }
    val selectedBytes = selectedVisible.sumOf { it.sizeBytes }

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
                        text = "${messengerFiles.size} media files • ${FormatUtils.formatBytes(messengerFiles.sumOf { it.sizeBytes })}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.success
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
                        messengerFiles.filter { it.messengerKind == MessengerMediaKind.VOICE_NOTES }.sumOf { it.sizeBytes }
                    ),
                    subtitle = "${messengerFiles.count { it.messengerKind == MessengerMediaKind.VOICE_NOTES }} clips",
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
                    val count = messengerFiles.count { it.messengerApp == app }
                    FilterChip(
                        selected = selectedApp == app,
                        onClick = { selectedApp = app },
                        label = { Text("${app.displayName} ($count)") },
                        modifier = Modifier.testTag("messenger_app_${app.name.lowercase()}")
                    )
                }
            }

            // Media kind chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp)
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

            if (sentFiles.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onSelectSentMedia(sentFiles.map { it.id }.toSet()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .testTag("messenger_select_sent_btn")
                ) {
                    Text(
                        text = "Quick-Select All Sent Media Copies (${sentFiles.size})",
                        color = palette.warning,
                        fontWeight = FontWeight.SemiBold
                    )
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
                                text = "No Messenger Media Found",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Grant Full Device Storage Access and run Smart Scan to discover WhatsApp, WhatsApp Business, and Telegram Sent/Received videos, voice notes, stickers & documents.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onGrantStorageOrScan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scan Messenger Folders", color = palette.primary)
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
