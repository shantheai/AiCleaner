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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassConfig
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Optical material mode matching liquidglass.onemorethink.dev:
 * - [CLEAR]: Transparent refracting lens that blurs and bends backdrop pills behind it.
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
 * Normalized descriptor for one luminous rounded-capsule pill on the obsidian backdrop.
 * Shared live via [LocalLiquidBackdropState] so every glass card, button, dialog, and
 * navigation dock refracts and Gaussian-blurs the exact pills sitting behind its screen bounds.
 */
@Immutable
data class LiquidBackdropPill(
    val cxNorm: Float,
    val cyNorm: Float,
    val halfWNorm: Float,
    val halfHNorm: Float,
    val color: Color
)

@Immutable
data class LiquidBackdropState(
    val enabled: Boolean = false,
    val viewportWidth: Float = 1080f,
    val viewportHeight: Float = 2400f,
    val canvasColor: Color = Color(0xFF0B0C0E),
    val pills: List<LiquidBackdropPill> = emptyList()
)

val LocalLiquidBackdropState = compositionLocalOf { LiquidBackdropState() }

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
    val refraction: Float = 0.28f,
    val dispersion: Float = 0.22f,
    val rimIntensity: Float = 0.86f,
    val rimShine: Float = 0.72f,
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
                    refraction = 0.30f,
                    borderAlpha = 0.45f,
                    outlineAlpha = 0.42f,
                    rimIntensity = 0.88f,
                    rimShine = 0.72f,
                    dispersion = 0.24f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.85f else 0.90f,
                    blurDp = 3.dp,
                    refraction = 0.22f,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.58f,
                    rimShine = 0.56f,
                    dispersion = 0.12f
                )
            }

        fun forDialog(isDark: Boolean): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = GlassMaterial.CLEAR,
                    tint = 0.60f,
                    blurDp = 10.dp,
                    refraction = 0.34f,
                    borderAlpha = 0.48f,
                    outlineAlpha = 0.50f,
                    rimIntensity = 0.94f,
                    rimShine = 0.78f,
                    dispersion = 0.26f
                )
            } else {
                GlassOptics(
                    material = GlassMaterial.CLEAR,
                    tint = 0.86f,
                    blurDp = 10.dp,
                    refraction = 0.24f,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.62f,
                    rimShine = 0.58f,
                    dispersion = 0.12f
                )
            }

        fun forLens(isDark: Boolean, material: GlassMaterial = GlassMaterial.CLEAR): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.48f else 0.74f,
                    blurDp = 4.dp,
                    refraction = 0.36f,
                    borderAlpha = 0.52f,
                    outlineAlpha = 0.36f,
                    rimIntensity = 0.96f,
                    rimShine = 0.84f,
                    dispersion = 0.28f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.78f else 0.88f,
                    blurDp = 4.dp,
                    refraction = 0.26f,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.64f,
                    rimShine = 0.62f,
                    dispersion = 0.14f
                )
            }

        fun forBadge(isDark: Boolean, material: GlassMaterial = GlassMaterial.CLEAR): GlassOptics =
            if (isDark) {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.54f else 0.74f,
                    blurDp = 3.dp,
                    refraction = 0.28f,
                    borderAlpha = 0.45f,
                    outlineAlpha = 0.34f,
                    rimIntensity = 0.88f,
                    rimShine = 0.74f,
                    dispersion = 0.22f
                )
            } else {
                GlassOptics(
                    material = material,
                    tint = if (material == GlassMaterial.CLEAR) 0.82f else 0.88f,
                    blurDp = 3.dp,
                    refraction = 0.20f,
                    borderAlpha = 0.0f,
                    outlineAlpha = 0.0f,
                    rimIntensity = 0.56f,
                    rimShine = 0.50f,
                    dispersion = 0.10f
                )
            }
    }
}

/**
 * Pure deterministic math and state helpers for Liquid Glass optics, coordinate-aware
 * backdrop pill placement, bezel refraction, metaball merging, slide-to-confirm thresholds,
 * and accordion parting tiles. Kept Android-framework-free for direct JVM unit testing.
 */
object LiquidGlassOpticsMath {

