package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Theme Tokens (from design specification)
val CrystalBg = Color(0xFFFAF8FF)             // light-background
val CrystalBgDeep = Color(0xFFF3F3FE)         // light-surface-container-low
val CrystalGlass = Color(0xFFFFFFFF)          // light-surface-container-lowest
val CrystalGlassElevated = Color(0xFFEDEDF9)  // light-surface-container
val CrystalBorder = Color(0xFFC3C6D7)         // light-outline-variant
val CrystalPrimary = Color(0xFF004AC6)        // light-primary
val CrystalPrimaryContainer = Color(0xFF2563EB) // light-primary-container
val CrystalOnPrimaryContainer = Color(0xFFEEEFFF) // light-on-primary-container
val CrystalSecondary = Color(0xFF495C95)      // light-secondary
val CrystalText = Color(0xFF191B23)           // light-on-surface
val CrystalMuted = Color(0xFF434655)          // light-on-surface-variant
val CrystalSuccess = Color(0xFF22C55E)        // success
val CrystalWarning = Color(0xFFF59E0B)        // warning
val CrystalDanger = Color(0xFFBA1A1A)         // light-error

// Aurora Liquid Glass Tokens (exact match to design specification)
val AuroraDarkCanvas = Color(0xFF11131B)           // dark-background / dark-surface
val AuroraDarkCanvasLowest = Color(0xFF0C0E16)     // dark-surface-container-lowest
val AuroraDarkContainerLow = Color(0xFF191B23)     // dark-surface-container-low
val AuroraDarkContainer = Color(0xFF1D1F27)        // dark-surface-container
val AuroraDarkContainerHigh = Color(0xFF282A32)    // dark-surface-container-high
val AuroraDarkContainerHighest = Color(0xFF32343D) // dark-surface-container-highest
val AuroraOutlineVariant = Color(0xFF434655)       // dark-outline-variant
val AuroraOutline = Color(0xFF8D90A0)              // dark-outline

// Ambient Refraction Orbs (exact design tokens)
val AmbientGold = Color(0xFFEAB308)                // ambient-gold
val AmbientViolet = Color(0xFF6E329B)              // ambient-violet
val AmbientCobalt = Color(0xFF1B55B9)              // ambient-cobalt
val AmbientAmber = Color(0xFF9A431B)               // ambient-amber

// Backwards-compatible aliases kept for any internal references
val ObsidianCanvas = AuroraDarkCanvas
val ObsidianCanvasDeep = AuroraDarkCanvasLowest
val ObsidianSmokeGlass = AuroraDarkContainer
val ObsidianSmokeElevated = AuroraDarkContainerHigh
val ObsidianPillYellow = AmbientGold
val ObsidianPillViolet = AmbientViolet
val ObsidianPillBlue = AmbientCobalt
val ObsidianPillOrange = AmbientAmber

val AuroraPrimaryPeriwinkle = Color(0xFFB4C5FF)    // dark-primary / dark-secondary (icons, links, memory ring)
val AuroraPrimaryCobalt = Color(0xFF2563EB)        // dark-primary-container (CTAs, switches, checkboxes, storage ring)
val AuroraPrimaryCobaltDeep = Color(0xFF1D4ED8)    // glass-cta-bezel bottom gradient stop
val AuroraOnPrimaryContainer = Color(0xFFEEEFFF)   // dark-on-primary-container
val AuroraTertiaryPeach = Color(0xFFFFB596)        // dark-tertiary
val AuroraTextPrimary = Color(0xFFE1E2ED)          // dark-on-surface
val AuroraTextMuted = Color(0xFFC3C6D7)            // dark-on-surface-variant

val LiquidSkyPrimary = AuroraPrimaryPeriwinkle
val LiquidSkyPrimaryEnd = AuroraPrimaryCobaltDeep
val LiquidSkyContainer = AuroraPrimaryCobalt
val LiquidSkyOnContainer = AuroraOnPrimaryContainer
val LiquidMintSecondary = AuroraPrimaryPeriwinkle
val LiquidIceMuted = AuroraTextMuted
val LiquidFrostText = AuroraTextPrimary
val LiquidOnSkyButton = AuroraOnPrimaryContainer

val StatusSuccess = Color(0xFF22C55E)              // success
val StatusWarning = Color(0xFFF59E0B)              // warning
val StatusDanger = Color(0xFFFFB4AB)               // dark-error

// Distinct semantic chart accents harmonized for dark glass & light themes
val ChartVioletDark = Color(0xFFA78BFA)
val ChartVioletLight = Color(0xFF7C3AED)

