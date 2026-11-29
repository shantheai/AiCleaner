package com.example.ui.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoFilter
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.database.AppNotificationStatEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.SmartRecommendation
import com.example.ui.apps.AppIconBadgeTile
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.components.StorageBarSegment
import com.example.ui.theme.BentoAmberSurface
import com.example.ui.theme.BentoCoralBadge
import com.example.ui.theme.BentoEmeraldOnSurface
import com.example.ui.theme.BentoEmeraldSurface
import com.example.ui.theme.ChartVioletDark
import com.example.ui.theme.ChartVioletLight
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Sleep Mode (App Hibernation Guide) — opened from Home 2x2 grid.
 * Play-Protect safe: guides users through Android's native App Info (Force Stop / Battery Restricted)
 * and Android Battery Saver without accessibility auto-clicking hacks.
 */
@Composable
fun SleepModeScreen(
    installedApps: List<InstalledAppInfo>,
    hasUsageAccess: Boolean,
    hindi: Boolean,
    loadAppIcon: (String) -> ImageBitmap?,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenBatterySaver: () -> Unit,
    onOpenBatteryUsage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val candidates = remember(installedApps) {
        installedApps
            .filter { !it.isSystemApp }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.lastUsedMs > 0L }
                    .thenByDescending { it.cacheBytes ?: 0L }
                    .thenByDescending { it.totalReportedBytes }
            )
            .take(35)
    }

    var selectedPackages by remember(candidates) {
        mutableStateOf(candidates.take(5).map { it.packageName }.toSet())
    }
    var queueIndex by remember { mutableIntStateOf(-1) }
    val activeQueue = remember(candidates, selectedPackages) {
        candidates.filter { it.packageName in selectedPackages }
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Sleep Mode", "स्लीप मोड", hindi),
            subtitle = FormatUtils.bilingual("App hibernation guide", "ऐप हाइबरनेशन गाइड", hindi),
            onBack = onBack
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
                item(key = "sleep_hero") {
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(BentoEmeraldSurface.copy(alpha = 0.18f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Speed,
                                    contentDescription = null,
                                    tint = BentoEmeraldSurface,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Guided App Hibernation",
                                        "गाइडेड ऐप हाइबरनेशन",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Select heavy apps below and step through Android App Info to set Battery → Restricted or Force Stop safely.",
                                        "नीचे भारी ऐप्स चुनें और सुरक्षित रूप से बैटरी प्रतिबंधित या फोर्स स्टॉप करने के लिए एंड्रॉइड ऐप इन्फो खोलें।",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (queueIndex in activeQueue.indices) {
                            val current = activeQueue[queueIndex]
                            LiquidGlassCard(
                                cornerRadius = 14.dp,
                                elevated = true,
                                accentBorder = BentoEmeraldSurface,
                                contentPadding = 12.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Step ${queueIndex + 1} of ${activeQueue.size}: ${current.appName}",
                                        "चरण ${queueIndex + 1} / ${activeQueue.size}: ${current.appName}",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onOpenAppInfo(current.packageName) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BentoEmeraldSurface,
                                            contentColor = BentoEmeraldOnSurface
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(FormatUtils.bilingual("Open App Info", "ऐप इन्फो खोलें", hindi))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            queueIndex = if (queueIndex + 1 < activeQueue.size) queueIndex + 1 else -1
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (queueIndex + 1 < activeQueue.size) {
                                                FormatUtils.bilingual("Next App", "अगला ऐप", hindi)
                                            } else {
                                                FormatUtils.bilingual("Done", "पूर्ण", hindi)
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (activeQueue.isNotEmpty()) {
                                        queueIndex = 0
                                        onOpenAppInfo(activeQueue.first().packageName)
                                    }
                                },
                                enabled = activeQueue.isNotEmpty(),
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BentoEmeraldSurface,
                                    contentColor = BentoEmeraldOnSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sleep_mode_start_queue_btn")
                            ) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Hibernate (${activeQueue.size})",
                                        "हाइबरनेट (${activeQueue.size})",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenBatterySaver,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sleep_mode_battery_saver_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BatterySaver,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = FormatUtils.bilingual("Battery Saver", "बैटरी सेवर", hindi),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (!hasUsageAccess) {
                    item(key = "sleep_usage_prompt") {
                        LiquidGlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = 14.dp,
                            onClick = onRequestUsageAccess,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Enable Usage Access to prioritize recently active apps",
                                        "हाल ही में सक्रिय ऐप्स देखने के लिए यूसेज एक्सेस सक्षम करें",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = FormatUtils.bilingual("Grant", "दें", hindi),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primary
                                )
                            }
                        }
                    }
                }

                item(key = "sleep_system_shortcut") {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Android Battery Usage", "एंड्रॉइड बैटरी उपयोग", hindi),
                            subtitle = FormatUtils.bilingual(
                                "Inspect exact system battery drain per app",
                                "प्रति ऐप सटीक सिस्टम बैटरी उपयोग देखें",
                                hindi
                            ),
                            icon = Icons.Outlined.BatterySaver,
                            iconTint = palette.primary,
                            onClick = onOpenBatteryUsage,
                            testTagName = "sleep_mode_system_battery_usage"
                        )
                    }
                }

                item(key = "sleep_list_header") {
                    NativeSectionHeader(
                        FormatUtils.bilingual(
                            "User Apps (${candidates.size})",
                            "यूज़र ऐप्स (${candidates.size})",
                            hindi
                        )
                    )
                }

                items(candidates, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    val bmp = remember(app.packageName) { loadAppIcon(app.packageName) }
                    LiquidGlassCard(
                        cornerRadius = 16.dp,
                        contentPadding = 12.dp,
                        onClick = {
                            selectedPackages = if (checked) {
                                selectedPackages - app.packageName
                            } else {
                                selectedPackages + app.packageName
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedPackages = if (isChecked) {
                                        selectedPackages + app.packageName
                                    } else {
                                        selectedPackages - app.packageName
                                    }
                                }
                            )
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
                                val detail = buildString {
                                    append(FormatUtils.formatBytes(app.totalReportedBytes))
                                    app.cacheBytes?.takeIf { it > 0L }?.let {
                                        append(" · Cache ${FormatUtils.formatBytes(it)}")
                                    }
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = palette.textMuted,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Open App Info for ${app.appName}",
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { onOpenAppInfo(app.packageName) }
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smart Tips window — opened from Home 2x2 grid.
 * Generates live, actionable cleanup cards from real scan results, unused apps, storage health, and notification noise.
 */
@Composable
fun SmartTipsScreen(
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary,
    installedApps: List<InstalledAppInfo>,
    recommendations: List<SmartRecommendation>,
    hasNotificationAccess: Boolean,
    notificationStats: List<AppNotificationStatEntity>,
    hindi: Boolean,
    onBack: () -> Unit,
    onRunSmartScan: () -> Unit,
    onRecommendationClick: (SmartRecommendation) -> Unit,
    onOpenAppsOverview: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenVideoCompressor: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onOpenClean: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val unusedCount = remember(installedApps) { installedApps.count { it.isDormant(30) } }
    val noisyCount = remember(notificationStats) { notificationStats.count { it.countLast7Days >= 15 } }
    val largeVideoBytes = remember(scanResult.files) {
        scanResult.files
            .filter { it.category == FileCategory.VIDEOS && it.sizeBytes >= 25L * 1024L * 1024L }
            .sumOf { it.sizeBytes }
    }
    val duplicateBytes = remember(scanResult.duplicateGroups) {
        scanResult.duplicateGroups.sumOf { it.potentialSavingsBytes }
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Tips", "सुझाव", hindi),
            subtitle = FormatUtils.bilingual("Smart storage & app actions", "स्मार्ट स्टोरेज और ऐप सुझाव", hindi),
            onBack = onBack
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header card with repeatable Scan button
                item(key = "tips_header") {
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(BentoAmberSurface.copy(alpha = 0.20f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = BentoAmberSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "${storageSummary.usedPercent}% Storage Used",
                                        "${storageSummary.usedPercent}% स्टोरेज उपयोग",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "${FormatUtils.formatBytes(storageSummary.freeBytes)} available · Run a fresh scan anytime",
                                        "${FormatUtils.formatBytes(storageSummary.freeBytes)} खाली · कभी भी नया स्कैन चलाएं",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onRunSmartScan,
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimaryButton
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tips_scan_again_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = FormatUtils.bilingual("Scan for cleanups", "क्लीनअप के लिए स्कैन करें", hindi),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                // Dynamic Recommendations from ViewModel
                if (recommendations.isNotEmpty()) {
                    item(key = "tips_recs_header") {
                        NativeSectionHeader(FormatUtils.bilingual("Priority Actions", "प्राथमिकता कार्रवाई", hindi))
                    }
                    items(recommendations, key = { it.id }) { rec ->
                        TipActionCard(
                            title = rec.title,
                            description = rec.description,
                            badge = rec.sizeLabel,
                            icon = Icons.Outlined.CleaningServices,
                            testTag = "tips_rec_${rec.id}",
                            onClick = { onRecommendationClick(rec) }
                        )
                    }
                }

                item(key = "tips_quick_wins_header") {
                    NativeSectionHeader(FormatUtils.bilingual("Quick Wins", "त्वरित सुधार", hindi))
                }

                item(key = "tips_quick_wins_list") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TipActionCard(
                            title = FormatUtils.bilingual("Remove duplicate files", "डुप्लिकेट फ़ाइलें हटाएं", hindi),
                            description = if (duplicateBytes > 0L) {
                                FormatUtils.bilingual(
                                    "Reclaim ${FormatUtils.formatBytes(duplicateBytes)} from exact file copies.",
                                    "समान फ़ाइलों से ${FormatUtils.formatBytes(duplicateBytes)} खाली करें।",
                                    hindi
                                )
                            } else {
                                FormatUtils.bilingual(
                                    "Check photos, documents, and downloads for identical copies.",
                                    "फ़ोटो, डॉक्यूमेंट्स और डाउनलोड्स में डुप्लिकेट जांचें।",
                                    hindi
                                )
                            },
                            badge = if (duplicateBytes > 0L) FormatUtils.formatBytes(duplicateBytes) else FormatUtils.bilingual("Check", "जांचें", hindi),
                            icon = Icons.Outlined.ContentCopy,
                            testTag = "tips_duplicates_card",
                            onClick = onOpenDuplicates
                        )

                        TipActionCard(
                            title = FormatUtils.bilingual("Shrink heavy videos", "बड़े वीडियो कंप्रेस करें", hindi),
                            description = if (largeVideoBytes > 0L) {
                                FormatUtils.bilingual(
                                    "${FormatUtils.formatBytes(largeVideoBytes)} of large videos can be compressed cleanly offline.",
                                    "${FormatUtils.formatBytes(largeVideoBytes)} बड़े वीडियो ऑफ़लाइन कंप्रेस किए जा सकते हैं।",
                                    hindi
                                )
                            } else {
                                FormatUtils.bilingual(
                                    "Reduce video file size without deleting memories.",
                                    "यादें हटाए बिना वीडियो का आकार कम करें।",
                                    hindi
                                )
                            },
                            badge = if (largeVideoBytes > 0L) FormatUtils.formatBytes(largeVideoBytes) else FormatUtils.bilingual("Optimize", "ऑप्टिमाइज़", hindi),
                            icon = Icons.Outlined.Videocam,
                            testTag = "tips_video_compress_card",
                            onClick = onOpenVideoCompressor
                        )

                        TipActionCard(
                            title = FormatUtils.bilingual("Review unused & noisy apps", "अनुपयोगी और शोर वाले ऐप्स देखें", hindi),
                            description = when {
                                unusedCount > 0 -> FormatUtils.bilingual(
                                    "$unusedCount apps untouched for 30+ days. Review in Apps Overview.",
                                    "$unusedCount ऐप्स 30+ दिनों से अनुपयोगी हैं। ऐप्स अवलोकन में देखें।",
                                    hindi
                                )
                                !hasNotificationAccess -> FormatUtils.bilingual(
                                    "Enable Notification Access in Apps Overview to spot and mute noisy apps.",
                                    "शोर वाले ऐप्स को म्यूट करने के लिए ऐप्स अवलोकन में नोटिफिकेशन एक्सेस दें।",
                                    hindi
                                )
                                noisyCount > 0 -> FormatUtils.bilingual(
                                    "$noisyCount apps sent 15+ notifications this week. Mute them in one tap.",
                                    "$noisyCount ऐप्स ने इस सप्ताह 15+ नोटिफिकेशन भेजे। एक टैप में म्यूट करें।",
                                    hindi
                                )
                                else -> FormatUtils.bilingual(
                                    "Inspect app storage, screen time, and notification habits.",
                                    "ऐप स्टोरेज, स्क्रीन टाइम और नोटिफिकेशन की जांच करें।",
                                    hindi
                                )
                            },
                            badge = if (unusedCount > 0) "$unusedCount" else FormatUtils.bilingual("Apps", "ऐप्स", hindi),
                            icon = Icons.Outlined.NotificationsActive,
                            testTag = "tips_apps_overview_card",
                            onClick = onOpenAppsOverview
                        )

                        TipActionCard(
                            title = FormatUtils.bilingual("Inspect large files & quick clean", "बड़ी फ़ाइलें और क्विक क्लीन", hindi),
                            description = FormatUtils.bilingual(
                                "Find oversized APKs, archives, and old downloads consuming gigabytes.",
                                "गीगाबाइट लेने वाले बड़े APK, आर्काइव और पुराने डाउनलोड खोजें।",
                                hindi
                            ),
                            badge = FormatUtils.bilingual("Review", "देखें", hindi),
                            icon = Icons.Outlined.FolderOpen,
                            testTag = "tips_large_files_card",
                            onClick = if (scanResult.hasCompletedScan) onOpenLargeFiles else onOpenClean
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TipActionCard(
    title: String,
    description: String,
    badge: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(
        cornerRadius = 18.dp,
        contentPadding = 16.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.glassElevated)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.glassElevated)
                        .border(0.5.dp, palette.glassBorder, RoundedCornerShape(100.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primary,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Media Overview window — opened from Home 2x2 grid ("Media + X GB").
 * Gives a clear breakdown of Images, Videos, and Audio plus one-tap cleanup & optimization tools.
 */
@Composable
fun MediaOverviewScreen(
    scanResult: ScanResultSummary,
    hindi: Boolean,
    onBack: () -> Unit,
    onRunSmartScan: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenVideoCleaner: () -> Unit,
    onOpenSwipeReview: () -> Unit,
    onOpenCompressor: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenSimilarMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val images = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.IMAGES } }
    val videos = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.VIDEOS } }
    val audio = remember(scanResult.files) { scanResult.files.filter { it.category == FileCategory.AUDIO } }

    val imageBytes = remember(images) { images.sumOf { it.sizeBytes } }
    val videoBytes = remember(videos) { videos.sumOf { it.sizeBytes } }
    val audioBytes = remember(audio) { audio.sumOf { it.sizeBytes } }
    val totalMediaBytes = imageBytes + videoBytes + audioBytes

    val videoColor = if (palette.isDark) ChartVioletDark else ChartVioletLight
    val mediaSegments = remember(imageBytes, videoBytes, audioBytes, palette, videoColor) {
        listOf(
            StorageBarSegment("Images", imageBytes, palette.primary),
            StorageBarSegment("Videos", videoBytes, videoColor),
            StorageBarSegment("Audio", audioBytes, BentoEmeraldSurface)
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Media Overview", "मीडिया अवलोकन", hindi),
            subtitle = if (totalMediaBytes > 0L) FormatUtils.formatBytes(totalMediaBytes) else FormatUtils.bilingual("Tap scan to measure", "मापने के लिए स्कैन करें", hindi),
            onBack = onBack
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
                item(key = "media_summary_hero") {
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        contentPadding = 18.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = FormatUtils.formatBytes(totalMediaBytes),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "${images.size + videos.size + audio.size} media files scanned",
                                        "${images.size + videos.size + audio.size} मीडिया फ़ाइलें स्कैन की गईं",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                            OutlinedButton(
                                onClick = onRunSmartScan,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("media_overview_rescan_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(FormatUtils.bilingual("Scan", "स्कैन", hindi))
                            }
                        }

                        if (totalMediaBytes > 0L) {
                            Spacer(modifier = Modifier.height(14.dp))
                            SegmentedStorageBar(
                                segments = mediaSegments,
                                usedFraction = 1f,
                                height = 8.dp
                            )
                        }
                    }
                }

                item(key = "media_categories") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Media Categories", "मीडिया श्रेणियाँ", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Images & Photos", "इमेज और फ़ोटो", hindi),
                                subtitle = "${images.size} ${FormatUtils.bilingual("files", "फ़ाइलें", hindi)}",
                                icon = Icons.Outlined.Image,
                                iconTint = palette.primary,
                                trailingText = FormatUtils.formatBytes(imageBytes),
                                trailingTextColor = palette.textMuted,
                                onClick = { onOpenCategory(FileCategory.IMAGES) },
                                testTagName = "media_overview_images"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Videos", "वीडियो", hindi),
                                subtitle = "${videos.size} ${FormatUtils.bilingual("clips", "क्लिप्स", hindi)}",
                                icon = Icons.Outlined.VideoLibrary,
                                iconTint = videoColor,
                                trailingText = FormatUtils.formatBytes(videoBytes),
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenVideoCleaner,
                                testTagName = "media_overview_videos"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Audio & Voice Notes", "ऑडियो और वॉइस नोट्स", hindi),
                                subtitle = "${audio.size} ${FormatUtils.bilingual("tracks", "ट्रैक्स", hindi)}",
                                icon = Icons.Outlined.AudioFile,
                                iconTint = BentoEmeraldSurface,
                                trailingText = FormatUtils.formatBytes(audioBytes),
                                trailingTextColor = palette.textMuted,
                                onClick = { onOpenCategory(FileCategory.AUDIO) },
                                testTagName = "media_overview_audio"
                            )
                        }
                    }
                }

                item(key = "media_tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Cleanup & Optimization", "क्लीनअप और ऑप्टिमाइज़ेशन", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Swipe Photo Triage", "स्वाइप फ़ोटो ट्राइएज", hindi),
                                subtitle = FormatUtils.bilingual(
                                    "Swipe left to trash, right to keep photos fast",
                                    "तेज़ी से फ़ोटो हटाने या रखने के लिए स्वाइप करें",
                                    hindi
                                ),
                                icon = Icons.Outlined.PhotoLibrary,
                                iconTint = palette.primary,
                                onClick = onOpenSwipeReview,
                                testTagName = "media_overview_swipe_triage"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Video Compressor", "वीडियो कंप्रेसर", hindi),
                                subtitle = FormatUtils.bilingual(
                                    "Shrink large MP4 clips offline with MediaCodec",
                                    "बड़े वीडियो ऑफ़लाइन कंप्रेस करें",
                                    hindi
                                ),
                                icon = Icons.Outlined.Videocam,
                                iconTint = videoColor,
                                onClick = onOpenCompressor,
                                testTagName = "media_overview_compressor"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Duplicate Files", "डुप्लिकेट फ़ाइलें", hindi),
                                subtitle = "${scanResult.duplicateGroups.size} ${FormatUtils.bilingual("groups found", "समूह मिले", hindi)}",
                                icon = Icons.Outlined.ContentCopy,
                                iconTint = BentoCoralBadge,
                                onClick = onOpenDuplicates,
                                testTagName = "media_overview_duplicates"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Similar & Burst Shots", "समान और बर्स्ट फ़ोटो", hindi),
                                subtitle = "${scanResult.similarMediaGroups.size} ${FormatUtils.bilingual("burst sets", "बर्स्ट सेट", hindi)}",
                                icon = Icons.Outlined.PhotoFilter,
                                iconTint = BentoAmberSurface,
                                onClick = onOpenSimilarMedia,
                                testTagName = "media_overview_similar"
                            )
                        }
                    }
                }
            }
        }
    }
}
