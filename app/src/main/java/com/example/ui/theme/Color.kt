package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Crisp Emerald Light Theme (Normal Non-Glass Mode)
val CrystalBg = Color(0xFFF5F7FA)             // Crisp cool neutral light canvas
val CrystalBgDeep = Color(0xFFF5F7FA)
val CrystalGlass = Color(0xFFFFFFFF)          // Pure white flat card & grouped list surface
val CrystalGlassElevated = Color(0xFFEDF1F5)  // Subtle track / chip / search surface
val CrystalBorder = Color(0xFFE2E8F0)         // Crisp 1dp hairline divider & card border
val CrystalPrimary = Color(0xFF10A85B)        // Vibrant emerald green primary CTA
val CrystalPrimaryContainer = Color(0xFFE6F7EE)
val CrystalOnPrimaryContainer = Color(0xFF0A5C32)
val CrystalSecondary = Color(0xFF2563EB)      // Clean slate-blue for storage gauges & charts
val CrystalText = Color(0xFF16202A)           // Deep charcoal-navy primary ink
val CrystalMuted = Color(0xFF5B6775)          // Readable neutral secondary ink
val CrystalSuccess = Color(0xFF10A85B)        // Semantic emerald success
val CrystalWarning = Color(0xFFD97706)        // Clean accessible amber warning
val CrystalDanger = Color(0xFFDC2626)         // Crisp destructive red

// Shared iOS 26/27 Frosted Liquid Glass Accent Tokens (matched to reference mockups)
val LiquidSkyPrimary = Color(0xFF67B8FF)         // Luminous sky-blue CTA, storage ring & ON switches
val LiquidSkyPrimaryEnd = Color(0xFF4CA4F8)      // Deeper sky-blue bottom refraction edge
val LiquidSkyContainer = Color(0x2A67B8FF)
val LiquidSkyOnContainer = Color(0xFFE6F4FF)
val LiquidMintSecondary = Color(0xFF73DFB4)      // Luminous mint-emerald memory ring & bar segment
val LiquidIceMuted = Color(0xFF9FB4CC)           // Airy ice-blue secondary labels & uppercase headers
val LiquidFrostText = Color(0xFFF8FAFC)          // Crisp high-contrast pure-white ink
val LiquidOnSkyButton = Color(0xFF041422)        // Bold deep navy-black ink on luminous sky-blue CTA

val StatusSuccess = Color(0xFF4ADE80)            // Accessible emerald mint on dark
val StatusWarning = Color(0xFFFBBF24)            // Accessible amber on dark
val StatusDanger = Color(0xFFF87171)             // Accessible coral red on dark

// Distinct semantic chart accents harmonized for dark glass & light themes
val ChartVioletDark = Color(0xFFA78BFA)          // Luminous frosted violet for Videos slice (dark)
val ChartVioletLight = Color(0xFF7C3AED)         // High-contrast violet for Videos slice (light)

// Apps Overview vibrant bento accents (layered over Liquid Glass base)
val BentoEmeraldSurface = Color(0xFF43C884)      // Vibrant emerald Installed card & Grant Access CTA
val BentoEmeraldOnSurface = Color(0xFF071A11)    // High-contrast dark ink on vibrant emerald
val BentoAmberSurface = Color(0xFFF5A623)        // Warm vibrant amber-gold App Storage % card
val BentoAmberOnSurface = Color(0xFF1F1302)      // High-contrast dark ink on vibrant amber
val BentoCoralBadge = Color(0xFFF05568)          // Crisp coral metric badge & high-usage bar peak
val BentoCoralOnBadge = Color(0xFFFFFFFF)        // High-contrast white ink on coral badge

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val bgTop: Color,
    val bgBottom: Color,
    val auroraPrimary: Color,
    val auroraSecondary: Color,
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
    val navBarSurface: Color
)

/**
 * 1. Normal (Non-Glass) Theme: Crisp Emerald Light (#F5F7FA canvas, #FFFFFF cards, #10A85B emerald CTA).
 */
val CrystalLightPalette = GlassPalette(
    isDark = false,
    isLiquidGlass = false,
    bgTop = CrystalBg,
    bgBottom = CrystalBgDeep,
    auroraPrimary = CrystalPrimary,
    auroraSecondary = CrystalSecondary,
    glassSurface = CrystalGlass,
    glassElevated = CrystalGlassElevated,
    glassBorder = CrystalBorder,
    glassHighlight = Color(0x0A000000),
    primary = CrystalPrimary,
    primaryEnd = CrystalPrimary,
    primaryContainer = CrystalPrimaryContainer,
    onPrimaryContainer = CrystalOnPrimaryContainer,
    secondary = CrystalSecondary,
    accentMagenta = CrystalSecondary,
    success = CrystalSuccess,
    warning = CrystalWarning,
    danger = CrystalDanger,
    textPrimary = CrystalText,
    textMuted = CrystalMuted,
    onPrimaryButton = Color.White,
    navBarSurface = Color(0xFFFFFFFF)
)

