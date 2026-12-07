package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Crystal Light Frosted Glass Theme
val CrystalBg = Color(0xFFF3F5F9)             // Crisp cool neutral light canvas
val CrystalBgDeep = Color(0xFFEAEEF5)
val CrystalGlass = Color(0xFFFFFFFF)          // Pure airy frosted glass surface
val CrystalGlassElevated = Color(0xFFEDF1F7)  // Subtle track / chip / search surface
val CrystalBorder = Color(0xFFDCE3EE)         // Crisp hairline divider & card border
val CrystalPrimary = Color(0xFF10A85B)        // Vibrant emerald green primary CTA
val CrystalPrimaryContainer = Color(0xFFE6F7EE)
val CrystalOnPrimaryContainer = Color(0xFF0A5C32)
val CrystalSecondary = Color(0xFF2563EB)      // Clean royal-blue for storage gauges & charts
val CrystalText = Color(0xFF111827)           // Deep charcoal primary ink
val CrystalMuted = Color(0xFF5A6577)          // Readable neutral secondary ink
val CrystalSuccess = Color(0xFF10A85B)        // Semantic emerald success
val CrystalWarning = Color(0xFFD97706)        // Clean accessible amber warning
val CrystalDanger = Color(0xFFDC2626)         // Crisp destructive red

// Obsidian Liquid Glass Accent & Surface Tokens (matched directly to liquidglass.onemorethink.dev)
val ObsidianCanvas = Color(0xFF0B0C0E)           // Iconic pitch-obsidian dark canvas
val ObsidianCanvasDeep = Color(0xFF08090B)       // Subtle lower obsidian depth
val ObsidianSmokeGlass = Color(0xFF191B20)       // Neutral smoked-charcoal frosted veil (zero muddy blue)
val ObsidianSmokeElevated = Color(0xFF23262E)    // Elevated neutral charcoal glass track/surface
val ObsidianPillYellow = Color(0xFFFACC15)       // Vivid golden yellow refractive pill
val ObsidianPillViolet = Color(0xFF8B2CE0)       // Vivid electric violet refractive pill
val ObsidianPillBlue = Color(0xFF1D6FF2)         // Vivid royal blue refractive pill
val ObsidianPillOrange = Color(0xFFC44916)       // Warm burnt terracotta refractive pill

val LiquidSkyPrimary = Color(0xFF60B6FF)         // Luminous sky-blue CTA, storage ring & ON switches
val LiquidSkyPrimaryEnd = Color(0xFF3B9BF6)      // Deeper sky-blue bottom refraction edge
val LiquidSkyContainer = Color(0x2A60B6FF)
val LiquidSkyOnContainer = Color(0xFFEAF5FF)
val LiquidMintSecondary = Color(0xFF5EEAD4)      // Luminous mint-cyan memory ring & bar segment
val LiquidIceMuted = Color(0xFFA1A7B3)           // Crisp neutral silver-gray secondary labels
val LiquidFrostText = Color(0xFFFAFAFC)          // Crisp high-contrast pure-white ink
val LiquidOnSkyButton = Color(0xFF061320)        // High-contrast ink on luminous sky-blue CTA

val StatusSuccess = Color(0xFF4ADE80)            // Accessible emerald mint on dark
val StatusWarning = Color(0xFFFBBF24)            // Accessible amber on dark
val StatusDanger = Color(0xFFF87171)             // Accessible coral red on dark

// Distinct semantic chart accents harmonized for dark glass & light themes
val ChartVioletDark = Color(0xFFA78BFA)          // Luminous frosted violet for Videos slice (dark)
val ChartVioletLight = Color(0xFF7C3AED)         // High-contrast violet for Videos slice (light)

// Apps Overview vibrant bento accents (layered inside Liquid Glass shells)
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
    val navBarSurface: Color
)

/**
 * 1. Crystal Light Liquid Glass Theme:
 * Crisp light canvas (#F3F5F9) with soft luminous pastel drifting pills and shadow-lifted clear glass.
 */
val CrystalLightPalette = GlassPalette(
    isDark = false,
    isLiquidGlass = true,
    bgTop = CrystalBg,
    bgBottom = CrystalBgDeep,
    auroraPrimary = Color(0xFF60A5FA),
    auroraSecondary = Color(0xFF34D399),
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
    primaryEnd = CrystalPrimary,
    primaryContainer = CrystalPrimaryContainer,
    onPrimaryContainer = CrystalOnPrimaryContainer,
    secondary = CrystalSecondary,
    accentMagenta = Color(0xFF8B5CF6),
    success = CrystalSuccess,
    warning = CrystalWarning,
    danger = CrystalDanger,
    textPrimary = CrystalText,
    textMuted = CrystalMuted,
    onPrimaryButton = Color.White,
    navBarSurface = Color(0xEBFFFFFF)
)

/**
 * 2. Pure AMOLED Frosted Liquid Glass:
 * True #000000 OLED black canvas for maximum contrast & zero background pixel draw, paired with
 * crisp smoked obsidian glass cards and razor-sharp silver-white specular rims.
 */
val AmoledBlackPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF000000),
    bgBottom = Color(0xFF000000),
    auroraPrimary = Color(0xFF000000),
    auroraSecondary = Color(0xFF000000),
    backdropPills = emptyList(),
    glassSurface = Color(0xFF121418),
    glassElevated = Color(0xFF1C1F26),
    glassBorder = Color(0x38FFFFFF),
    glassHighlight = Color(0x66FFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFFA78BFA),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = LiquidIceMuted,
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xE80A0C0F)
)

/**
 * 3. Obsidian Liquid Glass (Default — matched strictly to liquidglass.onemorethink.dev):
 * Deep #0B0C0E obsidian canvas with vivid Golden Yellow, Electric Violet, Royal Blue, and
 * Burnt Terracotta drifting pills that visibly blur inside neutral smoked-charcoal glass
 * cards and refract/stretch along every curved bezel rim.
 */
val LiquidGlassPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = ObsidianCanvas,
    bgBottom = ObsidianCanvasDeep,
    auroraPrimary = ObsidianPillBlue,
    auroraSecondary = ObsidianPillViolet,
    backdropPills = listOf(
        ObsidianPillYellow,
        ObsidianPillViolet,
        ObsidianPillBlue,
        ObsidianPillOrange
    ),
    glassSurface = ObsidianSmokeGlass,
    glassElevated = ObsidianSmokeElevated,
    glassBorder = Color(0x42FFFFFF),
    glassHighlight = Color(0x78FFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFFA78BFA),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = LiquidIceMuted,
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xD814161B)
)

/**
 * 4. Midnight Slate Liquid Glass:
 * Deep slate-obsidian (#0B0F17) with vivid cobalt, sky-blue, indigo, and cyan refracting pills.
 */
val ObsidianAuroraPalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF0B0F17),
    bgBottom = Color(0xFF080C13),
    auroraPrimary = Color(0xFF2563EB),
    auroraSecondary = Color(0xFF38BDF8),
    backdropPills = listOf(
        Color(0xFF38BDF8),
        Color(0xFF6366F1),
        Color(0xFF2563EB),
        Color(0xFF0EA5E9)
    ),
    glassSurface = Color(0xFF151923),
    glassElevated = Color(0xFF1F2533),
    glassBorder = Color(0x3DFFFFFF),
    glassHighlight = Color(0x6EFFFFFF),
    primary = LiquidSkyPrimary,
    primaryEnd = LiquidSkyPrimaryEnd,
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFF818CF8),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = Color(0xFFA0AEC0),
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xDE10141E)
)

/**
 * 5. Soft Graphite Liquid Glass:
 * Airier charcoal-graphite canvas (#14171F) with luminous periwinkle, sky, lavender & teal pills.
 */
val ObsidianPurePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF14171F),
    bgBottom = Color(0xFF10131A),
    auroraPrimary = Color(0xFF818CF8),
    auroraSecondary = Color(0xFF60A5FA),
    backdropPills = listOf(
        Color(0xFF93C5FD),
        Color(0xFFA78BFA),
        Color(0xFF60A5FA),
        Color(0xFF5EEAD4)
    ),
    glassSurface = Color(0xFF212531),
    glassElevated = Color(0xFF2B303F),
    glassBorder = Color(0x45FFFFFF),
    glassHighlight = Color(0x75FFFFFF),
    primary = Color(0xFF7CC4FF),
    primaryEnd = Color(0xFF60A5FA),
    primaryContainer = LiquidSkyContainer,
    onPrimaryContainer = LiquidSkyOnContainer,
    secondary = LiquidMintSecondary,
    accentMagenta = Color(0xFFA5B4FC),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = Color(0xFFFFFFFF),
    textMuted = Color(0xFFB4BDCB),
    onPrimaryButton = LiquidOnSkyButton,
    navBarSurface = Color(0xE01A1E28)
)

/**
 * 6. Emerald Obsidian Liquid Glass:
 * Deep pine-obsidian (#07110E) with luminous emerald, cyan, warm amber, and mint pills.
 */
val EmeraldIntelligencePalette = GlassPalette(
    isDark = true,
    isLiquidGlass = true,
    bgTop = Color(0xFF07110E),
    bgBottom = Color(0xFF050D0B),
    auroraPrimary = Color(0xFF10B981),
    auroraSecondary = Color(0xFF06B6D4),
    backdropPills = listOf(
        Color(0xFFF59E0B),
        Color(0xFF10B981),
        Color(0xFF06B6D4),
        Color(0xFF059669)
    ),
    glassSurface = Color(0xFF121D19),
    glassElevated = Color(0xFF1A2A24),
    glassBorder = Color(0x3DFFFFFF),
    glassHighlight = Color(0x6EFFFFFF),
    primary = LiquidMintSecondary,
    primaryEnd = Color(0xFF34D399),
    primaryContainer = Color(0x2A5EEAD4),
    onPrimaryContainer = Color(0xFFD8FFF7),
    secondary = LiquidSkyPrimary,
    accentMagenta = Color(0xFF6EE7B7),
    success = StatusSuccess,
    warning = StatusWarning,
    danger = StatusDanger,
    textPrimary = LiquidFrostText,
    textMuted = Color(0xFF9EBDB3),
    onPrimaryButton = Color(0xFF042016),
    navBarSurface = Color(0xDE0C1714)
)
