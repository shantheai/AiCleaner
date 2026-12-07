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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import com.example.ui.liquidglass.GlassBadge
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.liquidglass.GlassOptics
import com.example.ui.liquidglass.GlassSwitch
import com.example.ui.liquidglass.liquidGlassLens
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
import com.example.ui.theme.MonoMediumStyle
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
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Navigate back",
                        onClick = onBack,
                        testTagName = "top_bar_back_btn"
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MonoMediumStyle,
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
        style = MaterialTheme.typography.labelSmall,
        color = palette.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
    )
}

/**
 * Grouped Surface Sheet (`rounded-xl` = 24dp `.glass-bezel` container).
 */
@Composable
fun NativeGroupedSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val shape = RoundedCornerShape(if (useGlass) 24.dp else 16.dp)

    val sectionModifier = if (useGlass) {
        modifier
            .fillMaxWidth()
            .deepLiquidGlassSurface(shape = shape, cornerRadius = 24.dp)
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
 * Unified surface modifier for 2-column bento tiles (`rounded-lg` = 20dp `.glass-bezel`).
 */
@Composable
fun Modifier.nativeSurfaceTile(
    cornerRadius: Dp = 20.dp,
    accentBorder: Color? = null
): Modifier {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val effectiveRadius = if (useGlass) cornerRadius.coerceIn(16.dp, 24.dp) else cornerRadius.coerceAtMost(16.dp)
    val shape = RoundedCornerShape(effectiveRadius)
    return if (useGlass) {
        this.deepLiquidGlassSurface(
            shape = shape,
            accentBorder = accentBorder,
            cornerRadius = effectiveRadius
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
    GlassBadge(
        text = label,
        material = GlassMaterial.TINTED,
        accentColor = color,
        icon = icon,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = label
        }
    )
}

/**
 * Native Android Settings inset divider aligned with row title text.
 */
@Composable
fun NativeInsetDivider(
    startIndent: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    HorizontalDivider(
        thickness = 1.dp,
        color = palette.dividerColor,
        modifier = modifier.padding(start = startIndent)
    )
}

/**
 * Unified frosted list row supporting optional circular [GlassIconWell] (Tools) and mono trailing/subtitle metrics.
 */
@Composable
fun NativeListRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    useIconWell: Boolean = false,
    monoSubtitle: Boolean = false,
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
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            if (useIconWell) {
                GlassIconWell(
                    icon = icon,
                    tint = iconTint ?: palette.primary,
                    containerSize = 36.dp,
                    iconSize = 18.dp
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint ?: palette.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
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
                            style = MaterialTheme.typography.labelSmall,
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
                    style = if (monoSubtitle) MonoMediumStyle else MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = trailingText,
                style = MonoMediumStyle,
                color = trailingTextColor ?: palette.textMuted,
                maxLines = 1,
                softWrap = false
            )
        }
        if (showChevron && onClick != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textMuted,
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
        GlassSwitch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            testTagName = testTagName
        )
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
    ringSize: Dp = 112.dp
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
    val trackColor = if (palette.isDark) Color(0x9932343D) else palette.glassElevated
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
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
                val strokePx = 8.dp.toPx()
                val inset = strokePx / 2f + 4.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val topLeft = Offset(inset, inset)

                // Recessed circular ring track
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Signature inner hairline guide ring from HTML SVG (r=34 vs r=42)
                val innerInset = inset + strokePx + 3.dp.toPx()
                val innerSize = Size(
                    (size.width - innerInset * 2f).coerceAtLeast(1f),
                    (size.height - innerInset * 2f).coerceAtLeast(1f)
                )
                drawArc(
                    color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.dividerColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = innerSize,
                    style = Stroke(width = 0.85.dp.toPx())
                )

                val sweep = (animatedFraction * 360f).coerceAtLeast(if (clampedPercent > 0) 6f else 0f)
                if (sweep > 0f) {
                    // Subtle luminous glow behind active arc
                    drawArc(
                        color = activeColor.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 5.dp.toPx(), cap = StrokeCap.Round)
                    )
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
                style = MaterialTheme.typography.displayMedium,
                color = palette.textPrimary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = usedLabel,
            style = MonoMediumStyle,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (secondaryLabel.isNotBlank()) {
            Text(
                text = secondaryLabel,
                style = MonoMediumStyle,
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
    val dockShape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .liquidGlassLens(
                shape = dockShape,
                cornerRadiusDp = 28.dp,
                optics = GlassOptics.forDialog(palette.isDark),
                tintColor = if (useGlass) palette.navBarSurface else palette.glassSurface,
                elevation = 16.dp
            )
    ) {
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
            GlassButton(
                text = if (selectedCount > 0) "Finish Cleaning" else "Clean",
                onClick = onCleanClick,
                material = GlassMaterial.TINTED,
                tintColor = if (useSafeTrash) palette.primaryContainer else palette.danger,
                contentColor = if (useSafeTrash) palette.onPrimaryButton else Color(0xFF690005),
                enabled = enabled,
                height = 48.dp,
                testTagName = "clean_execute_smart_clean_btn"
            )
        }
    }
}
