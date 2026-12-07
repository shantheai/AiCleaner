package com.example.ui.storage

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.OtherFileExplanation
import com.example.domain.model.OtherFileSafetyHint
import com.example.domain.model.ScannedFile
import com.example.scanner.OtherFileExplainer
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.NativeTopBar
import com.example.ui.liquidglass.GlassBadge
import com.example.ui.liquidglass.GlassButton
import com.example.ui.liquidglass.GlassCheckbox
import com.example.ui.liquidglass.GlassDialog
import com.example.ui.liquidglass.GlassDialogAction
import com.example.ui.liquidglass.GlassDialogActionVariant
import com.example.ui.liquidglass.GlassMaterial
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils
import com.example.utils.HonestMotivationFormatter

/**
 * Dedicated internal-only "Demystify Other" screen.
 * Explains FileCategory.OTHER items using binary MagicBytesDetector headers + extension/folder rules,
 * automatically excludes protected OS/hidden/keystore/database sidecar files, and lets users safely
 * review or whitelist items before moving chosen files to Safe Trash.
 */
@Composable
fun DemystifyOtherScreen(
    summary: OtherFileExplainer.InspectionSummary,
    isLoading: Boolean,
    useSafeTrashVault: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRunSmartScan: () -> Unit,
    onProtectFile: (ScannedFile) -> Unit,
    onCleanSelectedIds: (Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var selectedIds by remember(summary.removableItems) { mutableStateOf<Set<String>>(emptySet()) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val selectedItems = remember(summary.removableItems, selectedIds) {
        summary.removableItems.filter { it.file.id in selectedIds }
    }
    val selectedBytes = remember(selectedItems) { selectedItems.sumOf { it.file.sizeBytes } }

    Column(modifier = modifier.fillMaxSize()) {
        NativeTopBar(
            title = FormatUtils.bilingual("Demystify \"Other\"", "\"अन्य\" स्टोरेज समझें", hindi),
            subtitle = FormatUtils.bilingual(
                "Binary header inspection • Largest first",
                "बाइनरी हेडर जांच • सबसे बड़ी पहले",
                hindi
            ),
            onBack = onBack,
            actions = {
                GlassIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = FormatUtils.bilingual("Refresh inspection", "फिर से जांचें", hindi),
                    onClick = onRefresh,
                    testTagName = "demystify_other_refresh_btn"
                )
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Banner Card
                item(key = "demystify_summary") {
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        elevated = true,
                        accentBorder = palette.primary,
                        modifier = Modifier.testTag("demystify_other_summary_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Reviewable \"Other\" files",
                                        "जांच योग्य \"अन्य\" फ़ाइलें",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatBytes(summary.totalRemovableBytes),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "${summary.removableItems.size} ${FormatUtils.bilingual("items ranked largest-first", "फ़ाइलें (सबसे बड़ी पहले)", hindi)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                            if (summary.removableItems.isNotEmpty()) {
                                GlassButton(
                                    text = if (selectedIds.isNotEmpty()) {
                                        FormatUtils.bilingual("Clear", "साफ़", hindi)
                                    } else {
                                        FormatUtils.bilingual("Select safe", "सुरक्षित चुनें", hindi)
                                    },
                                    onClick = {
                                        selectedIds = if (selectedIds.size == summary.removableItems.size) {
                                            emptySet()
                                        } else {
                                            summary.removableItems
                                                .filter { it.safetyHint == OtherFileSafetyHint.SAFE_TO_REVIEW && it.file.canDeleteDirectly }
                                                .map { it.file.id }
                                                .toSet()
                                        }
                                    },
                                    material = GlassMaterial.CLEAR,
                                    contentColor = palette.primary,
                                    height = 48.dp,
                                    testTagName = "demystify_select_safe_btn"
                                )
                            }
                        }

                        if (summary.autoExcludedCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.success.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("demystify_excluded_badge")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = palette.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "${summary.autoExcludedCount} protected system, hidden, or active database files automatically excluded",
                                        "${summary.autoExcludedCount} सुरक्षित सिस्टम, छिपी या डेटाबेस फ़ाइलें स्वतः सुरक्षित रखी गईं",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.success
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item(key = "demystify_loading") {
                        LiquidGlassCard(cornerRadius = 18.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    color = palette.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = FormatUtils.bilingual(
                                        "Inspecting file headers off-main-thread…",
                                        "फ़ाइल हेडर की जांच हो रही है…",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                } else if (summary.removableItems.isEmpty()) {
                    item(key = "demystify_empty") {
                        LiquidGlassCard(cornerRadius = 20.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = FormatUtils.bilingual(
                                        "No mysterious \"Other\" files found",
                                        "कोई अस्पष्ट \"अन्य\" फ़ाइल नहीं मिली",
                                        hindi
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = FormatUtils.bilingual(
                                    "Run a Smart Scan to index accessible folders, or everything in \"Other\" is already protected by system safety rules.",
                                    "सुलभ फ़ोल्डर जांचने के लिए स्मार्ट स्कैन चलाएं, या सभी \"अन्य\" फ़ाइलें पहले से सुरक्षित हैं।",
                                    hindi
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = FormatUtils.bilingual("Run Smart Scan", "स्मार्ट स्कैन चलाएं", hindi),
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = onRunSmartScan,
                                testTagName = "demystify_run_scan_btn"
                            )
                        }
                    }
                } else {
                    items(summary.removableItems, key = { it.file.id }) { item ->
                        DemystifyOtherRow(
                            item = item,
                            selected = item.file.id in selectedIds,
                            hindi = hindi,
                            onToggle = {
                                if (item.file.canDeleteDirectly) {
                                    selectedIds = if (item.file.id in selectedIds) {
                                        selectedIds - item.file.id
                                    } else {
                                        selectedIds + item.file.id
                                    }
                                }
                            },
                            onProtect = {
                                selectedIds = selectedIds - item.file.id
                                onProtectFile(item.file)
                            }
                        )
                    }
                }
            }
        }

        // Bottom Docked Safe Trash Action
        if (selectedItems.isNotEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Box(modifier = Modifier.widthIn(max = 720.dp)) {
                    GlassCTA(
                        text = if (useSafeTrashVault) {
                            "${FormatUtils.bilingual("Move to Safe Trash", "सेफ़ ट्रैश में ले जाएं", hindi)} (${selectedItems.size}) · ${FormatUtils.formatBytes(selectedBytes)}"
                        } else {
                            "${FormatUtils.bilingual("Delete selected", "चुनी गई हटाएं", hindi)} (${selectedItems.size}) · ${FormatUtils.formatBytes(selectedBytes)}"
                        },
                        icon = Icons.Rounded.DeleteOutline,
                        isDanger = !useSafeTrashVault,
                        onClick = { showConfirmDialog = true },
                        testTagName = "demystify_trash_selected_btn"
                    )
                }
            }
        }
    }

    if (showConfirmDialog && selectedItems.isNotEmpty()) {
        GlassDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = if (useSafeTrashVault) {
                FormatUtils.bilingual("Move selected \"Other\" files to Safe Trash?", "चुनी गई \"अन्य\" फ़ाइलें सेफ़ ट्रैश में भेजें?", hindi)
            } else {
                FormatUtils.bilingual("Delete selected \"Other\" files?", "चुनी गई \"अन्य\" फ़ाइलें हटाएं?", hindi)
            },
            icon = Icons.Rounded.DeleteOutline,
            iconTint = if (useSafeTrashVault) palette.primary else palette.danger,
            alert = !useSafeTrashVault,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (hindi) HonestMotivationFormatter.TAGLINE_HI else HonestMotivationFormatter.TAGLINE_EN,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primary
                    )
                    Text(
                        text = "${selectedItems.size} ${FormatUtils.bilingual("item(s)", "फ़ाइलें", hindi)} · ${FormatUtils.formatBytes(selectedBytes)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (useSafeTrashVault) {
                            FormatUtils.bilingual(
                                "Local files move reversibly into Safe Trash so you can restore them anytime before auto-purge.",
                                "फ़ाइलें सुरक्षित रूप से सेफ़ ट्रैश में जाएंगी जिन्हें आप बाद में रीस्टोर कर सकते हैं।",
                                hindi
                            )
                        } else {
                            FormatUtils.bilingual(
                                "Safe Trash is disabled — these files will be removed permanently.",
                                "सेफ़ ट्रैश बंद है — ये फ़ाइलें स्थायी रूप से हटाई जाएंगी।",
                                hindi
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            },
            actions = {
                GlassDialogAction(
                    text = FormatUtils.bilingual("Cancel", "रद्द करें", hindi),
                    onClick = { showConfirmDialog = false },
                    variant = GlassDialogActionVariant.DEFAULT
                )
                GlassDialogAction(
                    text = if (useSafeTrashVault) {
                        FormatUtils.bilingual("Move to Safe Trash", "सेफ़ ट्रैश में भेजें", hindi)
                    } else {
                        FormatUtils.bilingual("Delete", "हटाएं", hindi)
                    },
                    onClick = {
                        val ids = selectedItems.map { it.file.id }.toSet()
                        showConfirmDialog = false
                        selectedIds = emptySet()
                        onCleanSelectedIds(ids)
                    },
                    variant = if (useSafeTrashVault) GlassDialogActionVariant.SOLID else GlassDialogActionVariant.DESTRUCTIVE,
                    testTagName = "demystify_confirm_clean_btn"
                )
            }
        )
    }
}

@Composable
private fun DemystifyOtherRow(
    item: OtherFileExplanation,
    selected: Boolean,
    hindi: Boolean,
    onToggle: () -> Unit,
    onProtect: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val hintColor = when (item.safetyHint) {
        OtherFileSafetyHint.SAFE_TO_REVIEW -> palette.success
        OtherFileSafetyHint.APP_DATA_CAUTION -> palette.warning
        OtherFileSafetyHint.PROTECTED_EXCLUDED -> palette.textMuted
    }

    LiquidGlassCard(
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        accentBorder = if (selected) palette.primary else null,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.file.canDeleteDirectly, onClick = onToggle)
            .testTag("demystify_item_${item.file.id.hashCode()}")
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassCheckbox(
                checked = selected,
                enabled = item.file.canDeleteDirectly,
                onCheckedChange = { onToggle() }
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.file.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = FormatUtils.formatBytes(item.file.sizeBytes),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.primary
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // True Format Badge + Safety Hint Pill
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassBadge(
                        text = item.formatBadge,
                        material = GlassMaterial.TINTED,
                        accentColor = palette.primary
                    )
                    GlassBadge(
                        text = if (hindi) item.safetyHint.labelHi else item.safetyHint.labelEn,
                        material = GlassMaterial.TINTED,
                        accentColor = hintColor
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (hindi) item.whyExistsHi else item.whyExistsEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textPrimary.copy(alpha = 0.9f)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.file.folderLabel.ifBlank { "Shared storage" },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.Shield,
                        contentDescription = FormatUtils.bilingual("Protect file in Whitelist", "फ़ाइल को सुरक्षित सूची में जोड़ें", hindi),
                        onClick = onProtect,
                        tint = palette.textMuted,
                        testTagName = "demystify_protect_${item.file.id.hashCode()}"
                    )
                }
            }
        }
    }
}
