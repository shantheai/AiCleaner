package com.example.ui.liquidglass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay

/**
 * Verb: HOLD — Focused frosted glass widget card matching liquidglass.onemorethink.dev/docs/card.
 * Default tint 0.62 (dark) / 0.85 (light), blur 3dp, curved refracting bezel rim.
 * Per llms.txt: use for focused content widgets over aurora/color/motion, never as a bland
 * layout wrapper around flat walls of text.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    material: GlassMaterial = GlassMaterial.CLEAR,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    accentRimColor: Color? = null,
    optics: GlassOptics? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_press"
    )
    val scale = if (onClick != null && !config.effectiveReducedMotion) 1f + 0.015f * pressProgress else 1f
    val resolvedOptics = optics ?: GlassOptics.forCard(isDark = palette.isDark, material = material)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassLens(
                shape = shape,
                cornerRadiusDp = cornerRadius,
                optics = resolvedOptics,
                tintColor = tintColor,
                accentRimColor = accentRimColor,
                pressProgress = pressProgress,
                elevation = if (isPressed) 16.dp else 12.dp
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = palette.primary),
                        role = Role.Button,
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
 * Verb: PRESS — Clear or tinted glass pill that physically swells under touch with
 * dynamic bezel specular glare and optional inline pending indicator.
 */
@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    material: GlassMaterial = GlassMaterial.CLEAR,
    tintColor: Color? = null,
    contentColor: Color? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isPending: Boolean = false,
    height: Dp = 52.dp,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isPending) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.56f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_button_press"
    )
    // Authentic Liquid Glass Press: swells slightly outward under finger press
    val scale = if (!config.effectiveReducedMotion) 1f + 0.036f * pressProgress else 1f
    val shape = RoundedCornerShape(100.dp)
    val resolvedTint = when {
        !enabled -> palette.glassElevated.copy(alpha = 0.55f)
        material == GlassMaterial.TINTED -> tintColor ?: palette.primaryContainer
        else -> tintColor
    }
    val resolvedContentColor = when {
        !enabled -> palette.textMuted
        contentColor != null -> contentColor
        material == GlassMaterial.TINTED -> palette.onPrimaryButton
        else -> palette.textPrimary
    }
    val optics = remember(palette.isDark, material) {
        GlassOptics.forLens(isDark = palette.isDark, material = material)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = height.coerceAtLeast(48.dp))
            .height(height.coerceAtLeast(48.dp))
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassLens(
                shape = shape,
                cornerRadiusDp = height / 2,
                optics = optics,
                tintColor = resolvedTint,
                accentRimColor = if (material == GlassMaterial.TINTED) {
                    if (tintColor == null || tintColor == palette.primaryContainer) palette.ctaBorder else resolvedTint
                } else null,
                pressProgress = pressProgress,
                elevation = if (isPressed) 16.dp else 10.dp
            )
            .clickable(
                enabled = enabled && !isPending,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = resolvedContentColor),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isPending) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = resolvedContentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedContentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = resolvedContentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * State machine for [GlassActionButton] matching liquidglass.onemorethink.dev/docs/action-button:
 * - [IDLE]: Main pill + separate circular arrow glass droplet floating beside it.
 * - [PENDING]: Droplet melts via gooey metaball bridge into one unified pill; spinner replaces arrow.
 * - [SUCCESS]: Stays merged; shows self-drawing checkmark (✓) + transient center light-up swell.
 * - [ERROR]: Droplet splits back off and errorLabel displays until next press.
 */
enum class GlassActionState {
    IDLE,
    PENDING,
    SUCCESS,
    ERROR
}

/**
 * Verb: MERGE — Signature async action button (e.g. Deploy → Deploying… → Deployed ✓,
 * Smart Scan → Scanning… → Scanned ✓) where the arrow floats apart as a separate glass
 * droplet, stretches through a gooey metaball liquid bridge on press, melts into a single
 * body of glass, lights up from its center on success with a self-drawing checkmark, and
 * splits back off on error or optional [resetAfterMs].
 */
