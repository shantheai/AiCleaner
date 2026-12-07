package com.example.ui.liquidglass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.components.BottomNavDestination
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Verb: TRAVEL — Segmented control for 2–5 short options whose selection glides smoothly as
 * a single physical optical [GlassLens] pill driven by spring physics.
 */
@Composable
fun GlassTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fullWidth: Boolean = true,
    height: Dp = 46.dp,
    testTags: List<String> = emptyList()
) {
    if (options.isEmpty()) return
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val trackShape = RoundedCornerShape(100.dp)
    val trackOptics = remember(palette.isDark) {
        GlassOptics.forCard(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
            tint = if (palette.isDark) 0.50f else 0.78f,
            rimIntensity = 0.68f
        )
    }
    val lensOptics = remember(palette.isDark) {
        GlassOptics.forLens(isDark = palette.isDark, material = GlassMaterial.CLEAR)
    }

    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = 340f
        ),
        label = "glass_tabs_lens_travel"
    )

    val containerMod = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .height(height)
        .liquidGlassLens(
            shape = trackShape,
            cornerRadiusDp = height / 2,
            optics = trackOptics,
            elevation = 8.dp
        )
        .padding(4.dp)

    BoxWithConstraints(modifier = containerMod) {
        val count = options.size.coerceAtLeast(1)
        val slotWidth = maxWidth / count
        val lensOffsetX = slotWidth * animatedIndex

        // Traveling physical GlassLens indicator
        GlassLens(
            optics = lensOptics,
            modifier = Modifier
                .offset(x = lensOffsetX)
                .width(slotWidth)
                .fillMaxHeight()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == safeIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(
                            enabled = enabled,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(idx)
                            }
                        )
                        .testTag(testTags.getOrElse(idx) { "seg_$idx" })
                        .semantics {
                            selected = isSelected
                            contentDescription = label
                        }
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = (if (height >= 42.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium).copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = when {
                            !enabled -> palette.textMuted.copy(alpha = 0.45f)
                            isSelected -> palette.textPrimary
                            else -> palette.textMuted
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Reusable physical optical lens capsule shared by [GlassTabs], [GlassLensNavDock],
 * and [GlassLensNavRail].
 */
@Composable
fun GlassLens(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    optics: GlassOptics? = null,
    accentRimColor: Color? = null
) {
    val palette = LocalGlassPalette.current
    val resolvedOptics = optics ?: GlassOptics.forLens(isDark = palette.isDark, material = GlassMaterial.CLEAR)
    val shape = RoundedCornerShape(cornerRadius)
    val lensTint = if (palette.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.94f)
    }
    Box(
        modifier = modifier
            .liquidGlassLens(
                shape = shape,
                cornerRadiusDp = cornerRadius,
                optics = resolvedOptics,
                tintColor = lensTint,
                accentRimColor = accentRimColor ?: Color.White.copy(alpha = if (palette.isDark) 0.65f else 0.85f),
                pressProgress = 0.42f,
                elevation = 10.dp
            )
            .border(
                width = 1.25.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        if (palette.isDark) Color(0x888CD2FF) else Color.White,
                        Color.White.copy(alpha = if (palette.isDark) 0.72f else 0.92f),
                        if (palette.isDark) Color(0x78FFC88C) else Color.White
                    )
                ),
                shape = shape
            )
    )
}

/**
 * Floating detached Bottom Navigation Dock with a single traveling optical [GlassLens]
 * gliding across destinations with spring physics.
 */
@Composable
fun GlassLensNavDock(
    destinations: List<BottomNavDestination>,
    currentRoute: String,
    hindi: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val selectedIdx = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIdx.toFloat(),
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.70f,
            stiffness = 320f
        ),
        label = "nav_dock_lens_travel"
    )
    val capsuleShape = RoundedCornerShape(34.dp)
    val dockOptics = remember(palette.isDark) {
        GlassOptics.forCard(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
            tint = if (palette.isDark) 0.74f else 0.88f,
            blurDp = 8.dp,
            rimIntensity = 0.92f
        )
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.bgTop.copy(alpha = 0.78f),
                        palette.bgTop.copy(alpha = 0.96f)
                    )
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .liquidGlassLens(
                    shape = capsuleShape,
                    cornerRadiusDp = 32.dp,
                    optics = dockOptics,
                    tintColor = palette.navBarSurface,
                    elevation = 20.dp
                )
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            val count = destinations.size.coerceAtLeast(1)
            val slotWidth = maxWidth / count

            // Signature raised glass-lens-droplet pill matching HTML (-my-1 scale-105)
            GlassLens(
                cornerRadius = 28.dp,
                modifier = Modifier
                    .offset(x = slotWidth * animatedIndex)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1.03f
                        scaleY = 1.08f
                    }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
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
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(dest.route)
                                }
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
                                imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = if (isSelected) palette.textPrimary else palette.textMuted,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isSelected) palette.textPrimary else palette.textMuted,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Adaptive Tablet/Foldable side Navigation Rail with a vertical traveling [GlassLens].
 */
