package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanStage
import com.example.ui.liquidglass.GlassBadge
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassLensNavDock
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.liquidglass.GlassOptics
import com.example.ui.liquidglass.GlassSwitch
import com.example.ui.liquidglass.GlassTabs
import com.example.ui.liquidglass.LiquidAuroraBackdrop
import com.example.ui.liquidglass.liquidGlassLens
import com.example.ui.theme.EditorialMonoFamily
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Liquid Glass v2 Optical Surface Modifier:
 * Delegates to the isolated [liquidGlassLens] engine (Android 13+ AGSL Glisse bezel refraction,
 * chromatic rim dispersion, dark 45% white inner border + outer hairline, light shadow-only lift,
 * and calibrated Android 7–12 multi-pass Canvas parity).
 */
fun Modifier.deepLiquidGlassSurface(
    shape: Shape,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 28.dp
): Modifier {
    val optics = if (elevated) {
        GlassOptics(
            material = GlassMaterial.CLEAR,
            tint = 0.56f,
            blurDp = 4.dp,
            refraction = 0.34f,
            rimIntensity = 0.92f,
            rimShine = 0.80f,
            dispersion = 0.24f,
            borderAlpha = 0.48f,
            outlineAlpha = 0.42f
        )
    } else {
        GlassOptics(
            material = GlassMaterial.CLEAR,
            tint = 0.62f,
            blurDp = 3.dp,
            refraction = 0.30f,
            rimIntensity = 0.88f,
            rimShine = 0.72f,
            dispersion = 0.22f,
            borderAlpha = 0.45f,
            outlineAlpha = 0.42f
        )
    }
    return this.liquidGlassLens(
        shape = shape,
        cornerRadiusDp = cornerRadius,
        optics = optics,
        accentRimColor = accentBorder,
        elevation = if (elevated) 14.dp else 10.dp
    )
}

/**
 * Adaptive Backdrop Canvas backed by [LiquidAuroraBackdrop].
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidAuroraBackdrop(modifier = modifier, content = content)
}

/**
 * Adaptive Surface Card:
 * - Frosted Liquid Glass themes: Generous squircle corners (26dp+) with pillowy glass depth & specular bevels.
 * - Normal Emerald Light / Reduced Transparency: Clean flat Material 3 card with 1dp hairline border.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val effectiveRadius = if (useGlass) {
        cornerRadius.coerceIn(16.dp, 28.dp)
    } else {
        cornerRadius.coerceAtMost(20.dp)
    }
    val shape = RoundedCornerShape(effectiveRadius)

    val cardModifier = if (useGlass) {
        modifier.deepLiquidGlassSurface(
            shape = shape,
            elevated = elevated,
            accentBorder = accentBorder,
            cornerRadius = effectiveRadius
        )
    } else {
        val fillColor = if (elevated) palette.glassElevated else palette.glassSurface
        val borderColor = accentBorder?.copy(alpha = if (palette.isDark) 0.45f else 0.40f)
            ?: palette.glassBorder
        modifier
            .clip(shape)
            .background(fillColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
    }

    Box(
        modifier = cardModifier.then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = androidx.compose.material3.ripple(color = palette.primary),
                    onClick = onClick
                )
            } else {
                Modifier
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Primary summary card — flat native Material 3 surface.
 */
@Composable
fun GlassHeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 24.dp,
        elevated = false,
        accentBorder = null,
        onClick = onClick,
        contentPadding = 20.dp,
        content = content
    )
}

/**
 * Compact metric tile with neutral hairline border and restrained accent value tint.
 */
@Composable
fun GlassMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(
        modifier = modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(label)
                    append(": ")
                    append(value)
                    if (!subtitle.isNullOrBlank()) {
                        append(", ")
                        append(subtitle)
                    }
                }
            },
        cornerRadius = 14.dp,
        contentPadding = 12.dp,
        accentBorder = null,
        onClick = onClick
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Circular frosted icon well matching the HTML designs (`w-10 h-10` or `w-9 h-9` rounded-full
 * `bg-dark-surface-container-high/80 border border-dark-outline-variant/50`).
 */
