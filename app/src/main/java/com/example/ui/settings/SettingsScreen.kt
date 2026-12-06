package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.database.GrantedFolderEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.OfflineUpdateState
import com.example.domain.model.UserPreferences
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.NativeGroupedSection
import com.example.ui.components.NativeInsetDivider
import com.example.ui.components.NativeListRow
import com.example.ui.components.NativeSectionHeader
import com.example.ui.components.NativeSwitchRow
import com.example.ui.components.NativeTopBar
import com.example.ui.components.deepLiquidGlassSurface
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassInput
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class ThemeSwatchOption(
    val mode: AppThemeMode,
    val title: String,
    val tag: String,
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val isGlassPreview: Boolean
)

/**
 * Tab 5 — Settings (iOS 26/27 Frosted Liquid Glass Configuration):
 * - 3 grouped frosted sheets with airy uppercase headers, custom Liquid Glass switches & segmented capsules:
 *   PERMISSIONS (All files access, Linked SAF folders, Usage access, Privacy & data),
 *   SAFETY (Move to Safe Trash, 7d | 15d | 30d Retention capsule, Protected list, Confirm before clean, App lock),
 *   APPEARANCE (6-Theme Visual Swatch Gallery: Pure AMOLED Glass default, 4 Frosted Liquid Glass themes,
 *               1 Crisp Emerald Light Normal theme; Language; About Ai Cleaner)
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
    onToggleDuplicateWatch: (Boolean) -> Unit = {},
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
    activeAiModelLabel: String = "",
    offlineUpdateState: OfflineUpdateState = OfflineUpdateState(),
    updateProgress: Float? = null,
    onImportOfflineUpdate: () -> Unit = {},
    onResetOfflineUpdates: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenGlassLab: () -> Unit = {},
    onOpenCleaningHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val hindi = preferences.hindiEnabled
    var showLanguageDialog by remember { mutableStateOf(false) }
    var backupDialogMode by remember { mutableStateOf<String?>(null) } // "export" or "import"
    var backupPassphrase by remember { mutableStateOf("") }
    var backupPassphraseError by remember { mutableStateOf<String?>(null) }

    val themeSwatches = remember {
        listOf(
            ThemeSwatchOption(
                mode = AppThemeMode.LIQUID_GLASS,
                title = "Aurora Glass",
                tag = "Default",
                bgStart = Color(0xFF07162A),
                bgEnd = Color(0xFF0E6E74),
                accent = Color(0xFF67B8FF),
                isGlassPreview = true
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.AMOLED_BLACK,
                title = "AMOLED Glass",
                tag = "OLED",
                bgStart = Color(0xFF000000),
                bgEnd = Color(0xFF0A0D12),
                accent = Color(0xFF67B8FF),
                isGlassPreview = true
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.OBSIDIAN_AURORA,
                title = "Midnight Glass",
                tag = "Glass",
                bgStart = Color(0xFF0D1117),
                bgEnd = Color(0xFF1D3456),
                accent = Color(0xFF67B8FF),
                isGlassPreview = true
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.OBSIDIAN_PURE,
                title = "Soft Slate",
                tag = "Glass",
                bgStart = Color(0xFF1E293B),
                bgEnd = Color(0xFF334155),
                accent = Color(0xFF93C5FD),
                isGlassPreview = true
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.EMERALD_INTELLIGENCE,
                title = "Emerald Glass",
                tag = "Glass",
                bgStart = Color(0xFF08221B),
                bgEnd = Color(0xFF0F513D),
                accent = Color(0xFF73DFB4),
                isGlassPreview = true
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.CRYSTAL_LIGHT,
                title = "Emerald Light",
                tag = "Normal",
                bgStart = Color(0xFFF5F7FA),
                bgEnd = Color(0xFFE6F7EE),
                accent = Color(0xFF10A85B),
                isGlassPreview = false
            )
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. PERMISSIONS
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Permissions", "अनुमतियां", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("All files access", "ऑल फ़ाइल्स एक्सेस", hindi),
                                icon = Icons.Outlined.Storage,
                                iconTint = palette.textPrimary,
                                trailingText = when {
                                    !com.example.utils.PermissionHelper.supportsAllFilesAccess() -> "Android 11+ (SAF)"
                                    preferences.safOnlyMode -> "SAF-only"
                                    hasFullStorageAccess -> "Allowed"
                                    else -> "Not granted"
                                },
                                trailingTextColor = if (hasFullStorageAccess && !preferences.safOnlyMode) palette.primary else palette.textMuted,
                                onClick = onRequestFullStorageAccess,
                                testTagName = "settings_full_storage_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Linked folders (SAF)", "जुड़े फ़ोल्डर (SAF)", hindi),
                                icon = Icons.Outlined.FolderOpen,
                                iconTint = palette.textPrimary,
                                trailingText = if (grantedFolders.isNotEmpty()) "${grantedFolders.size} linked" else "Add folder",
                                trailingTextColor = if (grantedFolders.isNotEmpty()) palette.primary else palette.textMuted,
                                onClick = onGrantFolder,
                                testTagName = "settings_saf_folder_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Usage access", "उपयोग एक्सेस", hindi),
                                icon = Icons.Outlined.QueryStats,
                                iconTint = palette.textPrimary,
                                trailingText = if (hasUsageAccess) "Allowed" else "Optional",
                                trailingTextColor = if (hasUsageAccess) palette.primary else palette.textMuted,
                                onClick = onRequestUsageAccess,
                                testTagName = "settings_usage_access_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Privacy & data", "गोपनीयता और डेटा", hindi),
                                icon = Icons.Outlined.VerifiedUser,
                                iconTint = palette.textPrimary,
                                onClick = onOpenPrivacyCenter,
                                testTagName = "settings_open_privacy_center"
                            )
                        }
                    }
                }

                // 2. SAFETY
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Safety", "सुरक्षा", hindi))
                        NativeGroupedSection {
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Move to Safe Trash", "सेफ़ ट्रैश में ले जाएं", hindi),
                                checked = preferences.useSafeTrashVault,
                                onCheckedChange = onToggleSafeTrashVault,
                                testTagName = "toggle_safe_trash"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            // Retention: recessed Liquid Glass 7d | 15d | 30d capsule pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("Retention", "अवधि", hindi),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = if (preferences.useSafeTrashVault) palette.textPrimary else palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                LiquidGlassSegmentedControl(
                                    options = listOf("7d", "15d", "30d"),
                                    selectedIndex = when (preferences.trashRetentionDays) {
                                        7 -> 0
                                        15 -> 1
                                        else -> 2
                                    },
                                    enabled = preferences.useSafeTrashVault,
                                    testTags = listOf("trash_retention_7d", "trash_retention_15d", "trash_retention_30d"),
                                    onSelect = { idx ->
                                        onSelectTrashRetentionDays(listOf(7, 15, 30)[idx])
                                    }
                                )
                            }
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = FormatUtils.bilingual("Protected list", "सुरक्षित सूची", hindi),
                                icon = Icons.Outlined.Shield,
                                iconTint = palette.textPrimary,
                                trailingText = if (whitelistCount > 0) "$whitelistCount" else null,
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenWhitelist,
                                testTagName = "settings_open_whitelist"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Confirm before clean", "क्लीन से पहले पुष्टि करें", hindi),
                                checked = preferences.confirmBeforeClean,
                                onCheckedChange = onToggleConfirmBeforeClean,
                                testTagName = "toggle_confirm_clean"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("App lock", "ऐप लॉक", hindi),
                                icon = Icons.Outlined.Fingerprint,
                                iconTint = palette.textPrimary,
                                checked = preferences.biometricLockEnabled,
                                enabled = isBiometricAvailable,
                                onCheckedChange = onToggleBiometricLock,
                                testTagName = "toggle_biometric_lock"
                            )
                        }
                    }
                }

                // 3. APPEARANCE (Curated 6-Theme Visual Swatch Gallery)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Appearance", "दिखावट", hindi))
                        NativeGroupedSection {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = FormatUtils.bilingual("Theme & surface style", "थीम और सरफेस स्टाइल", hindi),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = preferences.themeMode.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primary,
                                        maxLines = 1
                                    )
                                }

                                // 2 x 3 Swatch Grid: 1 Pure AMOLED Glass + 4 Frosted Glass + 1 Normal Light
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    themeSwatches.chunked(2).forEach { pair ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            pair.forEach { option ->
                                                ThemeSwatchTile(
                                                    option = option,
                                                    isSelected = preferences.themeMode == option.mode,
                                                    onClick = { onSelectTheme(option.mode) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = "Liquid Glass Lab",
                                subtitle = FormatUtils.bilingual(
                                    "Interactive optics, Deploy merge button & physics",
                                    "इंटरैक्टिव ग्लास ऑप्टिक्स और फिजिक्स डेमो",
                                    hindi
                                ),
                                icon = Icons.Outlined.AutoAwesome,
                                iconTint = palette.primary,
                                trailingText = "Explore",
                                trailingTextColor = palette.primary,
                                onClick = onOpenGlassLab,
                                testTagName = "settings_open_glass_lab_btn"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = FormatUtils.bilingual("Language", "भाषा", hindi),
                                icon = Icons.Outlined.Language,
                                iconTint = palette.textPrimary,
                                trailingText = preferences.appLanguage.nativeLabel,
                                trailingTextColor = palette.textMuted,
                                onClick = { showLanguageDialog = true },
                                testTagName = "settings_language_row"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = "About Ai Cleaner",
                                icon = Icons.Outlined.Info,
                                iconTint = palette.textPrimary,
                                trailingText = "v${BuildConfig.VERSION_NAME}",
                                trailingTextColor = palette.textMuted,
                                onClick = onOpenAbout,
                                testTagName = "settings_open_about_btn"
                            )
                        }
                    }
                }

                // 4. ACCESSIBILITY & PERFORMANCE
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Accessibility & Performance", "सुगम्यता और प्रदर्शन", hindi))
                        NativeGroupedSection {
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Reduced transparency", "कम पारदर्शिता", hindi),
                                subtitle = FormatUtils.bilingual("Use solid surfaces for higher legibility", "बेहतर पठनीयता के लिए ठोस सतहें", hindi),
                                checked = preferences.reducedTransparency,
                                onCheckedChange = onToggleReducedTransparency,
                                testTagName = "toggle_reduced_transparency"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Reduced motion", "कम एनीमेशन", hindi),
                                subtitle = FormatUtils.bilingual("Minimize orbital and wave animations", "एनीमेशन कम करें", hindi),
                                checked = preferences.reducedMotion,
                                onCheckedChange = onToggleReducedMotion,
                                testTagName = "toggle_reduced_motion"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("High contrast", "उच्च कंट्रास्ट", hindi),
                                subtitle = FormatUtils.bilingual("Boost borders and label contrast", "बॉर्डर और टेक्स्ट कंट्रास्ट बढ़ाएं", hindi),
                                checked = preferences.highContrast,
                                onCheckedChange = onToggleHighContrast,
                                testTagName = "toggle_high_contrast"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Performance mode", "परफॉरमेंस मोड", hindi),
                                subtitle = FormatUtils.bilingual("Simplify glass blur and glow effects", "ग्लास ब्लर प्रभाव सरल करें", hindi),
                                checked = preferences.performanceMode,
                                onCheckedChange = onTogglePerformanceMode,
                                testTagName = "toggle_performance_mode"
                            )
                        }
                    }
                }

                // 5. ALERTS & MONITORING
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Alerts & Monitoring", "अलर्ट और निगरानी", hindi))
                        NativeGroupedSection {
                            if (!hasNotificationPermission) {
                                NativeListRow(
                                    title = FormatUtils.bilingual("Enable notifications", "सूचनाएं चालू करें", hindi),
                                    icon = Icons.Outlined.Notifications,
                                    iconTint = palette.warning,
                                    trailingText = "Allow",
                                    trailingTextColor = palette.primary,
                                    onClick = onRequestNotificationPermission,
                                    testTagName = "settings_request_notif_btn"
                                )
                                NativeInsetDivider(startIndent = 16.dp)
                            }
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Storage 85% alert", "स्टोरेज 85% अलर्ट", hindi),
                                checked = preferences.alert85Enabled,
                                onCheckedChange = onToggleAlert85,
                                testTagName = "toggle_alert_85"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Storage 95% critical alert", "स्टोरेज 95% गंभीर अलर्ट", hindi),
                                checked = preferences.alert95Enabled,
                                onCheckedChange = onToggleAlert95,
                                testTagName = "toggle_alert_95"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Weekly storage summary", "साप्ताहिक स्टोरेज सारांश", hindi),
                                checked = preferences.weeklySummaryEnabled,
                                onCheckedChange = onToggleWeeklySummary,
                                testTagName = "toggle_weekly_summary"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("12h background monitor", "12 घंटे बैकग्राउंड मॉनिटर", hindi),
                                subtitle = FormatUtils.bilingual("Records storage snapshots via JobScheduler", "स्टोरेज स्नैपशॉट रिकॉर्ड करता है", hindi),
                                checked = preferences.scheduledMonitorEnabled,
                                onCheckedChange = onToggleScheduledMonitor,
                                testTagName = "toggle_scheduled_monitor"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Duplicate Watch", "डुप्लीकेट वॉच", hindi),
                                subtitle = FormatUtils.bilingual(
                                    "Notifies at most once per week when new duplicates appear after cleanup",
                                    "सफाई के बाद नए डुप्लीकेट मिलने पर सप्ताह में अधिकतम एक बार अलर्ट",
                                    hindi
                                ),
                                checked = preferences.duplicateWatchEnabled,
                                onCheckedChange = onToggleDuplicateWatch,
                                testTagName = "toggle_duplicate_watch"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = FormatUtils.bilingual("Check storage alerts now", "अभी स्टोरेज अलर्ट जांचें", hindi),
                                icon = Icons.Outlined.Tune,
                                iconTint = palette.textPrimary,
                                trailingText = "${storageSummary.usedPercent}%",
                                trailingTextColor = palette.primary,
                                onClick = onCheckStorageAlertNow,
                                testTagName = "settings_check_alert_now_btn"
                            )
                        }
                    }
                }

                // 6. BACKUP & OFFLINE AI PACKAGES
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Backup & Offline AI", "बैकअप और ऑफलाइन एआई", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("Export encrypted backup", "एन्क्रिप्टेड बैकअप एक्सपोर्ट करें", hindi),
                                subtitle = FormatUtils.bilingual("AES-256-GCM settings, whitelist & rules", "AES-256-GCM सेटिंग्स और नियम", hindi),
                                icon = Icons.Outlined.Backup,
                                iconTint = palette.textPrimary,
                                onClick = {
                                    backupPassphrase = ""
                                    backupPassphraseError = null
                                    backupDialogMode = "export"
                                },
                                testTagName = "settings_export_backup_btn"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = FormatUtils.bilingual("Import encrypted backup", "एन्क्रिप्टेड बैकअप इम्पोर्ट करें", hindi),
                                subtitle = FormatUtils.bilingual("Restore from a local .enc backup file", "लोकल .enc फ़ाइल से रीस्टोर करें", hindi),
                                icon = Icons.Outlined.Restore,
                                iconTint = palette.textPrimary,
                                onClick = {
                                    backupPassphrase = ""
                                    backupPassphraseError = null
                                    backupDialogMode = "import"
                                },
                                testTagName = "settings_import_backup_btn"
                            )
                            NativeInsetDivider(startIndent = 16.dp)
                            NativeListRow(
                                title = FormatUtils.bilingual("Offline AI model update", "ऑफलाइन एआई मॉडल अपडेट", hindi),
                                subtitle = activeAiModelLabel.ifBlank { "Bundled MobileNet V1 (Quantized)" },
                                icon = Icons.Outlined.CloudOff,
                                iconTint = palette.textPrimary,
                                trailingText = if (offlineUpdateState.hasCustomModel) "Custom" else "Import",
                                trailingTextColor = palette.primary,
                                onClick = onImportOfflineUpdate,
                                testTagName = "settings_import_offline_update_btn"
                            )
                            if (updateProgress != null) {
                                LinearProgressIndicator(
                                    progress = { updateProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            if (offlineUpdateState.hasAnyCustomPack) {
                                NativeInsetDivider(startIndent = 16.dp)
                                NativeListRow(
                                    title = FormatUtils.bilingual("Reset offline updates to bundled", "ऑफलाइन अपडेट रीसेट करें", hindi),
                                    icon = Icons.Outlined.Restore,
                                    iconTint = palette.warning,
                                    onClick = onResetOfflineUpdates,
                                    testTagName = "settings_reset_offline_updates_btn"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        GlassDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = FormatUtils.bilingual("Language", "भाषा", hindi),
            icon = Icons.Outlined.Language,
            iconTint = palette.primary,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("lang_chip_${lang.code}")
                        ) {
                            RadioButton(
                                selected = preferences.appLanguage == lang,
                                onClick = {
                                    onSelectLanguage(lang)
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        ) {
            GlassDialogAction(
                text = "Close",
                variant = GlassDialogActionVariant.DEFAULT,
                onClick = { showLanguageDialog = false }
            )
        }
    }

    val activeBackupMode = backupDialogMode
    if (activeBackupMode != null) {
        val isExport = activeBackupMode == "export"
        GlassDialog(
            onDismissRequest = { backupDialogMode = null },
            title = if (isExport) "Encrypt Local Backup" else "Decrypt Local Backup",
            description = if (isExport) {
                "Choose a passphrase (at least 6 characters) to encrypt your preferences, whitelist, and smart rules with AES-256-GCM."
            } else {
                "Enter the passphrase used when creating your .enc backup file."
            },
            icon = Icons.Outlined.Lock,
            iconTint = palette.primary,
            content = {
                GlassInput(
                    value = backupPassphrase,
                    onValueChange = {
                        backupPassphrase = it
                        backupPassphraseError = null
                    },
                    placeholder = "Passphrase (min 6 chars)",
                    leadingIcon = Icons.Outlined.Lock,
                    errorMessage = backupPassphraseError,
                    visualTransformation = PasswordVisualTransformation(),
                    testTagName = "settings_backup_passphrase_input"
                )
            }
        ) {
            GlassDialogAction(
                text = "Cancel",
                variant = GlassDialogActionVariant.DEFAULT,
                onClick = { backupDialogMode = null }
            )
            GlassDialogAction(
                text = if (isExport) "Save Backup" else "Select File",
                variant = GlassDialogActionVariant.SOLID,
                onClick = {
                    if (backupPassphrase.length < 6) {
                        backupPassphraseError = "Passphrase must be at least 6 characters."
                    } else {
                        val pass = backupPassphrase
                        backupDialogMode = null
                        if (isExport) onStartEncryptedExport(pass) else onStartEncryptedImport(pass)
                    }
                },
                testTagName = "settings_backup_confirm_btn"
            )
        }
    }
}

@Composable
private fun ThemeSwatchTile(
    option: ThemeSwatchOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val config = LocalGlassConfig.current
    val useGlass = palette.isLiquidGlass && !config.effectiveReducedTransparency
    val tileShape = RoundedCornerShape(18.dp)

    val tileModifier = if (useGlass) {
        modifier.deepLiquidGlassSurface(
            shape = tileShape,
            elevated = isSelected,
            accentBorder = if (isSelected) palette.primary else null,
            borderWidth = if (isSelected) 1.5.dp else 0.75.dp
        )
    } else {
        modifier
            .clip(tileShape)
            .background(if (isSelected) palette.primaryContainer.copy(alpha = 0.55f) else palette.glassElevated)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) palette.primary else palette.glassBorder,
                shape = tileShape
            )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = tileModifier
            .minimumInteractiveComponentSize()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("theme_${option.mode.id}")
            .semantics(mergeDescendants = true) {
                selected = isSelected
                contentDescription = "${option.title}, ${option.tag} theme"
            }
    ) {
        // Mini live gradient + frosted lens preview chip
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(option.bgStart, option.bgEnd)
                    )
                )
                .border(
                    width = 1.dp,
                    color = if (option.isGlassPreview) Color.White.copy(alpha = 0.35f) else Color(0xFFCBD5E1),
                    shape = CircleShape
                )
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(option.accent)
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = if (option.isGlassPreview) 0.7f else 0.4f),
                        shape = CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = option.title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = option.tag,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) palette.primary else palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Selected",
                tint = palette.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
