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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class SurfaceStyleOption(
    val mode: AppThemeMode,
    val label: String
)

/**
 * Tab 5 — Settings (Clean Configuration — Optical Frosted Glass Layout):
 * - 3 grouped frosted sheets with 12sp uppercase muted headers, monochrome icons & 0.5dp hairlines:
 *   PERMISSIONS (All files access, Linked SAF folders, Usage access, Privacy & data),
 *   SAFETY (Move to Safe Trash, single-line 7d | 15d | 30d Retention pill, Protected list,
 *           Confirm before clean, App lock),
 *   APPEARANCE (single-line Soft | Natural | AMOLED Surface style pill, Language, About Ai Cleaner)
 * - Zero duplicate left theme circles, zero wrapped retention pills, zero duplicated Safe Trash /
 *   Private Vault / Automation / History rows, zero jargon.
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

    val surfaceOptions = remember {
        listOf(
            SurfaceStyleOption(AppThemeMode.OBSIDIAN_AURORA, "Soft"),
            SurfaceStyleOption(AppThemeMode.LIQUID_GLASS, "Natural"),
            SurfaceStyleOption(AppThemeMode.AMOLED_BLACK, "AMOLED")
        )
    }

    val activeSurfaceMode = when (preferences.themeMode) {
        AppThemeMode.OBSIDIAN_AURORA, AppThemeMode.CRYSTAL_LIGHT -> AppThemeMode.OBSIDIAN_AURORA
        AppThemeMode.AMOLED_BLACK, AppThemeMode.OBSIDIAN_PURE -> AppThemeMode.AMOLED_BLACK
        else -> AppThemeMode.LIQUID_GLASS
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
                            // Retention: single-line 7d | 15d | 30d segmented pill (never wraps)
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
                                SegmentedPillControl(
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

                // 3. APPEARANCE
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NativeSectionHeader(FormatUtils.bilingual("Appearance", "दिखावट", hindi))
                        NativeGroupedSection {
                            // Surface style: single-line Soft | Natural | AMOLED segmented pill
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = FormatUtils.bilingual("Surface style", "सरफेस स्टाइल", hindi),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                                SegmentedPillControl(
                                    options = surfaceOptions.map { it.label },
                                    selectedIndex = surfaceOptions.indexOfFirst { it.mode == activeSurfaceMode }.coerceAtLeast(0),
                                    enabled = true,
                                    fullWidth = true,
                                    testTags = surfaceOptions.map { "theme_${it.mode.id}" },
                                    onSelect = { idx -> onSelectTheme(surfaceOptions[idx].mode) }
                                )
                            }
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
            }
        }
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = {
                Text(
                    text = FormatUtils.bilingual("Language", "भाषा", hindi),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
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
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}

@Composable
private fun SegmentedPillControl(
    options: List<String>,
    selectedIndex: Int,
    enabled: Boolean,
    testTags: List<String>,
    onSelect: (Int) -> Unit,
    fullWidth: Boolean = false
) {
    val palette = LocalGlassPalette.current
    val containerShape = RoundedCornerShape(12.dp)
    val itemShape = RoundedCornerShape(9.dp)

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = (if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(containerShape)
            .background(if (palette.isDark) Color.White.copy(alpha = 0.06f) else palette.glassElevated)
            .border(
                width = 0.5.dp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else palette.glassBorder,
                shape = containerShape
            )
            .padding(3.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val isSelected = idx == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = (if (fullWidth) Modifier.weight(1f) else Modifier)
                    .height(34.dp)
                    .clip(itemShape)
                    .background(
                        if (isSelected) {
                            if (palette.isDark) Color.White.copy(alpha = 0.16f) else palette.glassSurface
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable(enabled = enabled) { onSelect(idx) }
                    .padding(horizontal = if (fullWidth) 8.dp else 12.dp)
                    .testTag(testTags.getOrElse(idx) { "seg_$idx" })
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        !enabled -> palette.textMuted.copy(alpha = 0.45f)
                        isSelected -> palette.textPrimary
                        else -> palette.textMuted
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