@Composable
fun GlassIconWell(
    icon: ImageVector,
    tint: Color? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 20.dp
) {
    val palette = LocalGlassPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .clip(CircleShape)
            .background(palette.iconWellBg)
            .border(1.dp, palette.dividerColor, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint ?: palette.primary,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Clean icon slot backed by [GlassIconWell] for consistent circular icon framing across secondary screens.
 */
@Composable
fun Glass3DIcon(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerSize: Dp = 36.dp,
    iconSize: Dp = 20.dp
) {
    GlassIconWell(
        icon = icon,
        tint = tint,
        contentDescription = contentDescription,
        modifier = modifier,
        containerSize = containerSize,
        iconSize = iconSize
    )
}

/**
 * Native flat category row card — plain 24dp icon, full-width readable title & 2-line subtitle,
 * zero squircle boxes and zero premature text truncation across all detail screens.
 */
@Composable
fun GlassCategoryCard(
    title: String,
    sizeLabel: String,
    countLabel: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = if (compact) 14.dp else 16.dp,
        onClick = onClick
    ) {
        if (compact) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = palette.textMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (sizeLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1
                    )
                }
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
}

/**
 * Primary CTA Capsule:
 * - In Frosted Liquid Glass themes: Glossy rounded capsule (54dp) matching the iOS 26/27
 *   mockup with top specular frost sheen, sky-blue (or emerald/danger) gradient fill, soft
 *   luminous shadow, crisp rim highlight, and bold dark ink label.
 * - In Normal Emerald Light / Reduced Transparency: Crisp solid Material 3 pill.
 */
@Composable
fun GlassCTA(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    testTagName: String = "glass_cta"
) {
    val palette = LocalGlassPalette.current
    val baseColor = when {
        !enabled -> palette.glassElevated
        isDanger -> palette.danger
        else -> palette.primaryContainer
    }
    val textColor = when {
        !enabled -> palette.textMuted
        isDanger -> Color(0xFF690005)
        else -> palette.onPrimaryButton
    }
    GlassButton(
        text = text,
        onClick = onClick,
        material = GlassMaterial.TINTED,
        tintColor = baseColor,
        contentColor = textColor,
        icon = icon,
        enabled = enabled,
        height = 52.dp,
        testTagName = testTagName,
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Floating Circular Frosted Liquid Glass Orb IconButton (or clean M3 IconButton in Normal mode).
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency

    if (useGlass) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
                .size(40.dp)
                .deepLiquidGlassSurface(shape = CircleShape, elevated = true, cornerRadius = 20.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = androidx.compose.material3.ripple(color = Color.White, bounded = true),
                    role = Role.Button,
                    onClick = onClick
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: palette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: palette.textPrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * iOS 26/27 Frosted Liquid Glass Switch:
 * Luminous translucent sky-blue (or theme primary) glass pill when ON, recessed frosted pill
 * when OFF, with a floating crisp white circular thumb casting a soft drop shadow.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    GlassSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        testTagName = testTagName
    )
}

/**
 * Traveling-Lens Liquid Glass Segmented Control (used for Quick | Deep and 7d | 15d | 30d).
 * Delegates directly to [GlassTabs] so selection glides smoothly as a single optical [GlassLens].
 */
@Composable
fun LiquidGlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fullWidth: Boolean = false,
    testTags: List<String> = emptyList()
) {
    GlassTabs(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = if (fullWidth) modifier else modifier.width(196.dp),
        enabled = enabled,
        fullWidth = fullWidth,
        height = if (fullWidth) 48.dp else 40.dp,
        testTags = testTags
    )
}

/**
 * Clean single-hue linear progress bar (Warning Amber >= 80%, Danger Red >= 90%).
 */
@Composable
fun GlassProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(
            durationMillis = 220,
            easing = FastOutSlowInEasing
        ),
        label = "clean_progress"
    )

    val fillColor = when {
        clamped >= 0.90f -> palette.danger
        clamped >= 0.80f -> palette.warning
        else -> palette.primary
    }

    val shape = RoundedCornerShape(height)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(palette.glassElevated)
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                    .height(height)
                    .clip(shape)
                    .background(fillColor)
            )
        }
    }
}

/**
 * Accessible status chip pairing color + icon + clear label (never color alone).
 */
@Composable
fun GlassStatusChip(
    riskLevel: RiskLevel,
    hindi: Boolean = false,
    modifier: Modifier = Modifier,
    customLabel: String? = null
) {
    val palette = LocalGlassPalette.current
    val (color, icon, defaultLabel) = when (riskLevel) {
        RiskLevel.SAFE_TO_CLEAN -> Triple(
            palette.success,
            Icons.Rounded.CheckCircle,
            if (hindi) riskLevel.labelHi else riskLevel.labelEn
        )
        RiskLevel.REVIEW_FIRST -> Triple(
            palette.warning,
            Icons.Rounded.Visibility,
            if (hindi) riskLevel.labelHi else riskLevel.labelEn
        )
        RiskLevel.PROTECTED -> Triple(
            palette.danger,
            Icons.Rounded.Shield,
            if (hindi) riskLevel.labelHi else riskLevel.labelEn
        )
    }
    GlassBadge(
        text = customLabel ?: defaultLabel,
        material = GlassMaterial.TINTED,
        accentColor = color,
        icon = icon,
        modifier = modifier
    )
}

/**
 * Active scan progress panel with clean LinearProgressIndicator & plain-language stage checklist.
 */
