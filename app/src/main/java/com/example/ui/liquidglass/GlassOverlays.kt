package com.example.ui.liquidglass

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

enum class GlassDialogActionVariant {
    DEFAULT,
    SOLID,
    DESTRUCTIVE
}

/**
 * Verb: RISE — Frosted glass overlay dialog matching liquidglass.onemorethink.dev/docs/dialog:
 * - Card's optical recipe tuned for overlays: 60% tint, 10dp frost, refracting bezel rim.
 * - Springs from slightly scaled-down into center while background dims and becomes inert.
 * - Alert mode ([alert] = true): narrower mobile alert width (<= 320dp), blocks outside-tap
 *   dismissal, supports prominent [icon] above title, safe action first, SOLID / DESTRUCTIVE actions.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    alert: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val scale = remember { Animatable(if (config.effectiveReducedMotion) 1f else 0.92f) }
    LaunchedEffect(Unit) {
        if (!config.effectiveReducedMotion) {
            scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f))
        }
    }

    val dialogOptics = remember(palette.isDark) { GlassOptics.forDialog(isDark = palette.isDark) }
    val shape = RoundedCornerShape(28.dp)

    Dialog(
        onDismissRequest = { if (!alert) onDismissRequest() },
        properties = DialogProperties(
            dismissOnBackPress = !alert,
            dismissOnClickOutside = !alert,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                horizontalAlignment = if (alert) Alignment.CenterHorizontally else Alignment.Start,
                modifier = modifier
                    .widthIn(max = if (alert) 320.dp else 440.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .liquidGlassLens(
                        shape = shape,
                        cornerRadiusDp = 28.dp,
                        optics = dialogOptics,
                        tintColor = if (palette.isDark) palette.glassSurface else Color.White,
                        accentRimColor = iconTint,
                        elevation = 24.dp
                    )
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                if (icon != null) {
                    val resolvedIconTint = iconTint ?: palette.primary
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .liquidGlassLens(
                                shape = CircleShape,
                                cornerRadiusDp = 24.dp,
                                optics = GlassOptics.forLens(palette.isDark, GlassMaterial.TINTED),
                                tintColor = resolvedIconTint.copy(alpha = 0.22f),
                                accentRimColor = resolvedIconTint,
                                elevation = 6.dp
                            )
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = resolvedIconTint,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    textAlign = if (alert) TextAlign.Center else TextAlign.Start
                )

                if (!description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        textAlign = if (alert) TextAlign.Center else TextAlign.Start
                    )
                }

                if (content != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    content()
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    content = actions
                )
            }
        }
    }
}

@Composable
fun RowScope.GlassDialogAction(
    text: String,
    onClick: () -> Unit,
    variant: GlassDialogActionVariant = GlassDialogActionVariant.DEFAULT,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val (material, tint, fg) = when (variant) {
        GlassDialogActionVariant.SOLID -> Triple(GlassMaterial.TINTED, palette.primary, palette.onPrimaryButton)
        GlassDialogActionVariant.DESTRUCTIVE -> Triple(GlassMaterial.TINTED, palette.danger, Color.White)
        GlassDialogActionVariant.DEFAULT -> Triple(GlassMaterial.CLEAR, null, palette.textPrimary)
    }
    GlassButton(
        text = text,
        onClick = onClick,
        material = material,
        tintColor = tint,
        contentColor = fg,
        enabled = enabled,
        height = 48.dp,
        testTagName = testTagName,
        modifier = Modifier.weight(1f)
    )
}

/**
 * Accordion variant matching liquidglass.onemorethink.dev/docs/accordion:
 * - [TILES]: Parting Tiles — stacked rows share outer corners; expanding steps 10dp apart
 *   from neighbors, rounds all 4 corners + neighbor facing corners, opens with slight spring
 *   overshoot, and de-blurs body content from 2dp → 0dp.
 * - [PILL]: Pill-to-Card — list of glass pills that expand into full cards with Prev/Next/Close.
 */
enum class GlassAccordionVariant {
    TILES,
    PILL
}

@Immutable
data class GlassAccordionItemData(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val trailingLabel: String? = null,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val testTagName: String? = null,
    val content: @Composable ColumnScope.() -> Unit
)

