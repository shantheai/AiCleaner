package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.RetentionStats
import com.example.domain.model.UserPreferences
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassIconWell
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMediumStyle
import com.example.utils.FormatUtils
import com.example.widget.AiCleanerWidgetType
import com.example.widget.PinWidgetOutcome
import com.example.widget.WidgetSuiteManager

/**
 * In-app Aurora Liquid Glass Home Screen Widget Studio.
 * Previews all three native Android widgets with live device telemetry and provides
 * 1-tap launcher pinning via AppWidgetManager.requestPinAppWidget.
 */
@Composable
fun WidgetStudioScreen(
    storageSummary: DeviceStorageSummary,
    deviceHealth: DeviceHealthReport,
    retentionStats: RetentionStats,
    preferences: UserPreferences,
    hindi: Boolean,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalGlassPalette.current

    var counts by remember { mutableStateOf(WidgetSuiteManager.getActiveWidgetCounts(context)) }
    val pinSupported = remember { WidgetSuiteManager.isPinSupported(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                counts = WidgetSuiteManager.getActiveWidgetCounts(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun pinWidget(type: AiCleanerWidgetType, label: String) {
        when (WidgetSuiteManager.requestPinWidget(context, type)) {
            PinWidgetOutcome.REQUESTED -> {
                onShowMessage("Pin prompt opened for $label.")
                WidgetSuiteManager.updateAllWidgets(context)
            }
            PinWidgetOutcome.UNSUPPORTED_LAUNCHER -> {
                onShowMessage("Long-press your home screen → Widgets → Ai Cleaner to add $label.")
            }
            PinWidgetOutcome.FAILED -> {
                onShowMessage("Could not request widget pin. Add $label from your launcher widget drawer.")
            }
        }
    }

    val isCharging = deviceHealth.batteryStatusLabel.equals("Charging", ignoreCase = true)
    val isFull = deviceHealth.batteryStatusLabel.equals("Full", ignoreCase = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        NativeTopBar(
            title = FormatUtils.bilingual("Home screen widgets", "होम स्क्रीन विजेट", hindi),
            subtitle = if (counts.total > 0) "${counts.total} active on home screen" else "3 Aurora Glass widgets ready",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh all widgets",
                    onClick = {
                        WidgetSuiteManager.updateAllWidgets(context)
                        counts = WidgetSuiteManager.getActiveWidgetCounts(context)
                        onShowMessage("Refreshed all Ai Cleaner home screen widgets.")
                    },
                    testTagName = "widget_studio_refresh_all_btn"
                )
            }
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    LiquidGlassCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GlassIconWell(
                                icon = Icons.Outlined.Widgets,
                                tint = palette.primary,
                                containerSize = 42.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Live offline glass widgets",
                                        "लाइव ऑफ़लाइन ग्लास विजेट",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (pinSupported) {
                                        FormatUtils.bilingual(
                                            "Tap Add to Home Screen on any card below, or long-press your home screen to resize.",
                                            "किसी भी विजेट को जोड़ने के लिए नीचे टैप करें।",
                                            hindi
                                        )
                                    } else {
                                        FormatUtils.bilingual(
                                            "Long-press your home screen → Widgets → Ai Cleaner to place and resize any widget.",
                                            "होम स्क्रीन पर लॉन्ग-प्रेस करके विजेट जोड़ें।",
                                            hindi
                                        )
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }

                // 1. Storage & Quick Clean Widget
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(
                            FormatUtils.bilingual("Storage & Clean (4×2)", "स्टोरेज और क्लीन (4×2)", hindi)
                        )
                        LiquidGlassCard {
                            WidgetHeaderRow(
                                title = "Storage & Clean",
                                subtitle = "Live disk meter, streak badge, 1-tap Smart Clean & Photo Triage",
                                activeCount = counts.storageCount
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            WidgetPreviewFrame {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Ai Cleaner",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF1F5F9),
                                        modifier = Modifier.weight(1f)
                                    )
                                    WidgetPreviewPill(
                                        text = if (retentionStats.currentWeeklyStreak > 0) {
                                            "${retentionStats.currentWeeklyStreak}w streak"
                                        } else "Offline • Safe",
                                        textColor = Color(0xFFB4C5FF)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${storageSummary.usedPercent}% Used",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${storageSummary.health.labelEn} • ${deviceHealth.batteryLevelPercent}%",
                                        style = MonoMediumStyle,
                                        color = Color(0xFFB4C5FF)
                                    )
                                }
                                Text(
                                    text = "${FormatUtils.formatBytes(storageSummary.freeBytes)} free of ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                                    style = MonoMediumStyle,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                WidgetPreviewBar(
                                    fraction = (storageSummary.usedPercent / 100f).coerceIn(0.04f, 1f),
                                    startColor = Color(0xFF2563EB),
                                    endColor = Color(0xFF60A5FA)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    WidgetPreviewButton(
                                        label = "Smart Clean",
                                        primary = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WidgetPreviewButton(
                                        label = "Photo Triage",
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = FormatUtils.bilingual("Add Storage Widget", "स्टोरेज विजेट जोड़ें", hindi),
                                icon = Icons.Outlined.AddToHomeScreen,
                                onClick = { pinWidget(AiCleanerWidgetType.STORAGE_CLEAN, "Storage & Clean") },
                                testTagName = "widget_studio_pin_storage"
                            )
                        }
                    }
                }

                // 2. Battery & Charging Monitor Widget
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(
                            FormatUtils.bilingual("Battery & Charging (4×2)", "बैटरी और चार्जिंग (4×2)", hindi)
                        )
                        LiquidGlassCard {
                            WidgetHeaderRow(
                                title = "Battery & Charging",
                                subtitle = "Live charge %, temperature, wattage, target reminder & Charging Studio",
                                activeCount = counts.batteryCount
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            WidgetPreviewFrame {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BatteryChargingFull,
                                        contentDescription = null,
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Charging",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF1F5F9),
                                        modifier = Modifier.weight(1f)
                                    )
                                    WidgetPreviewPill(
                                        text = when {
                                            isFull -> "Full • ${deviceHealth.batteryPlugTypeLabel}"
                                            isCharging -> "Charging • ${deviceHealth.batteryPlugTypeLabel}"
                                            else -> "On Battery"
                                        },
                                        textColor = if (isCharging || isFull) Color(0xFF34D399) else Color(0xFFB4C5FF)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${deviceHealth.batteryLevelPercent}%",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val tempText = if (deviceHealth.batteryTempCelsius > 0f) {
                                        "${"%.1f".format(deviceHealth.batteryTempCelsius)}°C"
                                    } else "--°C"
                                    val powerText = deviceHealth.batteryWattageWatts?.takeIf { it > 0.1f }
                                        ?.let { " · ${"%.1f".format(it)}W" }
                                        ?: if (deviceHealth.batteryVoltageMv > 0) {
                                            " · ${"%.2f".format(deviceHealth.batteryVoltageMv / 1000f)}V"
                                        } else ""
                                    Text(
                                        text = "$tempText$powerText",
                                        style = MonoMediumStyle,
                                        color = Color(0xFFB4C5FF)
                                    )
                                }
                                Text(
                                    text = "${deviceHealth.batteryHealthLabel} · ${deviceHealth.thermalStatusLabel} · Target ${preferences.batteryChargeTargetPercent}%",
                                    style = MonoMediumStyle,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                WidgetPreviewBar(
                                    fraction = (deviceHealth.batteryLevelPercent / 100f).coerceIn(0.04f, 1f),
                                    startColor = Color(0xFF10B981),
                                    endColor = Color(0xFF34D399)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    WidgetPreviewButton(
                                        label = "Charging Studio",
                                        primary = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    WidgetPreviewButton(
                                        label = "Battery",
                                        primary = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = FormatUtils.bilingual("Add Battery Widget", "बैटरी विजेट जोड़ें", hindi),
                                icon = Icons.Outlined.AddToHomeScreen,
                                onClick = { pinWidget(AiCleanerWidgetType.BATTERY_CHARGING, "Battery & Charging") },
                                testTagName = "widget_studio_pin_battery"
                            )
                        }
                    }
                }

                // 3. Quick Hub Command Deck Widget
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(
                            FormatUtils.bilingual("Quick Hub (4×2)", "क्विक हब (4×2)", hindi)
                        )
                        LiquidGlassCard {
                            WidgetHeaderRow(
                                title = "Ai Cleaner Quick Hub",
                                subtitle = "4-in-1 frosted command bar for Clean, Charging, Battery & Photo Triage",
                                activeCount = counts.quickHubCount
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            WidgetPreviewFrame {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Ai Cleaner",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFF1F5F9),
                                        modifier = Modifier.weight(1f)
                                    )
                                    WidgetPreviewPill(
                                        text = "${storageSummary.usedPercent}% Disk · ${deviceHealth.batteryLevelPercent}%${if (isCharging) "⚡" else ""}",
                                        textColor = Color(0xFFB4C5FF)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    QuickHubPreviewTile(
                                        icon = Icons.Outlined.CleaningServices,
                                        label = "Clean",
                                        tint = Color(0xFFB4C5FF),
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickHubPreviewTile(
                                        icon = Icons.Outlined.BatteryChargingFull,
                                        label = "Charging",
                                        tint = Color(0xFF34D399),
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickHubPreviewTile(
                                        icon = Icons.Outlined.BatteryStd,
                                        label = "Battery",
                                        tint = Color(0xFFB4C5FF),
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickHubPreviewTile(
                                        icon = Icons.Outlined.PhotoLibrary,
                                        label = "Triage",
                                        tint = Color(0xFFB4C5FF),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = FormatUtils.bilingual("Add Quick Hub Widget", "क्विक हब विजेट जोड़ें", hindi),
                                icon = Icons.Outlined.AddToHomeScreen,
                                onClick = { pinWidget(AiCleanerWidgetType.QUICK_HUB, "Quick Hub") },
                                testTagName = "widget_studio_pin_hub"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetHeaderRow(
    title: String,
    subtitle: String,
    activeCount: Int
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
        }
        if (activeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(palette.success.copy(alpha = 0.16f))
                    .border(1.dp, palette.success.copy(alpha = 0.45f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$activeCount pinned",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.success
                )
            }
        }
    }
}

@Composable
private fun WidgetPreviewFrame(
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF161B2B),
                        Color(0xFF111420),
                        Color(0xFF141828)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
private fun WidgetPreviewPill(
    text: String,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(Color(0xFF2563EB).copy(alpha = 0.20f))
            .border(0.8.dp, Color(0xFFB4C5FF).copy(alpha = 0.35f), RoundedCornerShape(100.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetPreviewBar(
    fraction: Float,
    startColor: Color,
    endColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(8.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(startColor, endColor)))
        )
    }
}

@Composable
private fun WidgetPreviewButton(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(100.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(
                if (primary) {
                    Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF2563EB)))
                } else {
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.10f)))
                }
            )
            .border(
                width = 1.dp,
                color = if (primary) Color(0xFFB4C5FF).copy(alpha = 0.40f) else Color.White.copy(alpha = 0.18f),
                shape = shape
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (primary) Color.White else Color(0xFFE2E8F0),
            maxLines = 1
        )
    }
}

@Composable
private fun QuickHubPreviewTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(64.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color(0xFFF1F5F9),
            maxLines = 1
        )
    }
}