@Composable
fun GlassActionButton(
    label: String,
    state: GlassActionState,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    pendingLabel: String = "Working…",
    successLabel: String = "Done",
    errorLabel: String = "Try again",
    material: GlassMaterial = GlassMaterial.TINTED,
    tintColor: Color? = null,
    contentColor: Color? = null,
    idleIcon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    errorIcon: ImageVector = Icons.Rounded.Refresh,
    enabled: Boolean = true,
    resetAfterMs: Long? = null,
    onReset: (() -> Unit)? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isMerged = state == GlassActionState.PENDING || state == GlassActionState.SUCCESS
    val mergeProgress by animateFloatAsState(
        targetValue = if (isMerged) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.68f,
            stiffness = 260f
        ),
        label = "action_droplet_merge"
    )
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled && state != GlassActionState.PENDING) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "action_press"
    )

    // Self-drawing checkmark stroke progress + center light-up pulse on SUCCESS
    val checkDraw = remember { Animatable(0f) }
    val successFlash = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == GlassActionState.SUCCESS) {
            if (config.effectiveReducedMotion) {
                checkDraw.snapTo(1f)
                successFlash.snapTo(0f)
            } else {
                checkDraw.snapTo(0f)
                successFlash.snapTo(1f)
                checkDraw.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                successFlash.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            }
            if (resetAfterMs != null && resetAfterMs > 0L && onReset != null) {
                delay(resetAfterMs)
                onReset()
            }
        } else {
            checkDraw.snapTo(0f)
            successFlash.snapTo(0f)
        }
    }

    val baseTint = when (state) {
        GlassActionState.ERROR -> palette.danger
        GlassActionState.SUCCESS -> palette.success
        else -> tintColor ?: if (material == GlassMaterial.TINTED) Color(0xFF141B26) else palette.glassSurface
    }
    val resolvedContentColor = when {
        contentColor != null && state != GlassActionState.ERROR && state != GlassActionState.SUCCESS -> contentColor
        state == GlassActionState.ERROR -> Color.White
        state == GlassActionState.SUCCESS -> Color(0xFF042016)
        material == GlassMaterial.TINTED && tintColor == null -> Color.White
        material == GlassMaterial.TINTED -> palette.onPrimaryButton
        else -> palette.textPrimary
    }
    val optics = remember(palette.isDark, material) {
        GlassOptics.forLens(isDark = palette.isDark, material = material)
    }

    val pillHeight = 54.dp
    val dropletSize = 54.dp
    val dropletGap by animateDpAsState(
        targetValue = if (isMerged) 0.dp else 10.dp,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.68f,
            stiffness = 260f
        ),
        label = "action_droplet_gap"
    )
    val swellScale = if (!config.effectiveReducedMotion) {
        1f + pressProgress * 0.032f + successFlash.value * 0.042f
    } else {
        1f
    }
    val bridgeStrength = LiquidGlassOpticsMath.metaballBridgeStrength(mergeProgress)
    val displayLabel = when (state) {
        GlassActionState.IDLE -> label
        GlassActionState.PENDING -> pendingLabel
        GlassActionState.SUCCESS -> successLabel
        GlassActionState.ERROR -> errorLabel
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = pillHeight)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .graphicsLayer {
                scaleX = swellScale
                scaleY = swellScale
            }
            .semantics(mergeDescendants = true) {
                contentDescription = displayLabel
            }
            .clickable(
                enabled = enabled && state != GlassActionState.PENDING,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onAction()
                }
            )
    ) {
        // Gooey metaball liquid bridge connecting main pill and circular droplet mid-merge
        if (bridgeStrength > 0.02f) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(pillHeight)
            ) {
                val dropletDiameterPx = dropletSize.toPx()
                val gapPx = dropletGap.toPx()
                val pillRight = (size.width - dropletDiameterPx - gapPx).coerceAtLeast(size.width * 0.5f)
                val dropletLeft = size.width - dropletDiameterPx
                val midX = (pillRight + dropletLeft) * 0.5f
                val halfH = size.height * 0.5f
                val neckHalfH = halfH * (0.34f + 0.58f * bridgeStrength)

                val bridgePath = Path().apply {
                    moveTo(pillRight - halfH * 0.35f, 0f)
                    quadraticTo(midX, halfH - neckHalfH, dropletLeft + halfH * 0.35f, 0f)
                    lineTo(dropletLeft + halfH * 0.35f, size.height)
                    quadraticTo(midX, halfH + neckHalfH, pillRight - halfH * 0.35f, size.height)
                    close()
                }
                drawPath(
                    path = bridgePath,
                    color = baseTint.copy(alpha = 0.86f * bridgeStrength)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                        dampingRatio = 0.72f,
                        stiffness = 280f
                    )
                )
        ) {
            // Main pill body (expands to absorb droplet when merged)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(pillHeight)
                    .liquidGlassLens(
                        shape = RoundedCornerShape(100.dp),
                        cornerRadiusDp = 27.dp,
                        optics = optics,
                        tintColor = baseTint,
                        accentRimColor = when (state) {
                            GlassActionState.SUCCESS -> palette.success
                            GlassActionState.ERROR -> palette.danger
                            else -> palette.primary
                        },
                        pressProgress = (pressProgress + successFlash.value * 0.85f).coerceIn(0f, 1f),
                        elevation = if (isPressed || successFlash.value > 0.1f) 16.dp else 11.dp
                    )
                    .padding(horizontal = 20.dp)
            ) {
                // Transient center light-up radial bloom on SUCCESS
                if (successFlash.value > 0.02f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.55f * successFlash.value),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.width * 0.65f
                            ),
                            radius = size.width * 0.65f,
                            center = center
                        )
                    }
                }

                AnimatedContent(
                    targetState = state to displayLabel,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    },
                    label = "action_label_morph"
                ) { (targetState, textLabel) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        when (targetState) {
                            GlassActionState.PENDING -> {
                                CircularProgressIndicator(
                                    strokeWidth = 2.2.dp,
                                    color = resolvedContentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            GlassActionState.SUCCESS -> {
                                SelfDrawingCheckmark(
                                    progress = checkDraw.value,
                                    color = resolvedContentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            else -> Unit
                        }
                        Text(
                            text = textLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = resolvedContentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Floating separate circular arrow droplet (melts into body on merge, splits back on idle/error)
            if (mergeProgress < 0.96f) {
                val dropletFraction = (1f - mergeProgress).coerceIn(0f, 1f)
                Spacer(modifier = Modifier.width(dropletGap))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(dropletSize * (0.45f + 0.55f * dropletFraction))
                        .graphicsLayer {
                            alpha = dropletFraction
                            scaleX = 0.72f + 0.28f * dropletFraction
                            scaleY = 0.72f + 0.28f * dropletFraction
                        }
                        .liquidGlassLens(
                            shape = CircleShape,
                            cornerRadiusDp = 27.dp,
                            optics = optics,
                            tintColor = baseTint,
                            accentRimColor = if (state == GlassActionState.ERROR) palette.danger else palette.primary,
                            pressProgress = pressProgress,
                            elevation = 10.dp
                        )
                ) {
                    Icon(
                        imageVector = if (state == GlassActionState.ERROR) errorIcon else idleIcon,
                        contentDescription = null,
                        tint = resolvedContentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Self-drawing animated vector checkmark (✓) used by [GlassActionButton],
 * [GlassSlideToConfirm], and [GlassCheckbox].
 */
@Composable
internal fun SelfDrawingCheckmark(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.4.dp
) {
    Canvas(modifier = modifier) {
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0.01f) return@Canvas
        val w = size.width
        val h = size.height
        val start = Offset(w * 0.16f, h * 0.53f)
        val mid = Offset(w * 0.41f, h * 0.78f)
        val end = Offset(w * 0.86f, h * 0.24f)

        val path = Path().apply {
            moveTo(start.x, start.y)
            if (p <= 0.42f) {
                val t = p / 0.42f
                lineTo(start.x + (mid.x - start.x) * t, start.y + (mid.y - start.y) * t)
            } else {
                lineTo(mid.x, mid.y)
                val t = (p - 0.42f) / 0.58f
                lineTo(mid.x + (end.x - mid.x) * t, mid.y + (end.y - mid.y) * t)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Verb: SHARE — Unified single-slab container grouping related actions inside ONE continuous
 * body of glass (strictly never nesting separate glass lenses inside). Touching any item
 * swells the entire shared slab uniformly; icon items support [reveal] text slide-in.
 */
@Immutable
data class GlassGroupAction(
    val id: String,
    val icon: ImageVector? = null,
    val label: String = "",
    val reveal: String? = null,
    val selected: Boolean = false,
    val tint: Color? = null,
    val enabled: Boolean = true,
    val testTagName: String? = null,
    val onClick: () -> Unit
)

@Composable
fun GlassButtonGroup(
    items: List<GlassGroupAction>,
    modifier: Modifier = Modifier,
    material: GlassMaterial = GlassMaterial.CLEAR,
    tintColor: Color? = null,
    showSeparators: Boolean = true
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    var anyPressed by remember { mutableStateOf(false) }

    val slabPress by animateFloatAsState(
        targetValue = if (anyPressed) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_group_swell"
    )
    val slabScale = if (!config.effectiveReducedMotion) 1f + 0.025f * slabPress else 1f
    val shape = RoundedCornerShape(100.dp)
    val optics = remember(palette.isDark, material) {
        GlassOptics.forLens(isDark = palette.isDark, material = material)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer {
                scaleX = slabScale
                scaleY = slabScale
            }
            .liquidGlassLens(
                shape = shape,
                cornerRadiusDp = 24.dp,
                optics = optics,
                tintColor = tintColor,
                pressProgress = slabPress,
                elevation = if (anyPressed) 14.dp else 9.dp
            )
            .animateContentSize(
                animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                    dampingRatio = 0.72f,
                    stiffness = 320f
                )
            )
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        items.forEachIndexed { index, item ->
            val itemInteraction = remember(item.id) { MutableInteractionSource() }
            val pressed by itemInteraction.collectIsPressedAsState()
            LaunchedEffect(pressed) {
                if (pressed) anyPressed = true else anyPressed = false
            }

            val showReveal = !item.reveal.isNullOrBlank() && (item.selected || pressed)
            val foreground = when {
                !item.enabled -> palette.textMuted.copy(alpha = 0.45f)
                item.tint != null -> item.tint
                item.selected -> palette.primary
                else -> palette.textPrimary
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 44.dp, minHeight = 42.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(
                        if (item.selected) palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
                        else Color.Transparent
                    )
                    .clickable(
                        enabled = item.enabled,
                        interactionSource = itemInteraction,
                        indication = androidx.compose.material3.ripple(color = foreground),
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            item.onClick()
                        }
                    )
                    .then(if (item.testTagName != null) Modifier.testTag(item.testTagName) else Modifier)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (item.icon != null) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.reveal ?: item.label.ifBlank { item.id },
                        tint = foreground,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (item.label.isNotBlank()) {
                    if (item.icon != null) Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = foreground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (!item.reveal.isNullOrBlank()) {
                    AnimatedVisibility(
                        visible = showReveal,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.reveal,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = foreground,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            if (showSeparators && index < items.lastIndex) {
                GlassButtonGroupSeparator()
            }
        }
    }
}

@Composable
fun GlassButtonGroupSeparator(modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = modifier
            .width(0.85.dp)
            .height(22.dp)
            .background(
                if (palette.isDark) Color.White.copy(alpha = 0.20f) else palette.glassBorder
            )
    )
}

/**
 * Verb: FLOW — Compact 1-word status pill whose text flows cleanly through the glass lens.
 * Clear badges (tint <= 0.60) mirror adjacent backdrop colors on the rim; optional subtle
 * flow drift automatically pauses when [GlassConfig.effectiveReducedMotion] is enabled.
 */
@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    material: GlassMaterial = GlassMaterial.CLEAR,
    accentColor: Color? = null,
    icon: ImageVector? = null,
    flowMarquee: Boolean = false,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val resolvedAccent = accentColor ?: palette.primary
    val optics = remember(palette.isDark, material) {
        GlassOptics.forBadge(isDark = palette.isDark, material = material)
    }
    val tint = if (material == GlassMaterial.TINTED) {
        resolvedAccent.copy(alpha = if (palette.isDark) 0.34f else 0.16f)
    } else {
        null
    }
    val textColor = if (material == GlassMaterial.TINTED) resolvedAccent else palette.textPrimary

    val flowOffsetDp = if (flowMarquee && !config.effectiveReducedMotion) {
        val transition = rememberInfiniteTransition(label = "glass_badge_flow")
        val drift by transition.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "badge_flow_x"
        )
        drift.dp
    } else {
        0.dp
    }

    val shape = RoundedCornerShape(100.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .liquidGlassLens(
                shape = shape,
                cornerRadiusDp = 16.dp,
                optics = optics,
                tintColor = tint,
                accentRimColor = resolvedAccent,
                elevation = 5.dp
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = resolvedAccent,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.offset(x = flowOffsetDp)
        )
    }
}

/**
 * Interactive Liquid Glass selection/filter pill replacing Material 3 FilterChip & AssistChip
 * system-wide with refracting clear/tinted glass optics, spring press swell, and >=48dp touch target.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color? = null,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.58f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_chip_press"
    )
    val scale = if (!config.effectiveReducedMotion) 1f + 0.03f * pressProgress else 1f
    val activeAccent = accentColor ?: palette.primary
    val material = if (selected) GlassMaterial.TINTED else GlassMaterial.CLEAR
    val optics = remember(palette.isDark, material) {
        GlassOptics.forBadge(isDark = palette.isDark, material = material)
    }
    val tint = if (selected) {
        activeAccent.copy(alpha = if (palette.isDark) 0.34f else 0.18f)
    } else {
        null
    }
    val fg = when {
        !enabled -> palette.textMuted.copy(alpha = 0.45f)
        selected -> if (palette.isDark) Color.White else activeAccent
        else -> palette.textPrimary
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlassLens(
                shape = RoundedCornerShape(100.dp),
                cornerRadiusDp = 20.dp,
                optics = optics,
                tintColor = tint,
                accentRimColor = if (selected) activeAccent else null,
                pressProgress = pressProgress,
                elevation = if (selected) 9.dp else 5.dp
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = activeAccent),
                role = Role.Checkbox,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) activeAccent else palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                ),
                color = fg,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