    const val DEFAULT_SLIDE_THRESHOLD = 0.90f
    const val PARTING_TILE_GAP_DP = 10f
    const val PARTING_TILE_BLUR_DP = 2f
    const val DARK_DEFAULT_TINT = 0.62f
    const val LIGHT_DEFAULT_TINT = 0.85f
    const val DARK_BORDER_ALPHA = 0.45f
    const val BACKDROP_PILL_COUNT = 6

    /**
     * Generates the 6 signature drifting rounded-capsule backdrop pills modeled directly after
     * liquidglass.onemorethink.dev (Golden Yellow peeking left, Electric Violet glowing center,
     * Royal Blue peeking right & lower-left, Burnt Terracotta glowing lower-right, plus a lower
     * pool behind the floating navigation dock).
     */
    fun computeBackdropPills(phase: Float, paletteColors: List<Color>): List<LiquidBackdropPill> {
        if (paletteColors.isEmpty()) return emptyList()
        fun pick(idx: Int): Color = paletteColors[idx % paletteColors.size]
        val s1 = sin(phase.toDouble()).toFloat()
        val c1 = cos(phase.toDouble()).toFloat()
        val s2 = sin((phase * 0.72f).toDouble()).toFloat()
        val c2 = cos((phase * 0.64f).toDouble()).toFloat()

        return listOf(
            // 0: Upper-left golden pill peeking cleanly behind hero card left edge
            LiquidBackdropPill(
                cxNorm = 0.03f + s1 * 0.022f,
                cyNorm = 0.165f + c2 * 0.014f,
                halfWNorm = 0.175f,
                halfHNorm = 0.044f,
                color = pick(0)
            ),
            // 1: Upper-center electric violet capsule glowing softly through hero card
            LiquidBackdropPill(
                cxNorm = 0.47f + c1 * 0.032f,
                cyNorm = 0.215f + s2 * 0.016f,
                halfWNorm = 0.255f,
                halfHNorm = 0.048f,
                color = pick(1)
            ),
            // 2: Upper-right royal blue pill peeking cleanly out right edge
            LiquidBackdropPill(
                cxNorm = 0.94f - s2 * 0.022f,
                cyNorm = 0.230f - c1 * 0.015f,
                halfWNorm = 0.185f,
                halfHNorm = 0.046f,
                color = pick(2)
            ),
            // 3: Mid-left royal blue pill bridging left bezel of upper-mid cards
            LiquidBackdropPill(
                cxNorm = 0.14f + c2 * 0.028f,
                cyNorm = 0.375f + s1 * 0.018f,
                halfWNorm = 0.235f,
                halfHNorm = 0.052f,
                color = pick(2)
            ),
            // 4: Mid-right burnt terracotta pill warming lower-right curved bezel
            LiquidBackdropPill(
                cxNorm = 0.78f - s1 * 0.032f,
                cyNorm = 0.455f + c2 * 0.020f,
                halfWNorm = 0.285f,
                halfHNorm = 0.056f,
                color = pick(3)
            ),
            // 5: Lower violet-gold pill illuminating lower list cards & floating GlassLens dock
            LiquidBackdropPill(
                cxNorm = 0.44f + s2 * 0.045f,
                cyNorm = 0.835f + c1 * 0.018f,
                halfWNorm = 0.340f,
                halfHNorm = 0.052f,
                color = pick(1)
            )
        )
    }

