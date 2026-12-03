package com.example.ui.diagnostics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.BatteryTelemetryEntity
import com.example.data.database.ChargingSessionEntity
import com.example.domain.model.AppsUsageOverviewSnapshot
import com.example.domain.model.ChargingAnimStyle
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.UserPreferences
import com.example.ui.components.GlassCTA
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ChargingLabSection(
    report: DeviceHealthReport,
    prefs: UserPreferences,
    sessions: List<ChargingSessionEntity>,
    hindi: Boolean,
    onSelectChargeTarget: (Int) -> Unit,
    onToggleChargeReminder: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    val isCharging = report.batteryStatusLabel.equals("Charging", ignoreCase = true)
    val eta80 = remember(report) { BatteryHubAnalytics.estimateMinutesToTarget(report, 80) }
    val eta100 = remember(report) { BatteryHubAnalytics.estimateMinutesToTarget(report, 100) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live Charging Telemetry Card
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual("Live Charging Lab", "लाइव चार्जिंग लैब", hindi),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${report.chargingSpeedLabel} · ${report.batteryPlugTypeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isCharging) palette.success.copy(alpha = 0.16f) else palette.glassElevated)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isCharging) "Est. ${BatteryHubAnalytics.formatPowerEstimate(report)}" else "Unplugged",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isCharging) palette.success else palette.textMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompactLabMetricTile(
                    label = "Est. time to 80%",
                    value = when {
                        !isCharging -> "On battery"
                        report.batteryLevelPercent >= 80 -> "Reached"
                        eta80 != null -> BatteryHubAnalytics.formatDurationMinutes(eta80)
                        else -> "Calculating…"
                    },
                    modifier = Modifier.weight(1f)
                )
                CompactLabMetricTile(
                    label = "Est. time to 100%",
                    value = when {
                        !isCharging -> "On battery"
                        report.batteryLevelPercent >= 100 -> "Full"
                        eta100 != null -> BatteryHubAnalytics.formatDurationMinutes(eta100)
                        else -> "Calculating…"
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Power wattage is estimated locally from V × I (${BatteryHubAnalytics.formatVoltage(report)} × ${BatteryHubAnalytics.formatSignedCurrent(report)}). Speed class is inferred from observed watts without claiming proprietary charger protocols.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }

        // High-Temp Warning while charging
        if (isCharging && report.batteryTempCelsius >= prefs.batteryHighTempThresholdC) {
            LiquidGlassCard(
                cornerRadius = 20.dp,
                accentBorder = palette.warning.copy(alpha = 0.65f),
                contentPadding = 14.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = palette.warning,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Warm charging detected (${BatteryHubAnalytics.formatTemperature(report.batteryTempCelsius)})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Exceeds your ${prefs.batteryHighTempThresholdC}°C threshold. Keep the phone ventilated while charging.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            }
        }

        // Charge Target Reminder Control
        ChargeTargetReminderCard(
            targetPercent = prefs.batteryChargeTargetPercent,
            reminderEnabled = prefs.batteryChargeTargetReminderEnabled,
            hindi = hindi,
            onSelectTarget = onSelectChargeTarget,
            onToggleReminder = onToggleChargeReminder
        )

        // Persisted Charging Sessions History
        Text(
            text = FormatUtils.bilingual("CHARGING SESSION HISTORY (${sessions.size})", "चार्जिंग सत्र इतिहास (${sessions.size})", hindi),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (sessions.isEmpty()) {
            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No charging sessions logged yet. Plug in your charger while Ai Cleaner runs or during scheduled checks to build your local session history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        } else {
            val timeFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
            NativeGroupedSection(modifier = Modifier.fillMaxWidth()) {
                sessions.take(15).forEachIndexed { idx, session ->
                    val durationMin = ((session.endTimestampMs - session.startTimestampMs) / 60_000L).coerceAtLeast(1L)
                    val gained = (session.endLevelPercent - session.startLevelPercent).coerceAtLeast(0)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${session.startLevelPercent}% → ${session.endLevelPercent}% (+$gained%)",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (session.isOngoing) "Ongoing · ${durationMin}m" else "${durationMin}m · ${session.plugTypeLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (session.isOngoing) palette.success else palette.textMuted
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = timeFmt.format(Date(session.startTimestampMs)),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Avg %.1fW · Peak %.1fW · %.0f–%.0f°C",
                                    session.avgPowerWatts,
                                    session.peakPowerWatts,
                                    session.minTempCelsius,
                                    session.maxTempCelsius
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.textMuted
                            )
                        }
                    }
                    if (idx < minOf(sessions.lastIndex, 14)) {
                        NativeInsetDivider(startIndent = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun BatteryHealthLabSection(
    report: DeviceHealthReport,
    samples: List<BatteryTelemetryEntity>,
    hasUsageAccess: Boolean,
    hindi: Boolean
) {
    val palette = LocalGlassPalette.current
    val availabilityRows = remember(report, hasUsageAccess) {
        BatteryHubAnalytics.buildDiagnosticsAvailability(report, hasUsageAccess)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Capacity & Cycle Count Summary Card
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual("Battery Health Laboratory", "बैटरी हेल्थ लैब", hindi),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Android status: ${report.batteryHealthLabel} · ${report.batteryTech}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.primary.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (report.batteryHealthPercentEstimate > 0) {
                            "Est. ${report.batteryHealthPercentEstimate}%"
                        } else {
                            report.batteryHealthLabel
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                CompactLabMetricTile(
                    label = "Rated design capacity",
                    value = report.batteryDesignCapacityMah?.let { "$it mAh" } ?: "Not exposed",
                    modifier = Modifier.weight(1f)
                )
                CompactLabMetricTile(
                    label = "Estimated full capacity",
                    value = report.batteryEstimatedCapacityMah?.let { "~$it mAh" } ?: "Unavailable",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                CompactLabMetricTile(
                    label = "Charge cycle count",
                    value = report.batteryCycleCount?.let { "$it cycles" } ?: "Not supported on this device",
                    modifier = Modifier.weight(1f)
                )
                CompactLabMetricTile(
                    label = "Live voltage",
                    value = BatteryHubAnalytics.formatVoltage(report),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Capacity & health estimates are derived from Android's charge counter and device profile when available (${BatteryHubAnalytics.formatUpdatedAgo(report.batterySnapshotTimestampMs)}). Values are never fabricated.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }

        // Local Voltage Trend Chart
        BatteryLineChartCard(
            title = "Observed Voltage Trend",
            subtitle = if (samples.size >= 2) "${samples.size} local samples stored" else "Collecting local voltage observations",
            values = samples.map { it.voltageMv / 1000f },
            minY = 3.4f,
            maxY = 4.5f,
            unitSuffix = "V",
            lineColor = palette.primary
        )

        // Transparent Diagnostics Availability Panel
        Text(
            text = "DIAGNOSTICS AVAILABILITY",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        NativeGroupedSection(modifier = Modifier.fillMaxWidth()) {
            availabilityRows.forEachIndexed { idx, row ->
                val statusColor = when (row.status) {
                    DiagnosticStatus.AVAILABLE -> palette.success
                    DiagnosticStatus.ESTIMATED -> palette.primary
                    DiagnosticStatus.UNSUPPORTED -> palette.textMuted
                    DiagnosticStatus.PERMISSION_REQUIRED -> palette.warning
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.metricName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Text(
                            text = row.valueText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = palette.textMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(statusColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = row.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (idx < availabilityRows.lastIndex) {
                    NativeInsetDivider(startIndent = 16.dp)
                }
            }
        }
    }
}

@Composable
internal fun UsageAnalyticsSection(
    report: DeviceHealthReport,
    samples: List<BatteryTelemetryEntity>,
    selectedRange: BatteryTimeRange,
    onSelectRange: (BatteryTimeRange) -> Unit,
    usageOverview: AppsUsageOverviewSnapshot,
    hasUsageAccess: Boolean,
    hindi: Boolean,
    onOpenUsageAccessSettings: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val drainSummary = remember(report, samples) {
        BatteryHubAnalytics.computeDrainAndRemaining(report, samples)
    }
    val rangedSamples = remember(samples, selectedRange) {
        BatteryHubAnalytics.filterSamplesByRange(samples, selectedRange)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Real Drain Rate Card
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CompactLabMetricTile(
                    label = "Observed drain rate",
                    value = drainSummary.drainPercentPerHour?.let {
                        String.format(Locale.US, "%.1f%% / hr", it)
                    } ?: "Learning…",
                    modifier = Modifier.weight(1f)
                )
                CompactLabMetricTile(
                    label = "Remaining estimate",
                    value = drainSummary.remainingEstimateLabel,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = drainSummary.measurementWindowLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }

        // Time Range Selector
        LiquidGlassSegmentedControl(
            options = BatteryTimeRange.entries.map { it.label },
            selectedIndex = BatteryTimeRange.entries.indexOf(selectedRange).coerceAtLeast(0),
            fullWidth = true,
            testTags = BatteryTimeRange.entries.map { "battery_usage_range_${it.label}" },
            onSelect = { idx -> onSelectRange(BatteryTimeRange.entries[idx]) }
        )

        // Real Battery Level History Chart
        BatteryLineChartCard(
            title = "Battery Level History (${selectedRange.label})",
            subtitle = if (rangedSamples.size >= 2) {
                "${rangedSamples.size} real observations logged locally"
            } else {
                "Waiting for at least 2 real local samples in this window"
            },
            values = rangedSamples.map { it.levelPercent.toFloat() },
            minY = 0f,
            maxY = 100f,
            unitSuffix = "%",
            lineColor = palette.success
        )

        // Foreground App Usage Attribution (Honest UsageStats)
        Text(
            text = "FOREGROUND APP ACTIVITY",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (!hasUsageAccess) {
            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Grant Android Usage Access to view top foreground screen-time apps alongside battery drain. Android exposes app usage time rather than exact electrical mAh per app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                    GlassCTA(
                        text = FormatUtils.bilingual("Enable Usage Access", "Usage Access चालू करें", hindi),
                        onClick = onOpenUsageAccessSettings,
                        testTagName = "battery_usage_grant_btn"
                    )
                }
            }
        } else {
            val topApps = usageOverview.topByScreenTime.take(8)
            if (topApps.isEmpty()) {
                LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No foreground app screen-time recorded yet in the selected period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            } else {
                NativeGroupedSection(modifier = Modifier.fillMaxWidth()) {
                    topApps.forEachIndexed { idx, item ->
                        val mins = (item.screenTimeMs / 60_000L).toInt().coerceAtLeast(1)
                        val hrs = mins / 60
                        val rem = mins % 60
                        val timeStr = if (hrs > 0) "${hrs}h ${rem}m" else "${rem}m"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.appName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Screen-on time (Android UsageStats)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                            Text(
                                text = timeStr,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = palette.primary
                            )
                        }
                        if (idx < topApps.lastIndex) {
                            NativeInsetDivider(startIndent = 16.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ThermalMonitorSection(
    report: DeviceHealthReport,
    prefs: UserPreferences,
    samples: List<BatteryTelemetryEntity>,
    selectedRange: BatteryTimeRange,
    onSelectRange: (BatteryTimeRange) -> Unit,
    onToggleLowAlert: (Boolean) -> Unit,
    onSelectLowThreshold: (Int) -> Unit,
    onToggleChargeReminder: (Boolean) -> Unit,
    onToggleHighTempAlert: (Boolean) -> Unit,
    onSetHighTempThresholdC: (Int) -> Unit,
    onToggleTempRecoveryAlert: (Boolean) -> Unit,
    onToggleUnusualDrainAlert: (Boolean) -> Unit,
    onToggleSlowChargingAlert: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    val rangedSamples = remember(samples, selectedRange) {
        BatteryHubAnalytics.filterSamplesByRange(samples, selectedRange)
    }
    val chargingSamples = remember(rangedSamples) { rangedSamples.filter { it.isCharging } }
    val peakChargingTemp = remember(chargingSamples) { chargingSamples.maxOfOrNull { it.tempCelsius } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Live Thermal Status Card
        LiquidGlassCard(
            cornerRadius = 22.dp,
            accentBorder = if (report.batteryTempCelsius >= prefs.batteryHighTempThresholdC || report.isThermalThrottling) {
                palette.warning.copy(alpha = 0.55f)
            } else null,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Thermostat,
                        contentDescription = null,
                        tint = if (report.batteryTempCelsius >= prefs.batteryHighTempThresholdC) palette.warning else palette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = BatteryHubAnalytics.formatTemperature(report.batteryTempCelsius),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Thermal state: ${report.thermalStatusLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (report.isThermalThrottling) palette.warning.copy(alpha = 0.16f)
                            else palette.success.copy(alpha = 0.14f)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (report.isThermalThrottling) "Warm / Throttled" else "Safe Band",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (report.isThermalThrottling) palette.warning else palette.success
                    )
                }
            }

            if (peakChargingTemp != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Peak observed during charging (${selectedRange.label}): ${BatteryHubAnalytics.formatTemperature(peakChargingTemp)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textMuted
                )
            }
        }

        LiquidGlassSegmentedControl(
            options = BatteryTimeRange.entries.map { it.label },
            selectedIndex = BatteryTimeRange.entries.indexOf(selectedRange).coerceAtLeast(0),
            fullWidth = true,
            testTags = BatteryTimeRange.entries.map { "battery_thermal_range_${it.label}" },
            onSelect = { idx -> onSelectRange(BatteryTimeRange.entries[idx]) }
        )

        BatteryLineChartCard(
            title = "Temperature History (${selectedRange.label})",
            subtitle = "Alert threshold: ${prefs.batteryHighTempThresholdC}°C",
            values = rangedSamples.map { it.tempCelsius },
            minY = 18f,
            maxY = 50f,
            unitSuffix = "°C",
            lineColor = palette.warning,
            referenceLineValue = prefs.batteryHighTempThresholdC.toFloat()
        )

        // Smart Alert Catalogue
        Text(
            text = "SMART BATTERY ALERTS",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        NativeGroupedSection(modifier = Modifier.fillMaxWidth()) {
            AlertToggleRow(
                title = "High temperature alert (${prefs.batteryHighTempThresholdC}°C)",
                subtitle = "Notify when battery warms past your threshold",
                checked = prefs.batteryHighTempAlertEnabled,
                onCheckedChange = onToggleHighTempAlert,
                testTag = "battery_alert_high_temp_switch"
            )
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Slider(
                    value = prefs.batteryHighTempThresholdC.toFloat(),
                    onValueChange = { onSetHighTempThresholdC(it.toInt()) },
                    valueRange = 38f..45f,
                    steps = 6,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.warning,
                        activeTrackColor = palette.warning
                    )
                )
            }
            NativeInsetDivider(startIndent = 16.dp)
            AlertToggleRow(
                title = "Temperature recovery notice",
                subtitle = "Confirm once battery cools 3°C below threshold",
                checked = prefs.batteryTempRecoveryAlertEnabled,
                onCheckedChange = onToggleTempRecoveryAlert,
                testTag = "battery_alert_temp_recovery_switch"
            )
            NativeInsetDivider(startIndent = 16.dp)
            AlertToggleRow(
                title = "Charge target reminder (${prefs.batteryChargeTargetPercent}%)",
                subtitle = "Notification-only reminder to unplug on target",
                checked = prefs.batteryChargeTargetReminderEnabled,
                onCheckedChange = onToggleChargeReminder,
                testTag = "battery_alert_charge_target_switch"
            )
            NativeInsetDivider(startIndent = 16.dp)
            AlertToggleRow(
                title = "Low battery alert (${prefs.batteryLowThresholdPercent}%)",
                subtitle = "Remind before hitting critical battery level",
                checked = prefs.batteryLowAlertEnabled,
                onCheckedChange = onToggleLowAlert,
                testTag = "battery_alert_low_battery_switch"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            ) {
                listOf(20, 15, 10).forEach { pct ->
                    val selected = prefs.batteryLowThresholdPercent == pct
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) palette.primary else palette.glassElevated)
                            .clickable { onSelectLowThreshold(pct) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (selected) palette.onPrimaryButton else palette.textMuted
                        )
                    }
                }
            }
            NativeInsetDivider(startIndent = 16.dp)
            AlertToggleRow(
                title = "Slow charging notice",
                subtitle = "Warn when AC charging stays unusually slow below 85%",
                checked = prefs.batterySlowChargingAlertEnabled,
                onCheckedChange = onToggleSlowChargingAlert,
                testTag = "battery_alert_slow_charge_switch"
            )
            NativeInsetDivider(startIndent = 16.dp)
            AlertToggleRow(
                title = "Unusual drain watch",
                subtitle = "Flag elevated discharge rates in Battery Advisor",
                checked = prefs.batteryUnusualDrainAlertEnabled,
                onCheckedChange = onToggleUnusualDrainAlert,
                testTag = "battery_alert_unusual_drain_switch"
            )
        }
    }
}

@Composable
internal fun BatterySettingsSection(
    prefs: UserPreferences,
    animStyle: ChargingAnimStyle,
    sampleCount: Int,
    sessionCount: Int,
    onSelectAnimStyle: (ChargingAnimStyle) -> Unit,
    onSelectChargeTarget: (Int) -> Unit,
    onToggleChargeReminder: (Boolean) -> Unit,
    onSelectRetentionDays: (Int) -> Unit,
    onLogSampleNow: () -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ChargeTargetReminderCard(
            targetPercent = prefs.batteryChargeTargetPercent,
            reminderEnabled = prefs.batteryChargeTargetReminderEnabled,
            hindi = prefs.hindiEnabled,
            onSelectTarget = onSelectChargeTarget,
            onToggleReminder = onToggleChargeReminder
        )

        // Visualizer Style Picker
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Overview Battery Visual",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassSegmentedControl(
                options = listOf("Liquid Drop", "Neon Orb", "Pulse Ring"),
                selectedIndex = ChargingAnimStyle.entries.indexOf(animStyle).coerceAtLeast(0),
                fullWidth = true,
                onSelect = { idx -> onSelectAnimStyle(ChargingAnimStyle.entries[idx]) }
            )
        }

        // Local History Retention
        LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Local History Retention",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Currently storing $sampleCount telemetry sample(s) and $sessionCount charging session(s) on-device.",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(12.dp))
            val retentionOptions = listOf(7, 14, 30)
            LiquidGlassSegmentedControl(
                options = retentionOptions.map { "${it}d" },
                selectedIndex = retentionOptions.indexOf(prefs.batteryHistoryRetentionDays).coerceAtLeast(1),
                fullWidth = true,
                testTags = retentionOptions.map { "battery_retention_${it}d" },
                onSelect = { idx -> onSelectRetentionDays(retentionOptions[idx]) }
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    GlassCTA(
                        text = "Log sample now",
                        icon = Icons.Outlined.Bolt,
                        onClick = onLogSampleNow,
                        testTagName = "battery_log_sample_btn"
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    GlassCTA(
                        text = "Clear history",
                        icon = Icons.Outlined.DeleteOutline,
                        isDanger = true,
                        onClick = onClearHistory,
                        testTagName = "battery_clear_history_btn"
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChargeTargetReminderCard(
    targetPercent: Int,
    reminderEnabled: Boolean,
    hindi: Boolean,
    onSelectTarget: (Int) -> Unit,
    onToggleReminder: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    val targets = listOf(80, 85, 90, 100)

    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.bilingual("Charge Target Reminder", "चार्ज लक्ष्य रिमाइंडर", hindi),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Reminder only at $targetPercent% — Android apps cannot physically stop charging hardware.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            LiquidGlassSwitch(
                checked = reminderEnabled,
                onCheckedChange = onToggleReminder,
                modifier = Modifier.testTag("battery_charge_target_toggle")
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            targets.forEach { pct ->
                val selected = targetPercent == pct
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (selected) palette.primary else palette.glassElevated)
                        .border(
                            0.5.dp,
                            if (selected) palette.primary else palette.glassBorder,
                            RoundedCornerShape(100.dp)
                        )
                        .clickable { onSelectTarget(pct) }
                        .padding(vertical = 8.dp)
                        .testTag("battery_target_$pct")
                ) {
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) palette.onPrimaryButton else palette.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactLabMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassElevated)
            .border(0.5.dp, palette.glassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 2
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.textPrimary,
            maxLines = 2
        )
    }
}

@Composable
private fun AlertToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun BatteryLineChartCard(
    title: String,
    subtitle: String,
    values: List<Float>,
    minY: Float,
    maxY: Float,
    unitSuffix: String,
    lineColor: Color,
    referenceLineValue: Float? = null
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(cornerRadius = 22.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            if (values.isNotEmpty()) {
                Text(
                    text = String.format(Locale.US, "%.1f%s", values.last(), unitSuffix),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = lineColor
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (values.size < 2) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.glassElevated.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Collecting real on-device observations…",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        } else {
            val gridColor = palette.textMuted.copy(alpha = 0.16f)
            val refColor = palette.danger.copy(alpha = 0.65f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val w = size.width
                val h = size.height
                val span = (maxY - minY).coerceAtLeast(0.1f)

                for (i in 0..2) {
                    val y = h * (i / 2f)
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                }

                if (referenceLineValue != null) {
                    val refNorm = ((referenceLineValue - minY) / span).coerceIn(0f, 1f)
                    val refY = h - (refNorm * h)
                    drawLine(
                        color = refColor,
                        start = Offset(0f, refY),
                        end = Offset(w, refY),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }

                val path = Path()
                val fillPath = Path()
                values.forEachIndexed { idx, v ->
                    val x = (idx.toFloat() / (values.lastIndex.coerceAtLeast(1))) * w
                    val norm = ((v - minY) / span).coerceIn(0f, 1f)
                    val y = h - (norm * (h - 16f)) - 8f
                    if (idx == 0) {
                        path.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        path.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == values.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.24f), Color.Transparent)
                    )
                )
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}