@Composable
fun GlassLensNavRail(
    destinations: List<BottomNavDestination>,
    currentRoute: String,
    hindi: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val selectedIdx = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val itemHeight = 64.dp
    val animatedOffsetY by animateDpAsState(
        targetValue = itemHeight * selectedIdx,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = 320f
        ),
        label = "nav_rail_lens_travel"
    )
    val railShape = RoundedCornerShape(30.dp)
    val railOptics = remember(palette.isDark) {
        GlassOptics.forCard(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
            tint = if (palette.isDark) 0.74f else 0.88f,
            blurDp = 8.dp
        )
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(82.dp)
            .liquidGlassLens(
                shape = railShape,
                cornerRadiusDp = 30.dp,
                optics = railOptics,
                tintColor = palette.navBarSurface,
                elevation = 16.dp
            )
            .padding(horizontal = 6.dp, vertical = 14.dp)
    ) {
        GlassLens(
            cornerRadius = 22.dp,
            modifier = Modifier
                .offset(y = animatedOffsetY)
                .fillMaxWidth()
                .height(itemHeight)
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            destinations.forEach { dest ->
                val isSelected = currentRoute == dest.route
                val label = if (hindi) dest.labelHi else dest.labelEn
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(dest.route)
                            }
                        )
                        .testTag("nav_${dest.route}")
                        .semantics {
                            selected = isSelected
                            contentDescription = label
                        }
                ) {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = null,
                        tint = if (isSelected) palette.primary else palette.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) palette.textPrimary else palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

enum class GlassSlideState {
    IDLE,
    PENDING,
    SUCCESS,
    ERROR
}

/**
 * Verb: DRAG — Signature Slide-to-Confirm glass track modeled directly on
 * liquidglass.onemorethink.dev/docs/slide-to-confirm:
 * - Idle: Frosted white thumb + shimmer sweep across dim label + periodic thumb nudge (respects reducedMotion).
 * - Drag: Thumb shifts to clear refracting glass bending the trailing fill & label underneath,
 *   connected via a thinning liquid bridge while track & fill subtly swell.
 * - Release < threshold (0.90f): springs back; reaching 1.0f confirms immediately without release.
 * - Pending: track compresses horizontally around the thumb with spinner + [pendingLabel].
 * - Success / Error: adopts fill color + self-drawing checkmark (✓) or springs back with [errorLabel].
 * - Accessibility: exposes a TalkBack custom confirmation action so non-drag users can confirm cleanly.
 */
