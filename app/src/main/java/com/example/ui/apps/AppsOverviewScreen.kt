package com.example.ui.apps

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AppGrowthDelta
import com.example.domain.model.AppsUsageOverviewSnapshot
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.UsageTimeframe
import com.example.scanner.HeavyForgottenAppEvaluator
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.BentoAmberOnSurface
import com.example.ui.theme.BentoAmberSurface
import com.example.ui.theme.BentoCoralBadge
import com.example.ui.theme.BentoCoralOnBadge
import com.example.ui.theme.BentoEmeraldOnSurface
import com.example.ui.theme.BentoEmeraldSurface
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class OverviewSheetKind {
    DATA_DRAINERS,
    STORAGE_DRAINERS,
    BATTERY_DRAINERS,
    TIMES_OPENED,
    SCREEN_TIME,
    UNUSED_APPS
}

/**
 * Apps Overview screen matching the user's screenshots on a Deep Liquid Glass base with vibrant bento accents:
 * 1. Asymmetric Bento Summary Header (Installed emerald card, System slate card, Tall Amber % used by apps)
 * 2. Drainers (Data, Storage, Battery) with stacked app icons & coral badges
 * 3. Usage (Last 7 days dropdown, 7-day emerald-to-coral bar chart, Times opened / Screen time / Unused)
 * 4. Growing (Honest 5-day snapshot calibration countdown -> live growth deltas)
 * 5. Notifying (Zero-permission Android Notification History + per-app Mute Settings list)
 */
