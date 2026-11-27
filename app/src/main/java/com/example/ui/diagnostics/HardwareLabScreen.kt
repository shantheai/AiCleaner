package com.example.ui.diagnostics

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.diagnostics.HardwareLabAudioEngine
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.liquidGlass
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

private enum class HardwareLabTab(val label: String) {
    DISPLAY("OLED & Pixels"),
    TOUCH("Multi-Touch"),
    SPEAKER("Speaker & Water"),
    SENSORS("Live Sensors")
}

private data class DisplayTestPanel(val label: String, val color: Color, val isGradient: Boolean = false)

private val DISPLAY_PANELS = listOf(
    DisplayTestPanel("Pure Red (Check Green/Blue stuck pixels)", Color(0xFFFF0000)),
    DisplayTestPanel("Pure Green (Check OLED subpixel uniformity)", Color(0xFF00FF00)),
    DisplayTestPanel("Pure Blue (Check OLED blue burn-in wear)", Color(0xFF0000FF)),
    DisplayTestPanel("Pure White (Check yellow tint & dead pixels)", Color(0xFFFFFFFF)),
    DisplayTestPanel("Pure Black (Check LCD backlight bleed)", Color(0xFF000000)),
    DisplayTestPanel("50% Gray (Best for OLED burn-in & banding)", Color(0xFF808080)),
    DisplayTestPanel("RGB Color Bars (Check color banding)", Color.Black, isGradient = true)
)

/**
 * Offline Hardware Diagnostics Lab:
 * 1. OLED / LCD Dead-Pixel & Burn-In Fullscreen Tester
 * 2. Interactive Multi-Touch Digitizer & 6x10 Dead-Zone Touch Grid
 * 3. Speaker Water-Eject (165 Hz PCM Pulse) & L/Stereo/R Frequency Sweep
 * 4. Real-Time Hardware Sensors (Accelerometer, Gyroscope, Light, Proximity, Magnetometer)
 */
