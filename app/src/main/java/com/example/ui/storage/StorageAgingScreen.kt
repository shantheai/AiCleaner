package com.example.ui.storage

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.scanner.StorageAgingAnalyzer
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Advanced File Aging & Format Footprint Insights Screen:
 * - Visualizes storage age distribution (<30d, 1-3m, 3-6m, 6-12m, >1yr) with glowing glass bars.
 * - Shows top file extensions (.mp4, .jpg, .apk, .pdf, .zip) ranked by total MB consumed.
 * - Surfaces "Forgotten Heavy Files" (>90 days old & >5 MB) with 1-tap safe batch selection & clean.
 */
@Composable
fun StorageAgingScreen(
    allFiles: List<ScannedFile>,
    selectedIds: Set<String>,
    hindi: Boolean,
    onBack: () -> Unit,
    onStartScan: () -> Unit,
    onToggleFile: (String) -> Unit,
    onSelectForgottenIds: (Set<String>) -> Unit,
    onCleanSelected: (Set<String>) -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var activeBucketKey by remember { mutableStateOf("forgotten") } // default to >1yr or fallback

    val ageBuckets = remember(allFiles) { StorageAgingAnalyzer.computeAgeBuckets(allFiles) }
    val extensionStats = remember(allFiles) { StorageAgingAnalyzer.computeExtensionStats(allFiles, limit = 8) }
    val forgottenHeavy = remember(allFiles) { StorageAgingAnalyzer.findForgottenHeavyFiles(allFiles) }

    val maxBucketBytes = remember(ageBuckets) {
        ageBuckets.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
    }
    val maxExtBytes = remember(extensionStats) {
        extensionStats.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
    }

    val filteredFiles = remember(allFiles, activeBucketKey) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val bucket = ageBuckets.find { it.key == activeBucketKey }
        if (bucket == null) {
            forgottenHeavy
        } else {
            allFiles
                .filter { f ->
                    val age = ((now - f.lastModifiedMs).coerceAtLeast(0L) / dayMs).toInt()
                    age >= bucket.minAgeDays && (bucket.maxAgeDays == null || age <= bucket.maxAgeDays)
                }
                .sortedByDescending { it.sizeBytes }
                .take(40)
        }
    }

    val selectedInView = remember(filteredFiles, selectedIds) {
        filteredFiles.filter { it.id in selectedIds && it.riskLevel != RiskLevel.PROTECTED }
    }
    val selectedBytes = remember(selectedInView) { selectedInView.sumOf { it.sizeBytes } }

    val bucketColors = remember(palette) {
        listOf(
            palette.success, // <30d
            palette.primary, // 1-3m
            palette.secondary, // 3-6m
            palette.warning, // 6-12m
            palette.danger  // >1yr
        )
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
                        testTagName = "aging_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("File Aging & Insights", "फ़ाइल एजिंग इनसाइट्स", hindi),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Discover forgotten heavy files & format breakdown offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            if (allFiles.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.primary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.History, tint = palette.primary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Run a Smart Scan first", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    text = "Scan your local storage to visualize file ages, stale downloads, and format usage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassCTA(
                            text = "Start Smart Scan",
                            icon = Icons.Rounded.Radar,
                            onClick = onStartScan,
                            testTagName = "aging_start_scan_btn"
                        )
                    }
                }
            } else {
                // Card 1: Storage Age Distribution Heatmap
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 24.dp, accentGlow = Color(0xFFFFB84D))
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.History, tint = Color(0xFFFFB84D), contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "File Age Distribution",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${forgottenHeavy.size} forgotten heavy file(s) (>90d, >5 MB • ${FormatUtils.formatBytes(forgottenHeavy.sumOf { it.sizeBytes })})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        ageBuckets.forEachIndexed { idx, bucket ->
                            val barColor = bucketColors[idx % bucketColors.size]
                            val ratio = (bucket.totalBytes.toFloat() / maxBucketBytes.toFloat()).coerceIn(0.03f, 1f)
                            val isSelected = activeBucketKey == bucket.key
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) barColor.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        activeBucketKey = bucket.key
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${bucket.label} (${bucket.fileCount} files)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) barColor else palette.textPrimary
                                    )
                                    Text(
                                        text = FormatUtils.formatBytes(bucket.totalBytes),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = barColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.glassBorder.copy(alpha = 0.35f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.6f), barColor)))
                                    )
                                }
                            }
                        }

                        if (forgottenHeavy.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectForgottenIds(
                                        forgottenHeavy.filter { it.canDeleteDirectly }.map { it.id }.toSet()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("aging_select_forgotten_btn")
                            ) {
                                Text(
                                    text = "Auto-Select ${forgottenHeavy.size} Forgotten Heavy Files",
                                    color = Color(0xFFFFB84D),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Card 2: Top File Extensions Footprint
                if (extensionStats.isNotEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.AutoGraph, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Top File Formats by Size",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Which extensions consume the most space on your phone",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            extensionStats.forEachIndexed { idx, stat ->
                                val barColor = bucketColors[idx % bucketColors.size]
                                val frac = (stat.totalBytes.toFloat() / maxExtBytes.toFloat()).coerceIn(0.04f, 1f)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stat.extension.uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = barColor,
                                        modifier = Modifier.width(56.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.glassBorder.copy(alpha = 0.35f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .height(7.dp)
                                                .clip(CircleShape)
                                                .background(barColor)
                                        )
                                    }
                                    Text(
                                        text = "${FormatUtils.formatBytes(stat.totalBytes)} (${stat.fileCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter chips for browsing any age tier
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = activeBucketKey == "heavy_90d",
                            onClick = { activeBucketKey = "heavy_90d" },
                            label = { Text("Forgotten >5MB (${forgottenHeavy.size})") }
                        )
                        ageBuckets.forEach { bucket ->
                            FilterChip(
                                selected = activeBucketKey == bucket.key,
                                onClick = { activeBucketKey = bucket.key },
                                label = { Text("${bucket.label} (${bucket.fileCount})") }
                            )
                        }
                    }
                }

                if (selectedInView.isNotEmpty()) {
                    item {
                        GlassCTA(
                            text = "Clean ${selectedInView.size} Selected (${FormatUtils.formatBytes(selectedBytes)})",
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = { onCleanSelected(selectedInView.map { it.id }.toSet()) },
                            testTagName = "aging_clean_selected_btn"
                        )
                    }
                }

                if (filteredFiles.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 20.dp) {
                            Text(
                                text = "No files in this age bracket — tap another age bar above to inspect.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted
                            )
                        }
                    }
                } else {
                    items(filteredFiles, key = { it.id }) { file ->
                        val isSelected = file.id in selectedIds
                        val isProtected = file.riskLevel == RiskLevel.PROTECTED
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlass(
                                    cornerRadius = 18.dp,
                                    accentGlow = if (isSelected) palette.primary else null
                                )
                                .clickable(enabled = !isProtected && file.canDeleteDirectly) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleFile(file.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (isSelected) "Selected" else "Not selected",
                                tint = when {
                                    isProtected -> palette.textMuted.copy(alpha = 0.4f)
                                    isSelected -> palette.primary
                                    else -> palette.textMuted
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${FormatUtils.formatAge(file.lastModifiedMs)} • ${file.folderLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
