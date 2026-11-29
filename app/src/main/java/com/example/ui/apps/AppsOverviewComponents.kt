package com.example.ui.apps

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DailyScreenTimeBar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.BentoAmberSurface
import com.example.ui.theme.BentoCoralBadge
import com.example.ui.theme.BentoCoralOnBadge
import com.example.ui.theme.BentoEmeraldSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlin.math.roundToInt

@Immutable
internal data class OverviewRankedAppRow(
    val packageName: String,
    val appName: String,
    val metricLabel: String,
    val subtitle: String,
    val canUninstall: Boolean = true,
    val isNotificationAction: Boolean = false
)

/**
 * Centered bold section heading with right-aligned (i) info button matching Apps Overview screenshots.
 */
@Composable
internal fun OverviewSectionHeader(
    title: String,
    infoTestTag: String,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.Center)
        )
        IconButton(
            onClick = onInfoClick,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .testTag(infoTestTag)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = "About $title",
                tint = palette.textMuted,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Staggered 3-app icon stack with optional coral metric pill above and label underneath
 * (used for Data, Storage, Times opened, Screen time, and Unused in Apps Overview).
 */
@Composable
internal fun StackedAppsClusterTile(
    label: String,
    badgeText: String?,
    packageNames: List<String>,
    fallbackIcon: ImageVector,
    loadAppIcon: (String) -> ImageBitmap?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAlertBadge: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val icons = remember(packageNames) {
        packageNames.take(3).map { pkg -> pkg to loadAppIcon(pkg) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp)
            .testTag(testTag)
            .semantics(mergeDescendants = true) {
                contentDescription = if (!badgeText.isNullOrBlank()) "$label: $badgeText" else label
            }
    ) {
        // Reserve uniform top badge slot so all 3 columns align horizontally
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(26.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(BentoCoralBadge)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = BentoCoralOnBadge,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 74.dp, height = 62.dp)
        ) {
            if (icons.isEmpty() || showAlertBadge) {
                // Single frosted placeholder tile (used for Battery alert or empty telemetry)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.glassElevated)
                        .border(0.75.dp, palette.glassBorder, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (showAlertBadge) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = (-2).dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(BentoCoralBadge)
                            .border(1.5.dp, palette.bgTop, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PriorityHigh,
                            contentDescription = null,
                            tint = BentoCoralOnBadge,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            } else {
                // Back-top-right peeking icon (index 1)
                if (icons.size >= 2) {
                    AppIconBadgeTile(
                        bitmap = icons[1].second,
                        sizeDp = 30,
                        cornerDp = 8,
                        borderDp = 2f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 2.dp)
                    )
                }
                // Back-bottom-right peeking icon (index 2)
                if (icons.size >= 3) {
                    AppIconBadgeTile(
                        bitmap = icons[2].second,
                        sizeDp = 30,
                        cornerDp = 8,
                        borderDp = 2f,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-4).dp, y = (-2).dp)
                    )
                }
                // Front hero icon (index 0)
                AppIconBadgeTile(
                    bitmap = icons[0].second,
                    sizeDp = 50,
                    cornerDp = 13,
                    borderDp = 2.5f,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun AppIconBadgeTile(
    bitmap: ImageBitmap?,
    sizeDp: Int,
    cornerDp: Int,
    borderDp: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val shape = RoundedCornerShape(cornerDp.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(shape)
            .background(Color.White)
            .border(borderDp.dp, Color.White, shape)
            .padding(1.5.dp)
            .clip(RoundedCornerShape((cornerDp - 2).coerceAtLeast(4).dp))
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.glassElevated)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Apps,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size((sizeDp * 0.55f).dp)
                )
            }
        }
    }
}

/**
 * 7-day vertical emerald-to-coral gradient bar chart matching Apps Overview Screenshot 1.
 */
