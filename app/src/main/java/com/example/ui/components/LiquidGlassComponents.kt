package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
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
 * Clean solid Material 3 canvas background — or calm luminous ambient backdrop in Android 17 Liquid Glass mode.
 */
@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlassBackdrop = palette.isLiquidGlass && !config.effectiveReducedTransparency

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (useGlassBackdrop) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = listOf(palette.bgTop, palette.bgBottom)
                        )
                    )
                } else {
                    Modifier.background(palette.bgTop)
                }
            )
    ) {
        if (useGlassBackdrop) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Soft luminous atmospheric light blooms behind frosted glass cards
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF93C5FD).copy(alpha = 0.34f),
                            Color(0xFF93C5FD).copy(alpha = 0.0f)
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.16f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6EE7B7).copy(alpha = 0.28f),
                            Color(0xFF6EE7B7).copy(alpha = 0.0f)
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.30f),
                        radius = size.width * 0.68f
                    ),
                    radius = size.width * 0.68f,
                    center = Offset(size.width * 0.88f, size.height * 0.30f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFC4B5FD).copy(alpha = 0.22f),
                            Color(0xFFC4B5FD).copy(alpha = 0.0f)
                        ),
                        center = Offset(size.width * 0.42f, size.height * 0.84f),
                        radius = size.width * 0.78f
                    ),
                    radius = size.width * 0.78f,
                    center = Offset(size.width * 0.42f, size.height * 0.84f)
                )
            }
        }
        content()
    }
}

/**
 * Clean Native Material 3 Flat Card — or Android 17 Liquid Glass translucent frosted surface
 * with soft top-edge light reflection when Liquid Glass theme is active.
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
    val effectiveRadius = if (useGlass) 18.dp else if (cornerRadius > 16.dp) 16.dp else cornerRadius
    val shape = RoundedCornerShape(effectiveRadius)

    val cardModifier = if (useGlass) {
        val frostBrush = Brush.verticalGradient(
            colors = if (elevated) {
                listOf(Color.White.copy(alpha = 0.72f), Color(0xFFEAF2FA).copy(alpha = 0.60f))
            } else {
                listOf(Color.White.copy(alpha = 0.84f), Color.White.copy(alpha = 0.64f))
            }
        )
        val specularBorderBrush = if (accentBorder != null) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    accentBorder.copy(alpha = 0.50f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color(0xFFCBDCEB).copy(alpha = 0.55f)
                )
            )
        }
        modifier
            .clip(shape)
            .background(frostBrush)
            .border(width = 1.dp, brush = specularBorderBrush, shape = shape)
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
 * Primary Solid Material 3 Action Button — 50dp height, 12dp corners, solid brand blue or danger red.
 */
@Composable
fun GlassCTA(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = Icons.Rounded.AutoAwesome,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    testTagName: String = "glass_cta"
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency && enabled && !isDanger
    val shape = RoundedCornerShape(14.dp)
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
            .height(52.dp)
            .testTag(testTagName)
            .clip(shape)
            .then(
                if (useGlass) {
                    Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.primary, palette.primaryEnd)
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f),
                                    Color.White.copy(alpha = 0.12f)
                                )
                            ),
                            shape = shape
                        )
                } else {
                    Modifier.background(bgColor)
                }
            )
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
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = textColor,
                maxLines = 1,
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
 * Official Material 3 NavigationBar — clean top hairline, pill indicator behind ONLY the icon,
 * crisp label below, and proper navigation bar inset handling.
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
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = if (useGlass) Color.White.copy(alpha = 0.90f) else palette.glassBorder
        )
        NavigationBar(
            containerColor = if (useGlass) Color(0xD8FFFFFF) else palette.navBarSurface,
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
