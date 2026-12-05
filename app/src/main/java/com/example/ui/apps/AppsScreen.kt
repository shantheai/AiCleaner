package com.example.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CacheClearSessionState
import com.example.domain.model.InstalledAppInfo
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassHeroCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class AppFilterChip(val label: String) {
    BIGGEST("Biggest"),
    GROWING("Growing 7d"),
    CACHE_HOGS("Cache Hogs"),
    DORMANT("Dormant 30d+"),
    USER("User"),
    SYSTEM("System"),
    RECENT("Recently Updated")
}

/**
 * Play-Protect-Safe App Manager Screen (P0-2 & NEW-27):
 * - Honest Guided Cache Clean (opens Android Settings — tap Clear Cache there) + Browser & Social shortcuts
 * - Guided Cache Clean Queue for stepping through top Cache Hogs cleanly
 * - App Permission & Privacy Audit launcher
 * - Local APK Backup / Extractor on every user app
 * - LruCache-backed app icons for silky 60/120fps scrolling
 */
@Composable
fun AppsScreen(
    apps: List<InstalledAppInfo>,
    appGrowthDeltas: List<com.example.domain.model.AppGrowthDelta> = emptyList(),
    isLoading: Boolean,
    hasUsageAccess: Boolean,
    cacheClearSession: CacheClearSessionState,
    hindi: Boolean,
    getAppIconBitmap: (String) -> ImageBitmap?,
    onRefresh: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenStorageSettings: () -> Unit,
    onOpenGuidedAppCache: (String, String) -> Unit,
    onStartGuidedCacheQueue: () -> Unit,
    onAdvanceGuidedCacheQueue: (Boolean) -> Unit,
    onStopGuidedCacheQueue: () -> Unit,
    onOpenPrivacyAudit: () -> Unit,
    onOpenThreatLab: () -> Unit = {},
    onExtractApk: (InstalledAppInfo) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onArchiveApp: (InstalledAppInfo) -> Unit = {},
    onBack: (() -> Unit)? = null,
    initialFilterName: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var query by remember { mutableStateOf("") }
    val resolvedInitialFilter = remember(initialFilterName) {
        AppFilterChip.entries.firstOrNull { it.name.equals(initialFilterName, ignoreCase = true) }
            ?: AppFilterChip.BIGGEST
    }
    var activeFilter by remember(resolvedInitialFilter) { mutableStateOf(resolvedInitialFilter) }

    val growthByPkg = remember(appGrowthDeltas) { appGrowthDeltas.associateBy { it.packageName } }
    val totalDetectedCache = remember(apps) { apps.sumOf { it.cacheBytes ?: 0L } }
    val appsWithCacheCount = remember(apps) { apps.count { (it.cacheBytes ?: 0L) >= 128L * 1024L } }
    val dormantCount = remember(apps) { apps.count { it.isDormant(30) } }

    val filteredApps = remember(apps, query, activeFilter, growthByPkg) {
        apps.filter { app ->
            val matchQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchFilter = when (activeFilter) {
                AppFilterChip.BIGGEST -> true
                AppFilterChip.GROWING -> growthByPkg.containsKey(app.packageName)
                AppFilterChip.CACHE_HOGS -> (app.cacheBytes ?: 0L) > 0L || !hasUsageAccess
                AppFilterChip.DORMANT -> app.isDormant(30)
                AppFilterChip.USER -> !app.isSystemApp
                AppFilterChip.SYSTEM -> app.isSystemApp
                AppFilterChip.RECENT -> true
            }
            matchQuery && matchFilter
        }.let { list ->
            when (activeFilter) {
                AppFilterChip.GROWING -> list.sortedByDescending { growthByPkg[it.packageName]?.deltaBytes ?: 0L }
                AppFilterChip.CACHE_HOGS -> list.sortedByDescending { it.cacheBytes ?: 0L }
                AppFilterChip.DORMANT -> list.sortedBy { it.lastUsedMs }
                AppFilterChip.RECENT -> list.sortedByDescending { it.lastUpdatedMs }
                else -> list.sortedByDescending { it.totalReportedBytes }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("App Manager", "ऐप मैनेजर", hindi),
            subtitle = "${apps.size} apps • ${FormatUtils.formatBytes(apps.sumOf { it.totalReportedBytes })} • $dormantCount dormant",
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Open App Privacy Audit",
                    tint = palette.warning,
                    onClick = onOpenPrivacyAudit,
                    testTagName = "apps_privacy_audit_btn"
                )
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Refresh installed apps",
                    tint = palette.primary,
                    onClick = onRefresh,
                    testTagName = "apps_refresh_btn"
                )
            }
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            if (isLoading) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = palette.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // P0-2 & NEW-27: HONEST GUIDED CACHE CLEAN HERO CARD
                    item {
                        val installedPkgs = remember(apps) { apps.map { it.packageName }.toSet() }
                        val installedShortcuts = remember(installedPkgs) {
                            com.example.service.CacheClearCoordinator.popularBrowserAndSocialApps.filter {
                                it.packageName in installedPkgs
                            }
                        }

                        GlassHeroCard(modifier = Modifier.testTag("one_tap_cache_clear_card")) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Glass3DIcon(
                                    icon = Icons.Rounded.CleaningServices,
                                    tint = palette.primary,
                                    contentDescription = "Guided Cache Clean"
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = FormatUtils.bilingual("Guided Cache Clean", "गाइडेड कैश क्लीन", hindi),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (hasUsageAccess) {
                                            "${FormatUtils.formatBytes(totalDetectedCache)} estimated cache across $appsWithCacheCount apps • Opens Android Settings so you can tap Clear cache manually."
                                        } else {
                                            "Opens Android Settings so you can tap Clear cache manually. Android does not allow third-party apps to clear other apps' private cache silently."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (cacheClearSession.isRunning) {
                                val fraction = if (cacheClearSession.totalApps > 0) {
                                    cacheClearSession.processedApps.toFloat() / cacheClearSession.totalApps.toFloat()
                                } else 0f
                                GlassProgress(progress = fraction)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Guided Queue: ${cacheClearSession.currentAppName} (${cacheClearSession.processedApps + 1}/${cacheClearSession.totalApps})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassCTA(
                                    text = "Done → Open Next App",
                                    icon = Icons.Rounded.SkipNext,
                                    onClick = { onAdvanceGuidedCacheQueue(true) },
                                    testTagName = "apps_next_guided_btn"
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onAdvanceGuidedCacheQueue(false) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Skip App", color = palette.textMuted)
                                    }
                                    OutlinedButton(
                                        onClick = onStopGuidedCacheQueue,
                                        modifier = Modifier.weight(1f).testTag("apps_stop_cache_clear_btn")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Stop", color = palette.danger)
                                    }
                                }
                            } else {
                                cacheClearSession.lastSummaryMessage?.let { summary ->
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.success
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                GlassCTA(
                                    text = "Start Guided Cache Clean Queue",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = onStartGuidedCacheQueue,
                                    testTagName = "apps_one_tap_cache_clear_btn"
                                )

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = onOpenStorageSettings,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).testTag("apps_guided_queue_btn")
                                    ) {
                                        Text("Storage Settings", color = palette.secondary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (!hasUsageAccess) {
                                        OutlinedButton(
                                            onClick = onRequestUsageAccess,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f).testTag("apps_grant_usage_access_btn")
                                        ) {
                                            Text("Usage Stats", color = palette.primary, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onOpenPrivacyAudit,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f).testTag("apps_open_audit_card_btn")
                                        ) {
                                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = palette.warning, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Privacy Audit", color = palette.warning, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = onOpenThreatLab,
                                    modifier = Modifier.fillMaxWidth().testTag("apps_open_tracker_scan_btn")
                                ) {
                                    Text("Scan Embedded App Trackers & APK Certificates (Offline)", color = palette.primary)
                                }

                                // NEW-27: Browser & Social Guided Shortcuts
                                if (installedShortcuts.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Browser & Social Shortcuts (Android opens Settings for manual clearing):",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                                    ) {
                                        installedShortcuts.forEach { sc ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { onOpenGuidedAppCache(sc.packageName, sc.displayName) },
                                                label = { Text(sc.displayName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Search + Filter Chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text(FormatUtils.bilingual("Search apps by name...", "ऐप का नाम खोजें...", hindi)) },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("apps_search_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                AppFilterChip.entries.forEach { chip ->
                                    FilterChip(
                                        selected = activeFilter == chip,
                                        onClick = { activeFilter = chip },
                                        label = {
                                            val suffix = if (chip == AppFilterChip.DORMANT && dormantCount > 0) " ($dormantCount)" else ""
                                            Text("${chip.label}$suffix")
                                        },
                                        modifier = Modifier.testTag("apps_chip_${chip.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (filteredApps.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text(
                                    text = when {
                                        activeFilter == AppFilterChip.DORMANT && !hasUsageAccess ->
                                            "Grant App Storage Stats (Usage Access) above so Ai Cleaner can detect apps unused for 30+ days."
                                        activeFilter == AppFilterChip.GROWING ->
                                            "Baseline recorded! Check back after using your apps — any app growing by >1 MB over 7 days will appear here with exact delta badges."
                                        else -> "No apps match this filter."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            val cachedIcon = remember(app.packageName) { getAppIconBitmap(app.packageName) }
                            AppStorageCard(
                                app = app,
                                growthDelta = growthByPkg[app.packageName],
                                iconBitmap = cachedIcon,
                                onAppInfo = { onOpenAppInfo(app.packageName) },
                                onExtractApk = { onExtractApk(app) },
                                onUninstall = { onUninstallApp(app.packageName) },
                                onArchive = { onArchiveApp(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppStorageCard(
    app: InstalledAppInfo,
    growthDelta: com.example.domain.model.AppGrowthDelta? = null,
    iconBitmap: ImageBitmap?,
    onAppInfo: () -> Unit,
    onExtractApk: () -> Unit,
    onUninstall: () -> Unit,
    onArchive: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val dormant = app.isDormant(30)

    LiquidGlassCard(
        cornerRadius = 22.dp,
        contentPadding = 16.dp,
        accentBorder = if (dormant) palette.warning.copy(alpha = 0.6f) else null
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.glassElevated)
                    .border(1.dp, palette.glassBorder, RoundedCornerShape(14.dp))
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = "${app.appName} icon",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = palette.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (app.appDataBytes != null && app.cacheBytes != null) {
                        "Total: ${FormatUtils.formatBytes(app.totalReportedBytes)} • App: ${FormatUtils.formatBytes(app.apkSizeBytes)}"
                    } else {
                        "APK: ${FormatUtils.formatBytes(app.apkSizeBytes)} • v${app.versionName} • ${if (app.isSystemApp) "System" else "User"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (app.appDataBytes != null && app.cacheBytes != null) {
                            append("Data: ${FormatUtils.formatBytes(app.appDataBytes)} • Cache: ${FormatUtils.formatBytes(app.cacheBytes)}")
                        } else {
                            append("Updated ${FormatUtils.formatAge(app.lastUpdatedMs)}")
                        }
                        if (dormant) {
                            append(" • Unused ${FormatUtils.formatAge(app.lastUsedMs)}")
                        }
                        if (growthDelta != null && growthDelta.deltaBytes > 0L) {
                            append(" • +${FormatUtils.formatBytes(growthDelta.deltaBytes)} (${growthDelta.windowDays}d)")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        growthDelta != null && growthDelta.deltaBytes > 0L -> palette.warning
                        dormant -> palette.warning
                        else -> palette.primary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onAppInfo,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("app_info_${app.packageName}")
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.primary, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Info",
                    color = palette.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!app.isSystemApp) {
                OutlinedButton(
                    onClick = onExtractApk,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_backup_${app.packageName}")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = palette.success, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "APK",
                        color = palette.success,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onUninstall,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("app_uninstall_${app.packageName}")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Remove",
                        color = palette.danger,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (!app.isSystemApp && dormant) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onArchive,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_archive_btn_${app.packageName}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Archive,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Archive App (Keep Data & Icon)",
                    color = palette.warning,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