@Composable
fun HardwareLabScreen(
    hindi: Boolean,
    onBack: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(HardwareLabTab.DISPLAY) }
    var fullScreenDisplayIndex by remember { mutableStateOf<Int?>(null) }

    // Speaker audio state
    var audioJob by remember { mutableStateOf<Job?>(null) }
    var activeToneLabel by remember { mutableStateOf<String?>(null) }
    var toneProgress by remember { mutableFloatStateOf(0f) }
    var channelMode by remember { mutableStateOf(HardwareLabAudioEngine.ChannelMode.STEREO) }

    DisposableEffect(Unit) {
        onDispose {
            audioJob?.cancel()
            audioJob = null
        }
    }

    // Live Sensor readings (only registered when SENSORS tab is active to save battery)
    var accelText by remember { mutableStateOf("Waiting for sensor...") }
    var gyroText by remember { mutableStateOf("Waiting for sensor...") }
    var lightText by remember { mutableStateOf("Unavailable") }
    var proximityText by remember { mutableStateOf("Unavailable") }
    var magnetText by remember { mutableStateOf("Unavailable") }

    DisposableEffect(activeTab) {
        if (activeTab != HardwareLabTab.SENSORS) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER ->
                            accelText = String.format(Locale.US, "X %.2f  Y %.2f  Z %.2f m/s²", event.values[0], event.values[1], event.values[2])
                        Sensor.TYPE_GYROSCOPE ->
                            gyroText = String.format(Locale.US, "X %.2f  Y %.2f  Z %.2f rad/s", event.values[0], event.values[1], event.values[2])
                        Sensor.TYPE_LIGHT ->
                            lightText = String.format(Locale.US, "%.1f lux", event.values[0])
                        Sensor.TYPE_PROXIMITY ->
                            proximityText = String.format(Locale.US, "%.1f cm", event.values[0])
                        Sensor.TYPE_MAGNETIC_FIELD ->
                            magnetText = String.format(Locale.US, "X %.1f  Y %.1f  Z %.1f µT", event.values[0], event.values[1], event.values[2])
                    }
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            val sensorTypes = listOf(
                Sensor.TYPE_ACCELEROMETER,
                Sensor.TYPE_GYROSCOPE,
                Sensor.TYPE_LIGHT,
                Sensor.TYPE_PROXIMITY,
                Sensor.TYPE_MAGNETIC_FIELD
            )
            sensorTypes.forEach { type ->
                sm?.getDefaultSensor(type)?.let { sensor ->
                    sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                }
            }
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    // Full-Screen OLED/LCD Burn-in Overlay
    val fsIdx = fullScreenDisplayIndex
    if (fsIdx != null) {
        val panel = DISPLAY_PANELS[fsIdx]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(panel.color)
                .clickable {
                    fullScreenDisplayIndex = if (fsIdx + 1 < DISPLAY_PANELS.size) fsIdx + 1 else null
                }
                .testTag("display_fullscreen_overlay")
        ) {
            if (panel.isGradient) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bands = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.White, Color.Black)
                    val bw = size.width / bands.size
                    bands.forEachIndexed { idx, col ->
                        drawRect(color = col, topLeft = Offset(idx * bw, 0f), size = Size(bw + 1f, size.height))
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${panel.label} • Tap anywhere (${fsIdx + 1}/${DISPLAY_PANELS.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
        return
    }

    fun startAudioTone(label: String, freqHz: Double, durationMs: Long, pulseHz: Double = 0.0) {
        audioJob?.cancel()
        activeToneLabel = label
        toneProgress = 0.02f
        audioJob = scope.launch {
            try {
                HardwareLabAudioEngine.playTone(
                    frequencyHz = freqHz,
                    durationMs = durationMs,
                    channelMode = channelMode,
                    pulseModulationHz = pulseHz,
                    onProgress = { toneProgress = it }
                )
            } finally {
                activeToneLabel = null
                toneProgress = 0f
            }
        }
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
                        testTagName = "hw_lab_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Hardware Diagnostics Lab", "हार्डवेयर डायग्नोस्टिक लैब", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "OLED Pixels • Multi-Touch Grid • 165 Hz Water Eject • Live Sensors",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                }
            }

            // Tab Chips
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    HardwareLabTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("hw_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            when (activeTab) {
                HardwareLabTab.DISPLAY -> {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Smartphone, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("OLED / LCD Dead-Pixel & Burn-In Test", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Inspects full-screen uniform Red, Green, Blue, White, Black, 50% Gray & RGB Gradient panels to spot dead pixels, tinting, or OLED burn-in.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassCTA(
                                text = "Launch Full-Screen Display Check",
                                icon = Icons.Rounded.Smartphone,
                                onClick = { fullScreenDisplayIndex = 0 },
                                testTagName = "hw_start_display_test_btn"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                DISPLAY_PANELS.take(6).forEachIndexed { idx, p ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(p.color)
                                            .clickable { fullScreenDisplayIndex = idx }
                                    )
                                }
                            }
                        }
                    }
                }

                HardwareLabTab.TOUCH -> {
                    item {
                        MultiTouchGridTestCard()
                    }
                }

                HardwareLabTab.SPEAKER -> {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.WaterDrop, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("165 Hz Speaker Water-Eject Pulse", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Synthesizes a modulated 165 Hz low-frequency acoustic wave via Android AudioTrack to help vibrate trapped moisture out of speaker grilles.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            if (activeToneLabel != null) {
                                Text(
                                    text = "Playing: $activeToneLabel",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassProgress(progress = toneProgress.coerceIn(0.05f, 1f))
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        audioJob?.cancel()
                                        activeToneLabel = null
                                        toneProgress = 0f
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("hw_stop_audio_btn")
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop Audio Generator", color = palette.danger)
                                }
                            } else {
                                GlassCTA(
                                    text = "Start 165 Hz Water-Eject (10s)",
                                    icon = Icons.Rounded.WaterDrop,
                                    onClick = { startAudioTone("165 Hz Water-Eject Acoustic Pulse", 165.0, 10_000L, pulseHz = 4.0) },
                                    testTagName = "hw_water_eject_btn"
                                )
                            }
                        }
                    }

                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.secondary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.GraphicEq, tint = palette.secondary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Stereo Speaker & Frequency Test", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Check earpiece/bottom stereo balance and frequency response across bass, mid, and treble.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                HardwareLabAudioEngine.ChannelMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = channelMode == mode,
                                        onClick = { channelMode = mode },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "100 Hz" to 100.0,
                                    "440 Hz" to 440.0,
                                    "1 kHz" to 1000.0,
                                    "4 kHz" to 4000.0
                                ).forEach { (label, freq) ->
                                    OutlinedButton(
                                        onClick = { startAudioTone("$label Pure Sine (${channelMode.label})", freq, 3_500L) },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                    }
                                }
                            }
                        }
                    }
                }

                HardwareLabTab.SENSORS -> {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.success) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Sensors, tint = palette.success, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Live Hardware Sensors", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Direct SensorManager hardware telemetry — tilt, move, or cover the top bezel to verify.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            SensorReadoutRow("Accelerometer", accelText, palette.primary)
                            SensorReadoutRow("Gyroscope", gyroText, palette.secondary)
                            SensorReadoutRow("Magnetometer", magnetText, Color(0xFFFFB84D))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                GlassMetricCard(label = "Ambient Light", value = lightText, accentColor = palette.success, modifier = Modifier.weight(1f))
                                GlassMetricCard(label = "Proximity", value = proximityText, accentColor = palette.primary, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiTouchGridTestCard() {
    val palette = LocalGlassPalette.current
    val cols = 6
    val rows = 8
    val touchedCells = remember { mutableStateMapOf<Int, Boolean>() }
    val activePointers = remember { mutableStateMapOf<Long, Offset>() }
    var maxSimultaneous by remember { mutableIntStateOf(0) }

    val coveragePct = ((touchedCells.size * 100f) / (cols * rows)).toInt().coerceIn(0, 100)

    LiquidGlassCard(cornerRadius = 24.dp, accentBorder = palette.primary) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Glass3DIcon(icon = Icons.Rounded.TouchApp, tint = palette.primary, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Multi-Touch & Digitizer Grid", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(
                        text = "Active fingers: ${activePointers.size} • Max: $maxSimultaneous • Grid: $coveragePct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.success
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    touchedCells.clear()
                    activePointers.clear()
                    maxSimultaneous = 0
                }
            ) {
                Text("Reset", color = palette.primary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .liquidGlass(cornerRadius = 20.dp, accentGlow = palette.primary)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            activePointers.clear()
                            event.changes.forEach { change ->
                                if (change.pressed) {
                                    activePointers[change.id.value] = change.position
                                    val cellW = size.width.toFloat() / cols
                                    val cellH = size.height.toFloat() / rows
                                    val cx = (change.position.x / cellW).toInt().coerceIn(0, cols - 1)
                                    val cy = (change.position.y / cellH).toInt().coerceIn(0, rows - 1)
                                    touchedCells[cy * cols + cx] = true
                                }
                                change.consume()
                            }
                            if (activePointers.size > maxSimultaneous) {
                                maxSimultaneous = activePointers.size
                            }
                        }
                    }
                }
                .testTag("hw_multitouch_canvas")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cellW = size.width / cols
                val cellH = size.height / rows

                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        val hit = touchedCells[idx] == true
                        drawRect(
                            color = if (hit) palette.success.copy(alpha = 0.28f) else Color.Transparent,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW, cellH)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.1f),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW, cellH),
                            style = Stroke(width = 1f)
                        )
                    }
                }

                val pointerPalette = listOf(palette.primary, palette.success, Color(0xFFE7B6F8), Color(0xFFFFC15E), Color(0xFFFF6B8B))
                var i = 0
                activePointers.values.forEach { pos ->
                    val col = pointerPalette[i % pointerPalette.size]
                    i++
                    drawCircle(
                        brush = Brush.radialGradient(listOf(col.copy(alpha = 0.7f), Color.Transparent), center = pos, radius = 44.dp.toPx()),
                        radius = 44.dp.toPx(),
                        center = pos
                    )
                    drawCircle(color = col, radius = 20.dp.toPx(), center = pos, style = Stroke(width = 3.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun SensorReadoutRow(title: String, value: String, accent: Color) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .liquidGlass(cornerRadius = 14.dp, accentGlow = accent)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
    }
}