    /**
     * Evaluates convex bezel ray-bending displacement magnitude [0f..maxShift] as a function
     * of normalized inward distance [normInset] in [0f..1f]. Highest right at the glass rim
     * (`normInset == 0`) and decays smoothly to 0 across the flat interior plate.
     */
    fun bezelRefractionWeight(normInset: Float, refraction: Float): Float {
        val clamped = normInset.coerceIn(0f, 1f)
        val curve = (1f - clamped).toDouble().pow(2.2).toFloat()
        return (curve * refraction.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    }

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

    fun shouldConfirmSlide(
        progress: Float,
        isReleased: Boolean,
        threshold: Float = DEFAULT_SLIDE_THRESHOLD
    ): Boolean {
        val clamped = progress.coerceIn(0f, 1f)
        if (clamped >= 0.999f) return true
        return isReleased && clamped >= threshold.coerceIn(0.5f, 1f)
    }

    fun metaballBridgeStrength(mergeProgress: Float): Float {
        val p = mergeProgress.coerceIn(0f, 1f)
        if (p <= 0.02f || p >= 0.98f) return 0f
        return sin(p * PI).toFloat().coerceIn(0f, 1f)
    }

    fun slideBridgeThicknessFactor(dragProgress: Float): Float {
        val p = dragProgress.coerceIn(0f, 1f)
        if (p <= 0.01f) return 0f
        return (1f - 0.52f * p).coerceIn(0.38f, 1f)
    }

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
 * Android 13+ (API 33+) Coordinate-Aware AGSL RuntimeShader implementing authentic
 * liquidglass.onemorethink.dev optics:
 * 1. Exact rounded-squircle SDF & analytical perpendicular surface normal at every corner.
 * 2. Real Snell convex-bezel ray bending + chromatic RGB edge dispersion sampling the live
 *    6-pill obsidian backdrop at each widget's true screen coordinates (`uOrigin + fragCoord`).
 * 3. Smooth analytical Gaussian pill frost (silky wide blur across the card interior,
 *    magnified/sharpened color bending right along the curved bezel rim).
 * 4. Neutral smoked-charcoal dark glass (zero muddy blue wash) + razor-thin silver-white
 *    specular rim that subtly reflects the locally refracted backdrop color.
 */
private const val GLISSE_BEZEL_AGSL = """
uniform float2 uSize;
uniform float2 uOrigin;
uniform float uRadius;
uniform float uBlurPx;
uniform float uTint;
uniform float uTintMode;
uniform float uRefraction;
uniform float uRimIntensity;
uniform float uRimShine;
uniform float uDispersion;
uniform float uPress;
uniform float2 uTouchPos;
uniform float uIsDark;
uniform float uHasBackdrop;
layout(color) uniform half4 uCanvasColor;
layout(color) uniform half4 uBaseColor;
layout(color) uniform half4 uAccentColor;
uniform float4 uPill0;
uniform float4 uPill1;
uniform float4 uPill2;
uniform float4 uPill3;
uniform float4 uPill4;
uniform float4 uPill5;
layout(color) uniform half4 uPillColor0;
layout(color) uniform half4 uPillColor1;
layout(color) uniform half4 uPillColor2;
layout(color) uniform half4 uPillColor3;
layout(color) uniform half4 uPillColor4;
layout(color) uniform half4 uPillColor5;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half3 blendPill(half3 col, float2 worldPt, float4 pill, half4 pillCol, float blurPx) {
    if (pill.z <= 0.5 || pill.w <= 0.5) return col;
    float pillR = min(pill.z, pill.w);
    float d = sdRoundedBox(worldPt - pill.xy, pill.zw, pillR);
    // Smooth Gaussian-like analytical frost falloff across the pill boundary
    float mask = smoothstep(blurPx, -blurPx * 0.65, d);
    float core = smoothstep(blurPx * 0.35, -blurPx * 1.1, d);
    float alpha = clamp(mask * 0.86 + core * 0.14, 0.0, 1.0) * float(pillCol.a);
    return mix(col, pillCol.rgb, half(alpha));
}

half3 sampleBackdrop(float2 worldPt, float blurPx) {
    half3 col = uCanvasColor.rgb;
    col = blendPill(col, worldPt, uPill0, uPillColor0, blurPx);
    col = blendPill(col, worldPt, uPill1, uPillColor1, blurPx);
    col = blendPill(col, worldPt, uPill2, uPillColor2, blurPx);
    col = blendPill(col, worldPt, uPill3, uPillColor3, blurPx);
    col = blendPill(col, worldPt, uPill4, uPillColor4, blurPx);
    col = blendPill(col, worldPt, uPill5, uPillColor5, blurPx);
    return col;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = min(uRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    // Distance inward from the rounded glass boundary
    float inset = max(0.0, -d);
    float bezelWidth = clamp(min(halfSize.x, halfSize.y) * 0.34, 16.0, 38.0);
    float normInset = clamp(inset / bezelWidth, 0.0, 1.0);

    // Glisse convex bezel curve: steep optical lens ramp at perimeter, calm flat plate inside
    float bezelCurve = pow(1.0 - normInset, 2.25);

    // Accurate perpendicular outward normal via SDF finite differences
    float eps = 1.25;
    float nx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
    float ny = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
    float2 normal = normalize(float2(nx, ny) + float2(0.0001));

    // Directional top-left primary light & subtle counter-rim reflection
    float2 lightDir = normalize(float2(-0.45, -0.89));
    float specAlign = clamp(dot(normal, lightDir) * 0.5 + 0.5, 0.0, 1.0);
    float bottomBounce = clamp(dot(normal, float2(0.35, 0.94)) * 0.5 + 0.5, 0.0, 1.0);

    // Coordinate-aware Snell bezel refraction + Gaussian frost sampling of backdrop pills
    float2 worldPos = uOrigin + fragCoord;
    half3 refracted = uBaseColor.rgb;
    if (uHasBackdrop > 0.5) {
        // Convex glass rim bends incoming rays inward while magnifying/sharpening edge bands
        float refractShift = bezelCurve * bezelWidth * (0.58 + 0.95 * uRefraction);
        float chromaShift = bezelCurve * (5.0 + 16.0 * uDispersion);
        float effBlur = mix(uBlurPx, max(uBlurPx * 0.38, 8.0), bezelCurve);

        half3 rSample = sampleBackdrop(worldPos - normal * (refractShift + chromaShift), effBlur);
        half3 gSample = sampleBackdrop(worldPos - normal * refractShift, effBlur);
        half3 bSample = sampleBackdrop(worldPos - normal * max(0.0, refractShift - chromaShift), effBlur);
        refracted = half3(rSample.r, gSample.g, bSample.b);
    }

    // Neutral frosted glass veil over the refracted backdrop (no muddy blue cast)
    float smokeWeight = uIsDark > 0.5
        ? (uTintMode > 0.5 ? clamp(uTint * 0.92, 0.55, 0.92) : clamp(uTint * 0.56, 0.24, 0.58))
        : (uTintMode > 0.5 ? clamp(uTint * 0.94, 0.65, 0.95) : clamp(uTint * 0.72, 0.45, 0.78));

    half3 glassBody = mix(refracted, uBaseColor.rgb, half(smokeWeight));

    // Subtle interior depth bloom & touch-point specular light
    float vGrad = clamp(fragCoord.y / max(uSize.y, 1.0), 0.0, 1.0);
    float topSheen = pow(1.0 - vGrad, 2.4) * (uIsDark > 0.5 ? 0.08 : 0.22);
    float distTouch = length((fragCoord - uTouchPos) / max(length(uSize), 1.0));
    float touchGlow = exp(-distTouch * 4.0) * uPress * (0.24 * uRimShine);

    // Bezel refraction rim sheen (amplified subtly by the locally refracted pill color!)
    float rimGlow = bezelCurve * (0.14 + 0.26 * specAlign) * uRimIntensity;
    float counterRim = bezelCurve * bottomBounce * 0.14 * uRimIntensity;
    float outerEdgeBand = smoothstep(3.2, 0.0, inset);
    half3 refractedRimTint = refracted * half(bezelCurve * 0.28 + outerEdgeBand * 0.22);

    // Subtle chromatic edge sparkle on curved corners
    float fringe = smoothstep(0.05, 0.45, bezelCurve) * smoothstep(1.0, 0.55, bezelCurve) * uDispersion;
    half3 chroma = half3(
        fringe * (0.16 + 0.18 * specAlign),
        fringe * 0.12,
        fringe * (0.22 + 0.18 * (1.0 - specAlign))
    );

    half3 lit = glassBody
        + refractedRimTint
        + half3(topSheen + rimGlow * 0.42 + counterRim * 0.28 + touchGlow)
        + chroma;

    // Razor-sharp silver-white specular outer hairline matching liquidglass.onemorethink.dev
    if (uIsDark > 0.5) {
        float edgeSpec = smoothstep(2.4, 0.0, inset) * (0.34 + 0.28 * specAlign + 0.14 * bottomBounce) * uRimShine;
        lit += half3(edgeSpec);
    }

    float edgeMask = 1.0 - smoothstep(-1.1, 0.55, d);
    float finalAlpha = uHasBackdrop > 0.5
        ? 0.985
        : (uIsDark > 0.5
            ? clamp(uTint * 0.68 + bezelCurve * 0.22 + uPress * 0.08, 0.22, 0.96)
            : clamp(uTint * 0.84 + bezelCurve * 0.12, 0.60, 0.97));

    return half4(clamp(lit, 0.0, 1.0), half(finalAlpha * edgeMask));
}
"""

private fun Color.toAndroidArgb(): Int = android.graphics.Color.argb(
    (alpha * 255f).toInt().coerceIn(0, 255),
    (red * 255f).toInt().coerceIn(0, 255),
    (green * 255f).toInt().coerceIn(0, 255),
    (blue * 255f).toInt().coerceIn(0, 255)
)

/**
 * Core Liquid Glass lens modifier implementing coordinate-aware optical refraction:
 * - Android 13+ (API 33+): Real-time AGSL [RuntimeShader] sampling the live 6-pill obsidian
 *   backdrop at this component's true root coordinates, applying Gaussian pill frost, convex
 *   bezel ray-bending, RGB chromatic rim dispersion, neutral charcoal smoke, and razor-thin
 *   silver-white specular rim lighting.
 * - Android 7–12 (API 24–32): Calibrated local-coordinate Canvas projection rendering soft
 *   blurred backdrop pills inside the card, smoked frost, bezel rim reflection, and specular edge.
 */
fun Modifier.liquidGlassLens(
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadiusDp: Dp = 28.dp,
    optics: GlassOptics? = null,
    tintColor: Color? = null,
    accentRimColor: Color? = null,
    pressProgress: Float = 0f,
    touchOffset: Offset? = null,
    elevation: Dp = 12.dp
): Modifier = composed {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val backdrop = LocalLiquidBackdropState.current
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

    var originX by remember { mutableFloatStateOf(0f) }
    var originY by remember { mutableFloatStateOf(0f) }

    val isTintedMode = effective.material == GlassMaterial.TINTED ||
        (tintColor != null && tintColor != palette.glassSurface && tintColor != palette.navBarSurface && tintColor != Color.White)

    val resolvedBaseColor = tintColor ?: when (effective.material) {
        GlassMaterial.TINTED -> palette.glassElevated
        GlassMaterial.CLEAR -> if (palette.isDark) palette.glassSurface else Color.White
    }
    val resolvedAccent = accentRimColor ?: if (effective.mirrorsSurroundingsOnRim) {
        palette.auroraPrimary
    } else {
        palette.primary
    }

    val outerShadowElevation = if (palette.isDark) elevation else (elevation * 0.72f).coerceAtLeast(6.dp)
    val shadowAmbient = if (palette.isDark) Color.Black.copy(alpha = 0.60f) else Color(0xFF0F172A).copy(alpha = 0.12f)
    val shadowSpot = if (palette.isDark) Color.Black.copy(alpha = 0.74f) else Color(0xFF0F172A).copy(alpha = 0.16f)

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
        val rimAlpha = (effective.borderAlpha + pressProgress * 0.18f).coerceAtMost(0.86f)
        val topRim = accentRimColor?.copy(alpha = (rimAlpha + 0.16f).coerceAtMost(0.92f))
            ?: Color.White.copy(alpha = (rimAlpha + 0.10f).coerceAtMost(0.75f))
        val sideRim = Color.White.copy(alpha = rimAlpha * 0.42f)
        val bottomRim = (accentRimColor ?: Color.White).copy(alpha = rimAlpha * 0.56f)
        Modifier.border(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                colors = listOf(topRim, sideRim, Color.White.copy(alpha = 0.16f), bottomRim)
            ),
            shape = shape
        )
    } else if (!palette.isDark) {
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color.White.copy(alpha = 0.35f)
                )
            ),
            shape = shape
        )
    } else {
        Modifier
    }

    this
        .onGloballyPositioned { coords ->
            val pos = coords.positionInRoot()
            if (kotlin.math.abs(pos.x - originX) > 0.5f) originX = pos.x
            if (kotlin.math.abs(pos.y - originY) > 0.5f) originY = pos.y
        }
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
            val hasBackdropPills = backdrop.enabled && backdrop.pills.isNotEmpty()
            val blurPx = ((effective.blurDp.toPx() * 7.5f) + 28.dp.toPx()).coerceIn(22.dp.toPx(), 68.dp.toPx())

            val shaderBrush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null) {
                runCatching {
                    agslShader.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                    agslShader.setFloatUniform("uOrigin", originX, originY)
                    agslShader.setFloatUniform("uRadius", radiusPx)
                    agslShader.setFloatUniform("uBlurPx", blurPx)
                    agslShader.setFloatUniform("uTint", effective.tint)
                    agslShader.setFloatUniform("uTintMode", if (isTintedMode) 1f else 0f)
                    agslShader.setFloatUniform("uRefraction", effective.refraction)
                    agslShader.setFloatUniform("uRimIntensity", effective.rimIntensity)
                    agslShader.setFloatUniform("uRimShine", effective.rimShine)
                    agslShader.setFloatUniform("uDispersion", effective.dispersion)
                    agslShader.setFloatUniform("uPress", pressProgress.coerceIn(0f, 1f))
                    agslShader.setFloatUniform("uTouchPos", touch.x, touch.y)
                    agslShader.setFloatUniform("uIsDark", if (palette.isDark) 1f else 0f)
                    agslShader.setFloatUniform("uHasBackdrop", if (hasBackdropPills) 1f else 0f)
                    agslShader.setColorUniform("uCanvasColor", backdrop.canvasColor.toAndroidArgb())
                    agslShader.setColorUniform("uBaseColor", resolvedBaseColor.toAndroidArgb())
                    agslShader.setColorUniform("uAccentColor", resolvedAccent.toAndroidArgb())

                    val vw = backdrop.viewportWidth.coerceAtLeast(1f)
                    val vh = backdrop.viewportHeight.coerceAtLeast(1f)
                    for (i in 0 until LiquidGlassOpticsMath.BACKDROP_PILL_COUNT) {
                        val pill = backdrop.pills.getOrNull(i)
                        if (pill != null && hasBackdropPills) {
                            agslShader.setFloatUniform(
                                "uPill$i",
                                pill.cxNorm * vw,
                                pill.cyNorm * vh,
                                pill.halfWNorm * vw,
                                pill.halfHNorm * vh
                            )
                            agslShader.setColorUniform("uPillColor$i", pill.color.toAndroidArgb())
                        } else {
                            agslShader.setFloatUniform("uPill$i", -1000f, -1000f, 0f, 0f)
                            agslShader.setColorUniform("uPillColor$i", Color.Transparent.toAndroidArgb())
                        }
                    }
                    ShaderBrush(agslShader)
                }.getOrNull()
            } else {
                null
            }

            onDrawBehind {
                if (shaderBrush != null) {
                    drawRect(brush = shaderBrush)
                } else {
                    // Android 7-12 calibrated local-coordinate frosted pill refraction parity
                    drawRect(color = if (hasBackdropPills) backdrop.canvasColor else resolvedBaseColor)

                    if (hasBackdropPills) {
                        val vw = backdrop.viewportWidth.coerceAtLeast(1f)
                        val vh = backdrop.viewportHeight.coerceAtLeast(1f)
                        backdrop.pills.forEach { pill ->
                            val localCx = pill.cxNorm * vw - originX
                            val localCy = pill.cyNorm * vh - originY
                            val rx = pill.halfWNorm * vw * 1.45f
                            val ry = pill.halfHNorm * vh * 1.75f
                            val maxR = maxOf(rx, ry).coerceAtLeast(48f)
                            if (localCx + maxR > -40f && localCx - maxR < size.width + 40f &&
                                localCy + maxR > -40f && localCy - maxR < size.height + 40f
                            ) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            pill.color.copy(alpha = if (palette.isDark) 0.72f else 0.42f),
                                            pill.color.copy(alpha = if (palette.isDark) 0.34f else 0.18f),
                                            Color.Transparent
                                        ),
                                        center = Offset(localCx, localCy),
                                        radius = maxR
                                    ),
                                    radius = maxR,
                                    center = Offset(localCx, localCy)
                                )
                            }
                        }
                    }

                    val fillAlpha = when {
                        isTintedMode -> (effective.tint * 0.88f + pressProgress * 0.08f).coerceIn(0.55f, 0.95f)
                        palette.isDark -> (effective.tint * 0.56f + pressProgress * 0.08f).coerceIn(0.28f, 0.76f)
                        else -> (effective.tint * 0.78f).coerceIn(0.54f, 0.94f)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                resolvedBaseColor.copy(alpha = (fillAlpha + 0.06f).coerceAtMost(0.96f)),
                                resolvedBaseColor.copy(alpha = fillAlpha),
                                resolvedBaseColor.copy(alpha = (fillAlpha + 0.04f).coerceAtMost(0.95f))
                            )
                        )
                    )
                    // Curved bezel top specular dome
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.14f + pressProgress * 0.08f else 0.50f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = (size.height * 0.38f).coerceAtLeast(18.dp.toPx())
                        )
                    )
                    if (effective.dispersion > 0.01f && palette.isDark) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    resolvedAccent.copy(alpha = effective.dispersion * 0.42f),
                                    Color.Transparent,
                                    palette.secondary.copy(alpha = effective.dispersion * 0.32f)
                                )
                            ),
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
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
                    (0.42f + pressProgress * 0.22f) * effective.rimShine
                } else {
                    0.72f * effective.rimShine
                }
                val horizontalInset = (radiusPx * 0.62f).coerceAtMost(size.width * 0.22f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = catchAlpha.coerceIn(0f, 0.88f)),
                            Color.Transparent
                        ),
                        startX = horizontalInset,
                        endX = (size.width - horizontalInset).coerceAtLeast(horizontalInset + 1f)
                    ),
                    start = Offset(horizontalInset, 1.dp.toPx()),
                    end = Offset((size.width - horizontalInset).coerceAtLeast(horizontalInset + 1f), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
        .then(innerBezelRim)
}