@Composable
fun GlassAccordion(
    items: List<GlassAccordionItemData>,
    expandedIndex: Int,
    onExpandedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    variant: GlassAccordionVariant = GlassAccordionVariant.TILES
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    val cardOptics = remember(palette.isDark) { GlassOptics.forCard(isDark = palette.isDark) }

    when (variant) {
        GlassAccordionVariant.TILES -> {
            Column(modifier = modifier.fillMaxWidth()) {
                items.forEachIndexed { idx, item ->
                    val isExpanded = idx == expandedIndex
                    val geo = LiquidGlassOpticsMath.partingTileGeometry(
                        index = idx,
                        count = items.size,
                        expandedIndex = expandedIndex
                    )
                    val animTopCorner by animateDpAsState(
                        targetValue = geo.topCornerDp.dp,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                            dampingRatio = 0.72f,
                            stiffness = 340f
                        ),
                        label = "tile_top_corner_$idx"
                    )
                    val animBottomCorner by animateDpAsState(
                        targetValue = geo.bottomCornerDp.dp,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                            dampingRatio = 0.72f,
                            stiffness = 340f
                        ),
                        label = "tile_bot_corner_$idx"
                    )
                    val animTopGap by animateDpAsState(
                        targetValue = geo.topGapDp.dp,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                            dampingRatio = 0.70f,
                            stiffness = 300f
                        ),
                        label = "tile_top_gap_$idx"
                    )
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (isExpanded) 180f else 0f,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                            dampingRatio = 0.68f,
                            stiffness = 320f
                        ),
                        label = "tile_chevron_$idx"
                    )
                    val bodyBlur by animateDpAsState(
                        targetValue = if (isExpanded) 0.dp else LiquidGlassOpticsMath.PARTING_TILE_BLUR_DP.dp,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(260),
                        label = "tile_deblur_$idx"
                    )

                    if (idx > 0) {
                        Spacer(modifier = Modifier.height(animTopGap.coerceAtLeast(1.dp)))
                    }

                    val tileShape = RoundedCornerShape(
                        topStart = animTopCorner,
                        topEnd = animTopCorner,
                        bottomStart = animBottomCorner,
                        bottomEnd = animBottomCorner
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassLens(
                                shape = tileShape,
                                cornerRadiusDp = maxOf(animTopCorner, animBottomCorner),
                                optics = cardOptics,
                                accentRimColor = if (isExpanded) palette.primary.copy(alpha = 0.65f) else null,
                                pressProgress = if (isExpanded) 0.35f else 0f,
                                elevation = if (isExpanded) 14.dp else 8.dp
                            )
                            .animateContentSize(
                                animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                                    dampingRatio = 0.68f,
                                    stiffness = 280f
                                )
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .then(if (item.testTagName != null) Modifier.testTag(item.testTagName) else Modifier)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExpandedChange(if (isExpanded) -1 else idx)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = item.iconTint ?: palette.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!item.trailingLabel.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = item.trailingLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isExpanded) palette.primary else palette.textMuted,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse ${item.title}" else "Expand ${item.title}",
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically(
                                animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                                    dampingRatio = 0.68f,
                                    stiffness = 280f
                                )
                            ) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (bodyBlur > 0.dp && !config.effectiveReducedMotion) Modifier.blur(bodyBlur) else Modifier)
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            ) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.glassBorder
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                item.content(this)
                            }
                        }
                    }
                }
            }
        }

        GlassAccordionVariant.PILL -> {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = modifier.fillMaxWidth()
            ) {
                items.forEachIndexed { idx, item ->
                    val isOpen = idx == expandedIndex
                    val cornerRadius by animateDpAsState(
                        targetValue = if (isOpen) 26.dp else 100.dp,
                        animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(300, easing = FastOutSlowInEasing),
                        label = "pill_accordion_corner_$idx"
                    )
                    val shape = RoundedCornerShape(cornerRadius)
                    Column(
                        modifier = Modifier
                            .then(if (isOpen) Modifier.fillMaxWidth() else Modifier)
                            .liquidGlassLens(
                                shape = shape,
                                cornerRadiusDp = cornerRadius,
                                optics = cardOptics,
                                accentRimColor = if (isOpen) palette.primary else null,
                                elevation = if (isOpen) 16.dp else 8.dp
                            )
                            .animateContentSize(
                                animationSpec = if (config.effectiveReducedMotion) tween(0) else tween(320, easing = FastOutSlowInEasing)
                            )
                    ) {
                        if (!isOpen) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(if (item.testTagName != null) Modifier.testTag(item.testTagName) else Modifier)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onExpandedChange(idx)
                                    }
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                if (item.icon != null) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = item.iconTint ?: palette.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassButtonGroup(
                                        items = listOf(
                                            GlassGroupAction(
                                                id = "prev",
                                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                enabled = idx > 0,
                                                onClick = { onExpandedChange((idx - 1).coerceAtLeast(0)) }
                                            ),
                                            GlassGroupAction(
                                                id = "next",
                                                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                enabled = idx < items.lastIndex,
                                                onClick = { onExpandedChange((idx + 1).coerceAtMost(items.lastIndex)) }
                                            ),
                                            GlassGroupAction(
                                                id = "close",
                                                icon = Icons.Rounded.Close,
                                                onClick = { onExpandedChange(-1) }
                                            )
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                item.content(this)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Verb: PINCH — Frosted glass text input where typing pinches a circular clear (×) droplet
 * off its trailing end via a gooey neck, clearing melts the droplet back in, and setting
 * [errorMessage] triggers a horizontal spring shake with the error rising smoothly underneath.
 */
@Composable
fun GlassInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    errorMessage: String? = null,
    singleLine: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val hasText = value.isNotEmpty()
    val pinchProgress by animateFloatAsState(
        targetValue = if (hasText) 1f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.65f,
            stiffness = 300f
        ),
        label = "input_clear_pinch"
    )
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank() && !config.effectiveReducedMotion) {
            listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(42))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    val optics = remember(palette.isDark) {
        GlassOptics.forCard(isDark = palette.isDark, material = GlassMaterial.CLEAR).copy(blurDp = 4.dp)
    }
    val hasError = !errorMessage.isNullOrBlank()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
        ) {
            val inputCorner = if (singleLine) 26.dp else 22.dp
            val inputShape = RoundedCornerShape(if (singleLine) 100.dp else 22.dp)
            Box(
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = if (singleLine) 52.dp else 88.dp)
                    .liquidGlassLens(
                        shape = inputShape,
                        cornerRadiusDp = inputCorner,
                        optics = optics,
                        accentRimColor = if (hasError) palette.danger else null,
                        elevation = 8.dp
                    )
                    .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 14.dp)
            ) {
                Row(
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = if (hasError) palette.danger else palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textMuted.copy(alpha = 0.72f),
                                maxLines = if (singleLine) 1 else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            singleLine = singleLine,
                            maxLines = if (singleLine) 1 else 6,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                            cursorBrush = SolidColor(palette.primary),
                            visualTransformation = visualTransformation,
                            keyboardOptions = keyboardOptions,
                            keyboardActions = keyboardActions,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
                        )
                    }
                }
            }

            // Pinched-off trailing clear droplet
            if (pinchProgress > 0.04f) {
                Spacer(modifier = Modifier.width((8 * pinchProgress).dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size((48 * (0.45f + 0.55f * pinchProgress)).dp)
                        .graphicsLayer {
                            alpha = pinchProgress
                            scaleX = 0.65f + 0.35f * pinchProgress
                            scaleY = 0.65f + 0.35f * pinchProgress
                        }
                        .liquidGlassLens(
                            shape = CircleShape,
                            cornerRadiusDp = 24.dp,
                            optics = GlassOptics.forLens(palette.isDark),
                            elevation = 8.dp
                        )
                        .clickable(
                            role = Role.Button,
                            onClick = { onValueChange("") }
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear input",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = hasError,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = palette.danger,
                modifier = Modifier.padding(start = 14.dp, top = 6.dp)
            )
        }
    }
}

