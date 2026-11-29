package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanProgressState
import com.example.domain.model.ScanStage
import com.example.ui.theme.EditorialMonoFamily
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * OriginOS 7 Optical Frosted Glass surface treatment:
 * Clean White.copy(alpha = 0.06f) optical fill + 0.5.dp top-edge linear specular hairline
 * (White 22% -> 4%) with zero literal droplets and zero neon glare.
 */
fun Modifier.deepLiquidGlassSurface(
    shape: Shape,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    borderWidth: Dp = 0.5.dp
): Modifier {
    val fillColor = if (elevated) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.06f)
    val rimColors = if (accentBorder != null) {
        listOf(
            accentBorder.copy(alpha = 0.36f),
            Color.White.copy(alpha = 0.08f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.04f)
        )
    }
    return this
        .clip(shape)
        .background(fillColor)
        .drawBehind {
            // Subtle top-edge optical specular catch (0.5dp hairline)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.04f),
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.04f)
                    )
                ),
                start = Offset(size.width * 0.06f, 0.5.dp.toPx()),
                end = Offset(size.width * 0.94f, 0.5.dp.toPx()),
                strokeWidth = 0.5.dp.toPx()
            )
        }
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(colors = rimColors),
            shape = shape
        )
}

/**
 * OriginOS 7 Optical Canvas:
 * Base #0D1117 (Natural), #151B25 (Soft), or pure #000000 (AMOLED) with 1–2 muted slate-blue
 * ambient gradients (10–12% alpha) for subtle refraction behind frosted sheets without neon glare.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val isPureAmoled = palette.bgTop == Color.Black
    val useAmbientWash = palette.isLiquidGlass && !isPureAmoled && !config.effectiveReducedTransparency

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (useAmbientWash) {
                    Brush.verticalGradient(
                        colors = listOf(palette.bgTop, palette.bgBottom)
                    )
                } else {
                    Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgTop))
                }
            )
    ) {
        if (useAmbientWash) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Muted slate-blue upper ambient wash (12% max alpha — subtle optical depth, zero neon glare)
                val topCenter = Offset(size.width * 0.22f, size.height * 0.08f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF3B82F6).copy(alpha = 0.12f),
                            Color(0xFF1E3A5F).copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = topCenter,
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = topCenter
                )

                // Soft cool-slate lower ambient wash (10% alpha behind floating dock)
                val bottomCenter = Offset(size.width * 0.82f, size.height * 0.86f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF64748B).copy(alpha = 0.10f),
                            Color(0xFF334155).copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = bottomCenter,
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = bottomCenter
                )
            }
        }
        content()
    }
}

/**
 * Clean Native Material 3 Flat Card — or Deep Midnight Obsidian Liquid Glass smoked lens
 * with 360-degree specular edge reflections when Deep Liquid Glass theme is active.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    elevated: Boolean = false,
    accentBorder: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val effectiveRadius = if (useGlass) 22.dp else if (cornerRadius > 16.dp) 16.dp else cornerRadius
    val shape = RoundedCornerShape(effectiveRadius)

    val cardModifier = if (useGlass) {
        modifier.deepLiquidGlassSurface(
            shape = shape,
            elevated = elevated,
            accentBorder = accentBorder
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
        cornerRadius = 16.dp,
        elevated = false,
        accentBorder = null,
        onClick = onClick,
        contentPadding = 18.dp,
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
 * Clean native icon slot — plain crisp vector icon without heavy tinted squircle boxes.
 */
@Composable
fun Glass3DIcon(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerSize: Dp = 32.dp,
    iconSize: Dp = 24.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(containerSize)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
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
 * Calm solid sky-blue primary CTA pill — 50dp height, high-contrast label, zero neon glow.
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
    val shape = RoundedCornerShape(16.dp)
    val bgColor = when {
        !enabled -> palette.glassElevated
        isDanger -> palette.danger
        else -> palette.primary
    }
    val textColor = when {
        !enabled -> palette.textMuted
        isDanger -> Color.White
        else -> palette.onPrimaryButton
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag(testTagName)
            .clip(shape)
            .background(bgColor)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(color = textColor),
                onClick = onClick
            )
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Clean Native Material 3 48dp IconButton (zero square border clutter).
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
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = if (palette.isDark) 0.16f else 0.10f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = customLabel ?: defaultLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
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
                style = MaterialTheme.typography.headlineLarge,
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
 * - In Deep Liquid Glass mode: Floating curved liquid glass capsule pill hovering cleanly
 *   above Android system gesture insets with 360-degree specular rim and luminous active pill lens.
 * - In all other themes / Reduced Transparency: Crisp docked Material 3 NavigationBar.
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
        val capsuleShape = RoundedCornerShape(32.dp)
        val activePillShape = RoundedCornerShape(26.dp)

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(capsuleShape)
                    .background(palette.navBarSurface)
                    .drawBehind {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.04f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.04f)
                                )
                            ),
                            start = Offset(size.width * 0.10f, 0.5.dp.toPx()),
                            end = Offset(size.width * 0.90f, 0.5.dp.toPx()),
                            strokeWidth = 0.5.dp.toPx()
                        )
                    }
                    .border(
                        width = 0.5.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.05f)
                            )
                        ),
                        shape = capsuleShape
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                destinations.forEach { dest ->
                    val isSelected = currentRoute == dest.route
                    val label = if (hindi) dest.labelHi else dest.labelEn
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .minimumInteractiveComponentSize()
                            .clip(activePillShape)
                            .then(
                                if (isSelected) {
                                    Modifier.background(Color.White.copy(alpha = 0.14f))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(
                                    color = Color.White,
                                    bounded = true
                                ),
                                role = Role.Tab,
                                onClick = { onSelect(dest.route) }
                            )
                            .testTag("nav_${dest.route}")
                            .semantics {
                                selected = isSelected
                                contentDescription = label
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = dest.unselectedIcon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else palette.textMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else palette.textMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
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