@Composable
fun AppsOverviewScreen(
    storageSummary: DeviceStorageSummary,
    installedApps: List<InstalledAppInfo>,
    usageOverview: AppsUsageOverviewSnapshot,
    selectedTimeframe: UsageTimeframe,
    appGrowthDeltas: List<AppGrowthDelta>,
    earliestSnapshotMs: Long?,
    hasUsageAccess: Boolean,
    hindi: Boolean,
    loadAppIcon: (String) -> ImageBitmap?,
    onBack: () -> Unit,
    onSelectTimeframe: (UsageTimeframe) -> Unit,
    onOpenAppsFiltered: (String) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onArchiveApp: (InstalledAppInfo) -> Unit = {},
    onOpenAppNotificationSettings: (String) -> Unit,
    onOpenBatteryUsageSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var activeSheet by remember { mutableStateOf<OverviewSheetKind?>(null) }
    var infoDialogState by remember { mutableStateOf<Pair<String, String>?>(null) }
    var timeframeExpanded by remember { mutableStateOf(false) }

    val userApps = remember(installedApps) { installedApps.filter { !it.isSystemApp } }
    val systemApps = remember(installedApps) { installedApps.filter { it.isSystemApp } }
    val totalAppsBytes = remember(installedApps) { installedApps.sumOf { it.totalReportedBytes } }
    val appsStoragePercent = remember(totalAppsBytes, storageSummary.totalBytes) {
        if (storageSummary.totalBytes > 0L) {
            ((totalAppsBytes.toDouble() / storageSummary.totalBytes.toDouble()) * 100.0)
                .toInt()
                .coerceIn(0, 100)
        } else 0
    }
    val topStorageApps = remember(installedApps) {
        installedApps.sortedByDescending { it.totalReportedBytes }
    }
    val unusedApps = remember(installedApps) {
        installedApps
            .filter { it.isDormant(daysThreshold = 30) }
            .sortedByDescending { it.totalReportedBytes }
    }
    val heavyForgottenApps = remember(installedApps) {
        HeavyForgottenAppEvaluator.findHeavyForgottenApps(installedApps)
    }
    val appByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }

    // Honest Growing baseline countdown (5 days from earliest recorded snapshot)
    val (growingRemainingLabel, growingProgressFraction) = remember(earliestSnapshotMs, appGrowthDeltas) {
        if (appGrowthDeltas.isNotEmpty()) {
            null to 1f
        } else {
            val fiveDaysMs = 5L * 24L * 60L * 60L * 1000L
            val now = System.currentTimeMillis()
            val elapsed = if (earliestSnapshotMs != null && earliestSnapshotMs > 0L) {
                (now - earliestSnapshotMs).coerceIn(0L, fiveDaysMs)
            } else {
                0L
            }
            val remainingMs = (fiveDaysMs - elapsed).coerceAtLeast(60L * 60L * 1000L)
            val days = remainingMs / (24L * 60L * 60L * 1000L)
            val hours = (remainingMs % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)
            val progress = (elapsed.toFloat() / fiveDaysMs.toFloat()).coerceIn(0.02f, 0.98f)
            "${days}d ${hours}h" to progress
        }
    }

    val quickMuteApps = remember(usageOverview.topByOpens, usageOverview.topByScreenTime, userApps, appByPkg) {
        val prioritized = LinkedHashMap<String, Pair<InstalledAppInfo, String>>()
        usageOverview.topByOpens.forEach { item ->
            val info = appByPkg[item.packageName]
            if (info != null && !info.isSystemApp && prioritized.size < 8) {
                prioritized[info.packageName] = info to "${item.launchCount} opens · ${formatDurationHm(item.screenTimeMs)}"
            }
        }
        usageOverview.topByScreenTime.forEach { item ->
            val info = appByPkg[item.packageName]
            if (info != null && !info.isSystemApp && info.packageName !in prioritized && prioritized.size < 8) {
                prioritized[info.packageName] = info to "Active ${formatDurationHm(item.screenTimeMs)}"
            }
        }
        userApps.sortedByDescending { it.totalReportedBytes }.forEach { info ->
            if (info.packageName !in prioritized && prioritized.size < 8) {
                prioritized[info.packageName] = info to FormatUtils.formatBytes(info.totalReportedBytes)
            }
        }
        prioritized.values.toList()
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Apps Overview", "ऐप्स अवलोकन", hindi),
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { onOpenAppsFiltered("BIGGEST") },
                    modifier = Modifier.testTag("apps_overview_all_apps_btn")
                ) {
                    Text(
                        text = FormatUtils.bilingual("All", "सभी", hindi),
                        color = palette.primary,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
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
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 1. Asymmetric Vibrant Bento Summary Grid (Screenshot 3 top)
                item(key = "apps_overview_bento") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(0.47f)
                        ) {
                            // Top-Left Vibrant Emerald Installed Card
                            val installedShape = RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = 8.dp,
                                bottomStart = 8.dp,
                                bottomEnd = 8.dp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(installedShape)
                                    .background(BentoEmeraldSurface)
                                    .clickable(role = Role.Button) { onOpenAppsFiltered("USER") }
                                    .padding(14.dp)
                                    .testTag("apps_overview_bento_installed")
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "${userApps.size} Installed apps"
                                    }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Text(
                                        text = "${userApps.size}",
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 44.sp
                                        ),
                                        color = BentoEmeraldOnSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = FormatUtils.bilingual("Installed", "इंस्टॉल किए गए", hindi),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        color = BentoEmeraldOnSurface.copy(alpha = 0.85f),
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Apps,
                                    contentDescription = null,
                                    tint = BentoEmeraldOnSurface.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                )
                            }

                            // Bottom-Left Frosted Slate System Card
                            val systemShape = RoundedCornerShape(
                                topStart = 8.dp,
                                topEnd = 8.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 8.dp
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(108.dp)
                                    .clip(systemShape)
                                    .background(palette.glassElevated)
                                    .border(0.75.dp, palette.glassBorder, systemShape)
                                    .clickable(role = Role.Button) { onOpenAppsFiltered("SYSTEM") }
                                    .padding(14.dp)
                                    .testTag("apps_overview_bento_system")
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "${systemApps.size} System apps"
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Android,
                                    contentDescription = null,
                                    tint = palette.textPrimary.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(22.dp)
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    Text(
                                        text = "${systemApps.size}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = FormatUtils.bilingual("System", "सिस्टम", hindi),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Right Tall Vibrant Amber/Gold Card (13% used by apps • 33.4 GB)
                        val amberShape = RoundedCornerShape(
                            topStart = 8.dp,
                            topEnd = 24.dp,
                            bottomStart = 8.dp,
                            bottomEnd = 24.dp
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(0.53f)
                                .height(266.dp)
                                .clip(amberShape)
                                .background(BentoAmberSurface)
                                .clickable(role = Role.Button) { onOpenAppsFiltered("BIGGEST") }
                                .padding(16.dp)
                                .testTag("apps_overview_bento_storage_share")
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "$appsStoragePercent percent used by apps, ${FormatUtils.formatBytes(totalAppsBytes)}"
                                }
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "$appsStoragePercent",
                                        style = MaterialTheme.typography.displayMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                            fontSize = 44.sp
                                        ),
                                        color = BentoAmberOnSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "%",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = BentoAmberOnSurface,
                                        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = FormatUtils.bilingual("used by apps", "ऐप्स द्वारा उपयोग", hindi),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = BentoAmberOnSurface.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = FormatUtils.formatBytes(totalAppsBytes),
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = BentoAmberOnSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 2. Drainers Section (Data, Storage, Battery)
                item(key = "apps_overview_drainers") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        OverviewSectionHeader(
                            title = FormatUtils.bilingual("Drainers", "ड्रेनर्स", hindi),
                            infoTestTag = "apps_overview_drainers_info",
                            onInfoClick = {
                                infoDialogState = FormatUtils.bilingual("Drainers", "ड्रेनर्स", hindi) to
                                    FormatUtils.bilingual(
                                        "Shows apps consuming the most Wi-Fi/mobile Data, Storage space, and foreground Battery activity using Android system stats.",
                                        "एंड्रॉइड सिस्टम आंकड़ों का उपयोग करके सबसे अधिक डेटा, स्टोरेज और बैटरी उपयोग करने वाले ऐप्स दिखाता है।",
                                        hindi
                                    )
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val dataTopBadge = when {
                            usageOverview.totalDataBytes > 0L -> FormatUtils.formatBytes(usageOverview.totalDataBytes)
                            !hasUsageAccess -> FormatUtils.bilingual("Access", "एक्सेस", hindi)
                            else -> null
                        }
                        val storageTopBadge = topStorageApps.firstOrNull()?.takeIf { it.totalReportedBytes > 0L }
                            ?.let { FormatUtils.formatBytes(it.totalReportedBytes) }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Data", "डेटा", hindi),
                                badgeText = dataTopBadge,
                                packageNames = usageOverview.topByData.map { it.packageName },
                                fallbackIcon = Icons.Outlined.CellTower,
                                loadAppIcon = loadAppIcon,
                                testTag = "apps_overview_drainer_data",
                                onClick = { activeSheet = OverviewSheetKind.DATA_DRAINERS },
                                modifier = Modifier.weight(1f)
                            )
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Storage", "स्टोरेज", hindi),
                                badgeText = storageTopBadge,
                                packageNames = topStorageApps.map { it.packageName },
                                fallbackIcon = Icons.Outlined.SdStorage,
                                loadAppIcon = loadAppIcon,
                                testTag = "apps_overview_drainer_storage",
                                onClick = { activeSheet = OverviewSheetKind.STORAGE_DRAINERS },
                                modifier = Modifier.weight(1f)
                            )
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Battery", "बैटरी", hindi),
                                badgeText = null,
                                packageNames = usageOverview.topByScreenTime.map { it.packageName },
                                fallbackIcon = Icons.Outlined.BatteryStd,
                                loadAppIcon = loadAppIcon,
                                showAlertBadge = !hasUsageAccess || usageOverview.topByScreenTime.isEmpty(),
                                testTag = "apps_overview_drainer_battery",
                                onClick = { activeSheet = OverviewSheetKind.BATTERY_DRAINERS },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Usage Section (Dropdown + 7-Day Gradient Bar Chart + Times opened / Screen time / Unused)
                item(key = "apps_overview_usage") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OverviewSectionHeader(
                            title = FormatUtils.bilingual("Usage", "उपयोग", hindi),
                            infoTestTag = "apps_overview_usage_info",
                            onInfoClick = {
                                infoDialogState = FormatUtils.bilingual("Usage", "उपयोग", hindi) to
                                    FormatUtils.bilingual(
                                        "Visualizes your daily foreground screen time, most-opened apps, and unused apps untouched for 30+ days via Android Usage Access.",
                                        "एंड्रॉइड यूसेज एक्सेस के माध्यम से दैनिक स्क्रीन टाइम, सबसे अधिक खोले गए ऐप्स और 30+ दिनों से अनुपयोगी ऐप्स दिखाता है।",
                                        hindi
                                    )
                            }
                        )

                        // Centered timeframe dropdown ("Last 7 days v")
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(100.dp))
                                    .clickable(role = Role.Button) { timeframeExpanded = true }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("apps_overview_timeframe_dropdown")
                            ) {
                                Text(
                                    text = if (hindi) selectedTimeframe.labelHi else selectedTimeframe.labelEn,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textMuted
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Select timeframe",
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = timeframeExpanded,
                                onDismissRequest = { timeframeExpanded = false }
                            ) {
                                UsageTimeframe.entries.forEach { tf ->
                                    DropdownMenuItem(
                                        text = { Text(if (hindi) tf.labelHi else tf.labelEn) },
                                        onClick = {
                                            timeframeExpanded = false
                                            onSelectTimeframe(tf)
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        WeeklyUsageGradientBarChart(
                            bars = usageOverview.dailyBars,
                            maxDayHours = usageOverview.maxDayHours,
                            hasUsageAccess = hasUsageAccess,
                            hindi = hindi,
                            onRequestUsageAccess = onRequestUsageAccess
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Times opened", "खोले जाने की संख्या", hindi),
                                badgeText = null,
                                packageNames = usageOverview.topByOpens.map { it.packageName },
                                fallbackIcon = Icons.AutoMirrored.Outlined.OpenInNew,
                                loadAppIcon = loadAppIcon,
                                testTag = "apps_overview_usage_opens",
                                onClick = { activeSheet = OverviewSheetKind.TIMES_OPENED },
                                modifier = Modifier.weight(1f)
                            )
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Screen time", "स्क्रीन टाइम", hindi),
                                badgeText = null,
                                packageNames = usageOverview.topByScreenTime.map { it.packageName },
                                fallbackIcon = Icons.Outlined.Schedule,
                                loadAppIcon = loadAppIcon,
                                testTag = "apps_overview_usage_screen_time",
                                onClick = { activeSheet = OverviewSheetKind.SCREEN_TIME },
                                modifier = Modifier.weight(1f)
                            )
                            StackedAppsClusterTile(
                                label = FormatUtils.bilingual("Unused", "अनुपयोगी", hindi),
                                badgeText = if (unusedApps.isNotEmpty()) "${unusedApps.size}" else null,
                                packageNames = unusedApps.map { it.packageName },
                                fallbackIcon = Icons.Outlined.HourglassEmpty,
                                loadAppIcon = loadAppIcon,
                                testTag = "apps_overview_usage_unused",
                                onClick = { activeSheet = OverviewSheetKind.UNUSED_APPS },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3b. Heavy + Forgotten (90+ days unused, ranked largest-first with direct Uninstall & App Info)
                if (heavyForgottenApps.isNotEmpty()) {
                    item(key = "apps_overview_heavy_forgotten") {
                        val totalForgottenBytes = remember(heavyForgottenApps) {
                            heavyForgottenApps.sumOf { it.app.totalReportedBytes }
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("apps_overview_heavy_forgotten_section")
                        ) {
                            OverviewSectionHeader(
                                title = FormatUtils.bilingual("Heavy + Forgotten (90+ days)", "भारी और भुलाए गए (90+ दिन)", hindi),
                                infoTestTag = "apps_overview_heavy_forgotten_info",
                                onInfoClick = {
                                    infoDialogState = FormatUtils.bilingual("Heavy + Forgotten", "भारी और भुलाए गए", hindi) to
                                        FormatUtils.bilingual(
                                            "Non-system apps you haven't opened in 90+ days, ranked largest-first so you can reclaim gigabytes with Android's uninstall prompt.",
                                            "90+ दिनों से न खोले गए गैर-सिस्टम ऐप्स, सबसे बड़े से क्रमबद्ध ताकि आप आसानी से स्टोरेज खाली कर सकें।",
                                            hindi
                                        )
                                }
                            )
                            Text(
                                text = FormatUtils.bilingual(
                                    "${heavyForgottenApps.size} forgotten apps holding ${FormatUtils.formatBytes(totalForgottenBytes)}",
                                    "${heavyForgottenApps.size} भुलाए गए ऐप्स (${FormatUtils.formatBytes(totalForgottenBytes)})",
                                    hindi
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.textMuted
                            )
                            heavyForgottenApps.take(5).forEach { item ->
                                val bmp = remember(item.app.packageName) { loadAppIcon(item.app.packageName) }
                                LiquidGlassCard(
                                    cornerRadius = 16.dp,
                                    contentPadding = 12.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("apps_overview_forgotten_row_${item.app.packageName}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AppIconBadgeTile(
                                            bitmap = bmp,
                                            sizeDp = 40,
                                            cornerDp = 10,
                                            borderDp = 1.5f
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.app.appName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.daysUnused}d ${FormatUtils.bilingual("unused", "अप्रयुक्त", hindi)} · ${FormatUtils.formatBytes(item.app.totalReportedBytes)}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = palette.textMuted
                                            )
                                        }
                                        if (!item.app.isSystemApp) {
                                            IconButton(
                                                onClick = { onArchiveApp(item.app) },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("app_archive_btn_${item.app.packageName}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Archive,
                                                    contentDescription = "Archive ${item.app.appName} (keep data)",
                                                    tint = palette.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onOpenAppInfo(item.app.packageName) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("apps_overview_forgotten_info_${item.app.packageName}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = "App Info for ${item.app.appName}",
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onUninstallApp(item.app.packageName) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("apps_overview_forgotten_uninstall_${item.app.packageName}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Uninstall ${item.app.appName}",
                                                tint = palette.danger,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Growing Section (Snapshot Calibration Countdown -> Live Growth List)
                item(key = "apps_overview_growing") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_overview_growing_section")
                    ) {
                        OverviewSectionHeader(
                            title = FormatUtils.bilingual("Growing", "बढ़ते ऐप्स", hindi),
                            infoTestTag = "apps_overview_growing_info",
                            onInfoClick = {
                                infoDialogState = FormatUtils.bilingual("Growing", "बढ़ते ऐप्स", hindi) to
                                    FormatUtils.bilingual(
                                        "Compares periodic offline app-size snapshots recorded on your device to identify apps whose cache or data is expanding rapidly.",
                                        "आपके डिवाइस पर रिकॉर्ड किए गए ऑफ़लाइन ऐप-साइज स्नैपशॉट की तुलना करके तेज़ी से बढ़ते ऐप्स की पहचान करता है।",
                                        hindi
                                    )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (growingRemainingLabel != null) {
                            Text(
                                text = FormatUtils.bilingual(
                                    "This feature becomes available once enough time has passed to provide results",
                                    "परिणाम प्रदान करने के लिए पर्याप्त समय बीत जाने के बाद यह सुविधा उपलब्ध होगी",
                                    hindi
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(BentoEmeraldSurface)
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                                    .testTag("apps_overview_growing_countdown_pill")
                            ) {
                                CircularProgressIndicator(
                                    progress = { growingProgressFraction },
                                    strokeWidth = 2.dp,
                                    color = BentoEmeraldOnSurface,
                                    trackColor = BentoEmeraldOnSurface.copy(alpha = 0.25f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = growingRemainingLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = BentoEmeraldOnSurface
                                )
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                appGrowthDeltas.take(5).forEach { delta ->
                                    val bmp = remember(delta.packageName) { loadAppIcon(delta.packageName) }
                                    LiquidGlassCard(
                                        cornerRadius = 16.dp,
                                        contentPadding = 12.dp,
                                        onClick = { onOpenAppInfo(delta.packageName) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            AppIconBadgeTile(
                                                bitmap = bmp,
                                                sizeDp = 40,
                                                cornerDp = 10,
                                                borderDp = 1.5f
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = delta.appName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = FormatUtils.formatBytes(delta.currentBytes),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(BentoCoralBadge)
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "+${FormatUtils.formatBytes(delta.deltaBytes)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = BentoCoralOnBadge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Notifying Section (Zero-Permission Android Notification History + Per-App Mute Controls)
                item(key = "apps_overview_notifying") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_overview_notifying_section")
                    ) {
                        OverviewSectionHeader(
                            title = FormatUtils.bilingual("Notifying", "नोटिफिकेशन", hindi),
                            infoTestTag = "apps_overview_notifying_info",
                            onInfoClick = {
                                infoDialogState = FormatUtils.bilingual("Notifying", "नोटिफिकेशन", hindi) to
                                    FormatUtils.bilingual(
                                        "Manage noisy apps safely with zero Notification Access permissions. Open Android's built-in Notification History or jump straight to any app's Mute settings.",
                                        "बिना किसी नोटिफिकेशन एक्सेस अनुमति के शोर वाले ऐप्स को सुरक्षित रूप से प्रबंधित करें। एंड्रॉइड का नोटिफिकेशन हिस्ट्री खोलें या किसी भी ऐप की म्यूट सेटिंग्स पर जाएं।",
                                        hindi
                                    )
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = FormatUtils.bilingual(
                                "Inspect recent alerts in Android Notification History or mute frequent apps in one tap — zero background listener permissions required",
                                "एंड्रॉइड नोटिफिकेशन हिस्ट्री में हाल के अलर्ट देखें या एक टैप में ऐप्स को म्यूट करें — किसी बैकग्राउंड अनुमति की आवश्यकता नहीं",
                                hindi
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onOpenNotificationHistory,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BentoEmeraldSurface,
                                contentColor = BentoEmeraldOnSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("apps_overview_open_notification_history_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.bilingual("OPEN NOTIFICATION HISTORY", "नोटिफिकेशन हिस्ट्री खोलें", hindi),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            )
                        }

                        if (quickMuteApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("Quick Mute Controls", "त्वरित म्यूट नियंत्रण", hindi),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textMuted
                                )
                                Text(
                                    text = FormatUtils.bilingual("Zero Permissions", "शून्य अनुमति", hindi),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BentoEmeraldSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                quickMuteApps.forEach { (app, subtitle) ->
                                    val bmp = remember(app.packageName) { loadAppIcon(app.packageName) }
                                    LiquidGlassCard(
                                        cornerRadius = 16.dp,
                                        contentPadding = 12.dp,
                                        onClick = { onOpenAppNotificationSettings(app.packageName) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("apps_overview_notifying_row_${app.packageName}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            AppIconBadgeTile(
                                                bitmap = bmp,
                                                sizeDp = 40,
                                                cornerDp = 10,
                                                borderDp = 1.5f
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = app.appName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = palette.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = subtitle,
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
                                                    .background(BentoCoralBadge.copy(alpha = 0.16f))
                                                    .border(0.75.dp, BentoCoralBadge.copy(alpha = 0.55f), RoundedCornerShape(100.dp))
                                                    .clickable(role = Role.Button) {
                                                        onOpenAppNotificationSettings(app.packageName)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.NotificationsOff,
                                                    contentDescription = null,
                                                    tint = BentoCoralBadge,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = FormatUtils.bilingual("Mute", "म्यूट", hindi),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = BentoCoralBadge
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Interactive Ranked Detail Bottom Sheet for Drainers & Usage tiles
    activeSheet?.let { kind ->
        when (kind) {
            OverviewSheetKind.DATA_DRAINERS -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Data Drainers", "डेटा ड्रेनर्स", hindi),
                    subtitle = if (hindi) selectedTimeframe.labelHi else "${selectedTimeframe.labelEn} · Wi-Fi & mobile traffic",
                    rows = usageOverview.topByData.map { item ->
                        val info = appByPkg[item.packageName]
                        OverviewRankedAppRow(
                            packageName = item.packageName,
                            appName = item.appName,
                            metricLabel = FormatUtils.formatBytes(item.dataBytes),
                            subtitle = "Storage: ${FormatUtils.formatBytes(item.storageBytes)}",
                            canUninstall = info?.isSystemApp == false
                        )
                    },
                    emptyMessage = if (!hasUsageAccess) {
                        FormatUtils.bilingual(
                            "Grant Usage Access to view per-app Wi-Fi and mobile data usage.",
                            "प्रति-ऐप वाई-फ़ाई और मोबाइल डेटा उपयोग देखने के लिए यूसेज एक्सेस दें।",
                            hindi
                        )
                    } else {
                        FormatUtils.bilingual(
                            "No network traffic recorded for installed apps in this period.",
                            "इस अवधि में इंस्टॉल किए गए ऐप्स के लिए कोई नेटवर्क डेटा दर्ज नहीं हुआ।",
                            hindi
                        )
                    },
                    primaryFooterLabel = if (!hasUsageAccess) FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi) else null,
                    onPrimaryFooterClick = if (!hasUsageAccess) {
                        {
                            activeSheet = null
                            onRequestUsageAccess()
                        }
                    } else null,
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
            OverviewSheetKind.STORAGE_DRAINERS -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Storage Drainers", "स्टोरेज ड्रेनर्स", hindi),
                    subtitle = FormatUtils.bilingual(
                        "Largest installed apps by APK, data & cache",
                        "APK, डेटा और कैश के अनुसार सबसे बड़े ऐप्स",
                        hindi
                    ),
                    rows = topStorageApps.take(25).map { app ->
                        val cacheLabel = app.cacheBytes?.let { "Cache ${FormatUtils.formatBytes(it)}" } ?: "Tap for App Info"
                        OverviewRankedAppRow(
                            packageName = app.packageName,
                            appName = app.appName,
                            metricLabel = FormatUtils.formatBytes(app.totalReportedBytes),
                            subtitle = cacheLabel,
                            canUninstall = !app.isSystemApp
                        )
                    },
                    emptyMessage = FormatUtils.bilingual("No installed apps loaded yet.", "अभी कोई ऐप लोड नहीं हुआ है।", hindi),
                    primaryFooterLabel = FormatUtils.bilingual("Open Full App Manager", "पूरा ऐप मैनेजर खोलें", hindi),
                    onPrimaryFooterClick = {
                        activeSheet = null
                        onOpenAppsFiltered("BIGGEST")
                    },
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
            OverviewSheetKind.BATTERY_DRAINERS -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Battery & Activity", "बैटरी और गतिविधि", hindi),
                    subtitle = FormatUtils.bilingual(
                        "High-activity apps ranked by foreground screen time; open Android Battery Usage for exact mAh stats",
                        "उच्च-गतिविधि वाले ऐप्स; सटीक mAh आंकड़ों के लिए एंड्रॉइड बैटरी उपयोग खोलें",
                        hindi
                    ),
                    rows = usageOverview.topByScreenTime.take(15).map { item ->
                        val info = appByPkg[item.packageName]
                        OverviewRankedAppRow(
                            packageName = item.packageName,
                            appName = item.appName,
                            metricLabel = formatDurationHm(item.screenTimeMs),
                            subtitle = "${item.launchCount} opens · Tap to restrict battery",
                            canUninstall = info?.isSystemApp == false
                        )
                    },
                    emptyMessage = FormatUtils.bilingual(
                        "Grant Usage Access to rank active apps, or open Android's system Battery Usage screen directly below.",
                        "सक्रिय ऐप्स देखने के लिए यूसेज एक्सेस दें, या नीचे से सीधे एंड्रॉइड बैटरी उपयोग खोलें।",
                        hindi
                    ),
                    primaryFooterLabel = FormatUtils.bilingual("Open Android Battery Usage", "एंड्रॉइड बैटरी उपयोग खोलें", hindi),
                    onPrimaryFooterClick = {
                        activeSheet = null
                        onOpenBatteryUsageSettings()
                    },
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
            OverviewSheetKind.TIMES_OPENED -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Times opened", "खोले जाने की संख्या", hindi),
                    subtitle = if (hindi) selectedTimeframe.labelHi else "${selectedTimeframe.labelEn} · Most frequently launched apps",
                    rows = usageOverview.topByOpens.map { item ->
                        val info = appByPkg[item.packageName]
                        OverviewRankedAppRow(
                            packageName = item.packageName,
                            appName = item.appName,
                            metricLabel = "${item.launchCount}×",
                            subtitle = "Screen time: ${formatDurationHm(item.screenTimeMs)}",
                            canUninstall = info?.isSystemApp == false
                        )
                    },
                    emptyMessage = if (!hasUsageAccess) {
                        FormatUtils.bilingual("Grant Usage Access to count app opens.", "ऐप खुलने की गिनती देखने के लिए यूसेज एक्सेस दें।", hindi)
                    } else {
                        FormatUtils.bilingual("No launch events recorded in this period.", "इस अवधि में कोई लॉन्च दर्ज नहीं हुआ।", hindi)
                    },
                    primaryFooterLabel = if (!hasUsageAccess) FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi) else null,
                    onPrimaryFooterClick = if (!hasUsageAccess) {
                        {
                            activeSheet = null
                            onRequestUsageAccess()
                        }
                    } else null,
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
            OverviewSheetKind.SCREEN_TIME -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Screen time", "स्क्रीन टाइम", hindi),
                    subtitle = if (hindi) selectedTimeframe.labelHi else "${selectedTimeframe.labelEn} · Active foreground duration",
                    rows = usageOverview.topByScreenTime.map { item ->
                        val info = appByPkg[item.packageName]
                        OverviewRankedAppRow(
                            packageName = item.packageName,
                            appName = item.appName,
                            metricLabel = formatDurationHm(item.screenTimeMs),
                            subtitle = "${item.launchCount} launches",
                            canUninstall = info?.isSystemApp == false
                        )
                    },
                    emptyMessage = if (!hasUsageAccess) {
                        FormatUtils.bilingual("Grant Usage Access to view screen time per app.", "प्रति-ऐप स्क्रीन टाइम देखने के लिए यूसेज एक्सेस दें।", hindi)
                    } else {
                        FormatUtils.bilingual("No screen time recorded in this period.", "इस अवधि में कोई स्क्रीन टाइम दर्ज नहीं हुआ।", hindi)
                    },
                    primaryFooterLabel = if (!hasUsageAccess) FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi) else null,
                    onPrimaryFooterClick = if (!hasUsageAccess) {
                        {
                            activeSheet = null
                            onRequestUsageAccess()
                        }
                    } else null,
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
            OverviewSheetKind.UNUSED_APPS -> {
                AppsOverviewDetailSheet(
                    title = FormatUtils.bilingual("Unused Apps (30d+)", "अनुपयोगी ऐप्स (30+ दिन)", hindi),
                    subtitle = FormatUtils.bilingual(
                        "User apps not opened in the last 30 days — uninstall to reclaim space",
                        "पिछले 30 दिनों से नहीं खोले गए ऐप्स — स्थान खाली करने के लिए अनइंस्टॉल करें",
                        hindi
                    ),
                    rows = unusedApps.map { app ->
                        OverviewRankedAppRow(
                            packageName = app.packageName,
                            appName = app.appName,
                            metricLabel = FormatUtils.formatBytes(app.totalReportedBytes),
                            subtitle = FormatUtils.bilingual("Unused for 30+ days", "30+ दिनों से अनुपयोगी", hindi),
                            canUninstall = !app.isSystemApp
                        )
                    },
                    emptyMessage = if (!hasUsageAccess) {
                        FormatUtils.bilingual("Grant Usage Access to detect dormant apps unused for 30+ days.", "30+ दिनों से अनुपयोगी ऐप्स का पता लगाने के लिए यूसेज एक्सेस दें।", hindi)
                    } else {
                        FormatUtils.bilingual("Great! No unused user apps detected over the past 30 days.", "बढ़िया! पिछले 30 दिनों में कोई अनुपयोगी ऐप नहीं मिला।", hindi)
                    },
                    primaryFooterLabel = if (!hasUsageAccess) {
                        FormatUtils.bilingual("Grant Usage Access", "यूसेज एक्सेस दें", hindi)
                    } else {
                        FormatUtils.bilingual("Review Dormant in App Manager", "ऐप मैनेजर में देखें", hindi)
                    },
                    onPrimaryFooterClick = {
                        activeSheet = null
                        if (!hasUsageAccess) onRequestUsageAccess()
                        else onOpenAppsFiltered("DORMANT")
                    },
                    loadAppIcon = loadAppIcon,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onOpenAppNotifications = onOpenAppNotificationSettings,
                    onDismiss = { activeSheet = null }
                )
            }
        }
    }

    infoDialogState?.let { (title, message) ->
        OverviewInfoDialog(
            title = title,
            message = message,
            onDismiss = { infoDialogState = null }
        )
    }
}
