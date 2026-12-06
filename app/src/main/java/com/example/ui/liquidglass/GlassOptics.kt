package com.example.ui.liquidglass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassConfig
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Optical material mode matching liquidglass.onemorethink.dev/llms.txt:
 * - [CLEAR]: Transparent refracting lens that bends backdrop color/light behind it.
 * - [TINTED]: Translucent semantic wash keeping the exact bezel rim, press swell & glare.
 */
enum class GlassMaterial {
    CLEAR,
    TINTED
}

/**
 * Light-bending profile modeled on Glisse bezel equations.
 */
enum class GlassBendMode {
    BEZEL,
    SOFT
}

/**
 * Unified fine-tuning parameters for Liquid Glass surfaces.
 * Defaults mirror liquidglass.onemorethink.dev:
 * - Dark pages: tint = 0.62f, bright 1px white inner border (borderAlpha = 0.45f) + dark outer hairline.
 * - Light pages: tint = 0.85f, shadow-only lift without dark hairline outlines.
 * - Cards: blurDp = 3.dp; Dialogs: tint = 0.60f, blurDp = 10.dp.
 */
@Immutable
data class GlassOptics(
    val material: GlassMaterial = GlassMaterial.CLEAR,
    val tint: Float = 0.62f,
    val blurDp: Dp = 3.dp,
    val bendMode: GlassBendMode = GlassBendMode.BEZEL,
    val bendDepth: Float = 0.16f,
    val refraction: Float = 0.24f,
    val dispersion: Float = 0.18f,
    val rimIntensity: Float = 0.82f,
    val rimShine: Float = 0.68f,
    val borderAlpha: Float = 0.45f,
    val outlineAlpha: Float = 0.42f,
    val live: Boolean = false
) {
    val mirrorsSurroundingsOnRim: Boolean
        get() = material == GlassMaterial.CLEAR && tint <= 0.60f

    companion object {
        fun forCard(isDark: Boolean, material: GlassMaterial = GlassMaterial.CLEAR): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.62f else 0.78f,
                    blurDp = 3.dp,
                    borderAlpha = 0.45f,
                    outlineAlpha = 0.42f,
                    rimIntensity = 0.84f,
                    rimShine = 0.70f,
                    dispersion = 0.20f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.85f else 0.90f,
                    blurDp = 3.dp,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.56f,
                    rimShine = 0.55f,
                    dispersion = 0.10f
                )
            }

        fun forDialog(isDark: Boolean): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = GlassMaterial.CLEAR,
                    tint = 0.60f,
                    blurDp = 10.dp,
                    borderAlpha = 0.48f,
                    outlineAlpha = 0.50f,
                    rimIntensity = 0.92f,
                    rimShine = 0.76f,
                    dispersion = 0.22f
                )
            } else {
                GlassOptics(
                    material = GlassMaterial.CLEAR,
                    tint = 0.86f,
                    blurDp = 10.dp,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.60f,
                    rimShine = 0.55f,
                    dispersion = 0.10f
                )
            }

        fun forLens(isDark: Boolean, material: GlassMaterial = GlassMaterial.CLEAR): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.48f else 0.74f,
                    blurDp = 4.dp,
                    borderAlpha = 0.52f,
                    outlineAlpha = 0.36f,
                    rimIntensity = 0.94f,
                    rimShine = 0.82f,
                    dispersion = 0.26f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.78f else 0.88f,
                    blurDp = 4.dp,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.62f,
                    rimShine = 0.60f,
                    dispersion = 0.12f
                )
            }

        fun forBadge(isDark: Boolean, material: GlassMaterial = GlassMaterial.CLEAR): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.54f else 0.74f,
                    blurDp = 3.dp,
                    borderAlpha = 0.45f,
                    outlineAlpha = 0.34f,
                    rimIntensity = 0.86f,
                    rimShine = 0.72f,
                    dispersion = 0.22f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.82f else 0.88f,
                    blurDp = 3.dp,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.55f,
                    rimShine = 0.48f,
                    dispersion = 0.10f
                )
            }
    }
}

