package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.liquidglass.GlassAccordion
import com.example.ui.liquidglass.GlassAccordionItemData
import com.example.ui.liquidglass.GlassAccordionVariant
import com.example.ui.liquidglass.GlassActionButton
import com.example.ui.liquidglass.GlassActionState
import com.example.ui.liquidglass.GlassBadge
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassButtonGroup
import com.example.ui.liquidglass.GlassCard
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassGroupAction
import com.example.ui.liquidglass.GlassInput
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.liquidglass.GlassOptics
import com.example.ui.liquidglass.GlassRangeSlider
import com.example.ui.liquidglass.GlassSelect
import com.example.ui.liquidglass.GlassSlideState
import com.example.ui.liquidglass.GlassSlideToConfirm
import com.example.ui.liquidglass.GlassSlider
import com.example.ui.liquidglass.GlassSwitch
import com.example.ui.liquidglass.GlassTabs
import com.example.ui.liquidglass.GlassToast
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Interactive Liquid Glass Lab showcasing every native Jetpack Compose + AGSL Liquid Glass UI
 * primitive (Merge, Drag, Travel, Share, Part, Expand, Flip, Slide, Pinch, Swell, Rise, Float),
 * including the signature "Deploy → Deploying… → Deployed ✓" GlassActionButton demo.
 */