/**
 * 2. Pure AMOLED Frosted Liquid Glass (Default):
 * True #000000 OLED black canvas for maximum contrast & zero pixel draw, paired with
 * luminous translucent iOS 26/27 frosted glass cards, directional specular bevels, and
 * sky-blue (#67B8FF) + mint-emerald (#73DFB4) accents.
 */
val AmoledBlackPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    auroraPrimary = Color(0xFF000000),
    auroraSecondary = Color(0xFF000000),
    glassSurface = Color(0xFF10141A),
    glassElevated = Color(0xFF19202A),
    glassBorder = Color(0x2EFFFFFF),
    glassHighlight = Color(0x52FFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFF94A3B8),
    success = LiquidMintSecondary,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = LiquidIceMuted,
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xEB0B0E14)
)

/**
 * 3. Aurora Frosted Liquid Glass (Default):
 * Luminous deep-sapphire (#07162A) to midnight-teal (#062126) dark aurora canvas with
 * vibrant cobalt & emerald-cyan atmospheric light fields that visibly refract behind
 * clear and tinted Liquid Glass lenses.
 */
val LiquidGlassPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF07162A),
    bgBottom = Color(0xFF062126),
    auroraPrimary = Color(0xFF2B7FFF),
    auroraSecondary = Color(0xFF0EA5A8),
    glassSurface = Color(0xFF102236),
    glassElevated = Color(0xFF18314B),
    glassBorder = Color(0x38FFFFFF),
    glassHighlight = Color(0x66FFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFF818CF8),
    success = LiquidMintSecondary,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = Color(0xFFA8C5DC),
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xCC091829)
)

/**
 * 4. Midnight Frosted Liquid Glass:
 * Deep slate-obsidian (#0D1117 -> #0B1018) with cool slate-blue refraction wash.
 */
val ObsidianAuroraPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF0D1117),
    bgBottom = Color(0xFF0A0F18),
    auroraPrimary = Color(0xFF3B82F6),
    auroraSecondary = Color(0xFF475569),
    glassSurface = Color(0xFF151C26),
    glassElevated = Color(0xFF1F2836),
    glassBorder = Color(0x2CFFFFFF),
    glassHighlight = Color(0x4EFFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFF94A3B8),
    success = LiquidMintSecondary,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = LiquidIceMuted,
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xEA101620)
)

/**
 * 5. Soft Slate Frosted Liquid Glass:
 * Airier charcoal-slate canvas (#151C28 -> #111722) with brighter translucent frosted sheets.
 */
val ObsidianPurePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF151C28),
    bgBottom = Color(0xFF111722),
    auroraPrimary = Color(0xFF60A5FA),
    auroraSecondary = Color(0xFF94A3B8),
    glassSurface = Color(0xFF1F2838),
    glassElevated = Color(0xFF2A3548),
    glassBorder = Color(0x34FFFFFF),
    glassHighlight = Color(0x5AFFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFFA5B4FC),
    success = LiquidMintSecondary,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = Color(0xFFFFFFFF),
    textMuted = Color(0xFFB4C4D8),
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xEA1A2332)
)

/**
 * 6. Emerald Frosted Liquid Glass:
 * Deep pine-emerald obsidian (#081713 -> #06110E) with translucent mint-glass highlights.
 */
val EmeraldIntelligencePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF081713),
    bgBottom = Color(0xFF06110E),
    auroraPrimary = Color(0xFF10B981),
    auroraSecondary = Color(0xFF0D9488),
    glassSurface = Color(0xFF12231E),
    glassElevated = Color(0xFF1B302A),
    glassBorder = Color(0x2EFFFFFF),
    glassHighlight = Color(0x52FFFFFF),
    primary = LiquidMintSecondary,
    primaryEnd = Color(0xFF3FD09A),
    primaryContainer = Color(0x2A73DFB4),
    onPrimaryContainer = Color(0xFFD8FFF0),
    secondary = LiquidSkyPrimary,
    accentMagenta = Color(0xFF6EE7B7),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = Color(0xFF9CC2B6),
    onPrimaryButton = Color(0xFF042016),
    navBarSurface = Color(0xEA0B1B17)
)
