package com.example.ui.storage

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Radar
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
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryTab(val label: String) {
    CLEANUPS("Cleanups"),
    SCANS("Scans")
}

/**
 * Master Spec §6.21 — Cleaning History & Local PDF Report Export.
 * Displays recorded Room cleanup & scan operations, allows 1-tap offline PDF export via
 * Android's built-in PdfDocument, and lets the user clear local history at any time.
 */
@Composable
fun CleaningHistoryScreen(
    cleanHistory: List<CleanHistoryEntity>,
    scanHistory: List<ScanHistoryEntity>,
    totalBytesFreed: Long,
    totalFilesRemoved: Int,
    onBack: () -> Unit,
    onExportPdfReport: () -> Unit,
    onClearLocalHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var activeTab by remember { mutableStateOf(HistoryTab.CLEANUPS) }
    var showClearConfirm by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.US) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "history_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Cleaning History",
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Local Room journal • Zero cloud upload",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Totals & PDF Export Card
            item {
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    elevated = true,
                    accentBorder = palette.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "VERIFIED CLEANED",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = FormatUtils.formatBytes(totalBytesFreed),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.success
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "ITEMS PROCESSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = "$totalFilesRemoved items",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Permanent deletion cannot be guaranteed recoverable once storage blocks are overwritten. Files moved to Safe Trash Vault remain restorable until retention expires.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    GlassCTA(
                        text = "Export Local Report (PDF)",
                        onClick = onExportPdfReport,
                        icon = Icons.Rounded.PictureAsPdf,
                        testTagName = "history_export_pdf_btn",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (cleanHistory.isNotEmpty() || scanHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_clear_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clear Local History", color = palette.danger)
                        }
                    }
                }
            }

            // Tab Switcher
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HistoryTab.entries.forEach { tab ->
                        val count = if (tab == HistoryTab.CLEANUPS) cleanHistory.size else scanHistory.size
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text("${tab.label} ($count)") },
                            modifier = Modifier.testTag("history_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            if (activeTab == HistoryTab.CLEANUPS) {
                if (cleanHistory.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.History, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "No cleanup operations yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Completed cleanups will appear here with timestamps and verified bytes removed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(cleanHistory, key = { it.id }) { entry ->
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.filesRemoved} item(s) cleaned",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = dateFmt.format(Date(entry.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    if (entry.duplicatesReviewed > 0) {
                                        Text(
                                            text = "${entry.duplicatesReviewed} duplicate group(s) reviewed • 0 protected touched",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondary
                                        )
                                    }
                                }
                                Text(
                                    text = FormatUtils.formatBytes(entry.bytesFreed),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.success
                                )
                            }
                        }
                    }
                }
            } else {
                if (scanHistory.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Radar, tint = palette.secondary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "No scan sessions recorded yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Run a Smart Scan to record accessible storage coverage and findings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(scanHistory, key = { it.id }) { scan ->
                        LiquidGlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${scan.scanMode} Scan • ${scan.filesScanned} files",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = dateFmt.format(Date(scan.timestampMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Text(
                                        text = "Safe: ${FormatUtils.formatBytes(scan.safeBytes)} • Review: ${FormatUtils.formatBytes(scan.reviewBytes)} • Dups: ${scan.duplicateGroups}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Local History?") },
            text = {
                Text("This clears your local scan and cleanup logs from AI Cleaner's database. Your files, whitelist rules, and Private Vault remain untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearLocalHistory()
                    },
                    modifier = Modifier.testTag("history_clear_confirm_btn")
                ) {
                    Text("Clear History", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