@Composable
internal fun WeeklyUsageGradientBarChart(
    bars: List<DailyScreenTimeBar>,
    maxDayHours: Float,
    hasUsageAccess: Boolean,
    hindi: Boolean,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    var selectedDayIndex by remember { mutableIntStateOf(-1) }

    var appeared by remember { mutableStateOf(config.effectiveReducedMotion) }
    LaunchedEffect(bars) { appeared = true }
    val growth by animateFloatAsState(
        targetValue = if (appeared || config.effectiveReducedMotion) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (config.effectiveReducedMotion) 0 else 650,
            easing = FastOutSlowInEasing
        ),
        label = "usage_bars_growth"
    )

    val safeMaxHours = maxDayHours.coerceAtLeast(1f)
    val midHours = (safeMaxHours / 2f).roundToInt().coerceAtLeast(1)
    val topHours = safeMaxHours.roundToInt().coerceAtLeast(2)

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasUsageAccess) {
            LiquidGlassCard(
                cornerRadius = 16.dp,
                contentPadding = 14.dp,
                onClick = onRequestUsageAccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_overview_grant_usage_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual(
                                "Usage Access required for 7-day screen time",
                                "7-दिन के स्क्रीन टाइम के लिए यूसेज एक्सेस आवश्यक है",
                                hindi
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = FormatUtils.bilingual(
                                "Tap to enable real app launches, data & daily chart",
                                "वास्तविक ऐप लॉन्च, डेटा और दैनिक चार्ट देखने के लिए टैप करें",
                                hindi
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(BentoEmeraldSurface)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = FormatUtils.bilingual("Enable", "सक्षम करें", hindi),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF071A11)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (selectedDayIndex in bars.indices && hasUsageAccess) {
            val activeBar = bars[selectedDayIndex]
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(palette.glassElevated)
                        .border(0.5.dp, palette.glassBorder, RoundedCornerShape(100.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${activeBar.dayLabel} · ${formatDurationHm(activeBar.durationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
        ) {
            // Left Y-axis labels (topHours, midHours)
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .width(28.dp)
                    .height(132.dp)
                    .padding(end = 6.dp, bottom = 2.dp)
            ) {
                Text(
                    text = "${topHours}h",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textMuted,
                    maxLines = 1
                )
                Text(
                    text = "${midHours}h",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textMuted,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                val safeBars = bars.ifEmpty {
                    listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su").map {
                        DailyScreenTimeBar(it, 0L, 0L)
                    }
                }
                val gridLineColor = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.glassBorder
                val trackColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.glassElevated

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .testTag("apps_overview_usage_bar_chart")
                        .pointerInput(safeBars) {
                            detectTapGestures { tapOffset ->
                                val colWidth = size.width / safeBars.size.coerceAtLeast(1).toFloat()
                                val tapped = (tapOffset.x / colWidth).toInt().coerceIn(0, safeBars.lastIndex)
                                selectedDayIndex = if (selectedDayIndex == tapped) -1 else tapped
                            }
                        }
                ) {
                    val topY = 8.dp.toPx()
                    val bottomY = size.height - 6.dp.toPx()
                    val usableHeight = (bottomY - topY).coerceAtLeast(1f)
                    val midY = topY + usableHeight * 0.5f

                    // Horizontal reference lines (top & mid)
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, topY),
                        end = Offset(size.width, topY),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.dp.toPx()
                    )

                    val slotWidth = size.width / safeBars.size.coerceAtLeast(1).toFloat()
                    val barStroke = 7.dp.toPx()
                    val maxMs = (topHours * 60L * 60L * 1000L).toFloat().coerceAtLeast(1f)

                    safeBars.forEachIndexed { idx, bar ->
                        val x = slotWidth * idx + slotWidth / 2f
                        val fraction = (bar.durationMs.toFloat() / maxMs).coerceIn(0f, 1f) * growth
                        val isHighlighted = selectedDayIndex == idx

                        if (bar.durationMs <= 0L || !hasUsageAccess) {
                            // Subtle grounded stub tick when zero data
                            drawLine(
                                color = trackColor,
                                start = Offset(x, bottomY),
                                end = Offset(x, bottomY - 12.dp.toPx()),
                                strokeWidth = barStroke,
                                cap = StrokeCap.Round
                            )
                        } else {
                            val barHeight = (usableHeight * fraction).coerceAtLeast(8.dp.toPx())
                            val barTopY = bottomY - barHeight
                            // Vertical emerald-to-coral gradient anchored to the full chart height
                            // so short bars stay emerald green and tall heavy days rise into warm coral-red!
                            val brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to BentoCoralBadge,
                                    0.48f to BentoAmberSurface,
                                    1.0f to BentoEmeraldSurface
                                ),
                                startY = topY,
                                endY = bottomY
                            )
                            drawLine(
                                brush = brush,
                                start = Offset(x, bottomY),
                                end = Offset(x, barTopY),
                                strokeWidth = if (isHighlighted) barStroke + 3.dp.toPx() else barStroke,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    safeBars.forEachIndexed { idx, bar ->
                        Text(
                            text = bar.dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selectedDayIndex == idx) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (selectedDayIndex == idx) palette.textPrimary else palette.textMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppsOverviewDetailSheet(
    title: String,
    subtitle: String,
    rows: List<OverviewRankedAppRow>,
    emptyMessage: String,
    primaryFooterLabel: String?,
    onPrimaryFooterClick: (() -> Unit)?,
    loadAppIcon: (String) -> ImageBitmap?,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onOpenAppNotifications: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) Color(0xFF131A26) else palette.glassSurface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (rows.isEmpty()) {
                LiquidGlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = emptyMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                ) {
                    items(rows, key = { it.packageName }) { row ->
                        val iconBmp = remember(row.packageName) { loadAppIcon(row.packageName) }
                        LiquidGlassCard(
                            cornerRadius = 16.dp,
                            contentPadding = 12.dp,
                            onClick = {
                                if (row.isNotificationAction) onOpenAppNotifications(row.packageName)
                                else onOpenAppInfo(row.packageName)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                AppIconBadgeTile(
                                    bitmap = iconBmp,
                                    sizeDp = 42,
                                    cornerDp = 10,
                                    borderDp = 1.5f
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.appName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(palette.glassElevated)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = row.metricLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = palette.primary,
                                        maxLines = 1
                                    )
                                }
                                if (row.isNotificationAction) {
                                    IconButton(onClick = { onOpenAppNotifications(row.packageName) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsOff,
                                            contentDescription = "Mute notifications for ${row.appName}",
                                            tint = BentoCoralBadge
                                        )
                                    }
                                } else {
                                    IconButton(onClick = { onOpenAppInfo(row.packageName) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Open App Info for ${row.appName}",
                                            tint = palette.textMuted
                                        )
                                    }
                                    if (row.canUninstall) {
                                        IconButton(onClick = { onUninstallApp(row.packageName) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Uninstall ${row.appName}",
                                                tint = BentoCoralBadge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!primaryFooterLabel.isNullOrBlank() && onPrimaryFooterClick != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(BentoEmeraldSurface)
                        .clickable(role = Role.Button, onClick = onPrimaryFooterClick)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = primaryFooterLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF071A11)
                    )
                }
            }
        }
    }
}

@Composable
internal fun OverviewInfoDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.BatteryAlert,
                contentDescription = null
            )
        },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}

internal fun formatDurationHm(durationMs: Long): String {
    if (durationMs <= 0L) return "0m"
    val totalMinutes = (durationMs / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins}m"
    }
}
