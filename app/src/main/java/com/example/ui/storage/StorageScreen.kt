package com.example.ui.storage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.database.GrantedFolderEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.StorageForecastReport
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassCategoryCard
import com.example.ui.components.GlassMetricCard
import com.example.ui.components.GlassProgress
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.components.RingSegment
import com.example.ui.components.StorageRingChart
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class StorageCategoryItem(
    val category: FileCategory,
    val title: String,
    val bytes: Long,
    val countLabel: String,
    val icon: ImageVector,
    val color: Color
)

/**
 * Upgraded Storage Analyzer Screen with Predictive Storage Forecast Chart, Folder Explorer & Category Breakdown.
 */
@Composable
fun StorageScreen(
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary,
    installedApps: List<InstalledAppInfo>,
    grantedFolders: List<GrantedFolderEntity>,
    hasFullStorageAccess: Boolean,
    hindi: Boolean,
    onBack: (() -> Unit)? = null,
    onSmartCleanClick: () -> Unit,
    onRequestFullStorageAccess: () -> Unit,
    onGrantFolderClick: () -> Unit,
    onPickPhotosClick: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenFolderExplorer: () -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenDemystifyOther: () -> Unit = {},
    forecastReport: StorageForecastReport = StorageForecastReport(),
    storageSnapshots: List<StorageSnapshotEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    val appsTotalBytes = installedApps.sumOf { it.totalReportedBytes }
    val videos = scanResult.files.filter { it.category == FileCategory.VIDEOS }
    val images = scanResult.files.filter { it.category == FileCategory.IMAGES }
    val audio = scanResult.files.filter { it.category == FileCategory.AUDIO }
    val docs = scanResult.files.filter { it.category == FileCategory.DOCUMENTS }
    val downloads = scanResult.files.filter { it.category == FileCategory.DOWNLOADS }
    val archives = scanResult.files.filter { it.category == FileCategory.ARCHIVES }
    val junk = scanResult.files.filter { it.category == FileCategory.JUNK }
    val other = scanResult.files.filter { it.category == FileCategory.OTHER }

    val videoBytes = videos.sumOf { it.sizeBytes }
    val imageBytes = images.sumOf { it.sizeBytes }
    val audioBytes = audio.sumOf { it.sizeBytes }
    val docBytes = docs.sumOf { it.sizeBytes }
    val downloadBytes = downloads.sumOf { it.sizeBytes }
    val archiveBytes = archives.sumOf { it.sizeBytes }
    val junkBytes = junk.sumOf { it.sizeBytes }
    val otherBytes = other.sumOf { it.sizeBytes }

    val categories = listOf(
        StorageCategoryItem(FileCategory.APPS, if (hindi) FileCategory.APPS.labelHi else FileCategory.APPS.labelEn, appsTotalBytes, "${installedApps.size} installed apps", Icons.Rounded.Apps, palette.primary),
        StorageCategoryItem(FileCategory.VIDEOS, if (hindi) FileCategory.VIDEOS.labelHi else FileCategory.VIDEOS.labelEn, videoBytes, "${videos.size} scanned videos", Icons.Rounded.VideoLibrary, palette.accentMagenta),
        StorageCategoryItem(FileCategory.IMAGES, if (hindi) FileCategory.IMAGES.labelHi else FileCategory.IMAGES.labelEn, imageBytes, "${images.size} scanned images", Icons.Rounded.Image, palette.secondary),
        StorageCategoryItem(FileCategory.AUDIO, if (hindi) FileCategory.AUDIO.labelHi else FileCategory.AUDIO.labelEn, audioBytes, "${audio.size} audio files", Icons.Rounded.AudioFile, Color(0xFF2DD4BF)),
        StorageCategoryItem(FileCategory.DOCUMENTS, if (hindi) FileCategory.DOCUMENTS.labelHi else FileCategory.DOCUMENTS.labelEn, docBytes, "${docs.size} documents", Icons.Rounded.Description, Color(0xFF60A5FA)),
        StorageCategoryItem(FileCategory.DOWNLOADS, if (hindi) FileCategory.DOWNLOADS.labelHi else FileCategory.DOWNLOADS.labelEn, downloadBytes, "${downloads.size} downloads", Icons.Rounded.Download, palette.warning),
        StorageCategoryItem(FileCategory.ARCHIVES, if (hindi) FileCategory.ARCHIVES.labelHi else FileCategory.ARCHIVES.labelEn, archiveBytes, "${archives.size} APKs & archives", Icons.Rounded.FolderZip, Color(0xFFF97316)),
        StorageCategoryItem(FileCategory.JUNK, if (hindi) FileCategory.JUNK.labelHi else FileCategory.JUNK.labelEn, junkBytes, "${junk.size} temporary items", Icons.Rounded.DeleteSweep, palette.success),
        StorageCategoryItem(FileCategory.OTHER, if (hindi) FileCategory.OTHER.labelHi else FileCategory.OTHER.labelEn, otherBytes, "${other.size} files • Tap to demystify", Icons.Rounded.Folder, palette.textMuted)
    )

    val ringSegments = categories.map { RingSegment(it.title, it.bytes, it.color) }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Storage Insights", "स्टोरेज इनसाइट्स", hindi),
            subtitle = "Storage breakdown & local usage trend",
            onBack = onBack
        )
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            // Storage Forecast Card (Actual vs Estimate with honest empty state)
            item {
                StorageForecastCard(
                    forecast = forecastReport,
                    storageSummary = storageSummary,
                    snapshotCount = storageSnapshots.size,
                    hindi = hindi,
                    onCleanNowClick = onSmartCleanClick
                )
            }

            item {
                LiquidGlassCard(cornerRadius = 20.dp) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                        StorageRingChart(
                            usedBytes = storageSummary.usedBytes,
                            totalBytes = storageSummary.totalBytes,
                            usedPercent = storageSummary.usedPercent,
                            segments = ringSegments,
                            size = 176.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassProgress(progress = storageSummary.usedPercent / 100f)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassMetricCard(FormatUtils.bilingual("Recoverable", "बचत योग्य", hindi), if (scanResult.hasCompletedScan) FormatUtils.formatBytes(scanResult.potentiallyRecoverableBytes) else "—", palette.success, Modifier.weight(1f))
                        GlassMetricCard(FormatUtils.bilingual("Photos", "फ़ोटो", hindi), if (scanResult.hasCompletedScan) FormatUtils.formatBytes(imageBytes) else "—", palette.primary, Modifier.weight(1f))
                        GlassMetricCard(FormatUtils.bilingual("Videos", "वीडियो", hindi), if (scanResult.hasCompletedScan) FormatUtils.formatBytes(videoBytes) else "—", palette.secondary, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassCTA(
                        text = FormatUtils.bilingual("Start Smart Scan", "स्मार्ट स्कैन शुरू करें", hindi),
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onSmartCleanClick,
                        testTagName = "storage_smart_clean_cta"
                    )
                }
            }

            // Folder Map & Empty Folder Sweeper card
            item {
                GlassCategoryCard(
                    title = FormatUtils.bilingual("Folder Map & Growth Timeline", "फ़ोल्डर मैप और ग्रोथ चार्ट", hindi),
                    sizeLabel = "${scanResult.folderSummaries.size} dirs",
                    countLabel = "Folder sizes • Storage timeline • ${scanResult.emptyFolders.size} empty folders",
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    accentColor = palette.primary,
                    onClick = onOpenFolderExplorer,
                    modifier = Modifier.testTag("storage_open_folder_explorer")
                )
            }

            item {
                val supportsAllFiles = com.example.utils.PermissionHelper.supportsAllFilesAccess()
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                    accentBorder = if (!hasFullStorageAccess && supportsAllFiles) palette.primary else null
                ) {
                    Text(
                        text = when {
                            hasFullStorageAccess -> FormatUtils.bilingual(
                                "All Files Access Active",
                                "ऑल फ़ाइल्स एक्सेस सक्रिय है",
                                hindi
                            )
                            !supportsAllFiles -> FormatUtils.bilingual(
                                "SAF Folder Mode (Android 7–10)",
                                "SAF फ़ोल्डर मोड (Android 7–10)",
                                hindi
                            )
                            else -> FormatUtils.bilingual("Enable All Files Access", "ऑल फ़ाइल्स एक्सेस चालू करें", hindi)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (hasFullStorageAccess) palette.success else palette.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            hasFullStorageAccess ->
                                "Full offline device scanning is enabled for junk files, duplicates, empty folders, and uninstalled app leftovers." +
                                    if (grantedFolders.isNotEmpty()) " (${grantedFolders.size} SAF folder(s) also linked.)" else ""
                            !supportsAllFiles ->
                                "All Files Access requires Android 11+. On Android 7–10, select folders via SAF or use Photo Picker below for safe offline scanning."
                            else ->
                                "Grant All Files Access for full deep storage cleaning (junk, empty folders, uninstalled leftovers), or use SAF & Photo Picker fallback below."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!hasFullStorageAccess && supportsAllFiles) {
                        GlassCTA(
                            text = FormatUtils.bilingual("Grant All Files Access", "ऑल फ़ाइल्स एक्सेस दें", hindi),
                            icon = Icons.Rounded.FolderOpen,
                            onClick = onRequestFullStorageAccess,
                            testTagName = "storage_grant_all_files_btn",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onGrantFolderClick,
                            modifier = Modifier.weight(1f).testTag("storage_grant_folder_btn")
                        ) {
                            androidx.compose.material3.Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SAF Folder", color = palette.primary)
                        }
                        OutlinedButton(
                            onClick = onPickPhotosClick,
                            modifier = Modifier.weight(1f).testTag("storage_pick_photos_btn")
                        ) {
                            androidx.compose.material3.Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Photo Picker", color = palette.textPrimary)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = FormatUtils.bilingual("Storage breakdown", "स्टोरेज विवरण", hindi),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Category totals reflect indexed accessible files only; Android system & private app data are excluded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }

            items(categories, key = { it.category.name }) { cat ->
                GlassCategoryCard(
                    title = cat.title,
                    sizeLabel = if (cat.category == FileCategory.APPS || scanResult.hasCompletedScan) FormatUtils.formatBytes(cat.bytes) else "—",
                    countLabel = if (cat.category == FileCategory.APPS || scanResult.hasCompletedScan) cat.countLabel else "Run a scan to measure",
                    icon = cat.icon,
                    accentColor = cat.color,
                    onClick = {
                        when (cat.category) {
                            FileCategory.APPS -> onOpenApps()
                            FileCategory.OTHER -> onOpenDemystifyOther()
                            else -> onOpenCategory(cat.category)
                        }
                    },
                    modifier = Modifier.testTag("storage_cat_${cat.category.name.lowercase()}")
                )
            }
            }
        }
    }
}

@Composable
private fun StorageForecastCard(
    forecast: StorageForecastReport,
    storageSummary: DeviceStorageSummary,
    snapshotCount: Int,
    hindi: Boolean,
    onCleanNowClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val actualColor = palette.primary
    val forecastAccent = palette.secondary

    val badgeColor = when {
        !forecast.hasEnoughData -> palette.textMuted
        forecast.isGrowing && (forecast.estimatedDaysUntilFull ?: 999) <= 14 -> palette.danger
        forecast.isGrowing -> palette.warning
        else -> palette.success
    }

    val rateLabel = when {
        !forecast.hasEnoughData || snapshotCount < 2 -> "Collecting history"
        forecast.dailyGrowthBytes > 0L -> "+${FormatUtils.formatBytes(forecast.dailyGrowthBytes)}/day est."
        forecast.dailyGrowthBytes < 0L -> "-${FormatUtils.formatBytes(-forecast.dailyGrowthBytes)}/day est."
        else -> "Stable"
    }

    LiquidGlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier.testTag("storage_forecast_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = "Storage trend",
                    tint = palette.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = FormatUtils.bilingual("Storage trend", "स्टोरेज ट्रेंड", hindi),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (forecast.hasEnoughData && snapshotCount >= 2) {
                            "Estimate from $snapshotCount local StatFs snapshots"
                        } else {
                            "Measured via Android StatFs • Local history"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(badgeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = rateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!forecast.hasEnoughData || snapshotCount < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.glassElevated)
                    .padding(14.dp)
                    .testTag("storage_forecast_headline")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Not enough history for a forecast yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Currently at ${storageSummary.usedPercent}% used ($snapshotCount snapshot recorded). Forecasts appear once Ai Cleaner records at least 2 snapshots over time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
        } else {
            val forecastCopy = if (forecast.isGrowing && forecast.estimatedDaysUntilFull != null) {
                val days = forecast.estimatedDaysUntilFull.coerceAtLeast(1)
                val daysWord = if (days == 1) "1 day" else "$days days"
                val cleanStr = FormatUtils.formatBytes(forecast.recommendedCleanTodayBytes)
                buildAnnotatedString {
                    append("Estimated trend: storage could approach full in about ")
                    withStyle(SpanStyle(color = palette.warning, fontWeight = FontWeight.SemiBold)) {
                        append(daysWord)
                    }
                    append(". Clearing around ")
                    withStyle(SpanStyle(color = actualColor, fontWeight = FontWeight.SemiBold)) {
                        append(cleanStr)
                    }
                    append(" would add comfortable headroom.")
                }
            } else {
                buildAnnotatedString {
                    append(forecast.headline)
                }
            }

            Text(
                text = forecastCopy,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
                modifier = Modifier.testTag("storage_forecast_headline")
            )

            Spacer(modifier = Modifier.height(12.dp))

            StorageForecastChart(
                forecast = forecast,
                currentUsedPercent = storageSummary.usedPercent.toFloat(),
                actualColor = actualColor,
                projectedStartColor = forecastAccent,
                projectedEndColor = forecastAccent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .testTag("storage_forecast_canvas")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ForecastLegendItem(color = actualColor, label = "Actual")
                    ForecastLegendItem(color = forecastAccent, label = "14d estimate")
                    ForecastLegendItem(color = palette.danger, label = "100% cap")
                }
                Text(
                    text = "${storageSummary.usedPercent}% now",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = actualColor
                )
            }
        }

        if ((forecast.hasEnoughData && forecast.isGrowing) || storageSummary.usedPercent >= 80) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onCleanNowClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("storage_forecast_clean_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = actualColor, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Review files to free space",
                    color = actualColor
                )
            }
        }
    }
}

