package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.domain.model.AppThemeMode

@Immutable
data class GlassConfig(
    val reducedTransparency: Boolean = false,
    val reducedMotion: Boolean = false,
    val performanceMode: Boolean = false,
    val highContrast: Boolean = false
) {
    val effectiveReducedMotion: Boolean get() = reducedMotion || performanceMode
    val effectiveReducedTransparency: Boolean get() = reducedTransparency || performanceMode || highContrast
}

val LocalGlassPalette = staticCompositionLocalOf { LiquidGlassPalette }
val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

@Composable
fun AiCleanerTheme(
    themeMode: AppThemeMode = AppThemeMode.LIQUID_GLASS,
    reducedTransparency: Boolean = false,
    reducedMotion: Boolean = false,
    performanceMode: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    val (rawPalette, colorScheme) = when (themeMode) {
        AppThemeMode.CRYSTAL_LIGHT -> {
            CrystalLightPalette to lightColorScheme(
                primary = CrystalLightPalette.primary,
                onPrimary = CrystalLightPalette.onPrimaryButton,
                primaryContainer = CrystalLightPalette.primaryContainer,
                onPrimaryContainer = CrystalLightPalette.onPrimaryContainer,
                secondary = CrystalLightPalette.secondary,
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFACBFFF),
                onSecondaryContainer = Color(0xFF394C84),
                tertiary = Color(0xFF943700),
                onTertiary = Color.White,
                background = CrystalLightPalette.bgTop,
                onBackground = CrystalLightPalette.textPrimary,
                surface = CrystalLightPalette.bgTop,
                onSurface = CrystalLightPalette.textPrimary,
                surfaceVariant = CrystalLightPalette.glassElevated,
                onSurfaceVariant = CrystalLightPalette.textMuted,
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF3F3FE),
                surfaceContainer = Color(0xFFEDEDF9),
                surfaceContainerHigh = Color(0xFFE7E7F3),
                surfaceContainerHighest = Color(0xFFE1E2ED),
                outline = Color(0xFF737686),
                outlineVariant = Color(0xFFC3C6D7),
                error = CrystalLightPalette.danger,
                onError = Color.White
            )
        }
        AppThemeMode.LIQUID_GLASS -> {
            LiquidGlassPalette to darkColorScheme(
                primary = LiquidGlassPalette.primary,
                onPrimary = Color(0xFF002A78),
                primaryContainer = LiquidGlassPalette.primaryContainer,
                onPrimaryContainer = LiquidGlassPalette.onPrimaryContainer,
                secondary = LiquidGlassPalette.secondary,
                onSecondary = Color(0xFF182D63),
                secondaryContainer = Color(0xFF33467E),
                onSecondaryContainer = Color(0xFFA4B6F5),
                tertiary = LiquidGlassPalette.accentMagenta,
                onTertiary = Color(0xFF581E00),
                background = LiquidGlassPalette.bgTop,
                onBackground = LiquidGlassPalette.textPrimary,
                surface = LiquidGlassPalette.bgTop,
                onSurface = LiquidGlassPalette.textPrimary,
                surfaceVariant = LiquidGlassPalette.glassElevated,
                onSurfaceVariant = LiquidGlassPalette.textMuted,
                surfaceContainerLowest = AuroraDarkCanvasLowest,
                surfaceContainerLow = AuroraDarkContainerLow,
                surfaceContainer = AuroraDarkContainer,
                surfaceContainerHigh = AuroraDarkContainerHigh,
                surfaceContainerHighest = AuroraDarkContainerHighest,
                outline = AuroraOutline,
                outlineVariant = AuroraOutlineVariant,
                error = LiquidGlassPalette.danger,
                onError = Color(0xFF690005)
            )
        }
        AppThemeMode.OBSIDIAN_AURORA -> {
            ObsidianAuroraPalette to darkColorScheme(
                primary = ObsidianAuroraPalette.primary,
                onPrimary = ObsidianAuroraPalette.onPrimaryButton,
                primaryContainer = ObsidianAuroraPalette.primaryContainer,
                onPrimaryContainer = ObsidianAuroraPalette.onPrimaryContainer,
                secondary = ObsidianAuroraPalette.primary,
                onSecondary = ObsidianAuroraPalette.onPrimaryButton,
                secondaryContainer = ObsidianAuroraPalette.primaryContainer,
                onSecondaryContainer = ObsidianAuroraPalette.onPrimaryContainer,
                tertiary = ObsidianAuroraPalette.success,
                background = ObsidianAuroraPalette.bgTop,
                onBackground = ObsidianAuroraPalette.textPrimary,
                surface = ObsidianAuroraPalette.glassSurface,
                onSurface = ObsidianAuroraPalette.textPrimary,
                surfaceVariant = ObsidianAuroraPalette.glassElevated,
                onSurfaceVariant = ObsidianAuroraPalette.textMuted,
                surfaceContainerLowest = Color(0xFF0E1216),
                surfaceContainerLow = ObsidianAuroraPalette.glassSurface,
                surfaceContainer = ObsidianAuroraPalette.glassElevated,
                outline = ObsidianAuroraPalette.glassBorder,
                outlineVariant = ObsidianAuroraPalette.glassBorder,
                error = ObsidianAuroraPalette.danger,
                onError = Color(0xFF601410)
            )
        }
        AppThemeMode.EMERALD_INTELLIGENCE -> {
            EmeraldIntelligencePalette to darkColorScheme(
                primary = EmeraldIntelligencePalette.primary,
                onPrimary = EmeraldIntelligencePalette.onPrimaryButton,
                primaryContainer = EmeraldIntelligencePalette.primaryContainer,
                onPrimaryContainer = EmeraldIntelligencePalette.onPrimaryContainer,
                secondary = EmeraldIntelligencePalette.secondary,
                onSecondary = Color(0xFF042412),
                secondaryContainer = EmeraldIntelligencePalette.primaryContainer,
                onSecondaryContainer = EmeraldIntelligencePalette.onPrimaryContainer,
                tertiary = EmeraldIntelligencePalette.success,
                background = EmeraldIntelligencePalette.bgTop,
                onBackground = EmeraldIntelligencePalette.textPrimary,
                surface = EmeraldIntelligencePalette.glassSurface,
                onSurface = EmeraldIntelligencePalette.textPrimary,
                surfaceVariant = EmeraldIntelligencePalette.glassElevated,
                onSurfaceVariant = EmeraldIntelligencePalette.textMuted,
                outline = EmeraldIntelligencePalette.glassBorder,
                outlineVariant = EmeraldIntelligencePalette.glassBorder,
                error = EmeraldIntelligencePalette.danger,
                onError = Color(0xFF601410)
            )
        }
        AppThemeMode.AMOLED_BLACK -> {
            AmoledBlackPalette to darkColorScheme(
                primary = AmoledBlackPalette.primary,
                onPrimary = AmoledBlackPalette.onPrimaryButton,
                primaryContainer = AmoledBlackPalette.primaryContainer,
                onPrimaryContainer = AmoledBlackPalette.onPrimaryContainer,
                secondary = AmoledBlackPalette.primary,
                onSecondary = AmoledBlackPalette.onPrimaryButton,
                secondaryContainer = AmoledBlackPalette.primaryContainer,
                onSecondaryContainer = AmoledBlackPalette.onPrimaryContainer,
                tertiary = AmoledBlackPalette.success,
                background = AmoledBlackPalette.bgTop,
                onBackground = AmoledBlackPalette.textPrimary,
                surface = AmoledBlackPalette.glassSurface,
                onSurface = AmoledBlackPalette.textPrimary,
                surfaceVariant = AmoledBlackPalette.glassElevated,
                onSurfaceVariant = AmoledBlackPalette.textMuted,
                outline = AmoledBlackPalette.glassBorder,
                outlineVariant = AmoledBlackPalette.glassBorder,
                error = AmoledBlackPalette.danger,
                onError = Color(0xFF601410)
            )
        }
        AppThemeMode.OBSIDIAN_PURE -> {
            ObsidianPurePalette to darkColorScheme(
                primary = ObsidianPurePalette.primary,
                onPrimary = ObsidianPurePalette.onPrimaryButton,
                primaryContainer = ObsidianPurePalette.primaryContainer,
                onPrimaryContainer = ObsidianPurePalette.onPrimaryContainer,
                secondary = ObsidianPurePalette.primary,
                onSecondary = ObsidianPurePalette.onPrimaryButton,
                secondaryContainer = ObsidianPurePalette.primaryContainer,
                onSecondaryContainer = ObsidianPurePalette.onPrimaryContainer,
                tertiary = ObsidianPurePalette.success,
                background = ObsidianPurePalette.bgTop,
                onBackground = ObsidianPurePalette.textPrimary,
                surface = ObsidianPurePalette.glassSurface,
                onSurface = ObsidianPurePalette.textPrimary,
                surfaceVariant = ObsidianPurePalette.glassElevated,
                onSurfaceVariant = ObsidianPurePalette.textMuted,
                outline = ObsidianPurePalette.glassBorder,
                outlineVariant = ObsidianPurePalette.glassBorder,
                error = ObsidianPurePalette.danger,
                onError = Color(0xFF601410)
            )
        }
        AppThemeMode.SYSTEM_DYNAMIC -> {
            val basePalette = if (systemDark) ObsidianAuroraPalette else CrystalLightPalette
            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (systemDark) {
                    darkColorScheme(
                        primary = basePalette.primary,
                        onPrimary = basePalette.onPrimaryButton,
                        primaryContainer = basePalette.primaryContainer,
                        onPrimaryContainer = basePalette.onPrimaryContainer,
                        secondaryContainer = basePalette.primaryContainer,
                        onSecondaryContainer = basePalette.onPrimaryContainer,
                        background = basePalette.bgTop,
                        surface = basePalette.glassSurface,
                        surfaceVariant = basePalette.glassElevated,
                        outline = basePalette.glassBorder,
                        outlineVariant = basePalette.glassBorder
                    )
                } else {
                    lightColorScheme(
                        primary = basePalette.primary,
                        onPrimary = basePalette.onPrimaryButton,
                        primaryContainer = basePalette.primaryContainer,
                        onPrimaryContainer = basePalette.onPrimaryContainer,
                        secondaryContainer = basePalette.primaryContainer,
                        onSecondaryContainer = basePalette.onPrimaryContainer,
                        background = basePalette.bgTop,
                        surface = basePalette.glassSurface,
                        surfaceVariant = basePalette.glassElevated,
                        outline = basePalette.glassBorder,
                        outlineVariant = basePalette.glassBorder
                    )
                }
            }
            val dynamicPalette = basePalette.copy(
                primary = scheme.primary,
                primaryEnd = scheme.primary,
                primaryContainer = scheme.primaryContainer,
                onPrimaryContainer = scheme.onPrimaryContainer,
                secondary = scheme.secondary,
                auroraPrimary = scheme.primary,
                auroraSecondary = scheme.secondary,
                onPrimaryButton = scheme.onPrimary
            )
            dynamicPalette to scheme
        }
    }

    val effectiveSolidGlass = reducedTransparency || performanceMode || highContrast
    val palette = when {
        highContrast && rawPalette.isDark -> {
            rawPalette.copy(
                isLiquidGlass = false,
                bgTop = Color.Black,
                bgBottom = Color.Black,
                glassSurface = Color(0xFF101215),
                glassElevated = Color(0xFF1B1E24),
                glassBorder = Color.White.copy(alpha = 0.65f),
                textPrimary = Color.White,
                textMuted = Color(0xFFDADCE0)
            )
        }
        highContrast && !rawPalette.isDark -> {
            rawPalette.copy(
                isLiquidGlass = false,
                glassSurface = Color.White,
                glassElevated = Color(0xFFEDF1F5),
                glassBorder = Color(0xFF3C4043),
                textPrimary = Color.Black,
                textMuted = Color(0xFF3C4043),
                navBarSurface = Color.White
            )
        }
        effectiveSolidGlass && rawPalette.isLiquidGlass -> {
            rawPalette.copy(
                isLiquidGlass = false,
                glassSurface = Color(0xFF0F192B),
                glassElevated = Color(0xFF182742),
                glassBorder = Color(0xFF2D4163),
                navBarSurface = Color(0xFF0A1220)
            )
        }
        else -> rawPalette
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !palette.isDark
                    isAppearanceLightNavigationBars = !palette.isDark
                }
            }
        }
    }

    val glassConfig = GlassConfig(
        reducedTransparency = reducedTransparency,
        reducedMotion = reducedMotion,
        performanceMode = performanceMode,
        highContrast = highContrast
    )

    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalGlassConfig provides glassConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
