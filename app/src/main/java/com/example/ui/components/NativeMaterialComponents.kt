package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Clean native Material 3 Top App Bar (56-64dp) with subtle 1dp hairline bottom divider.
 */
@Composable
fun NativeTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    Surface(
        color = if (useGlass) Color.Transparent else palette.glassSurface,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (subtitle != null) 64.dp else 56.dp)
                    .padding(horizontal = if (onBack != null) 4.dp else 16.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("top_bar_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Navigate back",
                            tint = palette.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    content = actions
                )
            }
            if (!useGlass) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.glassBorder
                )
            }
        }
    }
}

/**
 * Material 3 Section Label: 12.sp Uppercase Muted with restrained tracking.
 */
@Composable
fun NativeSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = androidx.compose.ui.unit.TextUnit(
                if (palette.isLiquidGlass) 1.1f else 0.8f,
                androidx.compose.ui.unit.TextUnitType.Sp
            )
        ),
        color = palette.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 6.dp, top = 8.dp, bottom = 4.dp)
    )
}

/**
 * Grouped Surface Sheet:
 * - Frosted Liquid Glass themes: 30dp squircle pillowy glass container with specular bevel rim.
 * - Normal Emerald Light / Reduced Transparency: Flat Material 3 card with 1dp hairline border.
 */
@Composable
fun NativeGroupedSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val shape = RoundedCornerShape(if (useGlass) 30.dp else 16.dp)

    val sectionModifier = if (useGlass) {
        modifier
            .fillMaxWidth()
            .deepLiquidGlassSurface(shape = shape)
    } else {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, palette.glassBorder, shape)
    }

    Column(
        modifier = sectionModifier,
        content = content
    )
}

/**
 * Unified surface modifier for hub tiles, category cards, and search pills so every
 * card honors both clean Material 3 hairlines and iOS 26/27 Frosted Liquid Glass depth.
 */
@Composable
fun Modifier.nativeSurfaceTile(
    cornerRadius: Dp = 16.dp,
    accentBorder: Color? = null
): Modifier {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val shape = RoundedCornerShape(if (useGlass && cornerRadius < 26.dp) 26.dp else cornerRadius)
    return if (useGlass) {
        this.deepLiquidGlassSurface(
            shape = shape,
            accentBorder = accentBorder
        )
    } else {
        this
            .clip(shape)
            .background(palette.glassSurface)
            .border(1.dp, accentBorder?.copy(alpha = 0.45f) ?: palette.glassBorder, shape)
    }
}

/**
 * Universal Design Library — Honest Status State Machine (Pattern 1).
 * Strictly separates Healthy, Actionable Optimization (neutral/info), and Genuine Attention
 * so optional cleanup suggestions never trigger anxiety-inducing error alarms.
 */
enum class HonestStatusTone {
    HEALTHY,
    OPTIMIZATION_READY,
    ATTENTION
}

@Composable
fun HonestStatusPill(
    label: String,
    tone: HonestStatusTone,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val (color, icon) = when (tone) {
        HonestStatusTone.HEALTHY -> palette.success to Icons.Rounded.CheckCircle
        HonestStatusTone.OPTIMIZATION_READY -> palette.secondary to Icons.Rounded.AutoAwesome
        HonestStatusTone.ATTENTION -> palette.warning to Icons.Rounded.Info
    }
    val shape = RoundedCornerShape(100.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = if (palette.isDark) 0.18f else 0.11f))
            .border(1.dp, color.copy(alpha = if (palette.isDark) 0.35f else 0.22f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = label
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Native Android Settings inset divider aligned with row title text.
 */
@Composable
fun NativeInsetDivider(
    startIndent: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    HorizontalDivider(
        thickness = 0.5.dp,
        color = if (palette.isDark) Color.White.copy(alpha = 0.10f) else palette.glassBorder,
        modifier = modifier.padding(start = startIndent)
    )
}

/**
 * Native Material 3 list row:
 * - Plain 24dp icon (zero squircle container boxes)
 * - Generous full-width text area (no truncation on standard phones)
 * - Optional compact trailing label/badge and chevron
 */
@Composable
fun NativeListRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    trailingText: String? = null,
    trailingTextColor: Color? = null,
    badgeLabel: String? = null,
    badgeColor: Color? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    testTagName: String? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint ?: palette.textMuted,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!badgeLabel.isNullOrBlank()) {
                    val bColor = badgeColor ?: palette.primary
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(bColor.copy(alpha = if (palette.isDark) 0.18f else 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = bColor,
                            maxLines = 1
                        )
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = trailingTextColor ?: palette.textPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
        if (showChevron && onClick != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textMuted.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Native Android System Settings toggle row.
 */
@Composable
fun NativeSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) (iconTint ?: palette.textMuted) else palette.textMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) palette.textPrimary else palette.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        if (useGlass) {
            LiquidGlassSwitch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                testTagName = testTagName
            )
        } else {
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTagName)
            )
        }
    }
}

