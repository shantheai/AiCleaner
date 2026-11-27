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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.HardwareBenchmarkProgress
import com.example.ui.components.BatteryGlowRing
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlin.math.roundToInt

/**
 * SCREEN 5: ADVANCED BATTERY & HARDWARE HEALTH
 * - Centerpiece: Circular glowing battery ring (`BatteryGlowRing`).
 * - Real BatteryManager & PowerManager telemetry:
 *   1. Battery Health % estimate + official status (Good / Overheating / Degraded)
 *   2. Temperature (turns red > 40°C)
 *   3. Live Voltage (mV) & Live Current (mA)
 *   4. Charging Alert toggle: "80% Limit Alert" (notifies user to unplug to preserve battery health)
 *   5. Thermal Status (`PowerManager.getCurrentThermalStatus()`) with throttling warning banner
 */
@Composable
fun DeviceHealthScreen(
    report: DeviceHealthReport,
    benchmarkProgress: HardwareBenchmarkProgress,
    batteryLimit80AlertEnabled: Boolean = false,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRunBenchmark: () -> Unit,
    onCancelBenchmark: () -> Unit = {},
    onToggleBattery80LimitAlert: (Boolean) -> Unit = {},
    onOpenChargingStudio: () -> Unit = {},
    onOpenHardwareLab: () -> Unit = {},
    onOpenDeveloperSettings: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    var showMethodologyNotes by rememberSaveable { mutableStateOf(false) }
    var chargeTargetPercent by rememberSaveable { mutableFloatStateOf(80f) }
    val usedRam = (report.totalRamBytes - report.availableRamBytes).coerceAtLeast(0L)
    val ramPercent = if (report.totalRamBytes > 0L) {
        ((usedRam.toDouble() / report.totalRamBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    } else 0
    val isHot = report.batteryTempCelsius > 40f
    val tempColor = if (isHot) palette.danger else palette.success

    Column(modifier = Modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Battery & Hardware Health", "बैटरी और हार्डवेयर हेल्थ", hindi),
            subtitle = "Live BatteryManager & PowerManager telemetry",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("health_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh sensors",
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

            // Thermal Throttling Warning Banner (PowerManager.getCurrentThermalStatus)
            if (report.isThermalThrottling || isHot) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 22.dp, accentGlow = palette.danger)
                            .padding(16.dp)
                            .testTag("thermal_throttling_banner")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Thermostat, tint = palette.danger, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Thermal Throttling / High Heat Warning",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.danger
                                )
                                Text(
                                    text = "Thermal Status: ${report.thermalStatusLabel} (${"%.1f".format(report.batteryTempCelsius)}°C). Pause fast charging or heavy scans to let the battery cool down.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            }

            // 80% Charging Reminder Banner when charging >= 80%
            if (batteryLimit80AlertEnabled && report.batteryLevelPercent >= 80 && report.batteryStatusLabel == "Charging") {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = 20.dp, accentGlow = palette.warning)
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.BatteryAlert, tint = palette.warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "80% reminder — consider unplugging",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.warning
                                )
                                Text(
                                    text = "Battery is at ${report.batteryLevelPercent}%. Notification only — unplug manually if you want to reduce high-voltage cell wear.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            }

            // Battery Ring + Live Telemetry (renders Unavailable when sensors report <= 0)
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = 20.dp)
                        .padding(18.dp)
                ) {
                    BatteryGlowRing(
                        batteryPercent = report.batteryLevelPercent,
                        temperatureC = report.batteryTempCelsius,
                        statusLabel = report.batteryStatusLabel,
                        size = 156.dp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val tempDisplay = if (report.batteryTempCelsius > 0f) "${"%.1f".format(report.batteryTempCelsius)}°C" else "Unavailable"
                    val voltageDisplay = if (report.batteryVoltageMv > 0) "${report.batteryVoltageMv} mV" else "Unavailable"
                    val currentDisplay = report.batteryCurrentFormatted.takeIf { it.isNotBlank() && it != "0 mA" } ?: "Unavailable"
                    val powerDisplay = report.batteryWattageWatts?.takeIf { it > 0.05f }?.let { "${"%.1f".format(it)} W (est.)" } ?: "Unavailable"

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "Health status",
                            value = report.batteryHealthLabel.ifBlank { "Unavailable" },
                            subtitle = if (report.batteryHealthPercentEstimate > 0) "Est. ${report.batteryHealthPercentEstimate}%" else null,
                            accentColor = palette.success,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Temperature",
                            value = tempDisplay,
                            accentColor = tempColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "Voltage",
                            value = voltageDisplay,
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Current",
                            value = currentDisplay,
                            accentColor = palette.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Thermal",
                            value = report.thermalStatusLabel.substringBefore(' ').ifBlank { "Unavailable" },
                            accentColor = if (report.isThermalThrottling) palette.danger else palette.success,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(
                            label = "Estimated Power",
                            value = powerDisplay,
                            accentColor = if (report.isSlowOrBadCableSuspected) palette.warning else palette.success,
                            modifier = Modifier.weight(1f)
                        )
                        GlassMetricCard(
                            label = "Power Source",
                            value = report.batteryPlugTypeLabel.ifBlank { "Unavailable" },
                            accentColor = palette.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Quick Launchers: Charging Studio & Hardware Lab
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onOpenChargingStudio,
                        modifier = Modifier.weight(1f).testTag("health_open_charging_studio_btn")
                    ) {
                        Text("Charging Studio", color = palette.primary, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenHardwareLab,
                        modifier = Modifier.weight(1f).testTag("health_open_hardware_lab_btn")
                    ) {
                        Text("Hardware Lab", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Pattern 2 (AccuBattery-Inspired): Charge Alarm Toggle + Direct-Manipulation Wear Preview Slider
            item {
                val targetInt = (chargeTargetPercent / 5f).roundToInt() * 5
                val wearCyclesPerCharge = when (targetInt) {
                    in 60..65 -> 0.12f
                    70 -> 0.15f
                    75 -> 0.18f
                    80 -> 0.22f
                    85 -> 0.34f
                    90 -> 0.54f
                    else -> 0.78f
                }
                val longevityGain = (1.0f / wearCyclesPerCharge).coerceIn(1.1f, 5.0f)

                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.testTag("battery_charge_wear_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Glass3DIcon(
                                icon = Icons.Rounded.NotificationsActive,
                                tint = palette.primary,
                                contentDescription = null,
                                containerSize = 40.dp,
                                iconSize = 20.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Notify me at 80%",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Notification reminder only — Android apps cannot physically stop charging.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = batteryLimit80AlertEnabled,
                            onCheckedChange = onToggleBattery80LimitAlert,
                            modifier = Modifier.testTag("battery_80_limit_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Interactive Consequence Preview (AccuBattery Pattern)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.glassElevated.copy(alpha = 0.75f))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Charge target explorer",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "$targetInt% • ~${"%.2f".format(wearCyclesPerCharge)} cycles/charge",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (targetInt <= 80) palette.success else palette.warning
                            )
                        }
                        Slider(
                            value = chargeTargetPercent,
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(60, 95).toFloat()
                                if (snapped != chargeTargetPercent) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    chargeTargetPercent = snapped
                                }
                            },
                            valueRange = 60f..95f,
                            steps = 6,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.secondary,
                                activeTrackColor = palette.secondary,
                                inactiveTrackColor = palette.glassBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battery_wear_explorer_slider")
                        )
                        Text(
                            text = "Model estimate: unplugging at $targetInt% can reduce high-voltage cell wear by up to ${"%.1f".format(longevityGain)}× vs. charging to 100%.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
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

            // Hardware Specs, VPN & Security Hygiene
            item {
                LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.success) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.PhoneAndroid, tint = palette.primary, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(report.deviceModel, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "${report.androidVersionLabel} • ${report.cpuCores} CPU cores • ${report.batteryTech}",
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

            // Plain-Language Metrics Guide (Master Spec §6.16–6.17)
            item {
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    accentBorder = palette.primary.copy(alpha = 0.35f),
                    modifier = Modifier.testTag("health_plain_language_guide")
                ) {
                    Text(
                        text = "Understanding Device Metrics",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "• Storage (MB / GB): Measured locally via Android StatFs. Deleting files only frees space permanently after Trash is emptied.\n" +
                            "• RAM (Memory): Android keeps recent apps cached in RAM so they reopen faster. Killing apps does not speed up modern Android — AI Cleaner shows honest live pressure instead of fake boosters.\n" +
                            "• Battery Temperature: 25°C–38°C is normal during everyday use; above 40°C during fast charging or heavy scans increases long-term cell wear.",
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