@Composable
fun GlassSlideToConfirm(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    state: GlassSlideState = GlassSlideState.IDLE,
    pendingLabel: String = "Working…",
    successLabel: String = "Confirmed",
    errorLabel: String = "Could not complete",
    fillColor: Color? = null,
    threshold: Float = LiquidGlassOpticsMath.DEFAULT_SLIDE_THRESHOLD,
    shimmer: Boolean = true,
    hint: Boolean = true,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val activeFill = fillColor ?: palette.primary
    val dragProgress = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var confirmedInGesture by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        when (state) {
            GlassSlideState.IDLE -> {
                confirmedInGesture = false
                dragProgress.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 280f))
            }
            GlassSlideState.ERROR -> {
                confirmedInGesture = false
                dragProgress.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 320f))
            }
            GlassSlideState.PENDING, GlassSlideState.SUCCESS -> {
                dragProgress.snapTo(1f)
            }
        }
    }

    // Periodic idle thumb nudge hint (disabled automatically under reducedMotion)
    val hintOffsetDp = remember { Animatable(0f) }
    LaunchedEffect(state, hint, isDragging, config.effectiveReducedMotion) {
        if (state == GlassSlideState.IDLE && hint && !isDragging && !config.effectiveReducedMotion) {
            while (true) {
                delay(2800)
                if (!isDragging && state == GlassSlideState.IDLE) {
                    hintOffsetDp.animateTo(7f, tween(220, easing = FastOutSlowInEasing))
                    hintOffsetDp.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 320f))
                }
            }
        } else {
            hintOffsetDp.snapTo(0f)
        }
    }

    // Shimmer band across dim instruction text
    val shimmerFraction = if (shimmer && state == GlassSlideState.IDLE && !config.effectiveReducedMotion) {
        val inf = rememberInfiniteTransition(label = "slide_shimmer")
        val f by inf.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "slide_shimmer_pos"
        )
        f
    } else {
        0.5f
    }

    // Self-drawing checkmark on SUCCESS
    val checkDraw = remember { Animatable(0f) }
    LaunchedEffect(state) {
        if (state == GlassSlideState.SUCCESS) {
            if (config.effectiveReducedMotion) checkDraw.snapTo(1f)
            else {
                checkDraw.snapTo(0f)
                checkDraw.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            }
        } else {
            checkDraw.snapTo(0f)
        }
    }

    // Track horizontal compression into compact ring/pill during PENDING
    val widthFraction by animateFloatAsState(
        targetValue = if (state == GlassSlideState.PENDING) 0.56f else 1f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.72f,
            stiffness = 260f
        ),
        label = "slide_track_compress"
    )
    val trackSwell by animateFloatAsState(
        targetValue = if (isDragging && !config.effectiveReducedMotion) 1.028f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 340f),
        label = "slide_track_swell"
    )

    val trackHeight = 60.dp
    val thumbSize = 52.dp
    val trackPadding = 4.dp
    val trackOptics = remember(palette.isDark) {
        GlassOptics.forCard(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
            tint = if (palette.isDark) 0.56f else 0.82f,
            blurDp = 6.dp
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .semantics {
                contentDescription = when (state) {
                    GlassSlideState.IDLE -> "$label. Slide right or double tap action to confirm."
                    GlassSlideState.PENDING -> pendingLabel
                    GlassSlideState.SUCCESS -> successLabel
                    GlassSlideState.ERROR -> errorLabel
                }
                if (enabled && state == GlassSlideState.IDLE) {
                    customActions = listOf(
                        CustomAccessibilityAction(label = label) {
                            onConfirm()
                            true
                        }
                    )
                }
            }
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .height(trackHeight)
                .graphicsLayer {
                    scaleX = trackSwell
                    scaleY = trackSwell
                }
                .liquidGlassLens(
                    shape = RoundedCornerShape(100.dp),
                    cornerRadiusDp = 30.dp,
                    optics = trackOptics,
                    tintColor = when (state) {
                        GlassSlideState.SUCCESS -> activeFill
                        GlassSlideState.ERROR -> palette.danger.copy(alpha = 0.35f)
                        else -> null
                    },
                    accentRimColor = when (state) {
                        GlassSlideState.SUCCESS -> activeFill
                        GlassSlideState.ERROR -> palette.danger
                        else -> activeFill.copy(alpha = 0.55f)
                    },
                    pressProgress = if (isDragging) 0.8f else 0f,
                    elevation = if (isDragging) 14.dp else 10.dp
                )
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val thumbPx = with(density) { thumbSize.toPx() }
            val padPx = with(density) { trackPadding.toPx() }
            val maxTravelPx = (totalWidthPx - thumbPx - padPx * 2f).coerceAtLeast(1f)
            val currentProgress = dragProgress.value.coerceIn(0f, 1f)

            // Trailing colored fill + thinning liquid bridge behind dragged thumb
            if (state == GlassSlideState.IDLE && currentProgress > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bridgeFactor = LiquidGlassOpticsMath.slideBridgeThicknessFactor(currentProgress)
                    val thumbCenterX = padPx + thumbPx * 0.5f + maxTravelPx * currentProgress
                    val fillHeight = (size.height - padPx * 2f) * (0.72f + 0.28f * bridgeFactor)
                    val topY = (size.height - fillHeight) * 0.5f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                activeFill.copy(alpha = 0.85f),
                                activeFill.copy(alpha = 0.58f)
                            ),
                            startX = padPx,
                            endX = thumbCenterX
                        ),
                        topLeft = Offset(padPx, topY),
                        size = Size((thumbCenterX - padPx).coerceAtLeast(thumbPx * 0.4f), fillHeight),
                        cornerRadius = CornerRadius(fillHeight / 2f, fillHeight / 2f)
                    )
                }
            }

            // Center instructional / state label with shimmer band
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (state == GlassSlideState.IDLE) 62.dp else 18.dp)
            ) {
                AnimatedContent(
                    targetState = state,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "slide_state_label"
                ) { target ->
                    when (target) {
                        GlassSlideState.PENDING -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.2.dp,
                                    color = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = pendingLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        GlassSlideState.SUCCESS -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                SelfDrawingCheckmark(
                                    progress = checkDraw.value,
                                    color = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = successLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        GlassSlideState.ERROR -> {
                            Text(
                                text = errorLabel,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.danger,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        GlassSlideState.IDLE -> {
                            val labelAlpha = (1f - currentProgress * 1.1f).coerceIn(0.18f, 1f)
                            val shimmerBoost = if (shimmer && !config.effectiveReducedMotion) {
                                (1f - abs(shimmerFraction - 0.5f) * 2f).coerceIn(0f, 1f) * 0.30f
                            } else {
                                0f
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary.copy(alpha = (0.64f + shimmerBoost) * labelAlpha),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Draggable Thumb: frosted white at idle → clear refracting glass lens during drag
            if (state == GlassSlideState.IDLE || state == GlassSlideState.ERROR) {
                val thumbX = (padPx + maxTravelPx * currentProgress + with(density) { hintOffsetDp.value.dp.toPx() }).roundToInt()
                val thumbScale = if (isDragging && !config.effectiveReducedMotion) 1.08f else 1f
                val thumbOptics = remember(isDragging, palette.isDark) {
                    GlassOptics.forLens(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
                        tint = if (isDragging) 0.28f else 0.92f,
                        dispersion = if (isDragging) 0.34f else 0.08f,
                        rimIntensity = if (isDragging) 0.96f else 0.65f
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(thumbX, 0) }
                        .size(thumbSize)
                        .graphicsLayer {
                            scaleX = thumbScale
                            scaleY = thumbScale
                        }
                        .liquidGlassLens(
                            shape = CircleShape,
                            cornerRadiusDp = 26.dp,
                            optics = thumbOptics,
                            tintColor = if (isDragging) Color.White.copy(alpha = 0.22f) else Color.White,
                            accentRimColor = if (isDragging) activeFill else Color.White,
                            pressProgress = if (isDragging) 1f else 0.1f,
                            elevation = if (isDragging) 12.dp else 7.dp
                        )
                        .pointerInput(enabled, state, maxTravelPx, threshold) {
                            if (!enabled || state == GlassSlideState.PENDING || state == GlassSlideState.SUCCESS) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    confirmedInGesture = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    if (confirmedInGesture) return@detectHorizontalDragGestures
                                    val next = ((dragProgress.value * maxTravelPx + dragAmount) / maxTravelPx)
                                        .coerceIn(0f, 1f)
                                    scope.launch { dragProgress.snapTo(next) }
                                    if (LiquidGlassOpticsMath.shouldConfirmSlide(next, isReleased = false, threshold = threshold)) {
                                        confirmedInGesture = true
                                        isDragging = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onConfirm()
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    if (!confirmedInGesture) {
                                        if (LiquidGlassOpticsMath.shouldConfirmSlide(dragProgress.value, isReleased = true, threshold = threshold)) {
                                            confirmedInGesture = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            scope.launch { dragProgress.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 340f)) }
                                            onConfirm()
                                        } else {
                                            scope.launch {
                                                dragProgress.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 300f))
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    if (!confirmedInGesture) {
                                        scope.launch {
                                            dragProgress.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 300f))
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (isDragging) Color.White else Color(0xFF0A1422),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/**
 * Verb: FLIP — Refraction-based Liquid Glass toggle switch supporting BOTH tap-to-flip and
 * horizontal finger drag. While pressed or dragged, the thumb shifts to clear refracting
 * glass that visibly bends the colored track beneath it with spring settle.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val trackWidth = 56.dp
    val trackHeight = 32.dp
    val thumbSize = 26.dp
    val maxTravelPx = with(density) { (trackWidth - thumbSize - 6.dp).toPx() }.coerceAtLeast(1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    val animatedFraction by animateFloatAsState(
        targetValue = if (isDragging) dragFraction else if (checked) 1f else 0f,
        animationSpec = if (isDragging || config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.68f,
            stiffness = 380f
        ),
        label = "glass_switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> palette.glassElevated.copy(alpha = 0.45f)
            animatedFraction > 0.5f -> palette.primaryContainer
            else -> if (palette.isDark) Color(0xCC32343D) else Color(0xFFCBD5E1)
        },
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(180),
        label = "glass_switch_track"
    )

    val pillShape = RoundedCornerShape(100.dp)
    val thumbScale = if (isDragging && !config.effectiveReducedMotion) 1.14f else 1f
    val draggableState = rememberDraggableState { delta ->
        if (!enabled) return@rememberDraggableState
        dragFraction = ((dragFraction * maxTravelPx + delta) / maxTravelPx).coerceIn(0f, 1f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .semantics {
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            )
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = enabled,
                onDragStarted = {
                    isDragging = true
                    dragFraction = if (checked) 1f else 0f
                },
                onDragStopped = {
                    isDragging = false
                    val next = dragFraction >= 0.5f
                    if (next != checked) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(next)
                    }
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(pillShape)
                .background(
                    Brush.verticalGradient(
                        listOf(trackColor, trackColor.copy(alpha = 0.82f))
                    )
                )
                .border(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (checked) 0.58f else 0.30f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    ),
                    shape = pillShape
                )
        ) {
            val offsetPx = with(density) { 3.dp.toPx() } + maxTravelPx * animatedFraction
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetPx.roundToInt(), 0) }
                    .size(thumbSize)
                    .graphicsLayer {
                        scaleX = thumbScale
                        scaleY = thumbScale
                    }
                    .shadow(
                        elevation = if (isDragging) 8.dp else 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                    .clip(CircleShape)
                    .background(
                        if (isDragging) {
                            // Clear refracting glass thumb while dragged
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.38f),
                                    Color.White.copy(alpha = 0.18f),
                                    Color.White.copy(alpha = 0.55f)
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                        }
                    )
                    .border(
                        width = if (isDragging) 1.2.dp else 0.6.dp,
                        color = Color.White.copy(alpha = 0.88f),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Verb: CHECK — Refracting glass checkbox with press swell and self-drawing checkmark.
 */
@Composable
fun GlassCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(220, easing = FastOutSlowInEasing),
        label = "glass_checkbox_draw"
    )
    val scale by animateFloatAsState(
        targetValue = if (checked && !config.effectiveReducedMotion) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 360f),
        label = "glass_checkbox_scale"
    )
    val shape = RoundedCornerShape(8.dp)
    val optics = remember(palette.isDark, checked) {
        GlassOptics.forLens(
            isDark = palette.isDark,
            material = if (checked) GlassMaterial.TINTED else GlassMaterial.CLEAR
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .semantics {
                toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
            }
            .clickable(
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .liquidGlassLens(
                    shape = shape,
                    cornerRadiusDp = 8.dp,
                    optics = optics,
                    tintColor = if (checked) palette.primaryContainer else Color(0xB332343D),
                    accentRimColor = if (checked) palette.primary.copy(alpha = 0.65f) else palette.dividerColor,
                    elevation = if (checked) 6.dp else 2.dp
                )
        ) {
            SelfDrawingCheckmark(
                progress = checkProgress,
                color = palette.onPrimaryContainer,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Verb: SLIDE — Continuous Liquid Glass slider whose clear glass thumb swells and refracts
 * the colored track beneath it while scrubbing.
 */
@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val density = LocalDensity.current
    val activeColor = accentColor ?: palette.primary
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    var isScrubbing by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing && !config.effectiveReducedMotion) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 360f),
        label = "glass_slider_thumb_scale"
    )
    val thumbSize = 28.dp
    val thumbPx = with(density) { thumbSize.toPx() }
    val thumbOptics = remember(isScrubbing, palette.isDark) {
        GlassOptics.forLens(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(
            tint = if (isScrubbing) 0.24f else 0.90f,
            dispersion = if (isScrubbing) 0.34f else 0.10f
        )
    }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isScrubbing = true
                        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
                        val f = ((offset.x - thumbPx * 0.5f) / usable).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * span)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
                        val f = ((change.position.x - thumbPx * 0.5f) / usable).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + f * span)
                    },
                    onDragEnd = { isScrubbing = false },
                    onDragCancel = { isScrubbing = false }
                )
            }
    ) {
        // Track + Active fill
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .padding(horizontal = thumbSize / 2)
        ) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1),
                cornerRadius = r
            )
            val activeW = (size.width * fraction).coerceAtLeast(0f)
            if (activeW > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(activeColor, palette.secondary)),
                    size = Size(activeW, size.height),
                    cornerRadius = r
                )
            }
        }

        // Swelling clear refracting thumb
        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
        val thumbOffsetX = (usable * fraction).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(thumbSize)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .liquidGlassLens(
                    shape = CircleShape,
                    cornerRadiusDp = 14.dp,
                    optics = thumbOptics,
                    tintColor = if (isScrubbing) Color.White.copy(alpha = 0.24f) else Color.White,
                    accentRimColor = activeColor,
                    pressProgress = if (isScrubbing) 1f else 0.1f,
                    elevation = if (isScrubbing) 10.dp else 5.dp
                )
        )
    }
}

