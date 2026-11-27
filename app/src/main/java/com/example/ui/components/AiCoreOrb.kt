package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiCoreState
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Compact 120dp Editorial Orbital Status Indicator:
 * - Subtle outer hairline ring + crisp inner accent ring
 * - Animates ONLY while work is actively running (and respects Reduced Motion)
 * - Clean center indicator dot or checkmark when COMPLETE
 */
@Composable
fun AICore(
    state: AiCoreState,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isBusy = state == AiCoreState.SCANNING ||
        state == AiCoreState.ANALYSING ||
        state == AiCoreState.CLEANING

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && !config.effectiveReducedMotion) 0.96f else 1f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "orbital_press_scale"
    )

    val innerRingColor by animateColorAsState(
        targetValue = when (state) {
            AiCoreState.COMPLETE -> palette.success
            AiCoreState.WARNING -> palette.warning
            AiCoreState.ERROR -> palette.danger
            else -> palette.primary
        },
        animationSpec = tween(200),
        label = "orbital_inner_color"
    )

    val outerRingColor by animateColorAsState(
        targetValue = when (state) {
            AiCoreState.COMPLETE -> palette.success.copy(alpha = 0.45f)
            AiCoreState.WARNING -> palette.warning.copy(alpha = 0.45f)
            AiCoreState.ERROR -> palette.danger.copy(alpha = 0.45f)
            else -> palette.secondary.copy(alpha = 0.50f)
        },
        animationSpec = tween(200),
        label = "orbital_outer_color"
    )

    val orbitAngle = if (isBusy && !config.effectiveReducedMotion) {
        val infinite = rememberInfiniteTransition(label = "editorial_orbital_motion")
        val animated by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (state == AiCoreState.CLEANING) 2200 else 3000,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbital_sweep_angle"
        )
        animated
    } else {
        -90f
    }

    val coreStateDesc = "AI Cleaner status: ${state.name.lowercase()}"

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("ai_core_orb")
            .semantics { contentDescription = coreStateDesc }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.material3.ripple(color = palette.primary),
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val maxRadius = minOf(w, h) / 2f

            val outerRadius = maxRadius * 0.90f
            val innerRadius = maxRadius * 0.68f
            val centerDotRadius = maxRadius * 0.14f

            // Clean tonal inner disk (no bloom wash)
            drawCircle(
                color = palette.glassElevated,
                radius = innerRadius * 0.94f,
                center = center
            )

            // Outer subtle ring
            drawCircle(
                color = palette.glassBorder,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Inner status ring
            drawCircle(
                color = if (isBusy) innerRingColor.copy(alpha = 0.28f) else innerRingColor.copy(alpha = 0.85f),
                radius = innerRadius,
                center = center,
                style = Stroke(width = 2.4.dp.toPx())
            )

            // Active-only sweep arc
            if (isBusy && !config.effectiveReducedMotion) {
                rotate(degrees = orbitAngle, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                outerRingColor,
                                innerRingColor,
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                val rad = Math.toRadians(orbitAngle.toDouble())
                drawCircle(
                    color = innerRingColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(
                        center.x + (cos(rad) * outerRadius).toFloat(),
                        center.y + (sin(rad) * outerRadius).toFloat()
                    )
                )
            }

            if (state == AiCoreState.COMPLETE) {
                val checkSize = maxRadius * 0.24f
                val checkPath = Path().apply {
                    moveTo(center.x - checkSize * 0.65f, center.y + checkSize * 0.05f)
                    lineTo(center.x - checkSize * 0.12f, center.y + checkSize * 0.58f)
                    lineTo(center.x + checkSize * 0.72f, center.y - checkSize * 0.45f)
                }
                drawPath(
                    path = checkPath,
                    color = innerRingColor,
                    style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawCircle(
                    color = innerRingColor.copy(alpha = 0.18f),
                    radius = centerDotRadius * 1.6f,
                    center = center
                )
                drawCircle(
                    color = innerRingColor,
                    radius = centerDotRadius,
                    center = center
                )
            }
        }
    }
}
