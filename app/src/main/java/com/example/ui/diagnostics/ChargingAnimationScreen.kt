package com.example.ui.diagnostics

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.BatteryTelemetryEntity
import com.example.data.database.ChargingSessionEntity
import com.example.domain.model.AppsUsageOverviewSnapshot
import com.example.domain.model.ChargingAnimStyle
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.UserPreferences
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.utils.FormatUtils
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Upgraded 6-Section Battery & Charging Hub (Overview, Charging Lab, Battery Health, Usage, Thermal, Settings):
 * - Scrollable frosted glass sub-tabs + top-right Settings icon
 * - Preserves the liquid-drop battery visual anchor (respecting reduced motion)
 * - Fixed non-clipping 6-metric grid (Power, Voltage, Current, Health, Temperature, Thermal)
 * - Strictly honest Android API reporting: never fabricates capacity, cycle count, or per-app mAh.
 */
@Composable
fun ChargingAnimationScreen(
    report: DeviceHealthReport,
    preferences: UserPreferences,
    animStyle: ChargingAnimStyle,
    batteryHistory: List<BatteryTelemetryEntity>,
    chargingSessions: List<ChargingSessionEntity>,
    usageOverview: AppsUsageOverviewSnapshot,
    hasUsageAccess: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefreshLive: () -> Unit,
    onSelectAnimStyle: (ChargingAnimStyle) -> Unit,
    onToggleBattery80LimitAlert: (Boolean) -> Unit,
    onSelectChargeTargetPercent: (Int) -> Unit,
    onToggleLowAlert: (Boolean) -> Unit,
    onSelectLowThresholdPercent: (Int) -> Unit,
    onToggleHighTempAlert: (Boolean) -> Unit,
    onSetHighTempThresholdC: (Int) -> Unit,
    onToggleTempRecoveryAlert: (Boolean) -> Unit,
    onToggleUnusualDrainAlert: (Boolean) -> Unit,
    onToggleSlowChargingAlert: (Boolean) -> Unit,
    onSelectRetentionDays: (Int) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onLogSampleNow: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency

    var activeSection by rememberSaveable { mutableStateOf(BatteryHubSection.OVERVIEW) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var selectedRange by rememberSaveable { mutableStateOf(BatteryTimeRange.H24) }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                onRefreshLive()
                delay(3_000L)
            }
        }
    }

    val drainSummary = remember(report, batteryHistory) {
        BatteryHubAnalytics.computeDrainAndRemaining(report, batteryHistory)
    }
    val advisor = remember(report, preferences, drainSummary) {
        BatteryHubAnalytics.buildSingleAdvisor(report, preferences, drainSummary)
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = if (showSettings) {
                FormatUtils.bilingual("Battery Settings", "बैटरी सेटिंग्स", hindi)
            } else {
                FormatUtils.bilingual("Battery & Charging", "बैटरी और चार्जिंग", hindi)
            },
            subtitle = if (showSettings) {
                FormatUtils.bilingual("Alerts, reminders & retention", "अलर्ट और इतिहास सेटिंग्स", hindi)
            } else {
                BatteryHubAnalytics.formatUpdatedAgo(report.batterySnapshotTimestampMs)
            },
            onBack = {
                if (showSettings) showSettings = false else onBack()
            },
            actions = {
                if (!showSettings) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassIconButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Refresh battery telemetry",
                            onClick = onRefreshLive,
                            testTagName = "battery_hub_refresh_btn"
                        )
                        GlassIconButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Battery settings",
                            onClick = { showSettings = true },
                            testTagName = "battery_hub_settings_btn"
                        )
                    }
                }
            }
        )

        if (!showSettings) {
            BatteryHubSubTabBar(
                activeSection = activeSection,
                hindi = hindi,
                useGlass = useGlass,
                onSelect = { activeSection = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showSettings) {
                    item(key = "battery_settings_panel") {
                        BatterySettingsSection(
                            prefs = preferences,
                            animStyle = animStyle,
                            sampleCount = batteryHistory.size,
                            sessionCount = chargingSessions.size,
                            onSelectAnimStyle = onSelectAnimStyle,
                            onSelectChargeTarget = onSelectChargeTargetPercent,
                            onToggleChargeReminder = onToggleBattery80LimitAlert,
                            onSelectRetentionDays = onSelectRetentionDays,
                            onLogSampleNow = onLogSampleNow,
                            onClearHistory = onClearHistory
                        )
                    }
                } else {
                    when (activeSection) {
                        BatteryHubSection.OVERVIEW -> {
                            item(key = "battery_overview_hero") {
                                BatteryOverviewHeroCard(
                                    report = report,
                                    animStyle = animStyle,
                                    drainSummary = drainSummary,
                                    reducedMotion = config.effectiveReducedMotion
                                )
                            }
                            item(key = "battery_overview_metrics_grid") {
                                BatterySixMetricGrid(report = report)
                            }
                            item(key = "battery_overview_charge_target") {
                                ChargeTargetReminderCard(
                                    targetPercent = preferences.batteryChargeTargetPercent,
                                    reminderEnabled = preferences.batteryChargeTargetReminderEnabled,
                                    hindi = hindi,
                                    onSelectTarget = onSelectChargeTargetPercent,
                                    onToggleReminder = onToggleBattery80LimitAlert
                                )
                            }
                            item(key = "battery_overview_advisor") {
                                SingleBatteryAdvisorCard(advisor = advisor)
                            }
                        }

                        BatteryHubSection.CHARGING -> {
                            item(key = "battery_charging_lab") {
                                ChargingLabSection(
                                    report = report,
                                    prefs = preferences,
                                    sessions = chargingSessions,
                                    hindi = hindi,
                                    onSelectChargeTarget = onSelectChargeTargetPercent,
                                    onToggleChargeReminder = onToggleBattery80LimitAlert
                                )
                            }
                        }

                        BatteryHubSection.HEALTH -> {
                            item(key = "battery_health_lab") {
                                BatteryHealthLabSection(
                                    report = report,
                                    samples = batteryHistory,
                                    hasUsageAccess = hasUsageAccess,
                                    hindi = hindi
                                )
                            }
                        }

                        BatteryHubSection.USAGE -> {
                            item(key = "battery_usage_analytics") {
                                UsageAnalyticsSection(
                                    report = report,
                                    samples = batteryHistory,
                                    selectedRange = selectedRange,
                                    onSelectRange = { selectedRange = it },
                                    usageOverview = usageOverview,
                                    hasUsageAccess = hasUsageAccess,
                                    hindi = hindi,
                                    onOpenUsageAccessSettings = onOpenUsageAccessSettings
                                )
                            }
                        }

                        BatteryHubSection.THERMAL -> {
                            item(key = "battery_thermal_monitor") {
                                ThermalMonitorSection(
                                    report = report,
                                    prefs = preferences,
                                    samples = batteryHistory,
                                    selectedRange = selectedRange,
                                    onSelectRange = { selectedRange = it },
                                    onToggleLowAlert = onToggleLowAlert,
                                    onSelectLowThreshold = onSelectLowThresholdPercent,
                                    onToggleChargeReminder = onToggleBattery80LimitAlert,
                                    onToggleHighTempAlert = onToggleHighTempAlert,
                                    onSetHighTempThresholdC = onSetHighTempThresholdC,
                                    onToggleTempRecoveryAlert = onToggleTempRecoveryAlert,
                                    onToggleUnusualDrainAlert = onToggleUnusualDrainAlert,
                                    onToggleSlowChargingAlert = onToggleSlowChargingAlert
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryHubSubTabBar(
    activeSection: BatteryHubSection,
    hindi: Boolean,
    useGlass: Boolean,
    onSelect: (BatteryHubSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val scrollState = rememberScrollState()
    val pillShape = RoundedCornerShape(100.dp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
    ) {
        BatteryHubSection.entries.forEach { section ->
            val selected = section == activeSection
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .then(
                        when {
                            selected -> Modifier
                                .clip(pillShape)
                                .background(palette.primary)
                            useGlass -> Modifier.deepLiquidGlassSurface(shape = pillShape, elevated = false)
                            else -> Modifier
                                .clip(pillShape)
                                .background(palette.glassElevated)
                                .border(0.5.dp, palette.glassBorder, pillShape)
                        }
                    )
                    .clickable { onSelect(section) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("battery_tab_${section.name.lowercase()}")
            ) {
                Text(
                    text = FormatUtils.bilingual(section.titleEn, section.titleHi, hindi),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) palette.onPrimaryButton else palette.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun BatteryOverviewHeroCard(
    report: DeviceHealthReport,
    animStyle: ChargingAnimStyle,
    drainSummary: BatteryDrainSummary,
    reducedMotion: Boolean
) {
    val palette = LocalGlassPalette.current
    val isCharging = BatteryHubAnalytics.isChargingState(report)
    val accent = when {
        report.batteryLevelPercent <= 15 && !isCharging -> palette.danger
        isCharging -> palette.success
        else -> palette.primary
    }

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "battery_orb_wave")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isCharging) 2800 else 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        animated
    }

    LiquidGlassCard(cornerRadius = 26.dp, contentPadding = 20.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Liquid-Drop Battery Visual Anchor
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val levelFrac = (report.batteryLevelPercent.coerceIn(0, 100) / 100f)

                    // Outer glass ring
                    drawCircle(
                        color = accent.copy(alpha = 0.14f),
                        radius = radius,
                        center = center
                    )

                    when (animStyle) {
                        ChargingAnimStyle.LIQUID_WAVE -> {
                            val circlePath = Path().apply {
                                addOval(
                                    androidx.compose.ui.geometry.Rect(
                                        left = center.x - (radius - 6.dp.toPx()),
                                        top = center.y - (radius - 6.dp.toPx()),
                                        right = center.x + (radius - 6.dp.toPx()),
                                        bottom = center.y + (radius - 6.dp.toPx())
                                    )
                                )
                            }
                            clipPath(circlePath) {
                                val waterTop = size.height * (1f - levelFrac)
                                val amp = if (reducedMotion) 0f else if (isCharging) 7.dp.toPx() else 3.5.dp.toPx()
                                val wavePath = Path().apply {
                                    moveTo(0f, size.height)
                                    lineTo(0f, waterTop)
                                    val steps = 28
                                    for (i in 0..steps) {
                                        val x = (i.toFloat() / steps) * size.width
                                        val y = waterTop + sin((x / size.width) * 2f * PI.toFloat() + phase) * amp
                                        lineTo(x, y)
                                    }
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(
                                    path = wavePath,
                                    brush = Brush.verticalGradient(
                                        listOf(accent.copy(alpha = 0.72f), accent.copy(alpha = 0.34f))
                                    )
                                )
                            }
                        }

                        ChargingAnimStyle.NEON_PLASMA -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(accent.copy(alpha = 0.45f), Color.Transparent),
                                    center = center,
                                    radius = radius * (0.78f + 0.08f * sin(phase))
                                ),
                                radius = radius - 6.dp.toPx(),
                                center = center
                            )
                        }

                        ChargingAnimStyle.PULSE_CORE -> {
                            val pulseRadius = radius * (0.58f + 0.28f * ((sin(phase) + 1f) / 2f))
                            drawCircle(
                                color = accent.copy(alpha = 0.28f),
                                radius = pulseRadius,
                                center = center,
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    // Progress arc
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * levelFrac,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${report.batteryLevelPercent}%",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isCharging) report.batteryPlugTypeLabel else "On battery",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val energyDirection = when {
                report.batteryStatusLabel.equals("Charging", ignoreCase = true) -> "Energy flowing in"
                report.batteryStatusLabel.equals("Full", ignoreCase = true) -> "Fully charged"
                else -> "Discharging"
            }

            Text(
                text = "${report.batteryStatusLabel} · $energyDirection",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = drainSummary.remainingEstimateLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = palette.textMuted
            )
        }
    }
}

/**
 * Fixed 6-Metric Responsive Grid with zero truncated labels or clipped values.
 */
@Composable
private fun BatterySixMetricGrid(report: DeviceHealthReport) {
    val palette = LocalGlassPalette.current

    data class BatteryMetricSpec(
        val label: String,
        val value: String,
        val subNote: String,
        val icon: ImageVector,
        val accent: Color
    )

    val items = listOf(
        BatteryMetricSpec(
            label = "Power",
            value = BatteryHubAnalytics.formatPowerEstimate(report),
            subNote = if (report.batteryWattageWatts != null) "Estimated (V×I)" else "Sensor unavailable",
            icon = Icons.Outlined.Bolt,
            accent = palette.primary
        ),
        BatteryMetricSpec(
            label = "Voltage",
            value = BatteryHubAnalytics.formatVoltage(report),
            subNote = if (report.batteryVoltageMv > 0) "${report.batteryVoltageMv} mV" else "Unavailable",
            icon = Icons.Outlined.Speed,
            accent = palette.secondary
        ),
        BatteryMetricSpec(
            label = "Current",
            value = BatteryHubAnalytics.formatSignedCurrent(report),
            subNote = if (BatteryHubAnalytics.isChargingState(report)) "Charging draw" else "Battery draw",
            icon = Icons.Outlined.Bolt,
            accent = palette.primary
        ),
        BatteryMetricSpec(
            label = "Health",
            value = report.batteryHealthLabel,
            subNote = if (report.batteryHealthPercentEstimate > 0) "Est. ${report.batteryHealthPercentEstimate}%" else report.batteryTech,
            icon = Icons.Outlined.FavoriteBorder,
            accent = palette.success
        ),
        BatteryMetricSpec(
            label = "Temperature",
            value = BatteryHubAnalytics.formatTemperature(report.batteryTempCelsius),
            subNote = if (report.batteryTempCelsius >= 40f) "Warm" else "Normal range",
            icon = Icons.Outlined.Thermostat,
            accent = if (report.batteryTempCelsius >= 40f) palette.warning else palette.success
        ),
        BatteryMetricSpec(
            label = "Thermal",
            value = BatteryHubAnalytics.formatCompactThermal(report.thermalStatusLabel),
            subNote = if (report.isThermalThrottling) "Throttling active" else "No throttling",
            icon = Icons.Outlined.Thermostat,
            accent = if (report.isThermalThrottling) palette.warning else palette.secondary
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                pair.forEach { metric ->
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(metric.accent.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = metric.icon,
                                    contentDescription = null,
                                    tint = metric.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = metric.value,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = metric.subNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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

@Composable
private fun SingleBatteryAdvisorCard(advisor: BatteryAdvisorGuidance) {
    val palette = LocalGlassPalette.current
    val accent = if (advisor.isWarning) palette.warning else palette.success
    LiquidGlassCard(
        cornerRadius = 22.dp,
        accentBorder = accent.copy(alpha = 0.45f),
        contentPadding = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_advisor_card")
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = if (advisor.isWarning) Icons.Rounded.Warning else Icons.Outlined.Info,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = advisor.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                Text(
                    text = advisor.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
    }
}
