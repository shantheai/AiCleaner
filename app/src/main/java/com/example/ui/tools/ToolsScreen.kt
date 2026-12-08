package com.example.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.ScanResultSummary
import com.example.ui.components.GlassIconButton
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Tab 4 — Tools (Focused Utilities — Optical Frosted Glass Layout):
 * - Top bar: "Tools" + optional outline Search icon
 * - 3 grouped frosted sheets with 12sp uppercase muted headers, monochrome 24dp outline icons,
 *   and 0.5dp hairlines: DEVICE, PRIVACY, AUTOMATION
 * - Zero cross-tab duplicates (Storage Insights, Media Compressor, File Aging, Clutter Hub removed)
 * - Zero rainbow icon tints, zero cryptographic/API jargon.
 */
@Composable
fun ToolsScreen(
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary,
    vaultItemCount: Int,
    automationRuleCount: Int,
    hindi: Boolean,
    onOpenStorageInsights: () -> Unit,
    onOpenCompressor: () -> Unit,
    onOpenFileAging: () -> Unit,
    onOpenClutterHub: () -> Unit,
    onOpenDeviceHealth: () -> Unit,
    onOpenChargingStudio: () -> Unit,
    onOpenHardwareLab: () -> Unit,
    onOpenSecurityAudit: () -> Unit,
    onOpenPrivacyToolkit: () -> Unit,
    onOpenThreatLab: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenAutomationCenter: () -> Unit,
    onOpenCleaningHistory: () -> Unit,
    onOpenWidgetStudio: () -> Unit = {},
    onOpenSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Tools", "टूल्स", hindi),
            actions = {
                if (onOpenSearch != null) {
                    GlassIconButton(
                        icon = Icons.Outlined.Search,
                        contentDescription = "Search tools and files",
                        onClick = onOpenSearch,
                        testTagName = "tools_search_btn"
                    )
                }
            }
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. DEVICE
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Device", "डिवाइस", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Speed test", "स्पीड टेस्ट", hindi),
                                icon = Icons.Outlined.Speed,
                                iconTint = palette.primary,
                                useIconWell = true,
                                onClick = onOpenDeviceHealth,
                                testTagName = "tools_device_health"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Battery & charging", "बैटरी और चार्जिंग", hindi),
                                icon = Icons.Outlined.BatteryChargingFull,
                                iconTint = palette.primary,
                                useIconWell = true,
                                onClick = onOpenChargingStudio,
                                testTagName = "tools_charging_studio"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Home screen widgets", "होम स्क्रीन विजेट", hindi),
                                icon = Icons.Outlined.Widgets,
                                iconTint = palette.primary,
                                useIconWell = true,
                                trailingText = FormatUtils.bilingual("3 widgets", "3 विजेट", hindi),
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenWidgetStudio,
                                testTagName = "tools_widget_studio"
                            )
                        }
                    }
                }

                // 2. PRIVACY
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Privacy", "गोपनीयता", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Permission & EXIF audit", "अनुमति और EXIF ऑडिट", hindi),
                                icon = Icons.Outlined.VerifiedUser,
                                iconTint = palette.primary,
                                useIconWell = true,
                                onClick = onOpenSecurityAudit,
                                testTagName = "tools_security_audit"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("APK & link check", "APK और लिंक जाँच", hindi),
                                icon = Icons.Outlined.Security,
                                iconTint = palette.primary,
                                useIconWell = true,
                                onClick = onOpenThreatLab,
                                testTagName = "tools_threat_lab"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Private vault", "निजी वॉल्ट", hindi),
                                icon = Icons.Outlined.Lock,
                                iconTint = palette.primary,
                                useIconWell = true,
                                trailingText = if (vaultItemCount > 0) "$vaultItemCount" else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenPrivateVault,
                                testTagName = "tools_private_vault"
                            )
                        }
                    }
                }

                // 3. AUTOMATION
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Automation", "ऑटोमेशन", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Scheduled clean", "शेड्यूल्ड क्लीन", hindi),
                                icon = Icons.Outlined.AutoMode,
                                iconTint = palette.primary,
                                useIconWell = true,
                                trailingText = if (automationRuleCount > 0) {
                                    "$automationRuleCount ${FormatUtils.bilingual("rules", "नियम", hindi)}"
                                } else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenAutomationCenter,
                                testTagName = "tools_automation_center"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Cleaning history", "सफाई इतिहास", hindi),
                                icon = Icons.Outlined.History,
                                iconTint = palette.primary,
                                useIconWell = true,
                                onClick = onOpenCleaningHistory,
                                testTagName = "tools_cleaning_history"
                            )
                        }
                    }
                }
            }
        }
    }
}
