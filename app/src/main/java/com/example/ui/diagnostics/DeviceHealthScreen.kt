package com.example.ui.diagnostics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.HardwareBenchmarkProgress
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlin.math.roundToInt

/**
 * SPEED TEST & HARDWARE BENCHMARK
 * Focused purely on Storage, RAM & CPU speed testing, live RAM pressure, and device hardware specs.
 * All battery health, thermal throttling, charging studio, and 80% charge alerts live in Battery & Charging.
 */
@Composable
fun DeviceHealthScreen(
    report: DeviceHealthReport,
    benchmarkProgress: HardwareBenchmarkProgress,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCancelBenchmark: () -> Unit = {},
    onOpenHardwareLab: () -> Unit = {},
    onOpenDeveloperSettings: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var showMethodologyNotes by rememberSaveable { mutableStateOf(false) }
    val usedRam = (report.totalRamBytes - report.availableRamBytes).coerceAtLeast(0L)
    val ramPercent = if (report.totalRamBytes > 0L) {
        ((usedRam.toDouble() / report.totalRamBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0

    Column(modifier = Modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Speed Test", "स्पीड टेस्ट", hindi),
            subtitle = "Storage, RAM & CPU hardware benchmark",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("health_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh hardware metrics",
                        tint = palette.primary
                    )
                }
            }
        )

        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            // Storage, RAM & CPU Deep Hardware Stress Test
            item {
                val benchmarkSummarySubtitle = when {
                    report.storageTierLabel != null && report.benchmarkDurationSec != null -> {
                        val sizePart = report.benchmarkSizeMb?.let { "$it MB flash" } ?: "Flash"
                        val ramPart = report.benchmarkRamGb?.let { "${"%.1f".format(it)} GB RAM" } ?: "RAM"
                        "Estimated tier: ${report.storageTierLabel} • $sizePart / $ramPart in ${"%.1f".format(report.benchmarkDurationSec)}s"
                    }
                    report.storageTierLabel != null -> "Estimated speed tier: ${report.storageTierLabel}"
                    else -> "Genuine 6-stage hardware stress test: 256 MB fsync flash, 4K IOPS, 8 GB off-heap RAM, DRAM latency & multi-core CPU."
                }

                LiquidGlassCard(cornerRadius = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.Speed, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Storage, RAM & CPU Stress Test",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = benchmarkSummarySubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 1: Sequential Flash Write (fsync) & Sequential Flash Read
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "Seq Write (fsync)",
                            value = report.writeSpeedMBps?.let { "${"%.1f".format(it)} MB/s" } ?: "Not run",
                            subtitle = report.benchmarkSizeMb?.let { "$it MB direct NIO" },
                            accentColor = palette.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Seq Read",
                            value = report.readSpeedMBps?.let { "${"%.1f".format(it)} MB/s" } ?: "Not run",
                            subtitle = report.benchmarkSizeMb?.let { "$it MB checksum" },
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 2: 4K Random IOPS & Off-Heap Native RAM Bandwidth
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "4K Rand W / R",
                            value = if (report.randomWriteIops != null && report.randomReadIops != null) {
                                "${report.randomWriteIops} / ${report.randomReadIops}"
                            } else "Not run",
                            subtitle = if (report.randomWriteIops != null) "1,024 sync/read IOPS" else null,
                            accentColor = palette.warning,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "RAM Bandwidth",
                            value = report.ramCopySpeedGBps?.let { "${"%.2f".format(it)} GB/s" } ?: "Not run",
                            subtitle = report.benchmarkRamGb?.let { "${"%.1f".format(it)} GB off-heap" },
                            accentColor = palette.success,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 3: DRAM Pointer-Chase Latency & Multi-Core CPU SHA-256 Throughput
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "RAM Latency",
                            value = report.ramLatencyNs?.let { "${"%.1f".format(it)} ns" } ?: "Not run",
                            subtitle = if (report.ramLatencyNs != null) "16 MB pointer chase" else null,
                            accentColor = palette.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Multi-Core CPU",
                            value = report.cpuThroughputMBps?.let { "${"%.0f".format(it)} MB/s" } ?: "Not run",
                            subtitle = if (report.cpuThroughputMBps != null) "${report.cpuCores} cores SHA-256" else null,
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (benchmarkProgress.isRunning) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.glassElevated.copy(alpha = 0.78f))
                                .padding(12.dp)
                                .testTag("health_benchmark_live_panel")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = benchmarkProgress.stageLabel.ifBlank { "Running deep hardware stress test..." },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${"%.1f".format(benchmarkProgress.elapsedSeconds)}s • ${(benchmarkProgress.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }

                            if (benchmarkProgress.liveSpeedLabel.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Live throughput",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.primary.copy(alpha = 0.14f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = benchmarkProgress.liveSpeedLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            GlassProgress(progress = benchmarkProgress.progress.coerceIn(0.03f, 1f))

                            if (benchmarkProgress.throughputSamples.size >= 2) {
                                Spacer(modifier = Modifier.height(10.dp))
                                BenchmarkThroughputChart(
                                    samples = benchmarkProgress.throughputSamples,
                                    lineColor = palette.primary,
                                    gridColor = palette.glassBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .testTag("health_benchmark_sparkline")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onCancelBenchmark,
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("health_cancel_benchmark_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel stress test",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel Stress Test", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        GlassCTA(
                            text = "Run Deep Stress Test (256 MB / 8 GB)",
                            icon = Icons.Rounded.Speed,
                            onClick = onRunBenchmark,
                            testTagName = "health_run_benchmark_btn"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Expandable Methodology & Accuracy Notes
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showMethodologyNotes = !showMethodologyNotes }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("health_benchmark_methodology_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Methodology & accuracy notes",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textMuted
                            )
                        }
                        Icon(
                            imageVector = if (showMethodologyNotes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showMethodologyNotes) "Collapse methodology" else "Expand methodology",
                            tint = palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    AnimatedVisibility(visible = showMethodologyNotes) {
                        Text(
                            text = "• Stage 1 (Seq Write): Writes 256 MB (128 MB if < 512 MB free) via NIO FileChannel & off-heap direct ByteBuffer with periodic force(true) fsync.\n" +
                                "• Stage 2 (4K Random IOPS): 1,024 random 4 KB writes with sync flushes + 1,024 random 4 KB reads.\n" +
                                "• Stage 3 (Seq Read): Churns a 16 MB buffer before reading back the entire scratch file with a live checksum to prevent JVM optimization. Non-root Android apps cannot drop kernel Linux page caches, so reads on high-RAM phones may partly reflect OS caching.\n" +
                                "• Stage 4 (RAM Bandwidth): Copies 8.0 GB across native off-heap ByteBuffer.allocateDirect buffers.\n" +
                                "• Stage 5 (RAM Latency): Sattolo-shuffled single-cycle pointer chase across a 16 MB array exceeding CPU L2/L3 caches to measure real DRAM hop latency in nanoseconds.\n" +
                                "• Stage 6 (Multi-Core CPU): Parallel SHA-256 hashing across all ${report.cpuCores} cores. All temporary scratch files are deleted automatically on finish or cancel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                }
            }

            // Quick Launcher: Hardware Lab
            item {
                OutlinedButton(
                    onClick = onOpenHardwareLab,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("health_open_hardware_lab_btn")
                ) {
                    Text("Open Hardware Lab", color = palette.primary, fontWeight = FontWeight.SemiBold)
                }
            }

            // Honest RAM Pressure Monitor
            item {
                LiquidGlassCard(cornerRadius = 24.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.Memory, tint = palette.secondary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("RAM Pressure Monitor", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "${FormatUtils.formatBytes(usedRam)} used of ${FormatUtils.formatBytes(report.totalRamBytes)} ($ramPercent%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassProgress(progress = ramPercent / 100f)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${FormatUtils.formatBytes(report.availableRamBytes)} available • Android manages RAM natively — AI Cleaner makes zero RAM-boosting claims.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }

            // USB Debugging & Developer Options Notice
            if (report.adbEnabled || report.developerOptionsEnabled) {
                item {
                    LiquidGlassCard(cornerRadius = 20.dp, accentBorder = palette.warning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.DeveloperMode, tint = palette.warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Developer Security Notice", style = MaterialTheme.typography.titleSmall, color = palette.warning)
                                Text(
                                    text = buildString {
                                        if (report.adbEnabled) append("USB Debugging (ADB) is ON. ")
                                        if (report.developerOptionsEnabled) append("Developer Options are enabled. ")
                                        append("Disable when not actively developing to reduce physical USB exposure.")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenDeveloperSettings,
                            modifier = Modifier.fillMaxWidth().testTag("health_open_dev_settings_btn")
                        ) {
                            Text("Open Developer Settings", color = palette.warning)
                        }
                    }
                }
            }

            // Hardware Specs, VPN & Security Hygiene
            item {
                LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.success) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.PhoneAndroid, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(report.deviceModel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "${report.androidVersionLabel} • ${report.cpuCores} CPU cores",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = "Build Integrity (Read-Only): ${report.rootOrCustomRomIndicator}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.VpnKey, tint = palette.secondary, contentDescription = null, containerSize = 36.dp, iconSize = 18.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("VPN Interface Status (Zero Network Access)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                text = report.activeVpnInterface?.let { "Active VPN tunnel detected ($it)" }
                                    ?: "No active VPN tunnel interface detected",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.VerifiedUser, tint = palette.success, contentDescription = null, containerSize = 36.dp, iconSize = 18.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Privacy-First Local Architecture", style = MaterialTheme.typography.titleSmall, color = palette.success)
                            Text(
                                text = "No INTERNET permission — cannot transmit over the network • Accessibility Service: NONE",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            // Plain-Language Metrics Guide (Storage & Memory)
            item {
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    accentBorder = palette.primary.copy(alpha = 0.35f),
                    modifier = Modifier.testTag("health_plain_language_guide")
                ) {
                    Text(
                        text = "Understanding Speed & Memory Metrics",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Storage (MB / GB): Measured locally via Android StatFs. Deleting files only frees space permanently after Trash is emptied.\n" +
                            "• RAM (Memory): Android keeps recent apps cached in RAM so they reopen faster. Killing apps does not speed up modern Android — AI Cleaner shows honest live pressure instead of fake boosters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun BenchmarkThroughputChart(
    samples: List<Float>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    val latestPct = ((samples.lastOrNull() ?: 0f) * 100f).roundToInt()
    val peakPct = ((samples.maxOrNull() ?: 0f) * 100f).roundToInt()
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Live hardware throughput graph across ${samples.size} samples. Current normalized rate $latestPct percent, peak $peakPct percent."
        }
    ) {
        if (samples.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas

        val padTop = 6.dp.toPx()
        val padBottom = 4.dp.toPx()
        val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)

        // Subtle baseline & midpoint guides
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(0f, size.height - padBottom),
            end = Offset(size.width, size.height - padBottom),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = gridColor.copy(alpha = 0.25f),
            start = Offset(0f, padTop + chartHeight * 0.5f),
            end = Offset(size.width, padTop + chartHeight * 0.5f),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
        val linePath = Path()
        val fillPath = Path()

        samples.forEachIndexed { index, raw ->
            val v = raw.coerceIn(0.04f, 1f)
            val x = index * stepX
            val y = padTop + chartHeight * (1f - v)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height - padBottom)
                fillPath.lineTo(x, y)
            } else {
                val prevV = samples[index - 1].coerceIn(0.04f, 1f)
                val prevX = (index - 1) * stepX
                val prevY = padTop + chartHeight * (1f - prevV)
                val midX = (prevX + x) * 0.5f
                linePath.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
        }

        val lastX = (samples.size - 1) * stepX
        fillPath.lineTo(lastX, size.height - padBottom)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.28f),
                    lineColor.copy(alpha = 0.02f)
                ),
                startY = padTop,
                endY = size.height - padBottom
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val lastY = padTop + chartHeight * (1f - samples.last().coerceIn(0.04f, 1f))
        drawCircle(
            color = lineColor.copy(alpha = 0.25f),
            radius = 5.5.dp.toPx(),
            center = Offset(lastX, lastY)
        )
        drawCircle(
            color = lineColor,
            radius = 3.dp.toPx(),
            center = Offset(lastX, lastY)
        )
    }
}