/**
 * Obsidian Liquid Glass Backdrop modeled strictly after liquidglass.onemorethink.dev:
 * Deep obsidian canvas (#0B0C0E) with vivid, softly drifting rounded-capsule color pills
 * (Golden Yellow, Electric Violet, Royal Blue, Burnt Terracotta — adapted per theme) that
 * peek cleanly out around cards and are shared via [LocalLiquidBackdropState] so every
 * glass surface optically blurs and refracts the exact shapes sitting behind its bounds.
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
    val hasPills = palette.isLiquidGlass && !isPureAmoled && !config.effectiveReducedTransparency && palette.backdropPills.isNotEmpty()
    val animateMotion = hasPills && (liveOverride ?: !config.effectiveReducedMotion)

    val phase = if (animateMotion) {
        val transition = rememberInfiniteTransition(label = "liquid_obsidian_pills_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 24_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pill_phase"
        )
        p
    } else {
        0.35f
    }

    var viewportSize by remember { mutableStateOf(IntSize(1080, 2400)) }
    val pills = remember(phase, palette.backdropPills, hasPills) {
        if (hasPills) LiquidGlassOpticsMath.computeBackdropPills(phase, palette.backdropPills) else emptyList()
    }
    val backdropState = remember(hasPills, viewportSize, palette.bgTop, pills) {
        LiquidBackdropState(
            enabled = hasPills,
            viewportWidth = viewportSize.width.coerceAtLeast(1).toFloat(),
            viewportHeight = viewportSize.height.coerceAtLeast(1).toFloat(),
            canvasColor = palette.bgTop,
            pills = pills
        )
    }

    CompositionLocalProvider(LocalLiquidBackdropState provides backdropState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onSizeChanged { viewportSize = it }
                .background(
                    Brush.verticalGradient(colors = listOf(palette.bgTop, palette.bgBottom))
                )
        ) {
            if (hasPills) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val pillAlpha = if (palette.isDark) 0.94f else 0.42f
                    pills.forEach { pill ->
                        val cx = pill.cxNorm * w
                        val cy = pill.cyNorm * h
                        val hw = pill.halfWNorm * w
                        val hh = pill.halfHNorm * h
                        val r = minOf(hw, hh)
                        // Subtle ambient halo behind crisp vivid pill
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    pill.color.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = maxOf(hw, hh) * 1.45f
                            ),
                            radius = maxOf(hw, hh) * 1.45f,
                            center = Offset(cx, cy)
                        )
                        // Vivid rounded-capsule shape peeking crisply from behind glass cards
                        drawRoundRect(
                            color = pill.color.copy(alpha = pillAlpha),
                            topLeft = Offset(cx - hw, cy - hh),
                            size = Size(hw * 2f, hh * 2f),
                            cornerRadius = CornerRadius(r, r)
                        )
                    }
                }
            }
            content()
        }
    }
}
