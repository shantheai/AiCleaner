package com.example.ui.clean

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.scanner.DryRunReport
import com.example.ui.components.GlassCTA
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DryRunSimulatorSheet(
    report: DryRunReport,
    hindi: Boolean,
    onDismiss: () -> Unit,
    onProceedRealClean: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.glassSurface,
        modifier = Modifier.testTag("dry_run_simulator_sheet")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = FormatUtils.bilingual(
                            "Dry-Run Cleanup Simulator",
                            "ड्राई-रन क्लीनअप सिम्युलेटर",
                            hindi
                        ),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = FormatUtils.bilingual(
                            "Zero files modified · Exact preview of what will happen",
                            "कोई फ़ाइल नहीं बदली गई · सटीक पूर्वावलोकन",
                            hindi
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primary
                    )
                }
            }

            // Three outcome bucket cards
            DryRunBucketCard(
                icon = Icons.Rounded.RestoreFromTrash,
                title = FormatUtils.bilingual(
                    "Safe Trash Vault (${report.trashRetentionDays}d reversible)",
                    "सेफ़ ट्रैश वॉल्ट (${report.trashRetentionDays} दिन सुरक्षित)",
                    hindi
                ),
                subtitle = FormatUtils.bilingual(
                    "${report.safeTrashItems.size} item(s) · Restorable anytime before auto-purge",
                    "${report.safeTrashItems.size} आइटम · कभी भी रीस्टोर किया जा सकता है",
                    hindi
                ),
                bytes = report.safeTrashBytes,
                accent = palette.success,
                testTag = "dry_run_bucket_safe_trash"
            )

            val permanentTotalCount = report.permanentDeleteItems.size + report.systemPromptItems.size
            val permanentTotalBytes = report.permanentDeleteBytes + report.systemPromptBytes
            DryRunBucketCard(
                icon = Icons.Rounded.DeleteForever,
                title = FormatUtils.bilingual(
                    "Permanent / OS-Confirmed Delete",
                    "स्थायी / सिस्टम पुष्टि डिलीट",
                    hindi
                ),
                subtitle = when {
                    report.systemPromptItems.isNotEmpty() && report.permanentDeleteItems.isNotEmpty() ->
                        "${report.permanentDeleteItems.size} permanent + ${report.systemPromptItems.size} Android delete prompt"
                    report.systemPromptItems.isNotEmpty() ->
                        "${report.systemPromptItems.size} Photo Picker item(s) via Android system dialog"
                    permanentTotalCount > 0 ->
                        "$permanentTotalCount item(s) removed directly (cache or Safe Trash disabled)"
                    else ->
                        "0 permanent deletions"
                },
                bytes = permanentTotalBytes,
                accent = if (permanentTotalCount > 0) palette.danger else palette.textMuted,
                testTag = "dry_run_bucket_permanent"
            )

            DryRunBucketCard(
                icon = Icons.Rounded.Shield,
                title = FormatUtils.bilingual(
                    "Protected / Whitelisted (Skipped)",
                    "सुरक्षित / व्हाइटलिस्ट (छोड़े गए)",
                    hindi
                ),
                subtitle = if (report.protectedExcludedItems.isEmpty()) {
                    FormatUtils.bilingual("No selected files blocked by protection rules", "कोई फ़ाइल सुरक्षित नियम से ब्लॉक नहीं", hindi)
                } else {
                    "${report.protectedExcludedItems.size} item(s) safely untouched"
                },
                bytes = report.protectedBytes,
                accent = if (report.protectedExcludedItems.isNotEmpty()) palette.warning else palette.textMuted,
                testTag = "dry_run_bucket_protected"
            )

            // Per-category breakdown
            if (report.categoryBreakdowns.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.glassElevated)
                        .border(0.5.dp, palette.glassBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = FormatUtils.bilingual("Category Breakdown", "श्रेणी के अनुसार विवरण", hindi),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary
                    )
                    report.categoryBreakdowns.take(8).forEach { row ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (hindi) row.category.labelHi else row.category.labelEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${row.totalActionableCount} · ${FormatUtils.formatBytes(row.totalActionableBytes)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = palette.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("dry_run_dismiss_btn")
                ) {
                    Text(
                        text = FormatUtils.bilingual("Close", "बंद करें", hindi),
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                GlassCTA(
                    text = if (report.totalActionableCount > 0) {
                        FormatUtils.bilingual(
                            "Run Clean (${FormatUtils.formatBytes(report.totalActionableBytes)})",
                            "क्लीन चलाएं (${FormatUtils.formatBytes(report.totalActionableBytes)})",
                            hindi
                        )
                    } else {
                        FormatUtils.bilingual("Nothing to clean", "कुछ नहीं बचा", hindi)
                    },
                    enabled = report.totalActionableCount > 0,
                    isDanger = !report.useSafeTrashVault && report.permanentDeleteItems.isNotEmpty(),
                    onClick = onProceedRealClean,
                    testTagName = "dry_run_proceed_clean_btn",
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun DryRunBucketCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    bytes: Long,
    accent: Color,
    testTag: String
) {
    val palette = LocalGlassPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassElevated)
            .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = FormatUtils.formatBytes(bytes),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = accent,
            maxLines = 1,
            softWrap = false
        )
    }
}
