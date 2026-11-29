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

// OriginOS 7 Optical Frosted Glass tokens — Natural (#0D1117), Soft (#141A24), AMOLED (#000000)
val LiquidGlassBgTop = Color(0xFF0D1117)         // Natural deep slate-obsidian canvas
val LiquidGlassBgBottom = Color(0xFF0B1018)      // Subtle muted obsidian bottom
val LiquidGlassSurface = Color(0x0FFFFFFF)       // White 6% optical frosted surface
val LiquidGlassElevated = Color(0x14FFFFFF)      // White 8% frosted track / control
val LiquidGlassBorder = Color(0x24FFFFFF)        // Subtle specular top hairline
val LiquidGlassPrimary = Color(0xFF7DD3FC)       // 1 calm sky-blue primary accent (#7DD3FC)
val LiquidGlassPrimaryEnd = Color(0xFF7DD3FC)    // Solid calm accent (no neon gradient)
val LiquidGlassPrimaryContainer = Color(0x247DD3FC)
val LiquidGlassOnPrimaryContainer = Color(0xFFE0F2FE)
val LiquidGlassSecondary = Color(0xFF94A3B8)     // Muted cool slate secondary
val LiquidGlassText = Color(0xFFF1F5F9)          // Crisp high-contrast off-white ink
val LiquidGlassMuted = Color(0xFF8B97A8)         // Calm muted metadata ink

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
 * Natural Optical Frosted Glass (Default — OriginOS 7 #0D1117 canvas, 6% frosted sheets,
 * 0.5dp top specular rim, 1 calm sky-blue accent #7DD3FC).
 */
val LiquidGlassPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = LiquidGlassBgTop,
    bgBottom = LiquidGlassBgBottom,
    auroraPrimary = Color(0xFF3B82F6),
    auroraSecondary = Color(0xFF64748B),
    glassSurface = Color(0xFF151B23),
    glassElevated = Color(0xFF1E2632),
    glassBorder = Color(0x1EFFFFFF),
    glassHighlight = Color(0x38FFFFFF),
    primary = LiquidGlassPrimary,
    primaryEnd = LiquidGlassPrimaryEnd,
    primaryContainer = LiquidGlassPrimaryContainer,
    onPrimaryContainer = LiquidGlassOnPrimaryContainer,
    secondary = Color(0xFF93C5FD),
    accentMagenta = Color(0xFF94A3B8),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    textPrimary = LiquidGlassText,
    textMuted = LiquidGlassMuted,
    onPrimaryButton = Color(0xFF081826),
    navBarSurface = Color(0xEB11161F)
)

/**
 * Soft Optical Frosted Glass (OriginOS 7 Soft mode — lighter charcoal-slate canvas #151B25
 * with airier 9% frosted sheets and calm #7DD3FC accent).
 */
val ObsidianAuroraPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF151B25),
    bgBottom = Color(0xFF121822),
    auroraPrimary = Color(0xFF60A5FA),
    auroraSecondary = Color(0xFF94A3B8),
    glassSurface = Color(0xFF1E2634),
    glassElevated = Color(0xFF283244),
    glassBorder = Color(0x26FFFFFF),
    glassHighlight = Color(0x42FFFFFF),
    primary = LiquidGlassPrimary,
    primaryEnd = LiquidGlassPrimary,
    primaryContainer = Color(0x287DD3FC),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF93C5FD),
    accentMagenta = Color(0xFF94A3B8),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    textPrimary = Color(0xFFF8FAFC),
    textMuted = Color(0xFF9AA7B8),
    onPrimaryButton = Color(0xFF081826),
    navBarSurface = Color(0xEB1A2230)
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
 * AMOLED Optical Frosted Glass (OriginOS 7 AMOLED mode — pure #000000 canvas, crisp 5% frosted sheets,
 * 0.5dp top specular rim, calm #7DD3FC accent).
 */
val AmoledBlackPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    auroraPrimary = Color(0xFF000000),
    auroraSecondary = Color(0xFF000000),
    glassSurface = Color(0xFF0E1116),
    glassElevated = Color(0xFF171C23),
    glassBorder = Color(0x1CFFFFFF),
    glassHighlight = Color(0x30FFFFFF),
    primary = LiquidGlassPrimary,
    primaryEnd = LiquidGlassPrimary,
    primaryContainer = Color(0x227DD3FC),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF93C5FD),
    accentMagenta = Color(0xFF94A3B8),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    textPrimary = Color(0xFFF8FAFC),
    textMuted = Color(0xFF8B97A8),
    onPrimaryButton = Color(0xFF081826),
    navBarSurface = Color(0xF2080A0D)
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
