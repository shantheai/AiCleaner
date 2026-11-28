package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// CCleaner-Inspired Crisp Light Emerald (Default Theme)
val CrystalBg = Color(0xFFF5F7FA)             // Crisp cool neutral light canvas
val CrystalBgDeep = Color(0xFFF5F7FA)
val CrystalGlass = Color(0xFFFFFFFF)          // Pure white flat card & grouped list surface
val CrystalGlassElevated = Color(0xFFEDF1F5)  // Subtle track / chip / search surface
val CrystalBorder = Color(0xFFE2E8F0)         // Crisp 1dp hairline divider & card border
val CrystalPrimary = Color(0xFF10A85B)        // Signature CCleaner emerald green primary CTA
val CrystalPrimaryContainer = Color(0xFFE6F7EE)
val CrystalOnPrimaryContainer = Color(0xFF0A5C32)
val CrystalSecondary = Color(0xFF2563EB)      // Clean slate-blue for storage gauges & charts
val CrystalText = Color(0xFF16202A)           // Deep charcoal-navy primary ink
val CrystalMuted = Color(0xFF5B6775)          // Readable neutral secondary ink
val CrystalSuccess = Color(0xFF10A85B)        // Semantic emerald success
val CrystalWarning = Color(0xFFD97706)        // Clean accessible amber warning
val CrystalDanger = Color(0xFFDC2626)         // Crisp destructive red

// Clean Neutral Dark (Optional Dark Theme — crisp charcoal with blue accents)
val ObsidianBg = Color(0xFF12161A)            // Neutral charcoal dark canvas
val ObsidianBgDeep = Color(0xFF12161A)
val ObsidianGlass = Color(0xFF1A2026)         // Flat elevated dark card surface
val ObsidianGlassElevated = Color(0xFF232B33) // Nested controls / chips / tracks
val ObsidianBorder = Color(0xFF2E3842)        // Subtle neutral hairline divider
val AuroraCyan = Color(0xFF60A5FA)            // Clean accessible dark blue accent
val AuroraPrimaryContainer = Color(0xFF173252)
val AuroraOnPrimaryContainer = Color(0xFFDBEAFE)
val AuroraElectricBlue = Color(0xFF60A5FA)
val AuroraViolet = Color(0xFF93C5FD)
val AuroraMagenta = Color(0xFFA5B4FC)
val StatusSuccess = Color(0xFF2AD17B)         // Accessible emerald mint on dark
val StatusWarning = Color(0xFFFBBF24)         // Accessible amber on dark
val StatusDanger = Color(0xFFF87171)          // Accessible coral red on dark
val ObsidianText = Color(0xFFECF1F6)          // High-contrast crisp light ink
val ObsidianMuted = Color(0xFF94A3B8)         // Neutral slate secondary ink

// Charcoal Emerald Dark (Matched CCleaner Dark Theme)
val EmeraldBg = Color(0xFF111615)
val EmeraldBgDeep = Color(0xFF111615)
val EmeraldGlass = Color(0xFF18201E)
val EmeraldGlassElevated = Color(0xFF212B28)
val EmeraldBorder = Color(0xFF2C3A35)
val EmeraldPrimary = Color(0xFF2AD17B)
val EmeraldSecondary = Color(0xFF60A5FA)

// AMOLED Black tokens (True Black + Neutral Dark Surface)
val AmoledBg = Color(0xFF000000)
val AmoledGlass = Color(0xFF14181D)
val AmoledGlassElevated = Color(0xFF1E242B)
val AmoledBorder = Color(0xFF29313B)

// Deep Midnight Obsidian Liquid Glass tokens (Flagship Spatial Dark Glass with Luminous Orbs)
val LiquidGlassBgTop = Color(0xFF03060E)         // Ultra-deep midnight obsidian top
val LiquidGlassBgBottom = Color(0xFF071122)      // Rich midnight sapphire-obsidian bottom
val LiquidGlassSurface = Color(0xFF0E192E)       // Deep smoked obsidian glass base surface
val LiquidGlassElevated = Color(0xFF172742)      // Elevated smoked glass chip / track surface
val LiquidGlassBorder = Color(0x4D8CC8FF)        // Cool specular ice-blue glass rim
val LiquidGlassPrimary = Color(0xFF38BDF8)       // Electric sky-cyan primary accent
val LiquidGlassPrimaryEnd = Color(0xFF2DD4BF)    // Luminous aqua-emerald CTA finish
val LiquidGlassPrimaryContainer = Color(0xFF0F2D49)
val LiquidGlassOnPrimaryContainer = Color(0xFFD8F4FF)
val LiquidGlassSecondary = Color(0xFF818CF8)     // Luminous periwinkle-indigo secondary
val LiquidGlassText = Color(0xFFF4F8FF)          // Crisp high-contrast cool white ink
val LiquidGlassMuted = Color(0xFF9EB3CE)         // Readable luminous ice-slate secondary ink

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
 * CCleaner-Inspired Crisp Light Emerald (#F5F7FA canvas, #FFFFFF cards, #10A85B emerald CTA).
 */
val CrystalLightPalette = GlassPalette(
    isDark = false,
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
 * Deep Midnight Obsidian Liquid Glass (Default Theme — deep smoked translucent glass lenses,
 * 360-degree specular rim reflections & vibrant luminous light orbs).
 */
val LiquidGlassPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = LiquidGlassBgTop,
    bgBottom = LiquidGlassBgBottom,
    auroraPrimary = Color(0xFF1D6BFF),
    auroraSecondary = Color(0xFF06D6A0),
    glassSurface = LiquidGlassSurface,
    glassElevated = LiquidGlassElevated,
    glassBorder = LiquidGlassBorder,
    glassHighlight = Color(0x70FFFFFF),
    primary = LiquidGlassPrimary,
    primaryEnd = LiquidGlassPrimaryEnd,
    primaryContainer = LiquidGlassPrimaryContainer,
    onPrimaryContainer = LiquidGlassOnPrimaryContainer,
    secondary = LiquidGlassSecondary,
    accentMagenta = Color(0xFFA855F7),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFFB7185),
    textPrimary = LiquidGlassText,
    textMuted = LiquidGlassMuted,
    onPrimaryButton = Color(0xFF031826),
    navBarSurface = Color(0xCC091325)
)