@Composable
fun LiquidGlassLabScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()

    // 1. Merge: Deploy -> Deploying... -> Deployed ✓
    var deployState by remember { mutableStateOf(GlassActionState.IDLE) }

    // 2. Drag: Slide-to-confirm
    var slideState by remember { mutableStateOf(GlassSlideState.IDLE) }

    // 3. Travel: GlassTabs + GlassLens
    var selectedTab by remember { mutableIntStateOf(0) }

    // 4. Share: GlassButtonGroup with reveal
    var selectedGroupId by remember { mutableStateOf("quick") }

    // 5. Part & Expand: Accordions
    var expandedTileIndex by remember { mutableIntStateOf(0) }
    var expandedPillIndex by remember { mutableIntStateOf(-1) }

    // 6. Controls
    var switchOn by remember { mutableStateOf(true) }
    var checkOn by remember { mutableStateOf(true) }
    var sliderValue by remember { mutableFloatStateOf(0.62f) }
    var rangeValue by remember { mutableStateOf(0.20f..0.82f) }

    // 7. Pinch, Swell, Rise, Float
    var inputText by remember { mutableStateOf("Aurora Glass") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var selectIndex by remember { mutableIntStateOf(0) }
    var showAlertDialog by remember { mutableStateOf(false) }
    var showToastPreview by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = "Liquid Glass Lab",
            subtitle = "Optical refraction & spring physics",
            onBack = onBack
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("liquid_glass_lab_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // SECTION 1: MERGE — GlassActionButton ("Deploy" -> "Deploying…" -> "Deployed ✓")
                item(key = "lab_merge") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Merge · Action Button")
                        GlassCard(material = GlassMaterial.CLEAR) {
                            Text(
                                text = "GlassActionButton",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Deploy to watch the separate arrow droplet melt through a gooey metaball bridge into one body of glass, flash from its center, and draw a checkmark.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassActionButton(
                                label = "Deploy",
                                pendingLabel = "Deploying…",
                                successLabel = "Deployed",
                                errorLabel = "Deploy failed",
                                state = deployState,
                                material = GlassMaterial.TINTED,
                                tintColor = Color(0xFF141B26),
                                contentColor = Color.White,
                                idleIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                                onAction = {
                                    if (deployState == GlassActionState.PENDING) return@GlassActionButton
                                    deployState = GlassActionState.PENDING
                                    scope.launch {
                                        delay(1400L)
                                        deployState = GlassActionState.SUCCESS
                                    }
                                },
                                testTagName = "glass_lab_deploy_btn"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassButtonGroup(
                                items = listOf(
                                    GlassGroupAction(
                                        id = "reset_deploy",
                                        icon = Icons.Outlined.Refresh,
                                        label = "Reset",
                                        testTagName = "glass_lab_deploy_reset_btn",
                                        onClick = { deployState = GlassActionState.IDLE }
                                    ),
                                    GlassGroupAction(
                                        id = "error_deploy",
                                        icon = Icons.Outlined.WarningAmber,
                                        label = "Simulate Error",
                                        tint = palette.danger,
                                        testTagName = "glass_lab_deploy_error_btn",
                                        onClick = { deployState = GlassActionState.ERROR }
                                    )
                                )
                            )
                        }
                    }
                }

                // SECTION 2: DRAG — GlassSlideToConfirm
                item(key = "lab_drag") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Drag · Slide to Confirm")
                        GlassCard(material = GlassMaterial.CLEAR) {
                            Text(
                                text = "GlassSlideToConfirm",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Drag the frosted thumb across the glass track. It turns into clear refracting glass while dragging and confirms at 90% release or 100% end.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            GlassSlideToConfirm(
                                label = "Slide to clean demo",
                                pendingLabel = "Cleaning…",
                                successLabel = "Cleaned",
                                errorLabel = "Retry slide",
                                state = slideState,
                                fillColor = palette.primary,
                                onConfirm = {
                                    slideState = GlassSlideState.PENDING
                                    scope.launch {
                                        delay(1100L)
                                        slideState = GlassSlideState.SUCCESS
                                    }
                                },
                                testTagName = "glass_lab_slide_confirm"
                            )
                            if (slideState == GlassSlideState.SUCCESS || slideState == GlassSlideState.ERROR) {
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Reset track",
                                    icon = Icons.Outlined.Refresh,
                                    material = GlassMaterial.CLEAR,
                                    height = 48.dp,
                                    onClick = { slideState = GlassSlideState.IDLE },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // SECTION 3: TRAVEL — GlassTabs + GlassLens + GlassBadge
                item(key = "lab_travel") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Travel & Flow · Tabs, Lens & Badges")
                        GlassTabs(
                            options = listOf("Clear", "Tinted", "Optics"),
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            testTags = listOf("glass_lab_tab_clear", "glass_lab_tab_tinted", "glass_lab_tab_optics")
                        )
                        val previewMaterial = if (selectedTab == 1) GlassMaterial.TINTED else GlassMaterial.CLEAR
                        val previewOptics = remember(palette.isDark, previewMaterial) {
                            GlassOptics.forCard(isDark = palette.isDark, material = previewMaterial)
                        }
                        GlassCard(
                            material = previewMaterial,
                            tintColor = if (selectedTab == 1) palette.primary.copy(alpha = 0.24f) else null,
                            accentRimColor = if (selectedTab == 2) palette.secondary else null
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassBadge(
                                    text = if (selectedTab == 1) "TINTED" else "CLEAR",
                                    material = GlassMaterial.TINTED,
                                    accentColor = palette.primary,
                                    icon = Icons.Outlined.AutoAwesome
                                )
                                GlassBadge(
                                    text = "AURORA",
                                    material = GlassMaterial.CLEAR,
                                    accentColor = palette.secondary,
                                    flowMarquee = true
                                )
                                GlassBadge(
                                    text = "TINT ${(previewOptics.tint * 100).roundToInt()}%",
                                    material = GlassMaterial.CLEAR,
                                    accentColor = palette.success
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Clear glass defaults to 62% dark / 85% light tint with 3dp frost and a curved Glisse bezel rim."
                                    1 -> "Tinted glass carries subtle accent wash while preserving specular bezel highlights and legible contrast."
                                    else -> "Dark surfaces pair a 45% inner rim with a crisp outer hairline; light surfaces drop borders for pure shadow lift."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // SECTION 4: SHARE — GlassButtonGroup with reveal
                item(key = "lab_share") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Share · Unified Button Group")
                        GlassCard(material = GlassMaterial.CLEAR) {
                            Text(
                                text = "One continuous body of glass — never nested lenses. Tap an icon to slide open its reveal label.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassButtonGroup(
                                items = listOf(
                                    GlassGroupAction(
                                        id = "quick",
                                        icon = Icons.Outlined.Bolt,
                                        reveal = "Quick",
                                        selected = selectedGroupId == "quick",
                                        onClick = { selectedGroupId = "quick" }
                                    ),
                                    GlassGroupAction(
                                        id = "deep",
                                        icon = Icons.Outlined.CleaningServices,
                                        reveal = "Deep",
                                        selected = selectedGroupId == "deep",
                                        onClick = { selectedGroupId = "deep" }
                                    ),
                                    GlassGroupAction(
                                        id = "safe",
                                        icon = Icons.Outlined.Security,
                                        reveal = "Safe",
                                        selected = selectedGroupId == "safe",
                                        onClick = { selectedGroupId = "safe" }
                                    ),
                                    GlassGroupAction(
                                        id = "vault",
                                        icon = Icons.Outlined.Lock,
                                        reveal = "Vault",
                                        selected = selectedGroupId == "vault",
                                        onClick = { selectedGroupId = "vault" }
                                    )
                                )
                            )
                        }
                    }
                }

                // SECTION 5: PART & EXPAND — GlassAccordion (Parting Tiles & Pill-to-Card)
                item(key = "lab_accordion") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        NativeSectionHeader("Part & Expand · Accordions")
                        GlassAccordion(
                            variant = GlassAccordionVariant.TILES,
                            expandedIndex = expandedTileIndex,
                            onExpandedChange = { expandedTileIndex = it },
                            items = listOf(
                                GlassAccordionItemData(
                                    id = "tile_1",
                                    title = "Parting Tiles Optics",
                                    subtitle = "10dp neighbor split + 2dp de-blur",
                                    trailingLabel = "AGSL",
                                    icon = Icons.Outlined.AutoAwesome
                                ) {
                                    Text(
                                        text = "When a tile expands, adjacent rows physically step 10dp away, round their facing corners, and de-blur body copy from 2dp into sharp focus.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                },
                                GlassAccordionItemData(
                                    id = "tile_2",
                                    title = "Reduced Motion & Accessibility",
                                    subtitle = "Honors GlassConfig toggles automatically",
                                    trailingLabel = "48dp+",
                                    icon = Icons.Outlined.Tune
                                ) {
                                    Text(
                                        text = "Enabling Reduced Motion, Reduced Transparency, High Contrast, or Performance Mode cleanly simplifies blur and spring bounce.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                },
                                GlassAccordionItemData(
                                    id = "tile_3",
                                    title = "Zero-Network Local Privacy",
                                    subtitle = "100% on-device storage intelligence",
                                    trailingLabel = "Offline",
                                    icon = Icons.Outlined.Security
                                ) {
                                    Text(
                                        text = "Every scan, duplicate check, and Safe Trash restore runs locally with zero INTERNET permission.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        GlassAccordion(
                            variant = GlassAccordionVariant.PILL,
                            expandedIndex = expandedPillIndex,
                            onExpandedChange = { expandedPillIndex = it },
                            items = listOf(
                                GlassAccordionItemData(
                                    id = "pill_1",
                                    title = "Pill-to-Card · Optical Lens",
                                    icon = Icons.Outlined.RocketLaunch
                                ) {
                                    Text(
                                        text = "Use the Prev / Next / Close glass toolbar in the top-right to step through pill cards.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                },
                                GlassAccordionItemData(
                                    id = "pill_2",
                                    title = "Pill-to-Card · Safe Trash",
                                    icon = Icons.Outlined.DeleteOutline
                                ) {
                                    Text(
                                        text = "Reversible cleanups move files into app-private Safe Trash before permanent purge.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            )
                        )
                    }
                }

                // SECTION 6: FLIP, CHECK & SLIDE
                item(key = "lab_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Flip, Check & Slide · Controls")
                        GlassCard(material = GlassMaterial.CLEAR) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Drag or tap GlassSwitch",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                GlassSwitch(
                                    checked = switchOn,
                                    onCheckedChange = { switchOn = it },
                                    testTagName = "glass_lab_switch"
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Self-drawing GlassCheckbox",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                GlassCheckbox(
                                    checked = checkOn,
                                    onCheckedChange = { checkOn = it },
                                    testTagName = "glass_lab_checkbox"
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Optical tint · ${(sliderValue * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = palette.primary
                            )
                            GlassSlider(
                                value = sliderValue,
                                onValueChange = { sliderValue = it },
                                testTagName = "glass_lab_slider"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "File size window · ${(rangeValue.start * 100).roundToInt()} MB – ${(rangeValue.endInclusive * 100).roundToInt()} MB",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = palette.secondary
                            )
                            GlassRangeSlider(
                                values = rangeValue,
                                onValuesChange = { rangeValue = it },
                                testTagName = "glass_lab_range_slider"
                            )
                        }
                    }
                }

                // SECTION 7: PINCH, SWELL, RISE & FLOAT
                item(key = "lab_overlays") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NativeSectionHeader("Pinch, Swell, Rise & Float")
                        GlassCard(material = GlassMaterial.CLEAR) {
                            GlassInput(
                                value = inputText,
                                onValueChange = {
                                    inputText = it
                                    inputError = null
                                },
                                placeholder = "Type to pinch clear droplet…",
                                errorMessage = inputError,
                                testTagName = "glass_lab_input"
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassSelect(
                                label = "Surface Atmosphere",
                                options = listOf("Aurora Glass (Default)", "AMOLED Glass", "Midnight Glass", "Emerald Light"),
                                selectedIndex = selectIndex,
                                onSelect = { selectIndex = it },
                                testTagName = "glass_lab_select"
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                GlassButton(
                                    text = "Shake Error",
                                    material = GlassMaterial.CLEAR,
                                    height = 48.dp,
                                    onClick = {
                                        inputError = "Example validation error — springs horizontally"
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                GlassButton(
                                    text = "Alert Dialog",
                                    material = GlassMaterial.TINTED,
                                    height = 48.dp,
                                    onClick = { showAlertDialog = true },
                                    testTagName = "glass_lab_open_dialog_btn",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassButton(
                                text = if (showToastPreview) "Hide GlassToast" else "Float GlassToast",
                                icon = Icons.Outlined.Notifications,
                                material = GlassMaterial.CLEAR,
                                height = 48.dp,
                                onClick = { showToastPreview = !showToastPreview },
                                modifier = Modifier.fillMaxWidth()
                            )
                            AnimatedVisibility(visible = showToastPreview) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    GlassToast(
                                        message = "Deployed to local Aurora Glass engine.",
                                        actionLabel = "Dismiss",
                                        onAction = { showToastPreview = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAlertDialog) {
        GlassDialog(
            onDismissRequest = { showAlertDialog = false },
            title = "Liquid Glass Alert",
            description = "Alert mode narrows to mobile sheet width (<= 320dp), blocks outside-tap dismissal, and highlights the primary or destructive action.",
            icon = Icons.Outlined.AutoAwesome,
            iconTint = palette.primary,
            alert = true
        ) {
            GlassDialogAction(
                text = "Cancel",
                variant = GlassDialogActionVariant.DEFAULT,
                onClick = { showAlertDialog = false }
            )
            GlassDialogAction(
                text = "Confirm",
                variant = GlassDialogActionVariant.SOLID,
                onClick = { showAlertDialog = false }
            )
        }
    }
}
