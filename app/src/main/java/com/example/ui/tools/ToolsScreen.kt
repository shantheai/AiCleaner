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
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.ScanResultSummary
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Dedicated Tools Directory Tab:
 * Consolidates all secondary offline utilities into 4 clean, scannable native Android groups
 * so Home, Clean, Files, and Settings remain uncluttered and focused.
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
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Tools", "टूल्स", hindi),
            subtitle = FormatUtils.bilingual("Offline storage, device & privacy utilities", "ऑफ़लाइन स्टोरेज, डिवाइस और प्राइवेसी टूल्स", hindi)
        )

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Storage & Media
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Storage & media", "स्टोरेज और मीडिया", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Storage Insights & Forecast", "स्टोरेज इनसाइट्स और पूर्वानुमान", hindi),
                            subtitle = "${storageSummary.usedPercent}% used • Category breakdown & local growth trend",
                            icon = Icons.Outlined.PieChart,
                            iconTint = palette.primary,
                            onClick = onOpenStorageInsights,
                            testTagName = "tools_storage_insights"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Media Compressor", "मीडिया कंप्रेसर", hindi),
                            subtitle = "Shrink large photos & videos locally without uploading",
                            icon = Icons.Outlined.Compress,
                            iconTint = palette.primary,
                            onClick = onOpenCompressor,
                            testTagName = "tools_compressor"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("File Aging Analyzer", "पुरानी फ़ाइलों का विश्लेषण", hindi),
                            subtitle = "Find older untouched files in accessible folders",
                            icon = Icons.Outlined.Schedule,
                            iconTint = palette.warning,
                            onClick = onOpenFileAging,
                            testTagName = "tools_file_aging"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Clutter Hub", "क्लटर हब", hindi),
                            subtitle = "Review archives, voice notes & screenshots in shared folders",
                            icon = Icons.Outlined.CleaningServices,
                            iconTint = palette.warning,
                            onClick = onOpenClutterHub,
                            testTagName = "tools_clutter_hub"
                        )
                    }
                }

                // 2. Device & Battery
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Device & battery", "डिवाइस और बैटरी", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Device Health & Speed Test", "डिवाइस हेल्थ और स्पीड टेस्ट", hindi),
                            subtitle = "Live battery sensors, RAM telemetry & local storage I/O test",
                            icon = Icons.Outlined.Speed,
                            iconTint = palette.success,
                            onClick = onOpenDeviceHealth,
                            testTagName = "tools_device_health"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Battery & Charging Studio", "बैटरी और चार्जिंग स्टूडियो", hindi),
                            subtitle = "Estimated charging wattage, temperature & 7-day log",
                            icon = Icons.Outlined.BatteryChargingFull,
                            iconTint = palette.success,
                            onClick = onOpenChargingStudio,
                            testTagName = "tools_charging_studio"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Hardware Lab", "हार्डवेयर लैब", hindi),
                            subtitle = "Display, touch response & refresh-rate diagnostics",
                            icon = Icons.Outlined.Memory,
                            iconTint = palette.primary,
                            onClick = onOpenHardwareLab,
                            testTagName = "tools_hardware_lab"
                        )
                    }
                }

                // 3. Privacy & Security
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Privacy & security", "गोपनीयता और सुरक्षा", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Security Audit & Sanitizer", "सुरक्षा ऑडिट और सैनिटाइज़र", hindi),
                            subtitle = "Permission watcher, SHA-256 check & pre-sale checklist",
                            icon = Icons.Outlined.VerifiedUser,
                            iconTint = palette.warning,
                            onClick = onOpenSecurityAudit,
                            testTagName = "tools_security_audit"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Privacy Toolkit & EXIF Map", "प्राइवेसी टूलकिट और EXIF मैप", hindi),
                            subtitle = if (scanResult.sensitiveDocCandidates.isNotEmpty()) {
                                "${scanResult.sensitiveDocCandidates.size} sensitive doc(s) • Offline EXIF scrubber & map"
                            } else {
                                "Offline EXIF GPS scrubber, offline map & secure shredder"
                            },
                            icon = Icons.Outlined.PrivacyTip,
                            iconTint = palette.success,
                            onClick = onOpenPrivacyToolkit,
                            testTagName = "tools_privacy_toolkit"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Link & Threat Lab", "लिंक और थ्रेट लैब", hindi),
                            subtitle = "Offline URL inspection, APK certificates & tracker heuristics",
                            icon = Icons.Outlined.Security,
                            iconTint = palette.danger,
                            onClick = onOpenThreatLab,
                            testTagName = "tools_threat_lab"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Private Vault", "निजी वॉल्ट", hindi),
                            subtitle = "$vaultItemCount locked • Local AES-256-GCM files, notes & 2FA codes",
                            icon = Icons.Outlined.Lock,
                            iconTint = palette.secondary,
                            badgeLabel = "Experimental",
                            badgeColor = palette.warning,
                            onClick = onOpenPrivateVault,
                            testTagName = "tools_private_vault"
                        )
                    }
                }

                // 4. Automation & Reports
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Automation & reports", "ऑटोमेशन और रिपोर्ट्स", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Automation Center", "ऑटोमेशन सेंटर", hindi),
                            subtitle = if (automationRuleCount > 0) {
                                "$automationRuleCount rule(s) • Runs periodically when Android allows"
                            } else {
                                "Periodic rules for Safe Trash & empty folders"
                            },
                            icon = Icons.Outlined.AutoMode,
                            iconTint = palette.primary,
                            onClick = onOpenAutomationCenter,
                            testTagName = "tools_automation_center"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Cleaning History & PDF Reports", "क्लीनिंग हिस्ट्री और PDF रिपोर्ट", hindi),
                            subtitle = "Past scans, verified freed space & local PDF export",
                            icon = Icons.Outlined.History,
                            iconTint = palette.textMuted,
                            onClick = onOpenCleaningHistory,
                            testTagName = "tools_cleaning_history"
                        )
                    }
                }
            }
        }
    }
}