/**
 * Dual-thumb Liquid Glass range slider for min/max threshold filtering.
 */
@Composable
fun GlassRangeSlider(
    values: ClosedFloatingPointRange<Float>,
    onValuesChange: (ClosedFloatingPointRange<Float>) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val density = LocalDensity.current
    val activeColor = accentColor ?: palette.primary
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val startF = ((values.start - valueRange.start) / span).coerceIn(0f, 1f)
    val endF = ((values.endInclusive - valueRange.start) / span).coerceIn(startF, 1f)

    var activeThumb by remember { mutableStateOf<Int?>(null) } // 0 = start, 1 = end
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val thumbSize = 26.dp
    val thumbPx = with(density) { thumbSize.toPx() }

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange, values) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
                        val touchF = ((offset.x - thumbPx * 0.5f) / usable).coerceIn(0f, 1f)
                        activeThumb = if (abs(touchF - startF) <= abs(touchF - endF)) 0 else 1
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
                        val touchF = ((change.position.x - thumbPx * 0.5f) / usable).coerceIn(0f, 1f)
                        val v = valueRange.start + touchF * span
                        if (activeThumb == 0) {
                            onValuesChange(v.coerceAtMost(values.endInclusive)..values.endInclusive)
                        } else if (activeThumb == 1) {
                            onValuesChange(values.start..v.coerceAtLeast(values.start))
                        }
                    },
                    onDragEnd = { activeThumb = null },
                    onDragCancel = { activeThumb = null }
                )
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .padding(horizontal = thumbSize / 2)
        ) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1),
                cornerRadius = r
            )
            val x1 = size.width * startF
            val x2 = size.width * endF
            if (x2 - x1 > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(activeColor, palette.secondary)),
                    topLeft = Offset(x1, 0f),
                    size = Size(x2 - x1, size.height),
                    cornerRadius = r
                )
            }
        }

        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
        listOf(0 to startF, 1 to endF).forEach { (idx, frac) ->
            val scrubbing = activeThumb == idx
            val scale = if (scrubbing && !config.effectiveReducedMotion) 1.22f else 1f
            val optics = GlassOptics.forLens(isDark = palette.isDark).copy(
                tint = if (scrubbing) 0.25f else 0.90f,
                dispersion = if (scrubbing) 0.34f else 0.10f
            )
            Box(
                modifier = Modifier
                    .offset { IntOffset((usable * frac).roundToInt(), 0) }
                    .size(thumbSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .liquidGlassLens(
                        shape = CircleShape,
                        cornerRadiusDp = 13.dp,
                        optics = optics,
                        tintColor = if (scrubbing) Color.White.copy(alpha = 0.24f) else Color.White,
                        accentRimColor = activeColor,
                        pressProgress = if (scrubbing) 1f else 0.1f,
                        elevation = if (scrubbing) 10.dp else 5.dp
                    )
            )
        }
    }
}

/**
 * Refracting Liquid Glass radio button with spring-animated luminous inner droplet.
 */
@Composable
fun GlassRadio(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val activeAccent = accentColor ?: palette.primary
    val dotScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.56f,
            stiffness = 380f
        ),
        label = "glass_radio_dot"
    )
    val optics = remember(palette.isDark, selected) {
        GlassOptics.forLens(
            isDark = palette.isDark,
            material = if (selected) GlassMaterial.TINTED else GlassMaterial.CLEAR
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
            .semantics {
                this.selected = selected
            }
            .clickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .liquidGlassLens(
                    shape = CircleShape,
                    cornerRadiusDp = 12.dp,
                    optics = optics,
                    tintColor = if (selected) activeAccent.copy(alpha = 0.28f) else null,
                    accentRimColor = if (selected) activeAccent else null,
                    elevation = if (selected) 6.dp else 3.dp
                )
        ) {
            if (dotScale > 0.02f) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(activeAccent)
                )
            }
        }
    }
}