// Apps Overview vibrant bento accents (layered inside Liquid Glass shells)
val BentoEmeraldSurface = Color(0xFF22C55E)
val BentoEmeraldOnSurface = Color(0xFF071A11)
val BentoAmberSurface = Color(0xFFF59E0B)
val BentoAmberOnSurface = Color(0xFF1F1302)
val BentoCoralBadge = Color(0xFFF05568)
val BentoCoralOnBadge = Color(0xFFFFFFFF)

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val bgTop: Color,
    val bgBottom: Color,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
    val backdropPills: List<Color> = emptyList(),
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val primary: Color,
    val primaryEnd: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val accentMagenta: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val onPrimaryButton: Color,
    val navBarSurface: Color,
    val dividerColor: Color = Color(0x66434655),
    val iconWellBg: Color = Color(0xCC282A32),
    val ctaStart: Color = Color(0xE62563EB),
    val ctaEnd: Color = Color(0xDB1D4ED8),
    val ctaBorder: Color = Color(0xA6B4C5FF)
)

/**
 * 1. Crisp Light Liquid Glass Theme (Swatch 6):
 * Airy #FAF8FF canvas with soft translucent pastel orbs, crisp white frosted cards, and Cobalt Blue primary CTAs.
 */
val CrystalLightPalette = GlassPalette(
    isDark = false,
    isLiquidGlass = true,
    bgTop = CrystalBg,
    bgBottom = CrystalBgDeep,
    auroraPrimary = Color(0xFF60A5FA),
    auroraSecondary = Color(0xFFA78BFA),
    backdropPills = listOf(
        Color(0xFFFDE047),
        Color(0xFFC084FC),
        Color(0xFF60A5FA),
        Color(0xFFFB923C)
    ),
    glassSurface = CrystalGlass,
    glassElevated = CrystalGlassElevated,
    glassBorder = CrystalBorder,
    glassHighlight = Color(0xFFFFFFFF),
    primary = CrystalPrimary,
    primaryEnd = Color(0xFF1D4ED8),
    primaryContainer = CrystalPrimaryContainer,
    onPrimaryContainer = CrystalOnPrimaryContainer,
    secondary = CrystalSecondary,
    accentMagenta = Color(0xFF943700),
    success = CrystalSuccess,
    warning = CrystalWarning,
    danger = CrystalDanger,
    textPrimary = CrystalText,
    textMuted = CrystalMuted,
    onPrimaryButton = Color.White,
    navBarSurface = Color(0xEBFFFFFF),
    dividerColor = Color(0x80C3C6D7),
    iconWellBg = Color(0xFFE7E7F3),
    ctaStart = Color(0xF02563EB),
    ctaEnd = Color(0xE6004AC6),
    ctaBorder = Color(0x8093C5FD)
)

/**
 * 2. AMOLED Glass (Swatch 2):
 * Pure #000000 OLED black canvas with high-contrast smoked glass bezels and cobalt-blue CTAs.
 */
val AmoledBlackPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    auroraPrimary = Color(0xFF000000),
    auroraSecondary = Color(0xFF000000),
    backdropPills = emptyList(),
    glassSurface = Color(0xFF12141B),
    glassElevated = Color(0xFF1D202A),
    glassBorder = Color(0x45FFFFFF),
    glassHighlight = Color(0x75FFFFFF),
    primary = AuroraPrimaryPeriwinkle,
    primaryEnd = AuroraPrimaryCobaltDeep,
    primaryContainer = AuroraPrimaryCobalt,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraPrimaryPeriwinkle,
    accentMagenta = AuroraTertiaryPeach,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = AuroraTextPrimary,
    textMuted = AuroraTextMuted,
    onPrimaryButton = AuroraOnPrimaryContainer,
    navBarSurface = Color(0xEA080A0F),
    dividerColor = Color(0x66434655),
    iconWellBg = Color(0xCC1E2029),
    ctaStart = Color(0xE62563EB),
    ctaEnd = Color(0xDB1D4ED8),
    ctaBorder = Color(0xA6B4C5FF)
)

/**
 * 3. Aurora Glass (Default — Swatch 1, exact match to the user's 7 HTML design files):
 * Midnight slate #11131B canvas with Cobalt, Violet, Amber, and Gold blurred ambient orbs,
 * diagonal frosted `.glass-bezel` panes, `#2563EB` Cobalt CTAs/switches/gauges, and `#B4C5FF` periwinkle icons.
 */
val LiquidGlassPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = AuroraDarkCanvas,
    bgBottom = AuroraDarkCanvasLowest,
    auroraPrimary = AmbientCobalt,
    auroraSecondary = AmbientViolet,
    backdropPills = listOf(
        AmbientGold,
        AmbientViolet,
        AmbientCobalt,
        AmbientAmber
    ),
    glassSurface = AuroraDarkContainer,
    glassElevated = AuroraDarkContainerHigh,
    glassBorder = Color(0x47FFFFFF),      // rgba(255, 255, 255, 0.28)
    glassHighlight = Color(0x75FFFFFF),   // rgba(255, 255, 255, 0.46)
    primary = AuroraPrimaryPeriwinkle,
    primaryEnd = AuroraPrimaryCobaltDeep,
    primaryContainer = AuroraPrimaryCobalt,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraPrimaryPeriwinkle,
    accentMagenta = AuroraTertiaryPeach,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = AuroraTextPrimary,
    textMuted = AuroraTextMuted,
    onPrimaryButton = AuroraOnPrimaryContainer,
    navBarSurface = Color(0xCC141620),
    dividerColor = Color(0x66434655),     // dark-outline-variant/40
    iconWellBg = Color(0xCC282A32),       // dark-surface-container-high/80
    ctaStart = Color(0xE62563EB),         // rgba(37, 99, 235, 0.90)
    ctaEnd = Color(0xDB1D4ED8),           // rgba(29, 78, 216, 0.86)
    ctaBorder = Color(0xA6B4C5FF)         // rgba(180, 197, 255, 0.65)
)

