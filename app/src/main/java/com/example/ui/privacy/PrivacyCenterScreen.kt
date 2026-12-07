package com.example.ui.privacy

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPasteOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.PlayComplianceAudit
import com.example.domain.model.UserPreferences
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.liquidglass.GlassSwitch
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * PART 4 — Full Privacy Center (Phase 11):
 * 4.1 Permission Transparency Dashboard (per-permission explainer + revoke/manage)
 * 4.2 Visual On-Device Data Handling Diagram (P1-9 honest no-INTERNET wording)
 * 4.3 Security Feature Toggles (FLAG_SECURE, Secure Clipboard, Auto-lock, Dead Man's Switch, SAF-only)
 * 4.4 Data Export (JSON via SAF), Keystore Alias Inventory, & Double-Confirmed Full Wipe
 * 4.5 "What This App Cannot Do" Honest Trust Builder
 */
@Composable
fun PrivacyCenterScreen(
    preferences: UserPreferences,
    hasFullStorageAccess: Boolean,
    hasUsageAccess: Boolean,
    hasNotificationPermission: Boolean,
    isBiometricAvailable: Boolean,
    hasPrimaryPin: Boolean,
    hasDuressPin: Boolean,
    keystoreAliases: List<String>,
    playComplianceAudit: PlayComplianceAudit = PlayComplianceAudit(),
    onBack: () -> Unit,
    onManageStoragePermission: () -> Unit,
    onManageUsagePermission: () -> Unit,
    onManageNotificationPermission: () -> Unit,
    onOpenAppSystemSettings: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onToggleSafOnlyMode: (Boolean) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onSelectClipboardAutoClearSec: (Int) -> Unit,
    onSelectAutoLockTimeoutSec: (Int) -> Unit,
    onSelectDeadManSwitchDays: (Int) -> Unit,
    onToggleIntruderLog: (Boolean) -> Unit,
    onExportJsonData: () -> Unit,
    onWipeAllAppData: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalGlassPalette.current
    val hindi = preferences.hindiEnabled
    val networkAudit = remember(context) { auditRuntimeNetworkPermissions(context) }
    var showKeystoreDialog by remember { mutableStateOf(false) }
    var wipeConfirmStep by remember { mutableStateOf(0) } // 0 = closed, 1 = first warn, 2 = final confirm
    var pendingDeadManDays by remember { mutableStateOf<Int?>(null) }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "privacy_center_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Privacy Center", "प्राइवेसी सेंटर", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "No INTERNET permission — cannot transmit over the network.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.success
                        )
                    }
                }
            }

            // Google Play Store Launch & Policy Readiness Verification Card
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    accentBorder = palette.primary.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_play_readiness_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = Icons.Rounded.VerifiedUser,
                            tint = palette.primary,
                            contentDescription = "Google Play Launch Readiness",
                            containerSize = 42.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Play Policy & Release Audit",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Live on-device verification for Play Console submission",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val checks = listOf(
                        "Zero-Network Manifest (No INTERNET permission)" to playComplianceAudit.zeroNetworkManifest,
                        "No Prohibited Broad Media Permissions (Photo Picker + SAF)" to playComplianceAudit.noProhibitedMediaPermissions,
                        "Recoverable Trash Vault Safety Active" to playComplianceAudit.recoverableTrashEnabled,
                        "Prominent Storage Disclosure Dialog Enabled" to playComplianceAudit.prominentDisclosureReady,
                        "Release R8 Code & Resource Shrinking Configured" to playComplianceAudit.r8ReleaseShrinkingEnabled,
                        "Hardware-Backed Keystore Vault Ready" to playComplianceAudit.hardwareKeystoreReady
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        checks.forEach { (label, passed) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (passed) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = if (passed) "Verified" else "Attention needed",
                                    tint = if (passed) palette.success else palette.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sync Architecture: ${playComplianceAudit.cloudSyncBoundaryLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // Native Compose Offline Architecture Summary Card (no raster background)
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_hero_shield_banner")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = Icons.Rounded.GppGood,
                            tint = palette.success,
                            contentDescription = "Offline architecture",
                            containerSize = 44.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local-first architecture",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "No INTERNET permission in AndroidManifest.xml • Hardware-backed Android Keystore encryption for Vault items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }
            }

            // Live Runtime PackageManager Zero-Network Verification Card
            item {
                val isClean = !networkAudit.hasInternetPermission && !networkAudit.hasNetworkStatePermission
                val statusColor = if (isClean) palette.success else palette.danger
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    accentBorder = if (isClean) null else palette.danger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_live_network_audit_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(
                            icon = if (isClean) Icons.Rounded.VerifiedUser else Icons.Rounded.Warning,
                            tint = statusColor,
                            contentDescription = "Live zero-network verification"
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Live Manifest Permission Audit",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (isClean) {
                                    "Verified offline: this installed APK declares zero INTERNET and zero ACCESS_NETWORK_STATE permissions."
                                } else {
                                    "Warning: network permission detected in PackageManager manifest inspection."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Checked at runtime via PackageManager.GET_PERMISSIONS • INTERNET: ${if (networkAudit.hasInternetPermission) "PRESENT" else "ABSENT"} • ACCESS_NETWORK_STATE: ${if (networkAudit.hasNetworkStatePermission) "PRESENT" else "ABSENT"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // 4.2 Visual On-Device Data Handling Diagram
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.testTag("privacy_data_diagram_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.VerifiedUser, tint = palette.success, contentDescription = "On-device data flow")
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("On-Device Data Flow", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("100% local processing. Your files never leave your device.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.glassElevated.copy(alpha = 0.55f))
                            .border(1.dp, palette.glassBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        DiagramNode("Your Device", palette.primary)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        DiagramNode("On-Device Only", palette.success)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                        DiagramNode("Trash Vault", palette.secondary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val badges = listOf(
                        "No INTERNET permission — cannot transmit over the network",
                        "No cloud sync, no analytics SDK, no ads, no forced account",
                        "Zero Contacts, SMS, or Accessibility permissions"
                    )
                    badges.forEach { text ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                }
            }

            // 4.1 Permission Centre (Master Spec §6.3)
            item {
                Text(
                    text = FormatUtils.bilingual("Permission Centre", "अनुमति केंद्र", hindi),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            }

            item {
                val supportsAllFiles = com.example.utils.PermissionHelper.supportsAllFilesAccess()
                val effectiveStatus = when {
                    !supportsAllFiles -> "ANDROID 11+ ONLY (SAF)"
                    preferences.safOnlyMode -> "PAUSED (SAF-ONLY)"
                    hasFullStorageAccess -> "GRANTED"
                    else -> "NOT GRANTED"
                }
                PermissionTransparencyCard(
                    title = "All Files Access (MANAGE_EXTERNAL_STORAGE)",
                    granted = supportsAllFiles && hasFullStorageAccess && !preferences.safOnlyMode,
                    statusLabel = effectiveStatus,
                    whyUsed = if (supportsAllFiles) {
                        "Enables full offline scanning of shared device storage for junk files, exact duplicates, obsolete APKs, empty folders, and uninstalled app leftovers."
                    } else {
                        "All Files Access requires Android 11+. On Android 7–10, AI Cleaner uses Storage Access Framework (SAF) folders and Photo Picker without requesting legacy storage permissions."
                    },
                    whatWeAccess = listOf(
                        "Shared internal storage files & folders you choose to scan locally",
                        "Empty directories and orphaned leftovers from uninstalled apps"
                    ),
                    scopedAlternative = "Prefer folder-only access? Turn on SAF-Only Fallback Mode below to scan strictly user-selected SAF folders & Android Photo Picker.",
                    whatWeNeverDo = listOf(
                        "Upload any file, photo, or filename off your device (zero INTERNET permission)",
                        "Auto-delete personal media without your explicit confirmation"
                    ),
                    actionLabel = when {
                        !supportsAllFiles -> "Select SAF Folder"
                        hasFullStorageAccess -> "Manage / Revoke"
                        else -> "Grant All Files Access"
                    },
                    onAction = onManageStoragePermission
                )
            }

            item {
                PermissionTransparencyCard(
                    title = "Usage Access (PACKAGE_USAGE_STATS)",
                    granted = hasUsageAccess,
                    statusLabel = if (hasUsageAccess) "GRANTED" else "NOT GRANTED",
                    whyUsed = "Reads official StorageStatsManager app/cache estimates and dormant-app age.",
                    whatWeAccess = listOf(
                        "App storage sizes (APK, data, cache estimates)",
                        "Last-used timestamps to highlight dormant apps (30+ days)"
                    ),
                    scopedAlternative = "Optional — App Manager still lists apps and opens Android App Info without Usage Access.",
                    whatWeNeverDo = listOf(
                        "Track your screen activity or browsing history",
                        "Transmit app usage statistics off your device"
                    ),
                    actionLabel = if (hasUsageAccess) "Manage / Revoke" else "Grant Optional Access",
                    onAction = onManageUsagePermission
                )
            }

            item {
                PermissionTransparencyCard(
                    title = "Notifications (POST_NOTIFICATIONS)",
                    granted = hasNotificationPermission,
                    statusLabel = if (hasNotificationPermission) "GRANTED" else "NOT GRANTED",
                    whyUsed = "Sends user-enabled low-storage alerts (85% / 95%) or calm weekly summaries.",
                    whatWeAccess = listOf(
                        "Local 85% / 95% low-storage alerts & optional weekly summary"
                    ),
                    scopedAlternative = "Optional — all scanning, file management, and insights work with notifications disabled.",
                    whatWeNeverDo = listOf(
                        "Send marketing spam or push notifications from a server"
                    ),
                    actionLabel = if (hasNotificationPermission) "System Settings" else "Allow Alerts",
                    onAction = if (hasNotificationPermission) onOpenAppSystemSettings else onManageNotificationPermission
                )
            }

            item {
                PermissionTransparencyCard(
                    title = "Biometric Hardware (USE_BIOMETRIC)",
                    granted = isBiometricAvailable,
                    statusLabel = if (isBiometricAvailable) "AVAILABLE" else "UNAVAILABLE",
                    whyUsed = "Protects optional App Lock and encrypted Private Media Vault access.",
                    whatWeAccess = listOf(
                        "Android BiometricPrompt confirmation for App Lock & Private Vault"
                    ),
                    scopedAlternative = "Use device PIN / Vault PIN fallback if biometric hardware is unavailable or unused.",
                    whatWeNeverDo = listOf(
                        "Read, store, or export fingerprint or face biometric templates"
                    ),
                    actionLabel = "Open Vault Security",
                    onAction = onOpenPrivateVault
                )
            }

            // 4.3 Security Hardening Toggles
            item {
                LiquidGlassCard(cornerRadius = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.Shield, tint = palette.secondary, contentDescription = "Security controls")
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Security Hardening Controls", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("All security rules stay strictly local on device", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    PrivacySwitchRow(
                        title = "SAF-Only Fallback Mode",
                        subtitle = "Restrict scans strictly to user-picked SAF folders, Photo Picker items, and app cache — bypasses All Files Access",
                        checked = preferences.safOnlyMode,
                        onCheckedChange = onToggleSafOnlyMode,
                        tag = "privacy_toggle_saf_only_mode"
                    )
                    PrivacySwitchRow(
                        title = "Screenshot & Recorder Protection (FLAG_SECURE)",
                        subtitle = "Off by default so screenshots work normally. Turn on to block screenshots, screen recording, and Recents previews across the app.",
                        checked = preferences.flagSecureEnabled,
                        onCheckedChange = onToggleFlagSecure,
                        tag = "privacy_toggle_flag_secure"
                    )
                    PrivacySwitchRow(
                        title = "Failed Vault Unlock Log (Log-Only Mode)",
                        subtitle = "Records timestamp of failed PIN attempts locally — zero hidden camera permissions",
                        checked = preferences.intruderLogEnabled,
                        onCheckedChange = onToggleIntruderLog,
                        tag = "privacy_toggle_intruder_log"
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentPasteOff, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Secure Clipboard Auto-Clear", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    }
                    Text(
                        text = "Applies only to values you copy inside Ai Cleaner (write-only; never reads your system clipboard).",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 20 to "20s", 45 to "45s").forEach { (sec, label) ->
                            GlassChip(
                                label = label,
                                selected = preferences.clipboardAutoClearSec == sec,
                                onClick = { onSelectClipboardAutoClearSec(sec) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LockClock, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Vault Background Auto-Lock", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5 to "5s", 30 to "30s", 60 to "1m", 300 to "5m").forEach { (sec, label) ->
                            GlassChip(
                                label = label,
                                selected = preferences.autoLockTimeoutSec == sec,
                                onClick = { onSelectAutoLockTimeoutSec(sec) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = palette.warning, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Vault Dead Man's Switch (Opt-in, Irreversible)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    }
                    Text(
                        text = "Disabled by default. If vault is untouched for N days, vault files are automatically overwritten & wiped.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 30 to "30d", 90 to "90d", 180 to "180d").forEach { (days, label) ->
                            GlassChip(
                                label = label,
                                selected = preferences.deadManSwitchDays == days,
                                onClick = {
                                    if (days == 0) onSelectDeadManSwitchDays(0)
                                    else pendingDeadManDays = days
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    GlassButton(
                        text = when {
                            hasPrimaryPin && hasDuressPin -> "Primary PIN + Duress Decoy PIN Active (Manage)"
                            hasPrimaryPin -> "Primary PIN Active • Configure Duress Decoy PIN"
                            else -> "Configure Primary Vault PIN & Duress Decoy PIN"
                        },
                        icon = Icons.Rounded.NoPhotography,
                        material = GlassMaterial.TINTED,
                        tintColor = palette.secondary,
                        contentColor = palette.secondary,
                        height = 48.dp,
                        onClick = onOpenPrivateVault,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "privacy_setup_duress_pin_btn"
                    )
                }
            }

            // 4.4 Data Export, Keystore Inventory & App-Owned Data Reset
            item {
                LiquidGlassCard(cornerRadius = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.Policy, tint = palette.primary, contentDescription = "Data control")
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Ai Cleaner Data & Keystore", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Export or clear data owned by Ai Cleaner only", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassButton(
                        text = "Export Settings & History (JSON via SAF)",
                        icon = Icons.Rounded.Download,
                        contentColor = palette.primary,
                        height = 46.dp,
                        onClick = onExportJsonData,
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "privacy_export_json_btn"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassButton(
                        text = "View Ai Cleaner Keystore Aliases (${keystoreAliases.size})",
                        icon = Icons.Rounded.Key,
                        contentColor = palette.textPrimary,
                        height = 46.dp,
                        onClick = { showKeystoreDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "privacy_keystore_inventory_btn"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassButton(
                        text = "Clear Ai Cleaner data",
                        icon = Icons.Rounded.DeleteForever,
                        material = GlassMaterial.TINTED,
                        tintColor = palette.danger,
                        contentColor = palette.danger,
                        height = 46.dp,
                        onClick = { wipeConfirmStep = 1 },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "privacy_wipe_all_btn"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Clears Ai Cleaner's local database, preferences, Safe Trash, and Private Vault only. Does not erase other apps or personal files outside Ai Cleaner.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }

            // 4.5 "What This App Cannot Do" Honest Trust Builder
            item {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    modifier = Modifier.testTag("privacy_honest_boundaries_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.GppGood, tint = palette.warning, contentDescription = "Honest boundaries")
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("What This App Cannot Do (Honest Boundaries)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("We never fake capabilities that stock Android does not allow.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val limits = listOf(
                        "Cannot recover files after an Android factory reset",
                        "Cannot clear other apps' cache programmatically on stock Android (opens Android Settings for you)",
                        "Cannot defeat Android full-disk / file-based encryption",
                        "Cannot scan other apps' private /data/data directories",
                        "Cannot reliably shred on flash storage (eMMC/UFS) to forensic standards due to wear-leveling & TRIM",
                        "Cannot detect all spyware (uses transparent on-device permission heuristics only)"
                    )
                    limits.forEach { line ->
                        Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 3.dp)) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.warning, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(line, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showKeystoreDialog) {
        GlassDialog(
            onDismissRequest = { showKeystoreDialog = false },
            title = "Ai Cleaner Keystore Aliases",
            icon = Icons.Rounded.Key,
            iconTint = palette.primary,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Lists Ai Cleaner's own Android Keystore alias identifiers only. Key material never leaves Android hardware Keystore:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    if (keystoreAliases.isEmpty()) {
                        Text(
                            "No Keystore aliases generated yet (created on first Vault lock).",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    } else {
                        keystoreAliases.forEach { alias ->
                            Text(
                                "• $alias",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            },
            actions = {
                GlassDialogAction(
                    text = "Close",
                    variant = GlassDialogActionVariant.SOLID,
                    onClick = { showKeystoreDialog = false }
                )
            }
        )
    }

    pendingDeadManDays?.let { d ->
        GlassDialog(
            onDismissRequest = { pendingDeadManDays = null },
            title = "Enable $d-Day Dead Man's Switch?",
            description = "Warning: If you do not unlock the Private Vault for $d consecutive days, all encrypted Vault items will be automatically overwritten and permanently unrecoverable. Are you sure?",
            icon = Icons.Rounded.Warning,
            iconTint = palette.danger,
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { pendingDeadManDays = null }
                )
                GlassDialogAction(
                    text = "Enable ($d days)",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        onSelectDeadManSwitchDays(d)
                        pendingDeadManDays = null
                    }
                )
            }
        )
    }

    if (wipeConfirmStep == 1) {
        GlassDialog(
            onDismissRequest = { wipeConfirmStep = 0 },
            title = "Clear Ai Cleaner data?",
            description = "This clears data owned by Ai Cleaner only: local scan/clean history, whitelist rules, preferences, Safe Trash items, Ai Cleaner's own Android Keystore aliases, and files/notes inside Private Vault. Your phone and files outside Ai Cleaner are not touched.",
            icon = Icons.Rounded.DeleteForever,
            iconTint = palette.danger,
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { wipeConfirmStep = 0 }
                )
                GlassDialogAction(
                    text = "Continue",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = { wipeConfirmStep = 2 }
                )
            }
        )
    } else if (wipeConfirmStep == 2) {
        GlassDialog(
            onDismissRequest = { wipeConfirmStep = 0 },
            title = "Confirm clearing Ai Cleaner data",
            description = "Items stored inside Private Vault and Safe Trash cannot be recovered once Ai Cleaner data is cleared. Continue?",
            icon = Icons.Rounded.DeleteForever,
            iconTint = palette.danger,
            alert = true,
            actions = {
                GlassDialogAction(
                    text = "Cancel",
                    onClick = { wipeConfirmStep = 0 }
                )
                GlassDialogAction(
                    text = "Clear Ai Cleaner data",
                    variant = GlassDialogActionVariant.DESTRUCTIVE,
                    onClick = {
                        wipeConfirmStep = 0
                        onWipeAllAppData()
                    }
                )
            }
        )
    }
}

@Composable
private fun DiagramNode(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

data class RuntimeNetworkPermissionAudit(
    val hasInternetPermission: Boolean,
    val hasNetworkStatePermission: Boolean
)

@Suppress("DEPRECATION")
fun auditRuntimeNetworkPermissions(context: Context): RuntimeNetworkPermissionAudit {
    return try {
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        RuntimeNetworkPermissionAudit(
            hasInternetPermission = Manifest.permission.INTERNET in requested,
            hasNetworkStatePermission = Manifest.permission.ACCESS_NETWORK_STATE in requested
        )
    } catch (_: Exception) {
        RuntimeNetworkPermissionAudit(
            hasInternetPermission = false,
            hasNetworkStatePermission = false
        )
    }
}

@Composable
private fun PermissionTransparencyCard(
    title: String,
    granted: Boolean,
    statusLabel: String,
    whyUsed: String,
    whatWeAccess: List<String>,
    scopedAlternative: String,
    whatWeNeverDo: List<String>,
    actionLabel: String,
    onAction: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val badgeColor = if (granted) palette.success else palette.warning
    LiquidGlassCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(statusLabel, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = badgeColor)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Why it's used: $whyUsed", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Data accessed:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
        whatWeAccess.forEach {
            Text("  • $it", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Scoped alternative:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondary)
        Text("  • $scopedAlternative", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        Spacer(modifier = Modifier.height(6.dp))
        Text("What we NEVER do:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.success)
        whatWeNeverDo.forEach {
            Text("  • $it", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
        Spacer(modifier = Modifier.height(10.dp))
        GlassButton(
            text = actionLabel,
            contentColor = palette.primary,
            height = 46.dp,
            onClick = onAction,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange, testTagName = tag)
    }
}