/**
 * Pure deterministic math and state helpers for Liquid Glass v2 optics, physics,
 * metaball merging, slide-to-confirm thresholds, and accordion parting tiles.
 * Kept Android-framework-free so unit tests verify every rule directly on JVM.
 */
object LiquidGlassOpticsMath {

    const val DEFAULT_SLIDE_THRESHOLD = 0.90f
    const val PARTING_TILE_GAP_DP = 10f
    const val PARTING_TILE_BLUR_DP = 2f
    const val DARK_DEFAULT_TINT = 0.62f
    const val LIGHT_DEFAULT_TINT = 0.85f
    const val DARK_BORDER_ALPHA = 0.45f

    /**
     * Resolves effective optics respecting accessibility & performance flags in [GlassConfig].
     */
    fun resolveEffectiveOptics(
        base: GlassOptics,
        isDark: Boolean,
        config: GlassConfig
    ): GlassOptics {
        if (config.highContrast) {
            return base.copy(
                tint = 0.96f,
                blurDp = 0.dp,
                dispersion = 0f,
                rimShine = 0.20f,
                borderAlpha = if (isDark) 0.72f else 0.55f,
                outlineAlpha = if (isDark) 0.55f else 0.35f,
                live = false
            )
        }
        if (config.reducedTransparency || config.performanceMode) {
            return base.copy(
                tint = base.tint.coerceAtLeast(0.90f),
                blurDp = 0.dp,
                dispersion = 0f,
                rimShine = if (config.performanceMode) 0.25f else base.rimShine * 0.5f,
                live = false
            )
        }
        return base
    }

    /**
     * Evaluates slide-to-confirm drag resolution:
     * - Reaching [1.0f] confirms immediately without requiring release.
     * - Releasing at or above [threshold] (default 0.90f) confirms.
     * - Releasing below [threshold] springs back to 0f.
     */
    fun shouldConfirmSlide(
        progress: Float,
        isReleased: Boolean,
        threshold: Float = DEFAULT_SLIDE_THRESHOLD
    ): Boolean {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped >= 0.999f) return true
        return isReleased && clamped >= threshold.coerceIn(0.5f, 1f)
    }

    /**
     * Computes metaball liquid bridge neck thickness [0f..1f] between two merging glass droplets
     * (e.g. GlassActionButton pill + arrow droplet, or GlassInput + clear droplet).
     * Peaks in the mid-merge zone (mergeProgress in 0.15..0.85) and snaps cleanly to 0 when
     * completely separated or fully merged.
     */
    fun metaballBridgeStrength(mergeProgress: Float): Float {
        val p = mergeProgress.coerceIn(0f, 1f)
        if (p <= 0.02f || p >= 0.98f) return 0f
        return sin(p * PI).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Computes thinning liquid bridge factor [0f..1f] trailing behind the GlassSlideToConfirm thumb.
     * Thickest near drag start and thins gracefully as the thumb approaches the end of the track.
     */
    fun slideBridgeThicknessFactor(dragProgress: Float): Float {
        val p = dragProgress.coerceIn(0f, 1f)
        if (p <= 0.01f) return 0f
        return (1f - 0.52f * p).coerceIn(0.38f, 1f)
    }

    /**
     * Computes parting-tile corner radii (topDp, bottomDp) and top/bottom gap (dp) for an item
     * at [index] in a stack of [count] items when [expandedIndex] is open (or -1 if none open).
     * Mirrors liquidglass.onemorethink.dev/docs/accordion `variant="tiles"`:
     * - Expanded tile parts 10dp away from neighbors and rounds all 4 corners.
     * - Adjacent tiles round their facing corners cleanly to match the parted gap.
     */
    data class PartingTileGeometry(
        val topCornerDp: Float,
        val bottomCornerDp: Float,
        val topGapDp: Float,
        val bottomGapDp: Float
    )

    fun partingTileGeometry(
        index: Int,
        count: Int,
        expandedIndex: Int,
        outerRadiusDp: Float = 24f,
        innerRadiusDp: Float = 4f,
        partedGapDp: Float = PARTING_TILE_GAP_DP
    ): PartingTileGeometry {
        if (count <= 1) {
            return PartingTileGeometry(
                topCornerDp = outerRadiusDp,
                bottomCornerDp = outerRadiusDp,
                topGapDp = 0f,
                bottomGapDp = 0f
            )
        }
        val isFirst = index == 0
        val isLast = index == count - 1
        val isExpanded = index == expandedIndex
        val prevExpanded = expandedIndex >= 0 && index - 1 == expandedIndex
        val nextExpanded = expandedIndex >= 0 && index + 1 == expandedIndex

        val topCorner = if (isFirst || isExpanded || prevExpanded) outerRadiusDp else innerRadiusDp
        val bottomCorner = if (isLast || isExpanded || nextExpanded) outerRadiusDp else innerRadiusDp
        val topGap = if (!isFirst && (isExpanded || prevExpanded)) partedGapDp else 0f
        val bottomGap = if (!isLast && (isExpanded || nextExpanded)) partedGapDp else 0f

        return PartingTileGeometry(
            topCornerDp = topCorner,
            bottomCornerDp = bottomCorner,
            topGapDp = topGap,
            bottomGapDp = bottomGap
        )
    }
}

