package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppThemeMode
import com.example.ui.theme.AiCleanerTheme
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

/**
 * Adaptive layout variants for [LiquidGlassStorageSmartCard].
 */
enum class StorageSmartCardLayout {
    /** Compact vertical tile tailored for 2-column grids (e.g., Files Hub). */
    COMPACT_GRID,

    /** Full-width horizontal row tailored for featured cleanup lists (e.g., Home). */
    EXPANDED_ROW,

    /** Automatically selects [EXPANDED_ROW] when available width >= 300.dp, otherwise [COMPACT_GRID]. */
    ADAPTIVE
}

/**
 * Semantic Material 3 color accent roles for storage categories.
 * Avoids hardcoded hex values inside UI composables.
 */
enum class StorageSmartCardAccent {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    WARNING,
    DANGER,
    NEUTRAL
}

/**
 * Immutable UI model representing a storage category inside [LiquidGlassStorageSmartCard].
 */
@Immutable
data class StorageSmartCardData(
    val title: String,
    val sizeLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: StorageSmartCardAccent = StorageSmartCardAccent.PRIMARY,
    val storageShareFraction: Float = 0f,
    val reclaimableBadge: String? = null,
    val hasScanData: Boolean = true,
    val testTag: String = "storage_smart_card"
)

@Immutable
private data class ResolvedAccentTokens(
    val accent: Color,
    val container: Color,
    val onContainer: Color
)

@Composable
private fun resolveAccentTokens(role: StorageSmartCardAccent): ResolvedAccentTokens {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalGlassPalette.current
    return when (role) {
        StorageSmartCardAccent.PRIMARY -> ResolvedAccentTokens(
            accent = scheme.primary,
            container = scheme.primaryContainer,
            onContainer = scheme.onPrimaryContainer
        )
        StorageSmartCardAccent.SECONDARY -> ResolvedAccentTokens(
            accent = scheme.secondary,
            container = scheme.secondary.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
            onContainer = scheme.secondary
        )
        StorageSmartCardAccent.TERTIARY -> ResolvedAccentTokens(
            accent = scheme.tertiary,
            container = scheme.tertiary.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
            onContainer = scheme.tertiary
        )
        StorageSmartCardAccent.WARNING -> ResolvedAccentTokens(
            accent = palette.warning,
            container = palette.warning.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
            onContainer = palette.warning
        )
        StorageSmartCardAccent.DANGER -> ResolvedAccentTokens(
            accent = scheme.error,
            container = scheme.error.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
            onContainer = scheme.error
        )
        StorageSmartCardAccent.NEUTRAL -> ResolvedAccentTokens(
            accent = scheme.onSurfaceVariant,
            container = scheme.surfaceVariant,
            onContainer = scheme.onSurfaceVariant
        )
    }
}

/**
 * Reusable Liquid Glass Storage Smart Card built on Material Design 3 color tokens.
 *
 * Features:
 * - Translucent frosted glass surface with subtle top-edge specular reflection & radial light wash
 *   when Liquid Glass mode is enabled, gracefully falling back to crisp M3 tonal surfaces on
 *   Crystal Light, Dark, AMOLED, Reduced Transparency, or High Contrast configurations.
 * - Dual adaptive layouts ([StorageSmartCardLayout.COMPACT_GRID], [StorageSmartCardLayout.EXPANDED_ROW],
 *   or [StorageSmartCardLayout.ADAPTIVE]).
 * - Clear visual hierarchy: tonal icon badge -> category title -> tabular byte size -> item subtitle
 *   -> honest reclaimable pill badge -> animated storage proportion bar.
 * - Full accessibility: >= 48dp minimum touch target, merged TalkBack semantics, tabular numerals,
 *   and reduced-motion compliance.
 */
