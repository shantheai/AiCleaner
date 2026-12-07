package com.example.ui.liquidglass

import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import com.example.ui.theme.GlassConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassOpticsTest {

    @Test
    fun cardOptics_darkMatchesLiquidGlassDefaults_andLightUsesShadowLift() {
        val darkCard = GlassOptics.forCard(isDark = true, material = GlassMaterial.CLEAR)
        assertEquals(0.62f, darkCard.tint, 0.001f)
        assertEquals(3.dp, darkCard.blurDp)
        assertEquals(0.45f, darkCard.borderAlpha, 0.001f)
        assertTrue(darkCard.outlineAlpha > 0f)

        val lightCard = GlassOptics.forCard(isDark = false, material = GlassMaterial.CLEAR)
        assertEquals(0.85f, lightCard.tint, 0.001f)
        assertEquals(3.dp, lightCard.blurDp)
        assertEquals(0f, lightCard.borderAlpha, 0.001f)
        assertEquals(0f, lightCard.outlineAlpha, 0.001f)
    }

    @Test
    fun dialogOptics_usesOverlayBlurAndDarkTint() {
        val dialog = GlassOptics.forDialog(isDark = true)
        assertEquals(0.60f, dialog.tint, 0.001f)
        assertEquals(10.dp, dialog.blurDp)
        assertTrue(dialog.mirrorsSurroundingsOnRim)
    }

    @Test
    fun badgeAndLensRimMirroring_onlyWhenClearAndTintAtMost60() {
        val clearLens = GlassOptics.forLens(isDark = true, material = GlassMaterial.CLEAR)
        assertTrue(clearLens.mirrorsSurroundingsOnRim)

        val tintedLens = GlassOptics.forLens(isDark = true, material = GlassMaterial.TINTED)
        assertFalse(tintedLens.mirrorsSurroundingsOnRim)

        val darkCard = GlassOptics.forCard(isDark = true, material = GlassMaterial.CLEAR)
        assertFalse(darkCard.mirrorsSurroundingsOnRim) // 0.62 > 0.60
    }

    @Test
    fun resolveEffectiveOptics_degradesGracefullyUnderAccessibilityFlags() {
        val base = GlassOptics.forCard(isDark = true, material = GlassMaterial.CLEAR)

        val reduced = LiquidGlassOpticsMath.resolveEffectiveOptics(
            base = base,
            isDark = true,
            config = GlassConfig(reducedTransparency = true)
        )
        assertTrue(reduced.tint >= 0.90f)
        assertEquals(0.dp, reduced.blurDp)
        assertEquals(0f, reduced.dispersion, 0.001f)
        assertFalse(reduced.live)

        val perf = LiquidGlassOpticsMath.resolveEffectiveOptics(
            base = base,
            isDark = true,
            config = GlassConfig(performanceMode = true)
        )
        assertTrue(perf.tint >= 0.90f)
        assertEquals(0.dp, perf.blurDp)
        assertEquals(0f, perf.dispersion, 0.001f)

        val highContrast = LiquidGlassOpticsMath.resolveEffectiveOptics(
            base = base,
            isDark = true,
            config = GlassConfig(highContrast = true)
        )
        assertEquals(0.96f, highContrast.tint, 0.001f)
        assertTrue(highContrast.borderAlpha > base.borderAlpha)
        assertEquals(0.dp, highContrast.blurDp)
    }

    @Test
    fun slideToConfirm_thresholdAndInstantEndCompletion() {
        assertFalse(LiquidGlassOpticsMath.shouldConfirmSlide(0.89f, isReleased = true))
        assertTrue(LiquidGlassOpticsMath.shouldConfirmSlide(0.90f, isReleased = true))
        assertFalse(LiquidGlassOpticsMath.shouldConfirmSlide(0.95f, isReleased = false))
        assertTrue(LiquidGlassOpticsMath.shouldConfirmSlide(1.0f, isReleased = false))
    }

    @Test
    fun metaballBridgeAndSlideBridge_curvesBehaveCorrectly() {
        assertEquals(0f, LiquidGlassOpticsMath.metaballBridgeStrength(0f), 0.001f)
        assertEquals(0f, LiquidGlassOpticsMath.metaballBridgeStrength(1f), 0.001f)
        assertTrue(LiquidGlassOpticsMath.metaballBridgeStrength(0.5f) > 0.95f)

        val earlyBridge = LiquidGlassOpticsMath.slideBridgeThicknessFactor(0.15f)
        val lateBridge = LiquidGlassOpticsMath.slideBridgeThicknessFactor(0.90f)
        assertTrue("Slide bridge should thin as thumb nears end", earlyBridge > lateBridge)
        assertEquals(0f, LiquidGlassOpticsMath.slideBridgeThicknessFactor(0f), 0.001f)
    }

    @Test
    fun partingTileGeometry_splitsNeighborsBy10dpAndRoundsFacingCorners() {
        // 3 tiles, middle tile (index 1) expanded
        val topTile = LiquidGlassOpticsMath.partingTileGeometry(index = 0, count = 3, expandedIndex = 1)
        val midTile = LiquidGlassOpticsMath.partingTileGeometry(index = 1, count = 3, expandedIndex = 1)
        val botTile = LiquidGlassOpticsMath.partingTileGeometry(index = 2, count = 3, expandedIndex = 1)

        assertEquals(24f, topTile.topCornerDp, 0.001f)
        assertEquals(24f, topTile.bottomCornerDp, 0.001f) // facing expanded tile
        assertEquals(24f, midTile.topCornerDp, 0.001f)
        assertEquals(24f, midTile.bottomCornerDp, 0.001f)
        assertEquals(10f, midTile.topGapDp, 0.001f)
        assertEquals(10f, botTile.topGapDp, 0.001f)
        assertEquals(24f, botTile.topCornerDp, 0.001f) // facing expanded tile
        assertEquals(24f, botTile.bottomCornerDp, 0.001f)

        // When collapsed (-1), middle tile uses small inner corners
        val midCollapsed = LiquidGlassOpticsMath.partingTileGeometry(index = 1, count = 3, expandedIndex = -1)
        assertEquals(4f, midCollapsed.topCornerDp, 0.001f)
        assertEquals(4f, midCollapsed.bottomCornerDp, 0.001f)
    }

    @Test
    fun defaultThemeMode_isObsidianGlass() {
        val prefs = UserPreferences()
        assertEquals(AppThemeMode.LIQUID_GLASS, prefs.themeMode)
        assertEquals("Obsidian Glass", prefs.themeMode.displayName)
    }

    @Test
    fun computeBackdropPills_generatesSixDriftingPillsAndHandlesEmptyPalette() {
        assertTrue(LiquidGlassOpticsMath.computeBackdropPills(0f, emptyList()).isEmpty())

        val palette = listOf(
            androidx.compose.ui.graphics.Color(0xFFFACC15),
            androidx.compose.ui.graphics.Color(0xFF8B2CE0),
            androidx.compose.ui.graphics.Color(0xFF1D6FF2),
            androidx.compose.ui.graphics.Color(0xFFC44916)
        )
        val atZero = LiquidGlassOpticsMath.computeBackdropPills(0f, palette)
        val atQuarter = LiquidGlassOpticsMath.computeBackdropPills(1.57f, palette)

        assertEquals(LiquidGlassOpticsMath.BACKDROP_PILL_COUNT, atZero.size)
        assertEquals(LiquidGlassOpticsMath.BACKDROP_PILL_COUNT, atQuarter.size)
        assertTrue(
            "Phase change should smoothly shift drifting pill centers",
            atZero[0].cxNorm != atQuarter[0].cxNorm || atZero[1].cyNorm != atQuarter[1].cyNorm
        )
        assertTrue(atZero.all { it.halfWNorm > 0f && it.halfHNorm > 0f })
    }

    @Test
    fun bezelRefractionWeight_peaksAtRimAndDecaysInward() {
        val atRim = LiquidGlassOpticsMath.bezelRefractionWeight(normInset = 0f, refraction = 0.30f)
        val midBezel = LiquidGlassOpticsMath.bezelRefractionWeight(normInset = 0.45f, refraction = 0.30f)
        val interior = LiquidGlassOpticsMath.bezelRefractionWeight(normInset = 1f, refraction = 0.30f)

        assertEquals(0.30f, atRim, 0.001f)
        assertTrue("Bezel refraction should decay inward", atRim > midBezel && midBezel > interior)
        assertEquals(0f, interior, 0.001f)
    }
}