@Composable
private fun ForecastLegendItem(color: Color, label: String) {
    val palette = LocalGlassPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
    }
}

@Composable
private fun StorageForecastChart(
    forecast: StorageForecastReport,
    currentUsedPercent: Float,
    actualColor: Color,
    projectedStartColor: Color,
    projectedEndColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val gridColor = palette.glassBorder.copy(alpha = 0.35f)
    val ceilingColor = palette.danger.copy(alpha = 0.65f)

    Canvas(modifier = modifier) {
        val padLeft = 10.dp.toPx()
        val padRight = 10.dp.toPx()
        val padTop = 12.dp.toPx()
        val padBottom = 14.dp.toPx()
        val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

        fun yForPercent(pct: Float): Float {
            val clamped = pct.coerceIn(0f, 100f) / 100f
            return padTop + chartH * (1f - clamped)
        }

        // Subtle horizontal gridlines (25%, 50%, 75%)
        listOf(25f, 50f, 75f).forEach { pct ->
            val y = yForPercent(pct)
            drawLine(
                color = gridColor,
                start = Offset(padLeft, y),
                end = Offset(padLeft + chartW, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 100% Full dashed red ceiling
        val y100 = yForPercent(100f)
        drawLine(
            color = ceilingColor,
            start = Offset(padLeft, y100),
            end = Offset(padLeft + chartW, y100),
            strokeWidth = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        )

        val actualPts = forecast.actualPoints
        val projectedPts = forecast.projectedPoints

        // If only 1 baseline snapshot exists, draw a calm baseline solid cyan segment + subtle dotted flat projection
        if (actualPts.size < 2 && projectedPts.isEmpty()) {
            val yNow = yForPercent(currentUsedPercent)
            val midX = padLeft + chartW * 0.52f
            drawLine(
                color = actualColor,
                start = Offset(padLeft, yNow),
                end = Offset(midX, yNow),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(listOf(projectedStartColor, projectedEndColor)),
                start = Offset(midX, yNow),
                end = Offset(padLeft + chartW, yNow),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            drawCircle(color = actualColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(midX, yNow))
            drawCircle(color = actualColor, radius = 4.5.dp.toPx(), center = Offset(midX, yNow))
            return@Canvas
        }

        val allDays = (actualPts.map { it.dayOffset } + projectedPts.map { it.dayOffset })
        val minDay = allDays.minOrNull() ?: 0f
        val maxDay = (allDays.maxOrNull() ?: 1f).coerceAtLeast(minDay + 1f)
        val dayRange = (maxDay - minDay).coerceAtLeast(1f)

        fun xForDay(day: Float): Float = padLeft + ((day - minDay) / dayRange) * chartW

        // 1. Solid Neon Cyan Line + Gradient Fill for Actual Past Storage Usage
        if (actualPts.isNotEmpty()) {
            val linePath = Path()
            val fillPath = Path()
            val firstX = xForDay(actualPts.first().dayOffset)
            val firstY = yForPercent(actualPts.first().usedPercent)
            linePath.moveTo(firstX, firstY)
            fillPath.moveTo(firstX, padTop + chartH)
            fillPath.lineTo(firstX, firstY)

            for (i in 1 until actualPts.size) {
                val x = xForDay(actualPts[i].dayOffset)
                val y = yForPercent(actualPts[i].usedPercent)
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            val lastActualX = xForDay(actualPts.last().dayOffset)
            fillPath.lineTo(lastActualX, padTop + chartH)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(actualColor.copy(alpha = 0.28f), actualColor.copy(alpha = 0.01f)),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )
            drawPath(
                path = linePath,
                color = actualColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Glowing anchor node at "Today"
            val lastY = yForPercent(actualPts.last().usedPercent)
            drawCircle(color = actualColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = Offset(lastActualX, lastY))
            drawCircle(color = actualColor, radius = 4.5.dp.toPx(), center = Offset(lastActualX, lastY))
        }

        // 2. Dotted Red/Violet Line projecting Future Usage
        if (projectedPts.size >= 2) {
            val projPath = Path()
            projPath.moveTo(xForDay(projectedPts.first().dayOffset), yForPercent(projectedPts.first().usedPercent))
            for (i in 1 until projectedPts.size) {
                projPath.lineTo(xForDay(projectedPts[i].dayOffset), yForPercent(projectedPts[i].usedPercent))
            }
            drawPath(
                path = projPath,
                brush = Brush.horizontalGradient(listOf(projectedStartColor, projectedEndColor)),
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            )
            val endX = xForDay(projectedPts.last().dayOffset)
            val endY = yForPercent(projectedPts.last().usedPercent)
            drawCircle(color = projectedEndColor, radius = 4.dp.toPx(), center = Offset(endX, endY))
        }
    }
}