/**
 * 4. Midnight Glass (Swatch 3):
 * Deep violet-tinted midnight slate with luminous violet, indigo, cobalt, and lavender refraction orbs.
 */
val ObsidianAuroraPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF0E101A),
    bgBottom = Color(0xFF090B14),
    auroraPrimary = Color(0xFF6E329B),
    auroraSecondary = Color(0xFF4F46E5),
    backdropPills = listOf(
        Color(0xFF8B5CF6),
        Color(0xFF6E329B),
        Color(0xFF2563EB),
        Color(0xFF4338CA)
    ),
    glassSurface = Color(0xFF1A1B29),
    glassElevated = Color(0xFF25273A),
    glassBorder = Color(0x47FFFFFF),
    glassHighlight = Color(0x73FFFFFF),
    primary = Color(0xFFC4B5FD),
    primaryEnd = Color(0xFF5B21B6),
    primaryContainer = Color(0xFF6D28D9),
    onPrimaryContainer = Color(0xFFF5F3FF),
    secondary = AuroraPrimaryPeriwinkle,
    accentMagenta = AuroraTertiaryPeach,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = AuroraTextPrimary,
    textMuted = AuroraTextMuted,
    onPrimaryButton = Color(0xFFF5F3FF),
    navBarSurface = Color(0xD4121320),
    dividerColor = Color(0x664A4B63),
    iconWellBg = Color(0xCC25273A),
    ctaStart = Color(0xE67C3AED),
    ctaEnd = Color(0xDB5B21B6),
    ctaBorder = Color(0xA6C4B5FD)
)

/**
 * 5. Soft Slate (Swatch 4):
 * Airier neutral graphite-slate (#181B24) with understated cool slate, cobalt, and silver ambient glow.
 */
val ObsidianPurePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF181B24),
    bgBottom = Color(0xFF13161E),
    auroraPrimary = Color(0xFF475569),
    auroraSecondary = Color(0xFF3B82F6),
    backdropPills = listOf(
        Color(0xFF64748B),
        Color(0xFF4F46E5),
        Color(0xFF3B82F6),
        Color(0xFF475569)
    ),
    glassSurface = Color(0xFF232734),
    glassElevated = Color(0xFF2E3343),
    glassBorder = Color(0x4CFFFFFF),
    glassHighlight = Color(0x78FFFFFF),
    primary = AuroraPrimaryPeriwinkle,
    primaryEnd = AuroraPrimaryCobaltDeep,
    primaryContainer = AuroraPrimaryCobalt,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = Color(0xFFCBD5E1),
    accentMagenta = AuroraTertiaryPeach,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = Color(0xFFF1F5F9),
    textMuted = Color(0xFFCBD5E1),
    onPrimaryButton = AuroraOnPrimaryContainer,
    navBarSurface = Color(0xDC1C202B),
    dividerColor = Color(0x6652586B),
    iconWellBg = Color(0xCC2E3343),
    ctaStart = Color(0xE62563EB),
    ctaEnd = Color(0xDB1D4ED8),
    ctaBorder = Color(0xA6B4C5FF)
)

/**
 * 6. Emerald Glass (Swatch 5):
 * Deep pine-slate (#0B1412) with emerald, teal, cobalt, and warm gold ambient refraction orbs.
 */
val EmeraldIntelligencePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF0B1412),
    bgBottom = Color(0xFF070E0D),
    auroraPrimary = Color(0xFF10B981),
    auroraSecondary = Color(0xFF0D9488),
    backdropPills = listOf(
        Color(0xFFEAB308),
        Color(0xFF10B981),
        Color(0xFF0284C7),
        Color(0xFF059669)
    ),
    glassSurface = Color(0xFF14211D),
    glassElevated = Color(0xFF1E2F2A),
    glassBorder = Color(0x45FFFFFF),
    glassHighlight = Color(0x70FFFFFF),
    primary = Color(0xFF6EE7B7),
    primaryEnd = Color(0xFF047857),
    primaryContainer = Color(0xFF059669),
    onPrimaryContainer = Color(0xFFECFDF5),
    secondary = Color(0xFF93C5FD),
    accentMagenta = AuroraTertiaryPeach,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = Color(0xFFE6F4EF),
    textMuted = Color(0xFFA7C4BA),
    onPrimaryButton = Color(0xFFECFDF5),
    navBarSurface = Color(0xD80D1815),
    dividerColor = Color(0x66345248),
    iconWellBg = Color(0xCC1E2F2A),
    ctaStart = Color(0xE610B981),
    ctaEnd = Color(0xDB059669),
    ctaBorder = Color(0xA66EE7B7)
)