/**
 * Verb: BUD — Multi-layer Liquid Glass search field whose filter layer droplets bud off when
 * empty and melt away cleanly as soon as the user starts typing.
 */
@Composable
fun GlassSearch(
    query: String,
    onQueryChange: (String) -> Unit,
    layers: List<String>,
    selectedLayerIndex: Int,
    onSelectLayer: (Int) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search…",
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        GlassInput(
            value = query,
            onValueChange = onQueryChange,
            placeholder = placeholder,
            leadingIcon = Icons.Rounded.Search,
            testTagName = testTagName
        )

        // Budding filter layer droplets when query is empty (or quick scope switcher)
        AnimatedVisibility(
            visible = layers.isNotEmpty() && query.isEmpty(),
            enter = expandVertically(
                animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                    dampingRatio = 0.72f,
                    stiffness = 320f
                )
            ) + fadeIn(),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                layers.forEachIndexed { idx, layer ->
                    val isSelected = idx == selectedLayerIndex
                    GlassBadge(
                        text = layer,
                        material = if (isSelected) GlassMaterial.TINTED else GlassMaterial.CLEAR,
                        accentColor = if (isSelected) palette.primary else palette.textMuted,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectLayer(idx) }
                            .testTag("search_layer_${layer.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }
    }
}

/**
 * Verb: SWELL — Select dropdown whose option list swells out of its trigger pill connected
 * by a stretching/snapping liquid neck.
 */
@Composable
fun GlassSelect(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    testTagName: String? = null
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val haptic = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
            dampingRatio = 0.70f,
            stiffness = 340f
        ),
        label = "select_chevron"
    )
    val optics = remember(palette.isDark) { GlassOptics.forCard(isDark = palette.isDark) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .then(if (testTagName != null) Modifier.testTag(testTagName) else Modifier)
                .liquidGlassLens(
                    shape = RoundedCornerShape(100.dp),
                    cornerRadiusDp = 26.dp,
                    optics = optics,
                    accentRimColor = if (expanded) palette.primary else null,
                    pressProgress = if (expanded) 0.45f else 0f,
                    elevation = 10.dp
                )
                .clickable(role = Role.DropdownList) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    expanded = !expanded
                }
                .padding(horizontal = 18.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (!label.isNullOrBlank()) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
                Text(
                    text = options.getOrElse(safeIndex) { "" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse options" else "Expand options",
                tint = palette.textMuted,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { rotationZ = chevronRot }
            )
        }

        // Liquid neck + swelling option list
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = if (config.effectiveReducedMotion) tween(0) else spring(
                    dampingRatio = 0.68f,
                    stiffness = 320f
                )
            ) + scaleIn(initialScale = 0.96f) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(180)) + scaleOut(targetScale = 0.96f) + fadeOut(tween(140))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Visual liquid neck joining button & popup
                Canvas(
                    modifier = Modifier
                        .width(44.dp)
                        .height(8.dp)
                ) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        quadraticTo(size.width * 0.25f, size.height * 0.5f, 0f, size.height)
                        lineTo(size.width, size.height)
                        quadraticTo(size.width * 0.75f, size.height * 0.5f, size.width, 0f)
                        close()
                    }
                    drawPath(
                        path = path,
                        color = if (palette.isDark) Color.White.copy(alpha = 0.22f) else palette.glassSurface
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassLens(
                            shape = RoundedCornerShape(24.dp),
                            cornerRadiusDp = 24.dp,
                            optics = GlassOptics.forDialog(palette.isDark),
                            elevation = 16.dp
                        )
                        .padding(vertical = 6.dp)
                ) {
                    options.forEachIndexed { idx, opt ->
                        val isSelected = idx == safeIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(idx)
                                    expanded = false
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isSelected) palette.primary else palette.textPrimary
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = palette.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Verb: FLOAT — Floating frosted Liquid Glass toast pill used system-wide for Snackbars,
 * Undo Trash confirmations, and status notifications.
 */
@Composable
fun GlassToast(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    accentColor: Color? = null
) {
    val palette = LocalGlassPalette.current
    val optics = remember(palette.isDark) {
        GlassOptics.forDialog(isDark = palette.isDark).copy(tint = if (palette.isDark) 0.76f else 0.92f)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .liquidGlassLens(
                shape = RoundedCornerShape(24.dp),
                cornerRadiusDp = 24.dp,
                optics = optics,
                tintColor = if (palette.isDark) palette.glassSurface else Color.White,
                accentRimColor = accentColor ?: palette.primary,
                elevation = 16.dp
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accentColor ?: palette.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Rising frosted Liquid Glass bottom sheet replacing Material 3 ModalBottomSheet with a
 * deep 32dp squircle lens, top drag indicator pill, and spring entrance.
 */
@Composable
fun GlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val slideOffset = remember { Animatable(if (config.effectiveReducedMotion) 0f else 120f) }
    LaunchedEffect(Unit) {
        if (!config.effectiveReducedMotion) {
            slideOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 340f))
        }
    }
    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    val sheetOptics = remember(palette.isDark) { GlassOptics.forDialog(isDark = palette.isDark) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .graphicsLayer { translationY = slideOffset.value }
                    .liquidGlassLens(
                        shape = sheetShape,
                        cornerRadiusDp = 32.dp,
                        optics = sheetOptics,
                        tintColor = if (palette.isDark) palette.glassSurface else Color.White,
                        elevation = 24.dp
                    )
                    .padding(top = 10.dp, bottom = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.28f) else palette.glassBorder
                        )
                )
                Spacer(modifier = Modifier.height(10.dp))
                content()
            }
        }
    }
}