@Composable
fun GlassScanPanel(
    progress: ScanProgressState,
    hindi: Boolean,
    onStopAnalysis: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var showAdvanced by remember { mutableStateOf(false) }

    val stages = listOf(
        ScanStage.DISCOVERING to FormatUtils.bilingual("Discover accessible files", "फ़ाइलें खोजें", hindi),
        ScanStage.CLASSIFYING to FormatUtils.bilingual("Check file types", "फ़ाइल प्रकार जाँचें", hindi),
        ScanStage.HASHING_DUPLICATES to FormatUtils.bilingual("Find duplicates", "डुप्लिकेट खोजें", hindi),
        ScanStage.ANALYSING to FormatUtils.bilingual("Group review items", "समीक्षा आइटम समूहित करें", hindi),
        ScanStage.CALCULATING to FormatUtils.bilingual("Prepare results", "परिणाम तैयार करें", hindi)
    )
    val currentStageIndex = stages.indexOfFirst { it.first == progress.stage }.coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("glass_scan_panel")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.bilingual("Scanning accessible files…", "फ़ाइलें स्कैन हो रही हैं…", hindi),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${progress.filesChecked} files checked • ${FormatUtils.formatBytes(progress.recoverableBytesSoFar)} found",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = palette.primary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            color = palette.primary,
            trackColor = palette.glassElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )

        Spacer(modifier = Modifier.height(12.dp))

        stages.forEachIndexed { idx, (_, label) ->
            val isDone = idx < currentStageIndex || progress.stage == ScanStage.READY
            val isActive = idx == currentStageIndex && progress.isScanning
            val dotColor = when {
                isDone -> palette.success
                isActive -> palette.primary
                else -> palette.textMuted.copy(alpha = 0.40f)
            }
            val textColor = when {
                isDone -> palette.textPrimary
                isActive -> palette.primary
                else -> palette.textMuted
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = textColor,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isDone -> "Done"
                        isActive -> "Scanning"
                        else -> "Pending"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = dotColor
                )
            }
        }

        if (progress.currentFileLabel.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = palette.glassBorder)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = FormatUtils.bilingual("Current path", "वर्तमान फ़ाइल", hindi),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textMuted
                )
                Icon(
                    imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showAdvanced) "Collapse details" else "Expand details",
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = showAdvanced) {
                Text(
                    text = progress.currentFileLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = EditorialMonoFamily),
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.glassElevated)
                        .padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        GlassCTA(
            text = FormatUtils.bilingual("Stop scan", "स्कैन रोकें", hindi),
            icon = Icons.Rounded.Stop,
            isDanger = true,
            onClick = onStopAnalysis,
            testTagName = "stop_analysis_button"
        )
    }
}

/**
 * Clean circular storage ring for Storage Insights screen.
 */
data class RingSegment(
    val label: String,
    val bytes: Long,
    val color: Color
)

@Composable
fun StorageRingChart(
    usedBytes: Long,
    totalBytes: Long,
    usedPercent: Int,
    segments: List<RingSegment>,
    modifier: Modifier = Modifier,
    size: Dp = 176.dp
) {
    val palette = LocalGlassPalette.current
    val trackColor = palette.glassElevated

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Storage ring: $usedPercent percent used, ${FormatUtils.formatBytes(usedBytes)} of ${FormatUtils.formatBytes(totalBytes)}"
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            val totalSweep = (usedPercent / 100f).coerceIn(0.02f, 1f) * 360f
            val segmentSum = segments.sumOf { it.bytes }.coerceAtLeast(1L)

            if (segments.isEmpty() || segments.all { it.bytes == 0L }) {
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
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            } else {
                var currentAngle = -90f
                segments.filter { it.bytes > 0L }.forEach { seg ->
                    val segSweep = ((seg.bytes.toFloat() / segmentSum.toFloat()) * totalSweep)
                        .coerceAtLeast(4f)
                    drawArc(
                        color = seg.color,
                        startAngle = currentAngle,
                        sweepAngle = (segSweep - 2.5f).coerceAtLeast(2f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    currentAngle += segSweep
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$usedPercent%",
                style = MaterialTheme.typography.displayMedium,
                color = palette.textPrimary
            )
            Text(
                text = "${FormatUtils.formatBytes(usedBytes)} / ${FormatUtils.formatBytes(totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }
    }
}

/**
 * Navigation item definition for Bottom NavigationBar & Adaptive NavigationRail.
 */
data class BottomNavDestination(
    val route: String,
    val labelEn: String,
    val labelHi: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

/**
 * Adaptive Bottom Navigation:
 * - In Frosted Liquid Glass themes: Detached floating Liquid Glass capsule hovering above Android
 *   system gesture insets with multi-layer frost depth, directional specular rim, and a glossy
 *   elevated bevelled active pill lens.
 * - In Normal Emerald Light / Reduced Transparency: Crisp docked Material 3 NavigationBar.
 */
@Composable
fun GlassBottomBar(
    destinations: List<BottomNavDestination>,
    currentRoute: String,
    hindi: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency

    if (useGlass) {
        GlassLensNavDock(
            destinations = destinations,
            currentRoute = currentRoute,
            hindi = hindi,
            onSelect = onSelect,
            modifier = modifier
        )
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.glassBorder
            )
            NavigationBar(
                containerColor = palette.navBarSurface,
                tonalElevation = 0.dp
            ) {
                destinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val label = if (hindi) dest.labelHi else dest.labelEn
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelect(dest.route) },
                        modifier = Modifier.testTag("nav_${dest.route}"),
                        icon = {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = label
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = palette.onPrimaryContainer,
                            selectedTextColor = palette.primary,
                            indicatorColor = palette.primaryContainer,
                            unselectedIconColor = palette.textMuted,
                            unselectedTextColor = palette.textMuted
                        )
                    )
                }
            }
        }
    }
}