@Composable
fun LiquidGlassStorageSmartCard(
    data: StorageSmartCardData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    layout: StorageSmartCardLayout = StorageSmartCardLayout.ADAPTIVE
) {
    if (layout == StorageSmartCardLayout.ADAPTIVE) {
        BoxWithConstraints(modifier = modifier) {
            val resolved = if (maxWidth >= 300.dp) {
                StorageSmartCardLayout.EXPANDED_ROW
            } else {
                StorageSmartCardLayout.COMPACT_GRID
            }
            LiquidGlassStorageSmartCardContent(
                data = data,
                layout = resolved,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        LiquidGlassStorageSmartCardContent(
            data = data,
            layout = layout,
            onClick = onClick,
            modifier = modifier
        )
    }
}

@Composable
private fun LiquidGlassStorageSmartCardContent(
    data: StorageSmartCardData,
    layout: StorageSmartCardLayout,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val tokens = resolveAccentTokens(data.accent)

    val useLiquidGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.effectiveReducedMotion) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "smart_card_press_scale"
    )

    val clampedShare = data.storageShareFraction.coerceIn(0f, 1f)
    val animatedShare by animateFloatAsState(
        targetValue = if (data.hasScanData) clampedShare else 0f,
        animationSpec = if (config.effectiveReducedMotion) {
            tween(durationMillis = 0)
        } else {
            tween(durationMillis = 480, easing = FastOutSlowInEasing)
        },
        label = "smart_card_share_bar"
    )

    val sharePercent = (clampedShare * 100f).roundToInt()
    val cornerRadius = if (useLiquidGlass) 20.dp else 16.dp
    val shape = RoundedCornerShape(cornerRadius)

    val spokenDescription = buildString {
        append(data.title)
        if (data.sizeLabel.isNotBlank()) {
            append(", ")
            append(data.sizeLabel)
        }
        if (data.subtitle.isNotBlank()) {
            append(", ")
            append(data.subtitle)
        }
        if (data.hasScanData) {
            append(", ")
            append(if (sharePercent < 1 && clampedShare > 0f) "under 1" else "$sharePercent")
            append(" percent of used storage")
        }
        if (!data.reclaimableBadge.isNullOrBlank()) {
            append(", ")
            append(data.reclaimableBadge)
        }
    }

    val surfaceModifier = if (useLiquidGlass) {
        val topSmoked = Color(0x8C142542)
        val midSmoked = Color(0x740B1528)
        val bottomSmoked = Color(0x8607101F)
        Modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(colors = listOf(topSmoked, midSmoked, bottomSmoked))
            )
            .drawBehind {
                // Luminous category prism bloom refracting behind the icon corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.accent.copy(alpha = 0.22f),
                            tokens.accent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, size.height * 0.20f),
                        radius = size.maxDimension * 0.68f
                    ),
                    radius = size.maxDimension * 0.68f,
                    center = Offset(size.width * 0.16f, size.height * 0.20f)
                )
                // Curved overhead glass sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f),
                            Color.White.copy(alpha = 0.02f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.44f
                    )
                )
                // Crisp top-edge specular light reflection
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.50f),
                            tokens.accent.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.09f, 1.dp.toPx()),
                    end = Offset(size.width * 0.91f, 1.dp.toPx()),
                    strokeWidth = 1.15.dp.toPx()
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.44f),
                        Color(0xFF7DD3FC).copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.07f),
                        tokens.accent.copy(alpha = 0.28f)
                    )
                ),
                shape = shape
            )
    } else {
        Modifier
            .clip(shape)
            .background(scheme.surface)
            .border(width = 1.dp, color = scheme.outlineVariant, shape = shape)
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .minimumInteractiveComponentSize()
            .then(surfaceModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = tokens.accent),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(data.testTag)
            .semantics(mergeDescendants = true) {
                contentDescription = spokenDescription
            }
            .padding(
                horizontal = if (layout == StorageSmartCardLayout.COMPACT_GRID) 14.dp else 16.dp,
                vertical = 14.dp
            )
    ) {
        if (layout == StorageSmartCardLayout.COMPACT_GRID) {
            CompactGridBody(
                data = data,
                tokens = tokens,
                animatedShare = animatedShare,
                sharePercent = sharePercent,
                clampedShare = clampedShare,
                useLiquidGlass = useLiquidGlass
            )
        } else {
            ExpandedRowBody(
                data = data,
                tokens = tokens,
                animatedShare = animatedShare,
                sharePercent = sharePercent,
                clampedShare = clampedShare,
                useLiquidGlass = useLiquidGlass
            )
        }
    }
}

@Composable
private fun CompactGridBody(
    data: StorageSmartCardData,
    tokens: ResolvedAccentTokens,
    animatedShare: Float,
    sharePercent: Int,
    clampedShare: Float,
    useLiquidGlass: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            SmartCardIconBadge(
                icon = data.icon,
                tokens = tokens,
                useLiquidGlass = useLiquidGlass
            )
            if (!data.reclaimableBadge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                ReclaimablePillBadge(
                    label = data.reclaimableBadge,
                    tokens = tokens
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = data.title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = data.sizeLabel.ifBlank { "—" },
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (data.hasScanData) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = data.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))

        StorageProportionRow(
            animatedShare = animatedShare,
            sharePercent = sharePercent,
            clampedShare = clampedShare,
            hasScanData = data.hasScanData,
            accentColor = tokens.accent,
            compact = true
        )
    }
}

@Composable
private fun ExpandedRowBody(
    data: StorageSmartCardData,
    tokens: ResolvedAccentTokens,
    animatedShare: Float,
    sharePercent: Int,
    clampedShare: Float,
    useLiquidGlass: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            SmartCardIconBadge(
                icon = data.icon,
                tokens = tokens,
                useLiquidGlass = useLiquidGlass
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = data.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!data.reclaimableBadge.isNullOrBlank()) {
                        ReclaimablePillBadge(
                            label = data.reclaimableBadge,
                            tokens = tokens
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = data.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            if (data.sizeLabel.isNotBlank()) {
                Text(
                    text = data.sizeLabel,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = scheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp)
            )
        }

        if (data.hasScanData) {
            Spacer(modifier = Modifier.height(10.dp))
            StorageProportionRow(
                animatedShare = animatedShare,
                sharePercent = sharePercent,
                clampedShare = clampedShare,
                hasScanData = true,
                accentColor = tokens.accent,
                compact = false
            )
        }
    }
}

