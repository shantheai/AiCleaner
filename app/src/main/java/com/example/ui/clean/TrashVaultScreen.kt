package com.example.ui.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.TrashItemEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.MessengerMediaKind
import com.example.domain.model.ScannedFile
import com.example.ui.components.DonutSegment
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SegmentedDonutChart
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class TrashVaultTab(val label: String) {
    TRASH("Trash Vault"),
    MESSAGING("WhatsApp & TG Split")
}

private enum class MessagingSplitFilter(val label: String) {
    SENT("Sent"),
    RECEIVED("Received"),
    VOICE("Voice Notes"),
    VIDEOS("Videos"),
    STICKERS("Stickers")
}

/**
 * SCREEN 4: TRASH VAULT & MESSAGING SPLIT (Reference Image 2 & 3)
 * - Top Card: Large Liquid Glass card with a Segmented Circular Ring ("XX% Full") + red-tinted
 *   glass "Empty Trash" button.
 * - List: Recently deleted files with 1-tap "Restore" & "Delete" buttons.
 * - Messaging Split Tab: Dedicated WhatsApp & Telegram media split into Sent, Received,
 *   Voice Notes, Videos, and Stickers.
 */
@Composable
fun TrashVaultScreen(
    trashItems: List<TrashItemEntity>,
    messengerFiles: List<ScannedFile> = emptyList(),
    selectedFileIds: Set<String> = emptySet(),
    retentionDays: Int,
    hindi: Boolean,
    onBack: () -> Unit,
    onRestoreItem: (TrashItemEntity) -> Unit,
    onDeleteItemPermanently: (TrashItemEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    onToggleMessengerFile: (String) -> Unit = {},
    onCleanMessengerIds: (Set<String>) -> Unit = {}
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(TrashVaultTab.TRASH) }
    var activeMsgFilter by remember { mutableStateOf(MessagingSplitFilter.SENT) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    val totalTrashBytes = remember(trashItems) { trashItems.sumOf { it.sizeBytes } }
    // Visual trash ring capacity reference (e.g. 2 GB soft quota or dynamic percentage)
    val trashCapacityBytes = 2L * 1024L * 1024L * 1024L
    val trashFillPct = if (totalTrashBytes <= 0L) {
        0
    } else {
        ((totalTrashBytes * 100L) / trashCapacityBytes).toInt().coerceIn(5, 100)
    }
    val now = System.currentTimeMillis()

    val filteredMessenger = remember(messengerFiles, activeMsgFilter) {
        when (activeMsgFilter) {
            MessagingSplitFilter.SENT -> messengerFiles.filter { it.messengerKind == MessengerMediaKind.SENT_MEDIA }
            MessagingSplitFilter.RECEIVED -> messengerFiles.filter { it.messengerKind == MessengerMediaKind.RECEIVED_MEDIA }
            MessagingSplitFilter.VOICE -> messengerFiles.filter { it.messengerKind == MessengerMediaKind.VOICE_NOTES }
            MessagingSplitFilter.VIDEOS -> messengerFiles.filter { it.category == FileCategory.VIDEOS }
            MessagingSplitFilter.STICKERS -> messengerFiles.filter { it.messengerKind == MessengerMediaKind.STICKERS_STATUS }
        }
    }
    val selectedMessenger = remember(filteredMessenger, selectedFileIds) {
        filteredMessenger.filter { it.id in selectedFileIds }
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "trash_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Trash Vault & Messaging", "ट्रैश वॉल्ट और मैसेजिंग", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${trashItems.size} in trash • ${messengerFiles.size} WhatsApp/TG media",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            // Tab Switcher
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TrashVaultTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) palette.primary.copy(alpha = 0.22f)
                                    else palette.glassSurface.copy(alpha = 0.65f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.primary else palette.glassBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    activeTab = tab
                                }
                                .padding(vertical = 12.dp)
                                .testTag("trash_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) palette.primary else palette.textMuted
                            )
                        }
                    }
                }
            }

            if (activeTab == TrashVaultTab.TRASH) {
                // TOP SEGMENTED RING TRASH CARD (Ref Image 2 bottom center)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 26.dp, accentGlow = palette.danger)
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glass3DIcon(
                                        icon = Icons.Rounded.DeleteSweep,
                                        tint = Color(0xFFFF6B6B),
                                        contentDescription = null,
                                        containerSize = 44.dp,
                                        iconSize = 24.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = FormatUtils.bilingual("Trash Vault", "ट्रैश वॉल्ट", hindi),
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = FormatUtils.formatBytes(totalTrashBytes),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color(0xFFFF7A7A)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Auto-purges after $retentionDays days. Tap Restore on any file to undo deletion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            val expiringSoonBytes = remember(trashItems, now) {
                                val threeDaysMs = 3L * 24L * 60L * 60L * 1000L
                                trashItems.filter { it.expiresAtMs - now <= threeDaysMs }.sumOf { it.sizeBytes }
                            }
                            val recentTrashBytes = (totalTrashBytes - expiringSoonBytes).coerceAtLeast(0L)
                            val donutSegments = remember(totalTrashBytes, recentTrashBytes, expiringSoonBytes) {
                                if (totalTrashBytes <= 0L) {
                                    emptyList()
                                } else {
                                    listOfNotNull(
                                        if (recentTrashBytes > 0L) DonutSegment("Recent", recentTrashBytes.toFloat() / totalTrashBytes.toFloat(), Color(0xFFFF6B6B)) else null,
                                        if (expiringSoonBytes > 0L) DonutSegment("Expiring", expiringSoonBytes.toFloat() / totalTrashBytes.toFloat(), Color(0xFFFFB84D)) else null
                                    )
                                }
                            }

                            SegmentedDonutChart(
                                usedPercent = trashFillPct,
                                segments = donutSegments,
                                centerSubtitle = "Full",
                                size = 104.dp,
                                strokeWidth = 12.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Prominent Red-Tinted Liquid Glass "Empty Trash" Button
                        GlassCTA(
                            text = if (trashItems.isNotEmpty()) {
                                "Empty Trash (${FormatUtils.formatBytes(totalTrashBytes)})"
                            } else {
                                "Trash is Empty"
                            },
                            icon = Icons.Rounded.DeleteForever,
                            isDanger = true,
                            enabled = trashItems.isNotEmpty(),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showEmptyConfirm = true
                            },
                            testTagName = "trash_empty_all_btn"
                        )
                    }
                }

                if (trashItems.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp) {
                            Text(
                                text = "Safe Trash Vault is Clean",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Files cleaned while Safe Trash Vault is enabled appear here so you can recover accidental deletions with one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                } else {
                    items(trashItems, key = { it.id }) { item ->
                        val daysLeft = (((item.expiresAtMs - now) / (1000L * 60L * 60L * 24L)).coerceAtLeast(0L)).toInt()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = 20.dp)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = item.fileName,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${FormatUtils.formatBytes(item.sizeBytes)} • ${item.categoryName} • Expires in ${daysLeft}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.warning
                            )
                            Text(
                                text = "Original: ${item.originalPath}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { onRestoreItem(item) },
                                    modifier = Modifier.weight(1f).testTag("trash_restore_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Restore", color = palette.success, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { onDeleteItemPermanently(item) },
                                    modifier = Modifier.weight(1f).testTag("trash_delete_${item.id}")
                                ) {
                                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete", color = palette.danger, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                // MESSAGING SPLIT TAB (WhatsApp & Telegram: Sent, Received, Voice Notes, Videos, Stickers)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 24.dp, accentGlow = palette.success)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.AutoMirrored.Rounded.Chat, tint = palette.success, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WhatsApp & Telegram Media Split",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${messengerFiles.size} media files (${FormatUtils.formatBytes(messengerFiles.sumOf { it.sizeBytes })}) separated locally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            MessagingSplitFilter.entries.forEach { filter ->
                                val count = when (filter) {
                                    MessagingSplitFilter.SENT -> messengerFiles.count { it.messengerKind == MessengerMediaKind.SENT_MEDIA }
                                    MessagingSplitFilter.RECEIVED -> messengerFiles.count { it.messengerKind == MessengerMediaKind.RECEIVED_MEDIA }
                                    MessagingSplitFilter.VOICE -> messengerFiles.count { it.messengerKind == MessengerMediaKind.VOICE_NOTES }
                                    MessagingSplitFilter.VIDEOS -> messengerFiles.count { it.category == FileCategory.VIDEOS }
                                    MessagingSplitFilter.STICKERS -> messengerFiles.count { it.messengerKind == MessengerMediaKind.STICKERS_STATUS }
                                }
                                FilterChip(
                                    selected = activeMsgFilter == filter,
                                    onClick = { activeMsgFilter = filter },
                                    label = { Text("${filter.label} ($count)") }
                                )
                            }
                        }

                        if (selectedMessenger.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassCTA(
                                text = "Clean ${selectedMessenger.size} Selected (${FormatUtils.formatBytes(selectedMessenger.sumOf { it.sizeBytes })})",
                                icon = Icons.Rounded.DeleteSweep,
                                isDanger = true,
                                onClick = { onCleanMessengerIds(selectedMessenger.map { it.id }.toSet()) },
                                testTagName = "messenger_split_clean_btn"
                            )
                        }
                    }
                }

                if (filteredMessenger.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp) {
                            Text(
                                text = "No ${activeMsgFilter.label} media detected",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Run Smart Scan with Storage Access or grant your WhatsApp/Telegram Media folder to inspect ${activeMsgFilter.label.lowercase()} files.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                } else {
                    items(filteredMessenger.take(60), key = { it.id }) { file ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(cornerRadius = 18.dp)
                                .clickable(enabled = file.canDeleteDirectly) { onToggleMessengerFile(file.id) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${file.messengerApp?.displayName ?: "Messenger"} • ${FormatUtils.formatBytes(file.sizeBytes)} • ${file.folderLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = file.id in selectedFileIds,
                                enabled = file.canDeleteDirectly,
                                onCheckedChange = { onToggleMessengerFile(file.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text("Empty Safe Trash Vault?") },
            text = {
                Text("Permanently erase ${trashItems.size} item(s) and free ${FormatUtils.formatBytes(totalTrashBytes)}? This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEmptyConfirm = false
                        onEmptyTrash()
                    }
                ) {
                    Text("Empty Permanently", color = palette.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