/**
 * Multi-segment horizontal storage breakdown bar.
 */
data class StorageBarSegment(
    val label: String,
    val bytes: Long,
    val color: Color
)

@Composable
fun SegmentedStorageBar(
    segments: List<StorageBarSegment>,
    usedFraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp
) {
    val palette = LocalGlassPalette.current
    val clampedUsed = usedFraction.coerceIn(0f, 1f)
    val trackColor = palette.glassElevated
    val positiveSegments = segments.filter { it.bytes > 0L }
    val segmentTotal = positiveSegments.sumOf { it.bytes }.coerceAtLeast(1L)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .semantics {
                contentDescription = "Storage usage bar: ${(clampedUsed * 100).toInt()} percent used"
            }
    ) {
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )

        val usedWidth = size.width * clampedUsed
        if (usedWidth <= 1f) return@Canvas

        if (positiveSegments.isEmpty()) {
            val fillColor = when {
                clampedUsed >= 0.90f -> palette.danger
                clampedUsed >= 0.80f -> palette.warning
                else -> palette.primary
            }
            drawRoundRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(usedWidth, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
        } else {
            val gapPx = 3.dp.toPx()
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            var x = 0f
            positiveSegments.forEachIndexed { idx, seg ->
                val rawWidth = (seg.bytes.toFloat() / segmentTotal.toFloat()) * usedWidth
                val drawWidth = (rawWidth - if (idx < positiveSegments.lastIndex) gapPx else 0f)
                    .coerceAtLeast(3.dp.toPx())
                    .coerceAtMost((usedWidth - x).coerceAtLeast(0f))
                if (drawWidth > 0.5f) {
                    drawRoundRect(
                        color = seg.color,
                        topLeft = Offset(x, 0f),
                        size = Size(drawWidth, size.height),
                        cornerRadius = radius
                    )
                    x += drawWidth + gapPx
                }
            }
        }
    }
}

/**
 * Circular arc gauge for live Storage and RAM telemetry on the Home dashboard.
 * Animates sweep cleanly unless reducedMotion is enabled, and scales color semantically at >=80% / >=90%.
 */
@Composable
fun CircularGaugeMeter(
    title: String,
    percent: Int,
    usedLabel: String,
    secondaryLabel: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 104.dp
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val clampedPercent = percent.coerceIn(0, 100)
    val animatedFraction by animateFloatAsState(
        targetValue = clampedPercent / 100f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(
            durationMillis = 520,
            easing = FastOutSlowInEasing
        ),
        label = "gauge_sweep_$title"
    )
    val activeColor = when {
        clampedPercent >= 90 -> palette.danger
        clampedPercent >= 80 -> palette.warning
        else -> accentColor
    }
    val trackColor = palette.glassElevated
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(testTagName)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title: $clampedPercent percent used, $usedLabel, $secondaryLabel"
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(ringSize)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = if (palette.isLiquidGlass) 7.5.dp.toPx() else 6.dp.toPx()
                val inset = strokePx / 2f + 3.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                // Recessed translucent circular ring track
                drawArc(
                    color = if (palette.isDark) Color.White.copy(alpha = 0.11f) else trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = (animatedFraction * 360f).coerceAtLeast(if (clampedPercent > 0) 6f else 0f)
                if (sweep > 0f) {
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            Text(
                text = "$clampedPercent%",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textPrimary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = usedLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (secondaryLabel.isNotBlank()) {
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Sticky thumb-zone action bar docked above the bottom navigation bar on CleanScreen.
 */
@Composable
fun StickyCleanBottomBar(
    selectedCount: Int,
    selectedBytes: Long,
    useSafeTrash: Boolean,
    enabled: Boolean,
    onCleanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    Surface(
        color = if (useGlass) palette.navBarSurface else palette.glassSurface,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = if (useGlass) Color.White.copy(alpha = 0.22f) else palette.glassBorder
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {}
                ) {
                    Text(
                        text = if (selectedCount > 0) {
                            FormatUtils.formatBytes(selectedBytes)
                        } else {
                            "0 B selected"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (selectedCount > 0) {
                            "$selectedCount item(s) • ${if (useSafeTrash) "Safe Trash" else "Permanent"}"
                        } else {
                            "Check categories above to clean"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = onCleanClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (useSafeTrash) palette.primary else palette.danger,
                        contentColor = if (useSafeTrash) palette.onPrimaryButton else Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clean_execute_smart_clean_btn")
                ) {
                    Text(
                        text = if (selectedCount > 0) "Finish Cleaning" else "Clean",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}