@Composable
private fun SmartCardIconBadge(
    icon: ImageVector,
    tokens: ResolvedAccentTokens,
    useLiquidGlass: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(tokens.container)
            .then(
                if (useLiquidGlass) {
                    Modifier.border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                tokens.accent.copy(alpha = 0.24f)
                            )
                        ),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ReclaimablePillBadge(
    label: String,
    tokens: ResolvedAccentTokens
) {
    val shape = RoundedCornerShape(100.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(tokens.container)
            .border(1.dp, tokens.accent.copy(alpha = 0.24f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = tokens.onContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StorageProportionRow(
    animatedShare: Float,
    sharePercent: Int,
    clampedShare: Float,
    hasScanData: Boolean,
    accentColor: Color,
    compact: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val trackColor = scheme.surfaceVariant
    val labelText = when {
        !hasScanData -> "Scan pending"
        clampedShare <= 0f -> "0%"
        sharePercent < 1 -> "<1%"
        compact -> "$sharePercent%"
        else -> "$sharePercent% of used"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(100.dp))
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            if (hasScanData && animatedShare > 0.001f) {
                val minVisiblePx = 6.dp.toPx().coerceAtMost(size.width)
                val fillWidth = (size.width * animatedShare).coerceIn(minVisiblePx, size.width)
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(accentColor, accentColor.copy(alpha = 0.78f))
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius
                )
            }
        }
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = if (hasScanData && clampedShare > 0f) accentColor else scheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Preview(name = "Liquid Glass — Compact Grid", showBackground = true, widthDp = 380)
@Composable
private fun PreviewSmartCardLiquidGlassGrid() {
    AiCleanerTheme(themeMode = AppThemeMode.LIQUID_GLASS) {
        LiquidGlassBackground {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LiquidGlassStorageSmartCard(
                    data = StorageSmartCardData(
                        title = "Videos",
                        sizeLabel = "4.82 GB",
                        subtitle = "142 items",
                        icon = Icons.Outlined.VideoLibrary,
                        accent = StorageSmartCardAccent.SECONDARY,
                        storageShareFraction = 0.38f,
                        reclaimableBadge = "Compress"
                    ),
                    layout = StorageSmartCardLayout.COMPACT_GRID,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                LiquidGlassStorageSmartCard(
                    data = StorageSmartCardData(
                        title = "Images",
                        sizeLabel = "2.14 GB",
                        subtitle = "1,284 items",
                        icon = Icons.Outlined.Image,
                        accent = StorageSmartCardAccent.PRIMARY,
                        storageShareFraction = 0.19f,
                        reclaimableBadge = "340 MB safe"
                    ),
                    layout = StorageSmartCardLayout.COMPACT_GRID,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(name = "Crystal Light — Expanded Rows", showBackground = true, widthDp = 380)
@Composable
private fun PreviewSmartCardExpandedLight() {
    AiCleanerTheme(themeMode = AppThemeMode.CRYSTAL_LIGHT) {
        LiquidGlassBackground {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LiquidGlassStorageSmartCard(
                    data = StorageSmartCardData(
                        title = "Temporary & Residual Junk",
                        sizeLabel = "428 MB",
                        subtitle = "64 safe item(s) ready to review",
                        icon = Icons.Outlined.DeleteOutline,
                        accent = StorageSmartCardAccent.PRIMARY,
                        storageShareFraction = 0.08f,
                        reclaimableBadge = "Safe"
                    ),
                    layout = StorageSmartCardLayout.EXPANDED_ROW,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
                LiquidGlassStorageSmartCard(
                    data = StorageSmartCardData(
                        title = "Large Files",
                        sizeLabel = "4.15 GB",
                        subtitle = "18 file(s) over 20 MB",
                        icon = Icons.Outlined.Storage,
                        accent = StorageSmartCardAccent.WARNING,
                        storageShareFraction = 0.27f,
                        reclaimableBadge = "Review"
                    ),
                    layout = StorageSmartCardLayout.EXPANDED_ROW,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview(name = "Neutral Dark — Adaptive", showBackground = true, widthDp = 380)
@Composable
private fun PreviewSmartCardDark() {
    AiCleanerTheme(themeMode = AppThemeMode.OBSIDIAN_AURORA) {
        LiquidGlassBackground {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LiquidGlassStorageSmartCard(
                    data = StorageSmartCardData(
                        title = "Large Files",
                        sizeLabel = "3.64 GB",
                        subtitle = "12 file(s) over 20 MB",
                        icon = Icons.Outlined.Storage,
                        accent = StorageSmartCardAccent.WARNING,
                        storageShareFraction = 0.31f,
                        reclaimableBadge = "12 large"
                    ),
                    layout = StorageSmartCardLayout.ADAPTIVE,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
