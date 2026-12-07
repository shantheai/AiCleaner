package com.example.ui.security

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.PermissionChangeLogEntity
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.HighPrivilegeAppInfo
import com.example.domain.model.IntegrityVerificationReport
import com.example.domain.model.ScanResultSummary
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassChip
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private enum class SecurityLabTab(val label: String) {
    WATCHER("Perm Watcher"),
    INTEGRITY("SHA-256 Integrity"),
    SANITIZER("Device Sanitizer")
}

/**
 * Phases 14 & 17 — Security Audit, SHA-256 Data Integrity Verifier & Pre-Sale Device Sanitizer:
 * - NEW-28: Permission Change Watcher (flags newly gained dangerous permissions across launches)
 * - NEW-29: High-Privilege App Monitor (Accessibility, Overlay, Notification Listener, Device Admin)
 * - NEW-21: SHA-256 Folder Integrity Verifier + CSV export via SAF
 * - NEW-34: Pre-Sale / Pre-Repair Guided Device Sanitizer + Exportable Checklist (never runs factory reset itself)
 */
@Composable
fun SecurityAuditSanitizerScreen(
    permissionChangeLogs: List<PermissionChangeLogEntity>,
    highPrivilegeApps: List<HighPrivilegeAppInfo>,
    watcherBusy: Boolean,
    scanResult: ScanResultSummary,
    vaultItemCount: Int,
    integrityReport: IntegrityVerificationReport?,
    integrityBusy: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefreshWatcher: () -> Unit,
    onClearChangeLogs: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onVerifyFolderIntegrity: (FolderSizeInfo) -> Unit,
    onExportIntegrityCsv: () -> Unit,
    onOpenPrivacyToolkit: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenAppsManager: () -> Unit,
    onOpenAndroidResetSettings: () -> Unit,
    onExportSanitizerChecklist: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var activeTab by remember { mutableStateOf(SecurityLabTab.WATCHER) }

    LaunchedEffect(Unit) {
        onRefreshWatcher()
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "security_audit_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Security & Sanitizer", "सुरक्षा और सैनिटाइज़र", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Permission Watcher • SHA-256 Integrity • Pre-Sale Device Sanitizer",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh security audit",
                        onClick = onRefreshWatcher,
                        testTagName = "security_audit_refresh_btn"
                    )
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    SecurityLabTab.entries.forEach { tab ->
                        GlassChip(
                            label = tab.label,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            testTagName = "security_tab_${tab.name.lowercase()}"
                        )
                    }
                }
            }

            when (activeTab) {
                SecurityLabTab.WATCHER -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.warning) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.AdminPanelSettings, tint = palette.warning, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Permission Change Watcher", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Compares app permissions against Room snapshots to flag newly gained sensitive permissions.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (watcherBusy) {
                                Spacer(modifier = Modifier.height(10.dp))
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = palette.primary)
                            }
                        }
                    }

                    item {
                        LiquidGlassCard(cornerRadius = 20.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Detected Escalations (${permissionChangeLogs.size})", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                if (permissionChangeLogs.isNotEmpty()) {
                                    GlassButton(
                                        text = "Clear",
                                        contentColor = palette.danger,
                                        onClick = onClearChangeLogs,
                                        height = 38.dp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            if (permissionChangeLogs.isEmpty()) {
                                Text(
                                    text = "Baseline recorded. No newly added dangerous permissions detected since the last check.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.success
                                )
                            } else {
                                permissionChangeLogs.take(15).forEach { log ->
                                    Text(
                                        text = "• ${log.appName} gained ${log.addedPermission} (${FormatUtils.formatTimestamp(log.detectedAtMs)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.warning
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "High-Privilege Apps (${highPrivilegeApps.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                    }

                    if (highPrivilegeApps.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("No user apps with active Accessibility, Overlay, Notification Listener, or Device Admin detected.", style = MaterialTheme.typography.bodySmall, color = palette.success)
                            }
                        }
                    } else {
                        items(highPrivilegeApps, key = { it.packageName }) { app ->
                            LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp, accentBorder = palette.warning) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.appName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(app.capabilities.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = palette.warning)
                                    }
                                    GlassButton(
                                        text = "Review",
                                        contentColor = palette.primary,
                                        onClick = { onOpenAppSettings(app.packageName) },
                                        height = 40.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // NEW-21: SHA-256 Data Integrity Verifier
                SecurityLabTab.INTEGRITY -> {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp, accentBorder = palette.primary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.Rounded.Fingerprint, tint = palette.primary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SHA-256 Data Integrity Verifier", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Hashes files in a folder to detect bit-rot, unexpected modifications, or missing files. Export CSV via SAF.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            if (integrityBusy) {
                                Spacer(modifier = Modifier.height(10.dp))
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = palette.primary)
                            }
                        }
                    }

                    integrityReport?.let { rep ->
                        item {
                            LiquidGlassCard(
                                cornerRadius = 22.dp,
                                accentBorder = if (rep.modifiedPaths.isEmpty() && rep.missingPaths.isEmpty()) palette.success else palette.danger
                            ) {
                                Text("Latest Check: ${rep.folderLabel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text(
                                    text = "Checked: ${rep.totalChecked} • Intact: ${rep.intactCount} • New Baseline: ${rep.newFilesRecorded} • Modified: ${rep.modifiedPaths.size} • Missing: ${rep.missingPaths.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                                rep.modifiedPaths.take(5).forEach { p ->
                                    Text("⚠ Modified: $p", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassButton(
                                    text = "Export SHA-256 Report (CSV via SAF)",
                                    icon = Icons.Rounded.Download,
                                    contentColor = palette.primary,
                                    onClick = onExportIntegrityCsv,
                                    height = 46.dp,
                                    testTagName = "integrity_export_csv_btn",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    if (scanResult.folderSummaries.isEmpty()) {
                        item {
                            LiquidGlassCard(cornerRadius = 20.dp) {
                                Text("Run AI Smart Scan first to select a scanned folder for SHA-256 integrity verification.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        items(scanResult.folderSummaries.take(15), key = { it.folderPath }) { folder ->
                            LiquidGlassCard(cornerRadius = 18.dp, contentPadding = 14.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.folderPath, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        Text("${folder.fileCount} files • ${FormatUtils.formatBytes(folder.totalBytes)}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    GlassButton(
                                        text = "Verify SHA",
                                        contentColor = palette.primary,
                                        onClick = { onVerifyFolderIntegrity(folder) },
                                        height = 40.dp
                                    )
                                }
                            }
                        }
                    }
                }

                // NEW-34: Pre-Sale / Pre-Repair Device Sanitizer
                SecurityLabTab.SANITIZER -> {
                    item {
                        LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.secondary) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Glass3DIcon(icon = Icons.AutoMirrored.Rounded.FactCheck, tint = palette.secondary, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Pre-Sale / Pre-Repair Device Sanitizer", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = "Guided privacy checklist before selling or servicing your phone. AI Cleaner NEVER triggers a factory reset automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = "Export Sanitizer Checklist Report",
                                icon = Icons.Rounded.Download,
                                onClick = onExportSanitizerChecklist,
                                testTagName = "sanitizer_export_checklist_btn"
                            )
                        }
                    }

                    item {
                        SanitizerStepCard(
                            step = "Step 1: Review Sensitive Documents & OTPs",
                            detail = "${scanResult.sensitiveDocCandidates.size} ID / financial / OTP file(s) detected in last scan.",
                            buttonLabel = "Open Privacy Lab",
                            onClick = onOpenPrivacyToolkit
                        )
                    }
                    item {
                        SanitizerStepCard(
                            step = "Step 2: Scrub Photo EXIF / GPS Metadata",
                            detail = "Strip location & camera headers from JPEGs before sharing or backing up.",
                            buttonLabel = "Open EXIF Scrubber",
                            onClick = onOpenPrivacyToolkit
                        )
                    }
                    item {
                        SanitizerStepCard(
                            step = "Step 3: Export or Wipe Private Vault",
                            detail = "$vaultItemCount encrypted file(s) currently stored inside Private Vault.",
                            buttonLabel = "Open Private Vault",
                            onClick = onOpenPrivateVault
                        )
                    }
                    item {
                        SanitizerStepCard(
                            step = "Step 4: Uninstall Personal Apps & Clear Caches",
                            detail = "Review installed user apps and remove accounts before handover.",
                            buttonLabel = "Open App Manager",
                            onClick = onOpenAppsManager
                        )
                    }
                    item {
                        LiquidGlassCard(cornerRadius = 20.dp, accentBorder = palette.warning) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = palette.warning)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Step 5: Official Android Factory Reset", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "For full resale security, sign out of Google/OEM accounts first, then use Android's official Reset Options.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassButton(
                                text = "Open Android System Settings",
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentColor = palette.warning,
                                onClick = onOpenAndroidResetSettings,
                                height = 46.dp,
                                testTagName = "sanitizer_open_reset_settings_btn",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SanitizerStepCard(
    step: String,
    detail: String,
    buttonLabel: String,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(step, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        Spacer(modifier = Modifier.height(10.dp))
        GlassButton(
            text = buttonLabel,
            icon = Icons.Rounded.CleaningServices,
            contentColor = palette.primary,
            onClick = onClick,
            height = 44.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
