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
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RestoreFromTrash
import com.example.ui.theme.AmbientCobalt
import com.example.ui.theme.AmbientViolet
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class ThemeSwatchOption(
    val mode: AppThemeMode,
    val title: String,
    val fillColor: Color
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
    onSendTestNotification: () -> Unit = {},
    onOpenWidgetStudio: () -> Unit = {},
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
                fillColor = AmbientCobalt
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.AMOLED_BLACK,
                title = "AMOLED Glass",
                fillColor = Color(0xFF0C0E16)
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.OBSIDIAN_AURORA,
                title = "Midnight Glass",
                fillColor = AmbientViolet
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.OBSIDIAN_PURE,
                title = "Soft Slate",
                fillColor = Color(0xFF32343D)
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.EMERALD_INTELLIGENCE,
                title = "Emerald Glass",
                fillColor = Color(0xFF22C55E).copy(alpha = 0.45f)
            ),
            ThemeSwatchOption(
                mode = AppThemeMode.CRYSTAL_LIGHT,
                title = "Crisp Light",
                fillColor = Color(0xFFFAF8FF)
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
                // 1. PERMISSIONS (matching settings.html)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Permissions", "अनुमतियां", hindi))
                        NativeGroupedSection {
                            NativeListRow(
                                title = FormatUtils.bilingual("All files access", "ऑल फ़ाइल्स एक्सेस", hindi),
                                icon = Icons.Outlined.FolderOpen,
                                iconTint = palette.textPrimary,
                                trailingText = when {
                                    !com.example.utils.PermissionHelper.supportsAllFilesAccess() -> "SAF"
                                    preferences.safOnlyMode -> "SAF-only"
                                    hasFullStorageAccess -> FormatUtils.bilingual("Granted", "अनुमत", hindi)
                                    else -> FormatUtils.bilingual("Not granted", "अनुमति नहीं", hindi)
                                },
                                trailingTextColor = if (hasFullStorageAccess && !preferences.safOnlyMode) palette.success else palette.textMuted,
                                showChevron = false,
                                onClick = onRequestFullStorageAccess,
                                testTagName = "settings_full_storage_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Linked folders", "जुड़े फ़ोल्डर", hindi),
                                icon = Icons.Outlined.Storage,
                                iconTint = palette.textPrimary,
                                trailingText = if (grantedFolders.isNotEmpty()) {
                                    "${grantedFolders.size} ${FormatUtils.bilingual("folders", "फ़ोल्डर", hindi)}"
                                } else {
                                    FormatUtils.bilingual("Add folder", "फ़ोल्डर जोड़ें", hindi)
                                },
                                trailingTextColor = palette.textMuted,
                                showChevron = false,
                                onClick = onGrantFolder,
                                testTagName = "settings_saf_folder_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Usage access", "उपयोग एक्सेस", hindi),
                                icon = Icons.Outlined.QueryStats,
                                iconTint = palette.textPrimary,
                                trailingText = if (hasUsageAccess) {
                                    FormatUtils.bilingual("Granted", "अनुमत", hindi)
                                } else {
                                    FormatUtils.bilingual("Optional", "वैकल्पिक", hindi)
                                },
                                trailingTextColor = if (hasUsageAccess) palette.success else palette.textMuted,
                                showChevron = false,
                                onClick = onRequestUsageAccess,
                                testTagName = "settings_usage_access_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Notifications", "सूचनाएं", hindi),
                                icon = Icons.Outlined.Notifications,
                                iconTint = palette.textPrimary,
                                trailingText = if (hasNotificationPermission) {
                                    FormatUtils.bilingual("Granted", "अनुमत", hindi)
                                } else {
                                    FormatUtils.bilingual("Allow", "अनुमति दें", hindi)
                                },
                                trailingTextColor = if (hasNotificationPermission) palette.success else palette.primary,
                                showChevron = false,
                                onClick = onRequestNotificationPermission,
                                testTagName = "settings_permissions_notif_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Privacy & data", "गोपनीयता और डेटा", hindi),
                                icon = Icons.Outlined.Shield,
                                iconTint = palette.textPrimary,
                                onClick = onOpenPrivacyCenter,
                                testTagName = "settings_open_privacy_center"
                            )
                        }
                    }
                }

                // 2. SAFETY (matching settings.html)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Safety", "सुरक्षा", hindi))
                        NativeGroupedSection {
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Move to Safe Trash", "सेफ़ ट्रैश में ले जाएं", hindi),
                                subtitle = FormatUtils.bilingual("Keep deleted files recoverable", "हटाई गई फ़ाइलें सुरक्षित रखें", hindi),
                                icon = Icons.Outlined.RestoreFromTrash,
                                iconTint = palette.textPrimary,
                                checked = preferences.useSafeTrashVault,
                                onCheckedChange = onToggleSafeTrashVault,
                                testTagName = "toggle_safe_trash"
                            )
                            NativeInsetDivider()
                            // Safe Trash retention: full-width 7d | 15d | 30d recessed pill
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("Safe Trash retention", "सेफ़ ट्रैश अवधि", hindi),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                                LiquidGlassSegmentedControl(
                                    options = listOf("7d", "15d", "30d"),
                                    selectedIndex = when (preferences.trashRetentionDays) {
                                        7 -> 0
                                        15 -> 1
                                        else -> 2
                                    },
                                    enabled = preferences.useSafeTrashVault,
                                    fullWidth = true,
                                    testTags = listOf("trash_retention_7d", "trash_retention_15d", "trash_retention_30d"),
                                    onSelect = { idx ->
                                        onSelectTrashRetentionDays(listOf(7, 15, 30)[idx])
                                    }
                                )
                            }
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Protected list", "सुरक्षित सूची", hindi),
                                icon = Icons.Outlined.VerifiedUser,
                                iconTint = palette.textPrimary,
                                trailingText = "$whitelistCount ${FormatUtils.bilingual("items", "आइटम", hindi)}",
                                trailingTextColor = palette.textMuted,
                                showChevron = false,
                                onClick = onOpenWhitelist,
                                testTagName = "settings_open_whitelist"
                            )
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Confirm before clean", "क्लीन से पहले पुष्टि करें", hindi),
                                icon = Icons.Outlined.CheckCircle,
                                iconTint = palette.textPrimary,
                                checked = preferences.confirmBeforeClean,
                                onCheckedChange = onToggleConfirmBeforeClean,
                                testTagName = "toggle_confirm_clean"
                            )
                            NativeInsetDivider()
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

                // 3. APPEARANCE (6-Theme Visual Swatch Strip, Language, About — NO Liquid Glass Lab)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Appearance", "दिखावट", hindi))
                        NativeGroupedSection {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = FormatUtils.bilingual("Liquid Glass theme", "लिक्विड ग्लास थीम", hindi),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = preferences.themeMode.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.primary,
                                        maxLines = 1
                                    )
                                }

                                // 6-Column Visual Swatch Strip matching settings.html
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    themeSwatches.forEach { option ->
                                        ThemeSwatchTile(
                                            option = option,
                                            isSelected = preferences.themeMode == option.mode,
                                            onClick = { onSelectTheme(option.mode) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Language", "भाषा", hindi),
                                icon = Icons.Outlined.Language,
                                iconTint = palette.textPrimary,
                                trailingText = preferences.appLanguage.nativeLabel,
                                trailingTextColor = palette.textMuted,
                                showChevron = false,
                                onClick = { showLanguageDialog = true },
                                testTagName = "settings_language_row"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = "About Ai Cleaner",
                                icon = Icons.Outlined.Info,
                                iconTint = palette.textPrimary,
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
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Reduced motion", "कम एनीमेशन", hindi),
                                subtitle = FormatUtils.bilingual("Minimize orbital and wave animations", "एनीमेशन कम करें", hindi),
                                checked = preferences.reducedMotion,
                                onCheckedChange = onToggleReducedMotion,
                                testTagName = "toggle_reduced_motion"
                            )
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("High contrast", "उच्च कंट्रास्ट", hindi),
                                subtitle = FormatUtils.bilingual("Boost borders and label contrast", "बॉर्डर और टेक्स्ट कंट्रास्ट बढ़ाएं", hindi),
                                checked = preferences.highContrast,
                                onCheckedChange = onToggleHighContrast,
                                testTagName = "toggle_high_contrast"
                            )
                            NativeInsetDivider()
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
                                NativeInsetDivider()
                            }
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Storage 85% alert", "स्टोरेज 85% अलर्ट", hindi),
                                checked = preferences.alert85Enabled,
                                onCheckedChange = onToggleAlert85,
                                testTagName = "toggle_alert_85"
                            )
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Storage 95% critical alert", "स्टोरेज 95% गंभीर अलर्ट", hindi),
                                checked = preferences.alert95Enabled,
                                onCheckedChange = onToggleAlert95,
                                testTagName = "toggle_alert_95"
                            )
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("Weekly storage summary", "साप्ताहिक स्टोरेज सारांश", hindi),
                                checked = preferences.weeklySummaryEnabled,
                                onCheckedChange = onToggleWeeklySummary,
                                testTagName = "toggle_weekly_summary"
                            )
                            NativeInsetDivider()
                            NativeSwitchRow(
                                title = FormatUtils.bilingual("12h background monitor", "12 घंटे बैकग्राउंड मॉनिटर", hindi),
                                subtitle = FormatUtils.bilingual("Records storage snapshots via JobScheduler", "स्टोरेज स्नैपशॉट रिकॉर्ड करता है", hindi),
                                checked = preferences.scheduledMonitorEnabled,
                                onCheckedChange = onToggleScheduledMonitor,
                                testTagName = "toggle_scheduled_monitor"
                            )
                            NativeInsetDivider()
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
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Check storage alerts now", "अभी स्टोरेज अलर्ट जांचें", hindi),
                                icon = Icons.Outlined.Tune,
                                iconTint = palette.textPrimary,
                                trailingText = "${storageSummary.usedPercent}%",
                                trailingTextColor = palette.primary,
                                onClick = onCheckStorageAlertNow,
                                testTagName = "settings_check_alert_now_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Send test notification", "टेस्ट सूचना भेजें", hindi),
                                subtitle = FormatUtils.bilingual(
                                    "Offline storage & battery status alert",
                                    "ऑफ़लाइन स्टोरेज और बैटरी स्टेटस अलर्ट",
                                    hindi
                                ),
                                icon = Icons.Outlined.Notifications,
                                iconTint = palette.primary,
                                trailingText = FormatUtils.bilingual("Test", "टेस्ट", hindi),
                                trailingTextColor = palette.primary,
                                onClick = onSendTestNotification,
                                testTagName = "settings_send_test_notif_btn"
                            )
                            NativeInsetDivider()
                            NativeListRow(
                                title = FormatUtils.bilingual("Home screen widgets", "होम स्क्रीन विजेट", hindi),
                                subtitle = FormatUtils.bilingual(
                                    "Pin Storage, Battery & Quick Hub widgets",
                                    "स्टोरेज, बैटरी और क्विक हब विजेट जोड़ें",
                                    hindi
                                ),
                                icon = Icons.Outlined.Widgets,
                                iconTint = palette.primary,
                                onClick = onOpenWidgetStudio,
                                testTagName = "settings_open_widget_studio_btn"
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
                            NativeInsetDivider()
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
                            NativeInsetDivider()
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
                                NativeInsetDivider()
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
                            com.example.ui.liquidglass.GlassRadio(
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
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(shape)
            .background(option.fillColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) palette.primary else palette.dividerColor,
                shape = shape
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag("theme_${option.mode.id}")
            .semantics {
                selected = isSelected
                contentDescription = option.title
            }
    )
}