/**
 * Neutral Dark Material 3 (#12161A canvas, #1A2026 surface, #60A5FA primary).
 */
val ObsidianAuroraPalette = GlassPalette(
    isDark = true,
    bgTop = ObsidianBg,
    bgBottom = ObsidianBgDeep,
    auroraPrimary = AuroraCyan,
    auroraSecondary = AuroraViolet,
    glassSurface = ObsidianGlass,
    glassElevated = ObsidianGlassElevated,
    glassBorder = ObsidianBorder,
    glassHighlight = Color(0x12FFFFFF),
    primary = AuroraCyan,
    primaryEnd = AuroraCyan,
    primaryContainer = AuroraPrimaryContainer,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraViolet,
    accentMagenta = AuroraMagenta,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = ObsidianText,
    textMuted = ObsidianMuted,
    onPrimaryButton = Color(0xFF062447),
    navBarSurface = Color(0xFF161B21)
)

/**
 * Charcoal Emerald Dark Theme (Matched dark counterpart to Light Emerald).
 */
val EmeraldIntelligencePalette = GlassPalette(
    isDark = true,
    bgTop = EmeraldBg,
    bgBottom = EmeraldBgDeep,
    auroraPrimary = EmeraldPrimary,
    auroraSecondary = EmeraldSecondary,
    glassSurface = EmeraldGlass,
    glassElevated = EmeraldGlassElevated,
    glassBorder = EmeraldBorder,
    glassHighlight = Color(0x12FFFFFF),
    primary = EmeraldPrimary,
    primaryEnd = EmeraldPrimary,
    primaryContainer = Color(0xFF133B27),
    onPrimaryContainer = Color(0xFFC6F6DC),
    secondary = EmeraldSecondary,
    accentMagenta = AuroraViolet,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = ObsidianText,
    textMuted = ObsidianMuted,
    onPrimaryButton = Color(0xFF042412),
    navBarSurface = Color(0xFF141B19)
)

/**
 * AMOLED Black Theme.
 */
val AmoledBlackPalette = GlassPalette(
    isDark = true,
    bgTop = AmoledBg,
    bgBottom = AmoledBg,
    auroraPrimary = AuroraCyan,
    auroraSecondary = AuroraViolet,
    glassSurface = AmoledGlass,
    glassElevated = AmoledGlassElevated,
    glassBorder = AmoledBorder,
    glassHighlight = Color(0x10FFFFFF),
    primary = AuroraCyan,
    primaryEnd = AuroraCyan,
    primaryContainer = AuroraPrimaryContainer,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraViolet,
    accentMagenta = AuroraMagenta,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = ObsidianText,
    textMuted = ObsidianMuted,
    onPrimaryButton = Color(0xFF062E6F),
    navBarSurface = Color(0xFF0C0E11)
)

/**
 * Pure Black (OLED Minimal Surface Theme).
 */
val ObsidianPurePalette = GlassPalette(
    isDark = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    auroraPrimary = AuroraCyan,
    auroraSecondary = AuroraViolet,
    glassSurface = Color(0xFF0E1013),
    glassElevated = Color(0xFF181B20),
    glassBorder = Color(0xFF252930),
    glassHighlight = Color(0x10FFFFFF),
    primary = AuroraCyan,
    primaryEnd = AuroraCyan,
    primaryContainer = AuroraPrimaryContainer,
    onPrimaryContainer = AuroraOnPrimaryContainer,
    secondary = AuroraViolet,
    accentMagenta = AuroraMagenta,
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = ObsidianText,
    textMuted = ObsidianMuted,
    onPrimaryButton = Color(0xFF062E6F),
    navBarSurface = Color(0xFF000000)
)
