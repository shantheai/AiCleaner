package com.example.ui.diagnostics

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.BatteryTelemetryEntity
import com.example.domain.model.ChargingAnimStyle
import com.example.domain.model.DeviceHealthReport
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Live Charging Studio, Liquid-Glass Charging Animations, Bad-Cable Detector & 7-Day Battery/Thermal History.
 * Polls real Android BatteryManager telemetry every 2 seconds while visible.
 */
@Composable
fun ChargingAnimationScreen(
    report: DeviceHealthReport,
    animStyle: ChargingAnimStyle,
    batteryHistory: List<BatteryTelemetryEntity>,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefreshLive: () -> Unit,
    onSelectAnimStyle: (ChargingAnimStyle) -> Unit,
    onLogSampleNow: () -> Unit,
    onClearHistory: () -> Unit
) {
    val palette = LocalGlassPalette.current

    // Live 2-second BatteryManager polling while screen is open
    LaunchedEffect(Unit) {
        while (true) {
            onRefreshLive()
            delay(2_000L)
        }
    }

    val isCharging = report.batteryStatusLabel == "Charging" || report.batteryStatusLabel == "Full"
    val watts = report.batteryWattageWatts
    val wattsLabel = watts?.takeIf { it > 0.05f }?.let { String.format(Locale.US, "%.1f W", it) } ?: "Unavailable"
    val voltsLabel = if (report.batteryVoltageMv > 0) {
        String.format(Locale.US, "%.2f V", report.batteryVoltageMv / 1000f)
    } else "Unavailable"
    val currentLabel = report.batteryCurrentFormatted.takeIf { it.isNotBlank() && it != "0 mA" } ?: "Unavailable"

    val accentColor = when {
        report.batteryTempCelsius > 40f -> palette.danger
        report.isSlowOrBadCableSuspected -> palette.warning
        isCharging -> palette.success
        else -> palette.primary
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
            // Header
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "charging_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Charging Studio", "चार्जिंग स्टूडियो", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Estimated power • Charging diagnostics • 7-day thermal log",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            // Style Switcher Chips
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    ChargingAnimStyle.entries.forEach { style ->
                        FilterChip(
                            selected = animStyle == style,
                            onClick = { onSelectAnimStyle(style) },
                            label = { Text(style.displayName) },
                            modifier = Modifier.testTag("charging_style_${style.id}")
                        )
                    }
                }
            }

            // Native Compose Charging Visualizer Card (no generated raster backdrop)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("charging_animation_hero")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LiquidGlassChargingVisualizer(
                            batteryPercent = report.batteryLevelPercent,
                            wattageWatts = watts ?: 0f,
                            isCharging = isCharging,
                            style = animStyle,
                            accentColor = accentColor,
                            secondaryColor = palette.secondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ElectricBolt,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = report.chargingSpeedLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                        }

                        report.estimatedMinutesToFull?.let { mins ->
                            Spacer(modifier = Modifier.height(4.dp))
                            val h = mins / 60
                            val m = mins % 60
                            val timeText = if (h > 0) "${h}h ${m}m to 100%" else "${m} min to 100%"
                            Text(
                                text = "Rough estimate: $timeText (${report.batteryPlugTypeLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        } ?: run {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Power source: ${report.batteryPlugTypeLabel} • ${report.batteryStatusLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GlassMetricCard(
                                label = "Est. Power",
                                value = wattsLabel,
                                accentColor = accentColor,
                                modifier = Modifier.weight(1f)
                            )
                            GlassMetricCard(
                                label = "Voltage",
                                value = voltsLabel,
                                accentColor = palette.primary,
                                modifier = Modifier.weight(1f)
                            )
                            GlassMetricCard(
                                label = "Current",
                                value = currentLabel,
                                accentColor = palette.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Honest Charging Diagnostics: Possible Causes
            item {
                val diagColor = when {
                    report.isSlowOrBadCableSuspected -> palette.warning
                    isCharging -> palette.success
                    else -> palette.primary
                }
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    accentBorder = if (report.isSlowOrBadCableSuspected) palette.warning else null
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = if (report.isSlowOrBadCableSuspected) Icons.Rounded.WarningAmber else Icons.Rounded.Cable,
                            tint = diagColor,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Charging diagnostics: possible causes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = when {
                                    report.isSlowOrBadCableSuspected ->
                                        "Estimated input is below 4.5 W while under 85%. Possible causes include a low-wattage adapter, computer USB port, worn cable, warm battery throttling, or charging near full."
                                    isCharging ->
                                        "Estimated input: $wattsLabel at $voltsLabel (${if (report.batteryTempCelsius > 0f) "${"%.1f".format(report.batteryTempCelsius)}°C" else "temp unavailable"}) via ${report.batteryPlugTypeLabel}. Accuracy depends on device battery sensors."
                                    else ->
                                        "Connect a charger to view estimated power (V × I). Readings are approximations reported by Android BatteryManager."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            // 7-Day Battery Drain & Thermal History Chart
            item {
                val peakTemp = batteryHistory.maxOfOrNull { it.tempCelsius } ?: report.batteryTempCelsius
                val peakWatts = batteryHistory.maxOfOrNull { it.wattageWatts } ?: (watts ?: 0f)

                LiquidGlassCard(cornerRadius = 20.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Glass3DIcon(icon = Icons.Rounded.History, tint = palette.primary, contentDescription = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("7-Day Battery & Thermal Log", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    text = "${batteryHistory.size} samples • Peak ${if (peakTemp > 0f) "${"%.1f".format(peakTemp)}°C" else "Unavailable"} • Peak ${if (peakWatts > 0.05f) "${"%.1f".format(peakWatts)}W" else "Unavailable"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    BatteryThermalHistoryChart(
                        samples = batteryHistory,
                        batteryColor = palette.primary,
                        thermalColor = palette.danger
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("● Battery % (0–100)", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                        Text("● Temp °C (15–55°C)", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onLogSampleNow,
                            modifier = Modifier.weight(1f).testTag("charging_log_sample_btn")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Now", color = palette.primary)
                        }
                        if (batteryHistory.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearHistory,
                                modifier = Modifier.weight(1f).testTag("charging_clear_history_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Log", color = palette.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassChargingVisualizer(
    batteryPercent: Int,
    wattageWatts: Float,
    isCharging: Boolean,
    style: ChargingAnimStyle,
    accentColor: Color,
    secondaryColor: Color
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val animate = !config.effectiveReducedMotion

    val speedFactor = if (isCharging) (1f + (wattageWatts / 25f).coerceIn(0f, 1.5f)) else 0.55f
    val waveDuration = (2800 / speedFactor).toInt().coerceIn(900, 4200)

    val phase: Float
    val bubbleProgress: Float
    if (animate) {
        val transition = rememberInfiniteTransition(label = "charging_liquid_anim")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(waveDuration, easing = LinearEasing), RepeatMode.Restart),
            label = "wave_phase"
        )
        val b by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween((waveDuration * 1.4f).toInt(), easing = LinearEasing), RepeatMode.Restart),
            label = "bubble_rise"
        )
        phase = p
        bubbleProgress = b
    } else {
        phase = 0f
        bubbleProgress = 0.4f
    }

    val fillFraction = (batteryPercent / 100f).coerceIn(0.06f, 0.98f)
    val sphereFill = palette.glassElevated
    val rimBorder = palette.glassBorder

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(184.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.45f

            when (style) {
                ChargingAnimStyle.LIQUID_WAVE -> {
                    val clipCircle = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                left = center.x - outerR,
                                top = center.y - outerR,
                                right = center.x + outerR,
                                bottom = center.y + outerR
                            )
                        )
                    }
                    drawCircle(color = sphereFill, radius = outerR, center = center)

                    clipPath(clipCircle) {
                        val waterTopY = center.y + outerR - (2f * outerR * fillFraction)
                        val amp = if (isCharging && animate) 8f else 4f

                        val backWave = Path().apply {
                            moveTo(center.x - outerR, center.y + outerR)
                            var x = center.x - outerR
                            while (x <= center.x + outerR + 6f) {
                                val norm = (x - (center.x - outerR)) / (2f * outerR)
                                val y = waterTopY + sin(norm * 2f * PI.toFloat() - phase * 1.15f) * amp
                                lineTo(x, y)
                                x += 6f
                            }
                            lineTo(center.x + outerR, center.y + outerR)
                            close()
                        }
                        drawPath(
                            path = backWave,
                            color = secondaryColor.copy(alpha = 0.22f)
                        )

                        val frontWave = Path().apply {
                            moveTo(center.x - outerR, center.y + outerR)
                            var x = center.x - outerR
                            while (x <= center.x + outerR + 6f) {
                                val norm = (x - (center.x - outerR)) / (2f * outerR)
                                val y = waterTopY + sin(norm * 2.2f * PI.toFloat() + phase) * (amp * 0.85f)
                                lineTo(x, y)
                                x += 6f
                            }
                            lineTo(center.x + outerR, center.y + outerR)
                            close()
                        }
                        drawPath(
                            path = frontWave,
                            color = accentColor.copy(alpha = 0.36f)
                        )
                    }

                    drawCircle(
                        color = accentColor.copy(alpha = 0.65f),
                        radius = outerR,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                ChargingAnimStyle.NEON_PLASMA -> {
                    val deg = (phase * 180f / PI.toFloat())
                    drawCircle(color = sphereFill, radius = outerR, center = center)
                    drawCircle(color = rimBorder, radius = outerR, center = center, style = Stroke(width = 1.5.dp.toPx()))
                    for (ring in 0..1) {
                        val r = outerR * (0.94f - ring * 0.14f)
                        val start = if (ring % 2 == 0) deg else -deg * 1.15f + 90f
                        val col = if (ring == 1) secondaryColor else accentColor
                        drawArc(
                            brush = Brush.sweepGradient(listOf(Color.Transparent, col.copy(alpha = 0.85f), Color.Transparent)),
                            startAngle = start,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fillFraction,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR * 0.68f, center.y - outerR * 0.68f),
                        size = Size(outerR * 1.36f, outerR * 1.36f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                ChargingAnimStyle.PULSE_CORE -> {
                    drawCircle(color = sphereFill, radius = outerR * 0.88f, center = center)
                    if (animate) {
                        for (i in 0..2) {
                            val p = (bubbleProgress + i * 0.33f) % 1f
                            val r = outerR * (0.64f + p * 0.42f)
                            drawCircle(
                                color = accentColor.copy(alpha = (1f - p) * 0.40f),
                                radius = r,
                                center = center,
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }
                    }
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fillFraction,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR * 0.88f, center.y - outerR * 0.88f),
                        size = Size(outerR * 1.76f, outerR * 1.76f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isCharging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging",
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = if (batteryPercent in 0..100) "$batteryPercent%" else "Unavailable",
                style = if (batteryPercent in 0..100) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = if (wattageWatts > 0.1f) String.format(Locale.US, "%.1f W est.", wattageWatts) else "Battery",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun BatteryThermalHistoryChart(
    samples: List<BatteryTelemetryEntity>,
    batteryColor: Color,
    thermalColor: Color
) {
    val palette = LocalGlassPalette.current
    if (samples.size < 2) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .liquidGlass(cornerRadius = 16.dp)
                .padding(16.dp)
        ) {
            Text(
                text = "Tap 'Log Now' or check back later — at least 2 samples are needed to plot your battery and temperature trend.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
        }
        return
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .liquidGlass(cornerRadius = 16.dp)
            .padding(14.dp)
    ) {
        val w = size.width
        val h = size.height
        val count = samples.size
        val stepX = w / (count - 1).coerceAtLeast(1)

        // Subtle horizontal grid lines
        for (g in 0..4) {
            val gy = h * (g / 4f)
            drawLine(
                color = palette.glassBorder.copy(alpha = 0.65f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1f
            )
        }

        val batteryPath = Path()
        val thermalPath = Path()

        samples.forEachIndexed { idx, s ->
            val x = idx * stepX
            val batY = h - (s.levelPercent.coerceIn(0, 100) / 100f) * h
            val tempNorm = ((s.tempCelsius - 15f) / 40f).coerceIn(0f, 1f)
            val tempY = h - tempNorm * h

            if (idx == 0) {
                batteryPath.moveTo(x, batY)
                thermalPath.moveTo(x, tempY)
            } else {
                batteryPath.lineTo(x, batY)
                thermalPath.lineTo(x, tempY)
            }
        }

        drawPath(
            path = batteryPath,
            color = batteryColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = thermalPath,
            color = thermalColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Highlight latest points
        val last = samples.last()
        val lastBatY = h - (last.levelPercent.coerceIn(0, 100) / 100f) * h
        val lastTempY = h - (((last.tempCelsius - 15f) / 40f).coerceIn(0f, 1f)) * h
        drawCircle(color = batteryColor, radius = 5.dp.toPx(), center = Offset(w, lastBatY))
        drawCircle(color = thermalColor, radius = 4.5.dp.toPx(), center = Offset(w, lastTempY))
    }
}
