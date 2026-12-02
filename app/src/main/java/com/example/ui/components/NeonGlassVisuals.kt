package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.FolderSizeInfo
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// -----------------------------------------------------------------------------
// 1. Reusable Tonal Surface Modifier (Preserves `liquidGlass` signature)
// -----------------------------------------------------------------------------

/**
 * Deep Liquid Glass smoked surface modifier in Liquid Glass mode, or crisp tonal M3 surface
 * with neutral hairline border in standard light/dark themes and accessibility fallbacks.
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp = 20.dp,
    accentGlow: Color? = null,
    surfaceAlpha: Float = 1f,
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val shape = RoundedCornerShape(cornerRadius)

    if (useGlass) {
        this.deepLiquidGlassSurface(
            shape = shape,
            accentBorder = accentGlow,
            borderWidth = borderWidth
        )
    } else {
        val fill = palette.glassSurface.copy(alpha = surfaceAlpha.coerceIn(0.88f, 1f))
        val borderColor = if (accentGlow != null && (accentGlow == palette.danger || accentGlow == palette.warning)) {
            accentGlow.copy(alpha = 0.40f)
        } else {
            palette.glassBorder
        }

        this
            .clip(shape)
            .background(color = fill, shape = shape)
            .border(width = borderWidth, color = borderColor, shape = shape)
    }
}

// -----------------------------------------------------------------------------
// 2. Clean Segmented Donut Chart (Zero Neon Halos)
// -----------------------------------------------------------------------------

data class DonutSegment(
    val label: String,
    val fraction: Float,
    val color: Color
)

@Composable
fun SegmentedDonutChart(
    usedPercent: Int,
    segments: List<DonutSegment>,
    centerSubtitle: String = "Used",
    size: Dp = 152.dp,
    strokeWidth: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val animatedProgress by animateFloatAsState(
        targetValue = (usedPercent.coerceIn(0, 100)) / 100f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(
            durationMillis = 220,
            easing = FastOutSlowInEasing
        ),
        label = "donut_progress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$usedPercent percent $centerSubtitle" }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx * 0.65f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Calm neutral track
            drawArc(
                color = palette.textMuted.copy(alpha = 0.16f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val totalSweep = (360f * animatedProgress).coerceAtLeast(if (usedPercent > 0) 10f else 0f)
            val activeSegments = segments.filter { it.fraction > 0.005f }
            val sumFrac = activeSegments.sumOf { it.fraction.toDouble() }.toFloat().coerceAtLeast(0.001f)
            val gapDegrees = if (activeSegments.size > 1) 4f else 0f
            var startAngle = -90f

            if (activeSegments.isEmpty()) {
                val fill = when {
                    usedPercent >= 90 -> palette.danger
                    usedPercent >= 80 -> palette.warning
                    else -> palette.primary
                }
                drawArc(
                    color = fill,
                    startAngle = -90f,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            } else {
                activeSegments.forEach { seg ->
                    val rawSweep = (seg.fraction / sumFrac) * totalSweep
                    val sweep = (rawSweep - gapDegrees).coerceAtLeast(3f)
                    drawArc(
                        color = seg.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    startAngle += rawSweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${usedPercent.coerceIn(0, 100)}%",
                style = MaterialTheme.typography.headlineLarge,
                color = palette.textPrimary
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 3. Compact 120dp Editorial Scan Status Ring (Shrunk from 228dp)
// -----------------------------------------------------------------------------

@Composable
fun NeonWireframeOrb(
    centerValue: String,
    centerUnit: String,
    isActive: Boolean,
    accentColor: Color = LocalGlassPalette.current.primary,
    secondaryGlow: Color = LocalGlassPalette.current.secondary,
    size: Dp = 120.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current

    val angle = if (isActive && !config.effectiveReducedMotion) {
        val transition = rememberInfiniteTransition(label = "editorial_scan_rings")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "scan_orbit_angle"
        )
        animated
    } else {
        -90f
    }

    val isCompact = size <= 136.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "$centerValue $centerUnit" }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = min(this.size.width, this.size.height) / 2f
            val outerR = maxR * 0.90f
            val innerR = maxR * 0.74f

            // Calm inner tonal disk
            drawCircle(
                color = palette.glassElevated,
                radius = innerR * 0.96f,
                center = center
            )

            // Outer subtle neutral ring
            drawCircle(
                color = palette.glassBorder,
                radius = outerR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Inner primary status ring
            drawCircle(
                color = if (isActive) accentColor.copy(alpha = 0.25f) else accentColor.copy(alpha = 0.72f),
                radius = innerR,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Active-only sweep arc + clean progress dot
            if (isActive && !config.effectiveReducedMotion) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            secondaryGlow.copy(alpha = 0.65f),
                            accentColor,
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = angle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                )

                val rad = Math.toRadians((angle + 110f).toDouble())
                drawCircle(
                    color = accentColor,
                    radius = 3.6.dp.toPx(),
                    center = Offset(
                        center.x + (cos(rad) * outerR).toFloat(),
                        center.y + (sin(rad) * outerR).toFloat()
                    )
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = if (isCompact) {
                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                } else {
                    MaterialTheme.typography.headlineLarge
                },
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = centerUnit,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 4. Calm Category Overview Tile (2x2 Grid — Muted Tint, No Fake Percentages)
// -----------------------------------------------------------------------------

@Composable
fun PastelFolderCategoryCard(
    title: String,
    fileCountLabel: String,
    percent: Int,
    pastelColor: Color,
    icon: ImageVector = Icons.Rounded.Folder,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    showPercent: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val clamped = percent.coerceIn(0, 100)

    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = 18.dp)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTagName)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pastelColor.copy(alpha = if (palette.isDark) 0.14f else 0.11f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = pastelColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = palette.textMuted.copy(alpha = 0.65f),
                modifier = Modifier.size(13.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = fileCountLabel,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (showPercent) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$clamped% of scanned",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.textMuted.copy(alpha = 0.18f))
            ) {
                if (clamped > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((clamped / 100f).coerceAtLeast(0.04f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(pastelColor)
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 5. Interactive Squarified Treemap Canvas (Storage Map)
// -----------------------------------------------------------------------------

data class TreemapRectItem(
    val folder: FolderSizeInfo,
    val rect: Rect,
    val color: Color
)

fun computeTreemapLayout(
    folders: List<FolderSizeInfo>,
    width: Float,
    height: Float,
    paletteColors: List<Color>
): List<TreemapRectItem> {
    if (folders.isEmpty() || width <= 4f || height <= 4f) return emptyList()
    val sorted = folders.filter { it.totalBytes > 0L }.sortedByDescending { it.totalBytes }.take(8)
    if (sorted.isEmpty()) return emptyList()

    val total = sorted.sumOf { it.totalBytes }.toFloat().coerceAtLeast(1f)
    val result = mutableListOf<TreemapRectItem>()

    var x = 0f
    var y = 0f
    var remW = width
    var remH = height
    var remBytes = total

    sorted.forEachIndexed { index, folder ->
        val share = (folder.totalBytes / remBytes).coerceIn(0.08f, 1f)
        val color = paletteColors[index % paletteColors.size]
        val rect = if (index == sorted.lastIndex) {
            Rect(x, y, x + remW, y + remH)
        } else if (remW >= remH) {
            val blockW = (remW * share).coerceAtLeast(48f).coerceAtMost(remW)
            val r = Rect(x, y, x + blockW, y + remH)
            x += blockW
            remW = (remW - blockW).coerceAtLeast(1f)
            r
        } else {
            val blockH = (remH * share).coerceAtLeast(44f).coerceAtMost(remH)
            val r = Rect(x, y, x + remW, y + blockH)
            y += blockH
            remH = (remH - blockH).coerceAtLeast(1f)
            r
        }
        remBytes = (remBytes - folder.totalBytes).coerceAtLeast(1f)
        result.add(TreemapRectItem(folder = folder, rect = rect, color = color))
    }
    return result
}

@Composable
fun SquarifiedTreemapCanvas(
    folders: List<FolderSizeInfo>,
    onBlockTap: (FolderSizeInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val blockColors = remember(palette) {
        listOf(
            palette.primary,
            palette.secondary,
            palette.success,
            palette.warning,
            palette.danger,
            palette.primary.copy(alpha = 0.72f),
            palette.secondary.copy(alpha = 0.72f),
            palette.success.copy(alpha = 0.72f)
        )
    }

    if (folders.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .height(148.dp)
                .liquidGlass(cornerRadius = 18.dp)
                .padding(16.dp)
        ) {
            Text(
                text = "Run a Smart Scan to see your folder storage breakdown.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .liquidGlass(cornerRadius = 18.dp)
            .padding(8.dp)
            .testTag("storage_treemap_canvas")
    ) {
        var canvasSize by remember { mutableStateOf(IntSize.Zero) }
        val computedItems = remember(folders, canvasSize, blockColors) {
            if (canvasSize.width > 0 && canvasSize.height > 0) {
                computeTreemapLayout(
                    folders = folders,
                    width = canvasSize.width.toFloat(),
                    height = canvasSize.height.toFloat(),
                    paletteColors = blockColors
                )
            } else {
                emptyList()
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(computedItems) {
                    detectTapGestures { offset ->
                        val hit = computedItems.firstOrNull { it.rect.contains(offset) }
                        if (hit != null) {
                            onBlockTap(hit.folder)
                        }
                    }
                }
        ) {
            val gap = 6f
            computedItems.forEach { item ->
                val left = item.rect.left + gap / 2f
                val top = item.rect.top + gap / 2f
                val w = (item.rect.width - gap).coerceAtLeast(8f)
                val h = (item.rect.height - gap).coerceAtLeast(8f)

                drawRoundRect(
                    color = item.color.copy(alpha = if (palette.isDark) 0.22f else 0.18f),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = item.color.copy(alpha = 0.55f),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val topFour = folders.sortedByDescending { it.totalBytes }.take(4)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                topFour.forEachIndexed { idx, f ->
                    val c = blockColors[idx % blockColors.size]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.glassElevated.copy(alpha = 0.94f))
                            .border(1.dp, palette.glassBorder, RoundedCornerShape(10.dp))
                            .clickable { onBlockTap(f) }
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(c)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Column {
                            Text(
                                text = f.folderPath.substringAfterLast('/').ifBlank { f.folderPath },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = FormatUtils.formatBytes(f.totalBytes),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = palette.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 6. Clean Battery Gauge Ring (Zero Neon Halos)
// -----------------------------------------------------------------------------

@Composable
fun BatteryGlowRing(
    batteryPercent: Int,
    temperatureC: Float,
    statusLabel: String,
    size: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val hasBattery = batteryPercent in 0..100
    val hasTemp = temperatureC > 0f
    val isHot = hasTemp && temperatureC >= 40f
    val ringColor = when {
        !hasBattery -> palette.textMuted
        isHot -> palette.danger
        batteryPercent <= 20 -> palette.warning
        else -> palette.success
    }
    val sweepFraction by animateFloatAsState(
        targetValue = if (hasBattery) batteryPercent.coerceIn(0, 100) / 100f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(
            durationMillis = 220,
            easing = FastOutSlowInEasing
        ),
        label = "battery_sweep"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = if (hasBattery) {
                    "Battery $batteryPercent percent, $statusLabel"
                } else {
                    "Battery status unavailable"
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke * 0.75f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Neutral track
            drawArc(
                color = palette.textMuted.copy(alpha = 0.18f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            val sweep = 270f * sweepFraction
            if (sweep > 1f) {
                drawArc(
                    color = ringColor,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasBattery) "$batteryPercent%" else "Unavailable",
                style = if (hasBattery) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ringColor
            )
            Text(
                text = if (hasTemp) "${"%.1f".format(temperatureC)}°C" else "Temp unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = if (isHot) palette.danger else palette.textMuted
            )
        }
    }
}

// -----------------------------------------------------------------------------
// 7. Offline Coordinate Grid Canvas (Zero Network Map Preview)
// -----------------------------------------------------------------------------

@Composable
fun OfflineGpsGridCanvas(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val radarScale = if (!config.effectiveReducedMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "gps_radar")
        val anim by pulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "radar_scale"
        )
        anim
    } else {
        0.65f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .liquidGlass(cornerRadius = 18.dp, accentGlow = palette.danger)
            .padding(10.dp)
            .testTag("offline_gps_map_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 12
            val rows = 6
            for (c in 0..cols) {
                val gx = (size.width / cols) * c
                drawLine(
                    color = palette.textMuted.copy(alpha = if (c == cols / 2) 0.28f else 0.12f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = if (c == cols / 2) 1.5f else 1f
                )
            }
            for (r in 0..rows) {
                val gy = (size.height / rows) * r
                drawLine(
                    color = palette.textMuted.copy(alpha = if (r == rows / 2) 0.28f else 0.12f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = if (r == rows / 2) 1.5f else 1f
                )
            }

            val normX = ((longitude + 180.0) / 360.0).toFloat().coerceIn(0.05f, 0.95f)
            val normY = ((90.0 - latitude) / 180.0).toFloat().coerceIn(0.08f, 0.92f)
            val pin = Offset(size.width * normX, size.height * normY)

            drawLine(
                color = palette.danger.copy(alpha = 0.30f),
                start = Offset(pin.x, 0f),
                end = Offset(pin.x, size.height),
                strokeWidth = 1.2f
            )
            drawLine(
                color = palette.danger.copy(alpha = 0.30f),
                start = Offset(0f, pin.y),
                end = Offset(size.width, pin.y),
                strokeWidth = 1.2f
            )

            drawCircle(
                color = palette.danger.copy(alpha = (1f - radarScale) * 0.40f),
                radius = 36f * radarScale,
                center = pin,
                style = Stroke(width = 2f)
            )
            drawCircle(
                color = palette.danger.copy(alpha = 0.24f),
                radius = 14f,
                center = pin
            )
            drawCircle(
                color = palette.danger,
                radius = 6f,
                center = pin
            )
            drawCircle(
                color = Color.White,
                radius = 2.4f,
                center = pin
            )
        }

        Text(
            text = "Offline coordinate grid • Local only",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            modifier = Modifier
                .align(Alignment.TopStart)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.glassElevated.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
        Text(
            text = "${"%.4f".format(latitude)}°, ${"%.4f".format(longitude)}°",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.danger,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.glassElevated.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
