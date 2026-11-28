package com.example.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.database.GrantedFolderEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.OfflineUpdateState
import com.example.domain.model.UserPreferences
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeSwitchRow
import com.example.ui.components.NativeTopBar
import com.example.ui.theme.AmoledBg
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.CrystalBg
import com.example.ui.theme.CrystalPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LiquidGlassBgTop
import com.example.ui.theme.LiquidGlassPrimary
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.ObsidianBg
import com.example.utils.FormatUtils

/**
 * Native Android System Settings Layout:
 * - Zero marketing hero walls, zero squircle icon boxes, zero truncated text
 * - Clean grouped flat sections with standard 56dp inset dividers
 * - Compact single-row Privacy & Permissions entry ("Offline • 0 network permissions")
 */
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    grantedFolders: List<GrantedFolderEntity>,
    storageSummary: DeviceStorageSummary,
    whitelistCount: Int,
    trashItemCount: Int,
    vaultItemCount: Int,
    hasFullStorageAccess: Boolean,
    hasUsageAccess: Boolean,
    hasNotificationPermission: Boolean,
    isBiometricAvailable: Boolean,
    onSelectTheme: (AppThemeMode) -> Unit,
    onToggleReducedTransparency: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onTogglePerformanceMode: (Boolean) -> Unit,
    onToggleHighContrast: (Boolean) -> Unit,
    onToggleHindi: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleAlert85: (Boolean) -> Unit,
    onToggleAlert95: (Boolean) -> Unit,
    onToggleWeeklySummary: (Boolean) -> Unit,
    onToggleScheduledMonitor: (Boolean) -> Unit,
    onRequestFullStorageAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCheckStorageAlertNow: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleConfirmBeforeClean: (Boolean) -> Unit,
    onToggleSafeTrashVault: (Boolean) -> Unit,
    onSelectTrashRetentionDays: (Int) -> Unit,
    onOpenPrivacyCenter: () -> Unit,
    onOpenSmartRules: () -> Unit,
    onOpenAutomationCenter: () -> Unit = {},
    onOpenSecurityAudit: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onOpenTrashVault: () -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenDeviceHealth: () -> Unit,
    onGrantFolder: () -> Unit,
    onRevokeFolder: (String) -> Unit,
    onStartEncryptedExport: (String) -> Unit,
    onStartEncryptedImport: (String) -> Unit,
    activeAiModelLabel: String = "Bundled MobileNet V1 (Quantized)",
    offlineUpdateState: OfflineUpdateState = OfflineUpdateState(),
    updateProgress: Float? = null,
    onImportOfflineUpdate: () -> Unit = {},
    onResetOfflineUpdates: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenCleaningHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val hindi = preferences.hindiEnabled

    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }
    var showMoreThemes by remember { mutableStateOf(false) }

    val primaryThemes = remember {
        listOf(
            AppThemeMode.LIQUID_GLASS,
            AppThemeMode.CRYSTAL_LIGHT,
            AppThemeMode.EMERALD_INTELLIGENCE,
            AppThemeMode.AMOLED_BLACK,
            AppThemeMode.SYSTEM_DYNAMIC
        )
    }
    val extraThemes = remember {
        listOf(
            AppThemeMode.OBSIDIAN_AURORA,
            AppThemeMode.OBSIDIAN_PURE
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Settings", "सेटिंग्स", hindi)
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
                // SECTION 1: Privacy & Permissions (Clean 1-row Privacy Center entry — zero giant marketing banner!)
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Privacy & permissions", "गोपनीयता और अनुमतियां", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Privacy Center & Permissions", "प्राइवेसी सेंटर और अनुमतियां", hindi),
                            subtitle = "Offline • 0 network permissions • Inspect Keystore & privacy controls",
                            icon = Icons.Outlined.VerifiedUser,
                            iconTint = palette.success,
                            badgeLabel = "Offline",
                            badgeColor = palette.success,
                            onClick = onOpenPrivacyCenter,
                            testTagName = "settings_open_privacy_center"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Shared Storage Access",
                            subtitle = if (hasFullStorageAccess) {
                                "Allowed — scans shared media, Downloads, APKs & duplicates"
                            } else {
                                "Optional — grant full storage or pick individual folders below"
                            },
                            icon = Icons.Outlined.Storage,
                            iconTint = if (hasFullStorageAccess) palette.success else palette.warning,
                            trailingText = if (hasFullStorageAccess) "Allowed" else "Allow",
                            trailingTextColor = if (hasFullStorageAccess) palette.success else palette.primary,
                            onClick = onRequestFullStorageAccess,
                            testTagName = "settings_full_storage_btn"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "App Usage Access",
                            subtitle = if (hasUsageAccess) {
                                "Allowed — shows app sizes, cache estimates & unused apps"
                            } else {
                                "Optional — needed to show app cache estimates"
                            },
                            icon = Icons.Outlined.QueryStats,
                            iconTint = if (hasUsageAccess) palette.success else palette.textMuted,
                            trailingText = if (hasUsageAccess) "Allowed" else "Allow",
                            trailingTextColor = if (hasUsageAccess) palette.success else palette.primary,
                            onClick = onRequestUsageAccess,
                            testTagName = "settings_usage_access_btn"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Select Folder via Android SAF",
                            subtitle = if (grantedFolders.isEmpty()) {
                                "Grant scoped access to specific folders without broad permissions"
                            } else {
                                "${grantedFolders.size} folder(s) currently granted"
                            },
                            icon = Icons.Outlined.FolderOpen,
                            iconTint = palette.primary,
                            onClick = onGrantFolder,
                            testTagName = "settings_grant_folder_btn"
                        )

                        grantedFolders.forEach { folder ->
                            NativeInsetDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 56.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Granted ${FormatUtils.formatTimestamp(folder.grantedAtMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                IconButton(onClick = { onRevokeFolder(folder.uriString) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Revoke folder access",
                                        tint = palette.danger
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 2: Cleaning & Safety
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Cleaning & safety", "क्लीनिंग और सुरक्षा", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = FormatUtils.bilingual("Safe Trash", "सेफ़ ट्रैश", hindi),
                            subtitle = "Restore cleaned items before ${preferences.trashRetentionDays}-day auto-purge",
                            icon = Icons.Outlined.RestoreFromTrash,
                            iconTint = palette.warning,
                            trailingText = "$trashItemCount",
                            onClick = onOpenTrashVault,
                            testTagName = "settings_open_trash"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = FormatUtils.bilingual("Protected Whitelist", "सुरक्षित व्हाइटलिस्ट", hindi),
                            subtitle = "Exclude specific folders, extensions or filenames from cleanup",
                            icon = Icons.Outlined.Shield,
                            iconTint = palette.success,
                            trailingText = "$whitelistCount",
                            onClick = onOpenWhitelist,
                            testTagName = "settings_open_whitelist"
                        )
                        NativeInsetDivider()
                        NativeSwitchRow(
                            title = "Move cleaned files to Safe Trash",
                            subtitle = "Reversible delete — keeps items recoverable instead of immediate removal",
                            checked = preferences.useSafeTrashVault,
                            onCheckedChange = onToggleSafeTrashVault,
                            testTagName = "toggle_safe_trash"
                        )
                        AnimatedVisibility(visible = preferences.useSafeTrashVault) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                Text(
                                    text = "Keep for:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textMuted
                                )
                                listOf(7, 15, 30).forEach { days ->
                                    FilterChip(
                                        selected = preferences.trashRetentionDays == days,
                                        onClick = { onSelectTrashRetentionDays(days) },
                                        label = { Text("$days days") },
                                        modifier = Modifier.testTag("trash_retention_${days}d")
                                    )
                                }
                            }
                        }
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Confirm before cleaning",
                            subtitle = "Show a summary dialog before moving or deleting files",
                            checked = preferences.confirmBeforeClean,
                            onCheckedChange = onToggleConfirmBeforeClean,
                            testTagName = "toggle_confirm_clean"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Biometric App Lock",
                            subtitle = if (isBiometricAvailable) {
                                "Require fingerprint, face or device PIN when opening AI Cleaner"
                            } else {
                                "Set up a screen lock in Android Settings to enable"
                            },
                            icon = Icons.Outlined.Fingerprint,
                            checked = preferences.biometricLockEnabled,
                            enabled = isBiometricAvailable,
                            onCheckedChange = onToggleBiometricLock,
                            testTagName = "toggle_biometric_lock"
                        )
                    }
                }

                // SECTION 3: Appearance
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Appearance", "थीम और लुक", hindi))
                }
                item {
                    NativeGroupedSection {
                        primaryThemes.forEachIndexed { idx, mode ->
                            ThemeRadioRow(
                                mode = mode,
                                selected = preferences.themeMode == mode,
                                onSelect = { onSelectTheme(mode) }
                            )
                            if (idx < primaryThemes.lastIndex || showMoreThemes) {
                                NativeInsetDivider(startIndent = 56.dp)
                            }
                        }

                        AnimatedVisibility(visible = showMoreThemes) {
                            Column {
                                extraThemes.forEachIndexed { idx, mode ->
                                    ThemeRadioRow(
                                        mode = mode,
                                        selected = preferences.themeMode == mode,
                                        onSelect = { onSelectTheme(mode) }
                                    )
                                    if (idx < extraThemes.lastIndex) {
                                        NativeInsetDivider(startIndent = 56.dp)
                                    }
                                }
                            }
                        }

                        NativeInsetDivider(startIndent = 16.dp)
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMoreThemes = !showMoreThemes }
                                .padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = if (showMoreThemes) "Hide extra themes" else "More dark themes",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.primary
                            )
                        }

                        NativeInsetDivider(startIndent = 16.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = FormatUtils.bilingual("Language", "भाषा", hindi),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = preferences.appLanguage == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.nativeLabel) },
                                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                                    )
                                }
                            }
                        }
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Reduced motion",
                            subtitle = "Minimize animations and transitions",
                            checked = preferences.reducedMotion,
                            onCheckedChange = onToggleReducedMotion,
                            testTagName = "toggle_reduced_motion"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "High contrast",
                            subtitle = "Stronger text and divider contrast for readability",
                            checked = preferences.highContrast,
                            onCheckedChange = onToggleHighContrast,
                            testTagName = "toggle_high_contrast"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Performance mode",
                            subtitle = "Simplify visual effects on older devices",
                            checked = preferences.performanceMode,
                            onCheckedChange = onTogglePerformanceMode,
                            testTagName = "toggle_performance_mode"
                        )
                    }
                }

                // SECTION 4: Notifications & Schedule
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Notifications & schedule", "नोटिफिकेशन और शेड्यूल", hindi))
                }
                item {
                    NativeGroupedSection {
                        if (!hasNotificationPermission) {
                            NativeListRow(
                                title = "Allow Storage Alert Notifications",
                                subtitle = "Required on Android 13+ for low-storage reminders",
                                icon = Icons.Outlined.NotificationsActive,
                                iconTint = palette.warning,
                                trailingText = "Allow",
                                trailingTextColor = palette.primary,
                                onClick = onRequestNotificationPermission,
                                testTagName = "settings_req_notif_btn"
                            )
                            NativeInsetDivider()
                        }
                        NativeSwitchRow(
                            title = "Background storage monitor",
                            subtitle = "Runs periodically when Android allows to record local snapshots",
                            checked = preferences.scheduledMonitorEnabled,
                            onCheckedChange = onToggleScheduledMonitor,
                            testTagName = "toggle_scheduled_monitor"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Alert above 85% used",
                            subtitle = "Reminder when storage is getting low",
                            checked = preferences.alert85Enabled,
                            onCheckedChange = onToggleAlert85,
                            testTagName = "toggle_alert_85"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Critical warning above 95% used",
                            subtitle = "High-priority alert when storage is nearly full",
                            checked = preferences.alert95Enabled,
                            onCheckedChange = onToggleAlert95,
                            testTagName = "toggle_alert_95"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeSwitchRow(
                            title = "Weekly storage summary",
                            subtitle = "Once-a-week local overview notification",
                            checked = preferences.weeklySummaryEnabled,
                            onCheckedChange = onToggleWeeklySummary,
                            testTagName = "toggle_weekly_summary"
                        )
                        NativeInsetDivider(startIndent = 16.dp)
                        NativeListRow(
                            title = "Check storage alert now",
                            subtitle = "Test local notification thresholds right away",
                            icon = Icons.Outlined.NotificationsActive,
                            iconTint = palette.primary,
                            onClick = onCheckStorageAlertNow,
                            testTagName = "settings_check_alert_now_btn"
                        )
                    }
                }

                // SECTION 5: Offline AI & Backups
                item {
                    NativeSectionHeader(FormatUtils.bilingual("Offline AI & backups", "ऑफ़लाइन AI और बैकअप", hindi))
                }
                item {
                    NativeGroupedSection(modifier = Modifier.testTag("settings_offline_updates_card")) {
                        NativeListRow(
                            title = "Import Offline AI Model / Rules",
                            subtitle = buildString {
                                append("Active: $activeAiModelLabel")
                                if (offlineUpdateState.hasAnyCustomPack) {
                                    append(" • Custom pack active")
                                }
                            },
                            icon = Icons.Outlined.UploadFile,
                            iconTint = palette.primary,
                            onClick = if (updateProgress == null) onImportOfflineUpdate else null,
                            testTagName = "settings_import_offline_update_btn"
                        )
                        if (updateProgress != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 56.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { updateProgress.coerceIn(0f, 1f) },
                                    color = palette.primary,
                                    trackColor = palette.glassElevated,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Validating & applying offline pack… ${(updateProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primary
                                )
                            }
                        }
                        if (offlineUpdateState.hasAnyCustomPack) {
                            NativeInsetDivider()
                            NativeListRow(
                                title = "Reset AI Model to Default",
                                subtitle = "Restore bundled quantized MobileNet V1 model",
                                icon = Icons.Outlined.RestartAlt,
                                iconTint = palette.warning,
                                onClick = if (updateProgress == null) onResetOfflineUpdates else null,
                                testTagName = "settings_reset_offline_updates_btn"
                            )
                        }
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Export Encrypted Backup",
                            subtitle = "Save settings & history as AES-256-GCM local file",
                            icon = Icons.Outlined.Backup,
                            iconTint = palette.success,
                            onClick = { backupPassphrase = ""; showExportDialog = true },
                            testTagName = "settings_export_backup_btn"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Restore Encrypted Backup",
                            subtitle = "Import a previously exported local backup file",
                            icon = Icons.Outlined.Download,
                            iconTint = palette.textMuted,
                            onClick = { backupPassphrase = ""; showImportDialog = true },
                            testTagName = "settings_import_backup_btn"
                        )
                    }
                }

                // SECTION 6: About
                item {
                    NativeSectionHeader(FormatUtils.bilingual("About", "ऐप के बारे में", hindi))
                }
                item {
                    NativeGroupedSection {
                        NativeListRow(
                            title = "About AI Cleaner",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} • Developed by Shahanur • Open Source Licenses",
                            icon = Icons.Outlined.Info,
                            iconTint = palette.primary,
                            onClick = onOpenAbout,
                            testTagName = "settings_open_about_btn"
                        )
                        NativeInsetDivider()
                        NativeListRow(
                            title = "Cleaning History & PDF Reports",
                            subtitle = "${FormatUtils.formatBytes(storageSummary.usedBytes)} used of ${FormatUtils.formatBytes(storageSummary.totalBytes)}",
                            icon = Icons.Outlined.History,
                            iconTint = palette.textMuted,
                            onClick = onOpenCleaningHistory,
                            testTagName = "settings_open_history_btn"
                        )
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Encrypt Local Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose a passphrase to encrypt your local backup file with AES-256-GCM:")
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Passphrase (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = backupPassphrase.length >= 4,
                    onClick = {
                        val pass = backupPassphrase
                        showExportDialog = false
                        onStartEncryptedExport(pass)
                    }
                ) { Text("Choose Save Location") }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Restore Encrypted Backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the passphrase used when creating the backup. Restoring will replace current local scan history and preferences.")
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Backup Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = backupPassphrase.isNotBlank(),
                    onClick = {
                        val pass = backupPassphrase
                        showImportDialog = false
                        onStartEncryptedImport(pass)
                    }
                ) { Text("Select Backup File") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ThemeRadioRow(
    mode: AppThemeMode,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val swatchBg = when (mode) {
        AppThemeMode.CRYSTAL_LIGHT -> CrystalBg
        AppThemeMode.LIQUID_GLASS -> LiquidGlassBgTop
        AppThemeMode.OBSIDIAN_AURORA -> ObsidianBg
        AppThemeMode.EMERALD_INTELLIGENCE -> EmeraldBg
        AppThemeMode.AMOLED_BLACK -> AmoledBg
        AppThemeMode.OBSIDIAN_PURE -> Color.Black
        AppThemeMode.SYSTEM_DYNAMIC -> palette.glassElevated
    }
    val swatchAccent = when (mode) {
        AppThemeMode.CRYSTAL_LIGHT -> CrystalPrimary
        AppThemeMode.LIQUID_GLASS -> LiquidGlassPrimary
        AppThemeMode.OBSIDIAN_AURORA -> AuroraCyan
        AppThemeMode.EMERALD_INTELLIGENCE -> EmeraldPrimary
        AppThemeMode.AMOLED_BLACK -> AuroraCyan
        AppThemeMode.OBSIDIAN_PURE -> AuroraCyan
        AppThemeMode.SYSTEM_DYNAMIC -> palette.primary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onSelect)
            .testTag("theme_${mode.id}")
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(swatchBg)
                .border(
                    width = 2.dp,
                    color = if (mode == AppThemeMode.LIQUID_GLASS) Color(0xFF7DD3FC) else swatchAccent,
                    shape = CircleShape
                )
        ) {
            Box(
                modifier = Modifier
                    .size(if (mode == AppThemeMode.LIQUID_GLASS) 10.dp else 8.dp)
                    .clip(CircleShape)
                    .background(swatchAccent)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mode.displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        RadioButton(
            selected = selected,
            onClick = onSelect
        )
    }
}
