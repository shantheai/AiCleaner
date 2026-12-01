package com.example.ui.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppsUsageOverviewSnapshot
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.MemoryTrimResult
import com.example.ui.components.CircularGaugeMeter
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Dedicated Memory Inspector window opened from Home's Memory gauge:
 * - Live RAM usage from Android ActivityManager.MemoryInfo (Total / Used / Available / Threshold)
 * - Safe background cache trimming via ActivityManager.killBackgroundProcesses() with honest delta reporting
 * - Ranked list of recently active / large user apps with direct one-tap guided Force Stop
 *   (opens Android's native App Info screen safely without Accessibility abuse).
 */
@Composable
fun MemoryInspectorScreen(
    deviceHealth: DeviceHealthReport,
    installedApps: List<InstalledAppInfo>,
    usageOverview: AppsUsageOverviewSnapshot,
    hasUsageAccess: Boolean,
    memoryTrimResult: MemoryTrimResult?,
    memoryTrimBusy: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onTrimBackgroundMemory: () -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onRefresh()
    }

    val totalRam = deviceHealth.totalRamBytes.coerceAtLeast(1L)
    val availRam = deviceHealth.availableRamBytes.coerceIn(0L, totalRam)
    val usedRam = (totalRam - availRam).coerceAtLeast(0L)
    val usedPct = ((usedRam.toDouble() / totalRam.toDouble()) * 100.0).toInt().coerceIn(0, 100)

    val screenTimeByPkg = remember(usageOverview.topByScreenTime) {
        usageOverview.topByScreenTime.associateBy { it.packageName }
    }

    val userApps = remember(installedApps) {
        installedApps.filter { !it.isSystemApp }
    }

    val displayedApps = remember(userApps, screenTimeByPkg, filterIndex) {
        when (filterIndex) {
            0 -> userApps.sortedWith(
                compareByDescending<InstalledAppInfo> { screenTimeByPkg[it.packageName]?.screenTimeMs ?: 0L }
                    .thenByDescending { it.lastUsedMs }
                    .thenByDescending { it.totalReportedBytes }
            )
            1 -> userApps.sortedByDescending { it.totalReportedBytes }
            else -> userApps.sortedBy { it.appName.lowercase() }
        }.take(45)
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Memory", "मेमोरी", hindi),
            subtitle = "${FormatUtils.formatBytes(availRam)} ${FormatUtils.bilingual("available", "उपलब्ध", hindi)}",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = FormatUtils.bilingual("Refresh memory", "मेमोरी रिफ़्रेश करें", hindi),
                    onClick = onRefresh,
                    testTagName = "memory_refresh_btn"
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Live RAM Hero Card
                item(key = "memory_hero_card") {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_hero_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularGaugeMeter(
                                title = FormatUtils.bilingual("RAM Used", "रैम उपयोग", hindi),
                                percent = usedPct,
                                usedLabel = FormatUtils.formatBytes(usedRam),
                                secondaryLabel = "of ${FormatUtils.formatBytes(totalRam)}",
                                accentColor = if (deviceHealth.isLowMemory || usedPct >= 85) palette.warning else palette.secondary,
                                onClick = onRefresh,
                                testTagName = "memory_live_gauge",
                                ringSize = 112.dp
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                MemoryStatRow(
                                    label = FormatUtils.bilingual("Total RAM", "कुल रैम", hindi),
                                    value = FormatUtils.formatBytes(totalRam)
                                )
                                MemoryStatRow(
                                    label = FormatUtils.bilingual("In use", "उपयोग में", hindi),
                                    value = FormatUtils.formatBytes(usedRam)
                                )
                                MemoryStatRow(
                                    label = FormatUtils.bilingual("Available", "उपलब्ध", hindi),
                                    value = FormatUtils.formatBytes(availRam),
                                    highlight = true
                                )
                                if (deviceHealth.ramLowMemoryThresholdBytes > 0L) {
                                    MemoryStatRow(
                                        label = FormatUtils.bilingual("Low threshold", "न्यूनतम सीमा", hindi),
                                        value = FormatUtils.formatBytes(deviceHealth.ramLowMemoryThresholdBytes)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (memoryTrimBusy) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(palette.glassElevated)
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = palette.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = FormatUtils.bilingual("Trimming background caches…", "बैकग्राउंड कैश ट्रिम हो रहा है…", hindi),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                            }
                        } else {
                            GlassCTA(
                                text = FormatUtils.bilingual("Trim background apps", "बैकग्राउंड ऐप्स ट्रिम करें", hindi),
                                icon = Icons.Rounded.CleaningServices,
                                onClick = onTrimBackgroundMemory,
                                testTagName = "memory_trim_background_btn"
                            )
                        }

                        if (memoryTrimResult != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val deltaLabel = if (memoryTrimResult.reclaimedBytes > 0L) {
                                FormatUtils.bilingual(
                                    "Measured +${FormatUtils.formatBytes(memoryTrimResult.reclaimedBytes)} available RAM after trimming ${memoryTrimResult.packagesTrimmed} background package(s).",
                                    "${memoryTrimResult.packagesTrimmed} बैकग्राउंड ऐप ट्रिम के बाद +${FormatUtils.formatBytes(memoryTrimResult.reclaimedBytes)} रैम उपलब्ध।",
                                    hindi
                                )
                            } else {
                                FormatUtils.bilingual(
                                    "Sent background trim request for ${memoryTrimResult.packagesTrimmed} app(s). Use Force stop below for stubborn active apps.",
                                    "${memoryTrimResult.packagesTrimmed} ऐप्स को बैकग्राउंड ट्रिम भेजा गया। सक्रिय ऐप्स के लिए नीचे फ़ोर्स स्टॉप उपयोग करें।",
                                    hindi
                                )
                            }
                            Text(
                                text = deltaLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // 2. Honest Android Sandbox Disclosure + Usage Access Prompt (if needed)
                if (!hasUsageAccess) {
                    item(key = "memory_usage_permission_card") {
                        LiquidGlassCard(
                            cornerRadius = 20.dp,
                            accentBorder = palette.primary.copy(alpha = 0.45f),
                            contentPadding = 16.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = FormatUtils.bilingual("Unlock recently active app ranking", "हाल ही में सक्रिय ऐप्स की रैंकिंग खोलें", hindi),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = FormatUtils.bilingual(
                                            "Grant Android Usage Access to highlight apps that ran recently and stayed active. Android does not expose exact per-app RAM bytes to third-party apps.",
                                            "हाल ही में सक्रिय ऐप्स देखने के लिए Android Usage Access अनुमति दें।",
                                            hindi
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(palette.primary.copy(alpha = 0.16f))
                                            .clickable(onClick = onOpenUsageAccessSettings)
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("memory_grant_usage_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = FormatUtils.bilingual("Grant Usage Access", "Usage Access दें", hindi),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item(key = "memory_honesty_caption") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = FormatUtils.bilingual(
                                    "Ranked by recent foreground/background activity & app footprint. Tap Force stop to open Android App Info.",
                                    "हाल की गतिविधि के अनुसार क्रमबद्ध। Android App Info खोलने के लिए फ़ोर्स स्टॉप दबाएं।",
                                    hindi
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // 3. Filter Control
                item(key = "memory_filter_control") {
                    LiquidGlassSegmentedControl(
                        options = listOf(
                            FormatUtils.bilingual("Recent", "हाल ही में", hindi),
                            FormatUtils.bilingual("Largest", "सबसे बड़े", hindi),
                            FormatUtils.bilingual("A–Z", "A–Z", hindi)
                        ),
                        selectedIndex = filterIndex,
                        fullWidth = true,
                        testTags = listOf("memory_filter_recent", "memory_filter_largest", "memory_filter_az"),
                        onSelect = { filterIndex = it }
                    )
                }

                // 4. App List with Direct Guided Force Stop
                item(key = "memory_apps_header") {
                    Text(
                        text = FormatUtils.bilingual(
                            "ACTIVE & INSTALLED APPS (${displayedApps.size})",
                            "सक्रिय और इंस्टॉल किए गए ऐप्स (${displayedApps.size})",
                            hindi
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textMuted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (displayedApps.isEmpty()) {
                    item(key = "memory_apps_empty") {
                        LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = FormatUtils.bilingual("No user apps found to inspect.", "जांचने के लिए कोई ऐप नहीं मिला।", hindi),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted
                            )
                        }
                    }
                } else {
                    item(key = "memory_apps_list_sheet") {
                        NativeGroupedSection(modifier = Modifier.fillMaxWidth()) {
                            displayedApps.forEachIndexed { idx, app ->
                                val usageItem = screenTimeByPkg[app.packageName]
                                val activitySubtitle = buildString {
                                    if (usageItem != null && usageItem.screenTimeMs > 60_000L) {
                                        val mins = (usageItem.screenTimeMs / 60_000L).toInt()
                                        val hrs = mins / 60
                                        val remMin = mins % 60
                                        append(if (hrs > 0) "${hrs}h ${remMin}m active" else "${remMin}m active")
                                    } else if (app.lastUsedMs > 0L) {
                                        append("Used ${formatRelativeTimeShort(app.lastUsedMs)}")
                                    } else {
                                        append("Installed app")
                                    }
                                    if (app.totalReportedBytes > 0L) {
                                        append(" · ")
                                        append(FormatUtils.formatBytes(app.totalReportedBytes))
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable { onOpenAppInfo(app.packageName) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(palette.glassElevated)
                                            .border(0.5.dp, palette.glassBorder, CircleShape)
                                    ) {
                                        Text(
                                            text = app.appName.firstOrNull()?.uppercase() ?: "A",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = activitySubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(palette.danger.copy(alpha = 0.14f))
                                            .border(0.5.dp, palette.danger.copy(alpha = 0.35f), RoundedCornerShape(100.dp))
                                            .clickable { onOpenAppInfo(app.packageName) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                            .testTag("memory_force_stop_${app.packageName}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = "Force stop ${app.appName}",
                                            tint = palette.danger,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = FormatUtils.bilingual("Force stop", "फ़ोर्स स्टॉप", hindi),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.danger,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                if (idx < displayedApps.lastIndex) {
                                    NativeInsetDivider(startIndent = 66.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryStatRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    val palette = LocalGlassPalette.current
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) palette.success else palette.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

private fun formatRelativeTimeShort(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 2L -> "just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        else -> "${days}d ago"
    }
}