/**
 * Android 13+ (API 33+) AGSL RuntimeShader simulating Glisse-style rounded bezel refraction,
 * RGB chromatic dispersion on the curved rim, directional top-left specular glare, and
 * touch-reactive press illumination.
 */
private const val GLISSE_BEZEL_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float uTint;
uniform float uRimIntensity;
uniform float uRimShine;
uniform float uDispersion;
uniform float uPress;
uniform float2 uTouchPos;
uniform float uIsDark;
uniform half4 uBaseColor;
uniform half4 uAccentColor;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = min(uRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    // Distance inward from the bezel boundary (in px)
    float inset = max(0.0, -d);
    float bezelWidth = max(14.0, min(halfSize.x, halfSize.y) * 0.42);
    float normInset = clamp(inset / bezelWidth, 0.0, 1.0);

    // Glisse-style curved bezel profile: steep refractive bend near rim, flat across interior
    float bezelCurve = pow(1.0 - normInset, 2.35);

    // Approximate inward surface normal for directional specular lighting
    float2 dir = normalize(p + float2(0.0001));
    float2 lightDir = normalize(float2(-0.48, -0.88));
    float specAlign = clamp(dot(dir, lightDir) * 0.5 + 0.5, 0.0, 1.0);
    float bottomBounce = clamp(dot(dir, float2(0.35, 0.93)) * 0.5 + 0.5, 0.0, 1.0);

    // Vertical liquid frost density gradient
    float vGrad = clamp(fragCoord.y / max(uSize.y, 1.0), 0.0, 1.0);
    half3 baseRgb = uBaseColor.rgb;

    // Subtle internal sheen & depth compression
    float topBloom = pow(1.0 - vGrad, 2.2) * (0.16 + 0.08 * uPress);
    float rimHighlight = bezelCurve * (0.28 + 0.46 * specAlign) * uRimIntensity;
    float counterRim = bezelCurve * bottomBounce * 0.20 * uRimIntensity;

    // Chromatic RGB dispersion fringe along the curved bezel rim
    float fringe = smoothstep(0.0, 0.30, bezelCurve) * smoothstep(1.0, 0.48, bezelCurve) * uDispersion;
    half3 chroma = half3(
        fringe * (0.34 + 0.42 * specAlign),
        fringe * 0.22,
        fringe * (0.48 + 0.36 * (1.0 - specAlign))
    );

    // Touch-reactive center/pointer illumination
    float distTouch = length((fragCoord - uTouchPos) / max(length(uSize), 1.0));
    float touchGlow = exp(-distTouch * 4.2) * uPress * (0.26 * uRimShine);

    half3 accentMix = mix(baseRgb, uAccentColor.rgb, half(bezelCurve * 0.20));
    half3 lit = accentMix
        + half3(topBloom + rimHighlight * 0.52 + counterRim * 0.35 + touchGlow)
        + chroma;

    // Dark glass keeps luminous translucent alpha; light glass keeps bright airy frost
    float baseAlpha = uIsDark > 0.5
        ? clamp(uTint * 0.58 + bezelCurve * 0.24 + uPress * 0.08, 0.14, 0.96)
        : clamp(uTint * 0.78 + bezelCurve * 0.14, 0.55, 0.97);

    // Smooth anti-aliased edge
    float edgeMask = 1.0 - smoothstep(-1.2, 0.6, d);
    return half4(clamp(lit, 0.0, 1.0), half(baseAlpha * edgeMask));
}
"""

/**
 * Core Liquid Glass lens modifier implementing the exact optical architecture of
 * liquidglass.onemorethink.dev:
 * - Android 13+ (API 33+): Real-time AGSL [RuntimeShader] bezel refraction, chromatic rim
 *   dispersion, and touch-point illumination.
 * - Android 7–12 (API 24–32): Calibrated multi-pass Compose Canvas parity using identical
 *   [GlassOptics] parameters.
 * - Dark glass: crisp 1px bright white inner border (`borderAlpha = 0.45`) + dark outer hairline
 *   + lifting ambient shadow.
 * - Light glass: soft lifting drop shadows without dark hairline outlines.
 */
fun Modifier.liquidGlassLens(
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadiusDp: Dp = 24.dp,
    optics: GlassOptics? = null,
    tintColor: Color? = null,
    accentRimColor: Color? = null,
    pressProgress: Float = 0f,
    touchOffset: Offset? = null,
    elevation: Dp = 12.dp
): Modifier = composed {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val baseOptics = optics ?: GlassOptics.forCard(isDark = palette.isDark)
    val effective = remember(baseOptics, palette.isDark, config) {
        LiquidGlassOpticsMath.resolveEffectiveOptics(baseOptics, palette.isDark, config)
    }
    val useOpticalGlass = (palette.isLiquidGlass || baseOptics.material == GlassMaterial.TINTED) &&
        !config.effectiveReducedTransparency

    if (!useOpticalGlass) {
        val solidFill = tintColor ?: palette.glassSurface
        val borderColor = accentRimColor?.copy(alpha = 0.50f) ?: palette.glassBorder
        return@composed this
            .clip(shape)
            .background(solidFill)
            .border(width = 1.dp, color = borderColor, shape = shape)
    }

    val resolvedBaseColor = tintColor ?: when (effective.material) {
        GlassMaterial.TINTED -> palette.glassElevated
        GlassMaterial.CLEAR -> if (palette.isDark) palette.glassSurface else Color.White
    }
    val resolvedAccent = accentRimColor ?: if (effective.mirrorsSurroundingsOnRim) {
        palette.auroraPrimary
    } else {
        palette.primary
    }

    val outerShadowElevation = if (palette.isDark) elevation else (elevation * 0.75f).coerceAtLeast(6.dp)
    val shadowAmbient = if (palette.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF0F172A).copy(alpha = 0.14f)
    val shadowSpot = if (palette.isDark) Color.Black.copy(alpha = 0.68f) else Color(0xFF0F172A).copy(alpha = 0.18f)

    // Pre-allocate AGSL RuntimeShader once per composition on API 33+
    val agslShader = remember(Build.VERSION.SDK_INT, config.performanceMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !config.performanceMode) {
            runCatching { RuntimeShader(GLISSE_BEZEL_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val darkOuterHairline = if (palette.isDark && effective.outlineAlpha > 0f) {
        Modifier.border(
            width = 0.75.dp,
            color = Color.Black.copy(alpha = effective.outlineAlpha),
            shape = shape
        )
    } else {
        Modifier
    }

    val innerBezelRim = if (palette.isDark && effective.borderAlpha > 0f) {
        val rimAlpha = (effective.borderAlpha + pressProgress * 0.18f).coerceAtMost(0.82f)
        val topRim = accentRimColor?.copy(alpha = (rimAlpha + 0.14f).coerceAtMost(0.90f))
            ?: Color.White.copy(alpha = rimAlpha)
        val sideRim = Color.White.copy(alpha = rimAlpha * 0.34f)
        val bottomRim = (accentRimColor ?: Color.White).copy(alpha = rimAlpha * 0.50f)
        Modifier.border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(topRim, sideRim, Color.White.copy(alpha = 0.08f), bottomRim)
            ),
            shape = shape
        )
    } else if (!palette.isDark) {
        // Light glass relies on lifting shadow + bright top specular edge, never dark hairlines
        Modifier.border(
            width = 0.9.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.25f)
                )
            ),
            shape = shape
        )
    } else {
        Modifier
    }

    this
        .shadow(
            elevation = outerShadowElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowAmbient,
            spotColor = shadowSpot
        )
        .then(darkOuterHairline)
        .clip(shape)
        .drawWithCache {
            val radiusPx = cornerRadiusDp.toPx().coerceAtMost(size.minDimension / 2f)
            val touch = touchOffset ?: Offset(size.width * 0.5f, size.height * 0.35f)
            val shaderBrush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
                runCatching {
                    agslShader.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    agslShader.setFloatUniform("uRadius", radiusPx)
                    agslShader.setFloatUniform("uTint", effective.tint)
                    agslShader.setFloatUniform("uRimIntensity", effective.rimIntensity)
                    agslShader.setFloatUniform("uRimShine", effective.rimShine)
                    agslShader.setFloatUniform("uDispersion", effective.dispersion)
                    agslShader.setFloatUniform("uPress", pressProgress.coerceIn(0f, 1f))
                    agslShader.setFloatUniform("uTouchPos", touch.x, touch.y)
                    agslShader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                    agslShader.setColorUniform("uBaseColor", android.graphics.Color.argb(
                        (resolvedBaseColor.alpha * 255).toInt(),
                        (resolvedBaseColor.red * 255).toInt(),
                        (resolvedBaseColor.green * 255).toInt(),
                        (resolvedBaseColor.blue * 255).toInt()
                    ))
                    agslShader.setColorUniform("uAccentColor", android.graphics.Color.argb(
                        (resolvedAccent.alpha * 255).toInt(),
                        (resolvedAccent.red * 255).toInt(),
                        (resolvedAccent.green * 255).toInt(),
                        (resolvedAccent.blue * 255).toInt()
                    ))
                    ShaderBrush(agslShader)
                }.getOrNull()
            } else {
                null
            }

            onDrawBehind {
                if (shaderBrush != null) {
                    drawRect(brush = shaderBrush)
                } else {
                    // Android 7-12 calibrated multi-layer optical parity
                    val fillAlpha = if (palette.isDark) {
                        (effective.tint * 0.62f + pressProgress * 0.08f).coerceIn(0.18f, 0.92f)
                    } else {
                        (effective.tint * 0.84f).coerceIn(0.58f, 0.96f)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                resolvedBaseColor.copy(alpha = (fillAlpha + 0.08f).coerceAtMost(0.96f)),
                                resolvedBaseColor.copy(alpha = fillAlpha),
                                resolvedBaseColor.copy(alpha = (fillAlpha + 0.05f).coerceAtMost(0.95f))
                            )
                        )
                    )
                    // Glisse bezel interior specular dome
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.17f + pressProgress * 0.09f else 0.52f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = (size.height * 0.42f).coerceAtLeast(18.dp.toPx())
                        )
                    )
                    // Chromatic bezel dispersion glow on edges
                    if (effective.dispersion > 0.01f && palette.isDark) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = effective.dispersion * 0.45f),
                                    Color.Transparent,
                                    palette.secondary.copy(alpha = effective.dispersion * 0.35f)
                                )
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    // Press-reactive radial light bloom
                    if (pressProgress > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f * pressProgress * effective.rimShine),
                                    Color.Transparent
                                ),
                                center = touch,
                                radius = size.maxDimension * 0.65f
                            ),
                            radius = size.maxDimension * 0.65f,
                            center = touch
                        )
                    }
                }

                // Crisp specular crescent catchlight along upper curved bezel
                val catchAlpha = if (palette.isDark) {
                    (0.38f + pressProgress * 0.22f) * effective.rimShine
                } else {
                    0.70f * effective.rimShine
                }
                val horizontalInset = (radiusPx * 0.65f).coerceAtMost(size.width * 0.22f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = catchAlpha.coerceIn(0f, 0.85f)),
                            Color.Transparent
                        ),
                        startX = horizontalInset,
                        endX = (size.width - horizontalInset).coerceAtLeast(horizontalInset + 1f)
                    ),
                    start = Offset(horizontalInset, 0.9.dp.toPx()),
                    end = Offset((size.width - horizontalInset).coerceAtLeast(horizontalInset + 1f), 0.9.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
        .then(innerBezelRim)
}

/**
 * Luminous dark aurora backdrop designed specifically for frosted Liquid Glass lenses:
 * slowly drifting deep sapphire, luminous cobalt, and emerald-teal light fields so every
 * clear glass card, button, and lens visibly refracts rich atmospheric color behind it.
 * Automatically renders statically when [GlassConfig.effectiveReducedMotion] is enabled,
 * and falls back to pure black for AMOLED or solid canvas for Reduced Transparency / Light.
 */
@Composable
fun LiquidAuroraBackdrop(
    modifier: Modifier = Modifier,
    liveOverride: Boolean? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val isPureAmoled = palette.bgTop == Color.Black
    val useAurora = palette.isLiquidGlass && !isPureAmoled && !config.effectiveReducedTransparency
    val animateMotion = useAurora && (liveOverride ?: !config.effectiveReducedMotion)

    val phase = if (animateMotion) {
        val transition = rememberInfiniteTransition(label = "liquid_aurora_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
        p
    } else {
        0.55f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (useAurora) {
                    Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgBottom))
                } else {
                    Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgTop))
                }
            )
    ) {
        if (useAurora) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val dx1 = cos(phase) * w * 0.08f
                val dy1 = sin(phase * 0.7f) * h * 0.04f

                // Primary upper-left luminous cobalt/sapphire aurora orb
                val orb1 = Offset(w * 0.20f + dx1, h * 0.14f + dy1)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.auroraPrimary.copy(alpha = 0.42f),
                            palette.auroraPrimary.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = orb1,
                        radius = w * 0.98f
                    ),
                    radius = w * 0.98f,
                    center = orb1
                )

                // Mid-right luminous emerald-teal aurora orb
                val dx2 = sin(phase * 0.85f) * w * 0.07f
                val dy2 = cos(phase * 0.65f) * h * 0.05f
                val orb2 = Offset(w * 0.86f + dx2, h * 0.46f + dy2)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.auroraSecondary.copy(alpha = 0.34f),
                            palette.auroraSecondary.copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        center = orb2,
                        radius = w * 0.82f
                    ),
                    radius = w * 0.82f,
                    center = orb2
                )

                // Soft violet-sky atmospheric sheen ribbon across mid-screen
                val orb3 = Offset(w * 0.50f - dx1 * 0.6f, h * 0.30f + dy2 * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.primary.copy(alpha = 0.20f),
                            palette.accentMagenta.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = orb3,
                        radius = w * 0.74f
                    ),
                    radius = w * 0.74f,
                    center = orb3
                )

                // Lower luminous pool sitting behind the floating GlassLens dock
                val orb4 = Offset(w * 0.34f + dx2 * 0.5f, h * 0.88f - dy1 * 0.4f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.auroraSecondary.copy(alpha = 0.30f),
                            palette.auroraPrimary.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = orb4,
                        radius = w * 0.90f
                    ),
                    radius = w * 0.90f,
                    center = orb4
                )
            }
        }
        content()
    }
}
