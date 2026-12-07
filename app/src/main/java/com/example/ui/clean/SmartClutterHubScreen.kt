package com.example.ui.clean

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.scanner.SmartClutterAnalyzers
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class ClutterHubTab(val label: String) {
    ZIPS("Redundant ZIPs"),
    VOICE_NOTES("Voice Notes"),
    SCREENSHOTS("Screenshots")
}

/**
 * Smart Clutter Hub (100% Offline, No OCR):
 * 1. Redundant ZIP / Already-Extracted Archive Detector
 * 2. Voice Note & Audio Clutter Analyzer (.opus/.ogg/.amr/.m4a)
 * 3. Smart Screenshot Organizer by source app & age (metadata-only, zero OCR)
 */
@Composable
fun SmartClutterHubScreen(
    allFiles: List<ScannedFile>,
    selectedIds: Set<String>,
    hindi: Boolean,
    onBack: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectBatchIds: (Set<String>) -> Unit,
    onDeleteSelected: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    var activeTab by remember { mutableStateOf(ClutterHubTab.ZIPS) }

    val archiveItems = remember(allFiles) { SmartClutterAnalyzers.findRedundantArchives(allFiles) }
    val voiceGroups = remember(allFiles) { SmartClutterAnalyzers.analyzeVoiceNotes(allFiles) }
    val screenshotGroups = remember(allFiles) { SmartClutterAnalyzers.organizeScreenshotsByApp(allFiles) }
    val oldScreenshotIds = remember(allFiles) { SmartClutterAnalyzers.selectOldScreenshotIds(allFiles, 30) }

    val visibleIds = remember(activeTab, archiveItems, voiceGroups, screenshotGroups) {
        when (activeTab) {
            ClutterHubTab.ZIPS -> archiveItems.map { it.file.id }.toSet()
            ClutterHubTab.VOICE_NOTES -> voiceGroups.flatMap { it.files }.map { it.id }.toSet()
            ClutterHubTab.SCREENSHOTS -> screenshotGroups.flatMap { it.files }.map { it.id }.toSet()
        }
    }
    val selectedInTab = remember(selectedIds, visibleIds) { selectedIds.intersect(visibleIds) }
    val selectedBytes = remember(allFiles, selectedInTab) {
        allFiles.filter { it.id in selectedInTab }.sumOf { it.sizeBytes }
    }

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
                        testTagName = "clutter_hub_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Smart Clutter Hub", "स्मार्ट क्लटर हब", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Redundant ZIPs • Voice Notes • Screenshots by App (No OCR)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    ClutterHubTab.entries.forEach { tab ->
                        GlassChip(
                            label = tab.label,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            testTagName = "clutter_tab_${tab.name.lowercase()}"
                        )
                    }
                }
            }

            if (selectedInTab.isNotEmpty()) {
                item {
                    GlassCTA(
                        text = "Clean ${selectedInTab.size} Selected (${FormatUtils.formatBytes(selectedBytes)})",
                        icon = Icons.Rounded.CleaningServices,
                        onClick = { onDeleteSelected(selectedInTab) },
                        testTagName = "clutter_clean_selected_btn"
                    )
                }
            }

            when (activeTab) {
                ClutterHubTab.ZIPS -> {
                    val alreadyExtractedIds = archiveItems.filter { it.isAlreadyExtracted && it.file.canDeleteDirectly && it.file.riskLevel != RiskLevel.PROTECTED }.map { it.file.id }.toSet()
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = Color(0xFFFFB84D)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.FolderZip, tint = Color(0xFFFFB84D), contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Redundant Archive Detector", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "${archiveItems.size} archive(s) • ${alreadyExtractedIds.size} already extracted into sibling folders.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (alreadyExtractedIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Select ${alreadyExtractedIds.size} Already-Extracted ZIP(s)",
                                    material = GlassMaterial.TINTED,
                                    tintColor = Color(0xFFFFB84D),
                                    contentColor = Color(0xFFFFB84D),
                                    height = 46.dp,
                                    onClick = { onSelectBatchIds(alreadyExtractedIds) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "clutter_select_extracted_zips_btn"
                                )
                            }
                        }
                    }

                    if (archiveItems.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("No ZIP/RAR/7z archives found yet. Run AI Smart Scan first.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        items(archiveItems, key = { it.file.id }) { item ->
                            val checked = item.file.id in selectedIds
                            LiquidGlassCard(
                                cornerRadius = 18.dp,
                                contentPadding = 12.dp,
                                accentBorder = if (item.isAlreadyExtracted) Color(0xFFFFB84D) else null,
                                onClick = { if (item.file.canDeleteDirectly) onToggleSelect(item.file.id) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    GlassCheckbox(
                                        checked = checked,
                                        enabled = item.file.canDeleteDirectly,
                                        onCheckedChange = { onToggleSelect(item.file.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${FormatUtils.formatBytes(item.file.sizeBytes)} • ${FormatUtils.formatAge(item.file.lastModifiedMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.primary
                                        )
                                        Text(
                                            text = item.reason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (item.isAlreadyExtracted) Color(0xFFFFB84D) else palette.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ClutterHubTab.VOICE_NOTES -> {
                    val oldVoiceIds = voiceGroups.filter { it.bucketKey != "recent" }
                        .flatMap { it.files }
                        .filter { it.canDeleteDirectly && it.riskLevel != RiskLevel.PROTECTED }
                        .map { it.id }.toSet()

                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.success) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.GraphicEq, tint = palette.success, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Voice Note & Audio Clutter", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    val totalVoiceBytes = voiceGroups.sumOf { it.totalBytes }
                                    val totalVoiceCount = voiceGroups.sumOf { it.files.size }
                                    Text(
                                        text = "$totalVoiceCount voice notes (${FormatUtils.formatBytes(totalVoiceBytes)}) across WhatsApp/Telegram & recordings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (oldVoiceIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Select ${oldVoiceIds.size} Old Voice Notes (30d+)",
                                    material = GlassMaterial.TINTED,
                                    tintColor = palette.success,
                                    contentColor = palette.success,
                                    height = 46.dp,
                                    onClick = { onSelectBatchIds(oldVoiceIds) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "clutter_select_old_voice_btn"
                                )
                            }
                        }
                    }

                    if (voiceGroups.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("No WhatsApp/Telegram voice notes (.opus/.ogg/.amr/.m4a) found in the latest scan.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        voiceGroups.forEach { group ->
                            item {
                                Text(
                                    text = "${group.label} (${group.files.size} • ${FormatUtils.formatBytes(group.totalBytes)})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            items(group.files.take(25), key = { "voice_${it.id}" }) { file ->
                                val checked = file.id in selectedIds
                                LiquidGlassCard(
                                    cornerRadius = 18.dp,
                                    contentPadding = 12.dp,
                                    onClick = { if (file.canDeleteDirectly) onToggleSelect(file.id) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        GlassCheckbox(
                                            checked = checked,
                                            enabled = file.canDeleteDirectly,
                                            onCheckedChange = { onToggleSelect(file.id) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${FormatUtils.formatBytes(file.sizeBytes)} • ${file.folderLabel} • ${FormatUtils.formatAge(file.lastModifiedMs)}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ClutterHubTab.SCREENSHOTS -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = Color(0xFFE7B6F8)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Screenshot, tint = Color(0xFFE7B6F8), contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Screenshot Organizer (By Source App)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    val totalSs = screenshotGroups.sumOf { it.files.size }
                                    val totalSsBytes = screenshotGroups.sumOf { it.totalBytes }
                                    Text(
                                        text = "$totalSs screenshots (${FormatUtils.formatBytes(totalSsBytes)}) organized by app metadata — fast & zero OCR overhead.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (oldScreenshotIds.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Select ${oldScreenshotIds.size} Screenshots Older Than 30d",
                                    material = GlassMaterial.TINTED,
                                    tintColor = Color(0xFFE7B6F8),
                                    contentColor = Color(0xFFE7B6F8),
                                    height = 46.dp,
                                    onClick = { onSelectBatchIds(oldScreenshotIds) },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "clutter_select_old_ss_btn"
                                )
                            }
                        }
                    }

                    if (screenshotGroups.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("No screenshots found yet. Grant storage access and run AI Smart Scan.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        items(screenshotGroups, key = { "ss_grp_${it.sourceAppLabel}" }) { grp ->
                            val cleanableIds = grp.files.filter { it.canDeleteDirectly && it.riskLevel != RiskLevel.PROTECTED }.map { it.id }.toSet()
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(grp.sourceAppLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(
                                            text = "${grp.files.size} screenshots • ${FormatUtils.formatBytes(grp.totalBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFE7B6F8)
                                        )
                                    }
                                    if (cleanableIds.isNotEmpty()) {
                                        GlassButton(
                                            text = "Select All",
                                            contentColor = palette.primary,
                                            height = 44.dp,
                                            onClick = { onSelectBatchIds(cleanableIds) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
