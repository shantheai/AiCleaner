package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.ui.liquidglass.GlassChip
import com.example.ui.liquidglass.GlassInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.database.WhitelistEntity
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

/**
 * Custom Protected Whitelist / Never-Touch Rules manager.
 * Any folder, file extension, or filename matching a rule is permanently elevated
 * to RiskLevel.PROTECTED and excluded from bulk cleaning.
 */
@Composable
fun WhitelistScreen(
    rules: List<WhitelistEntity>,
    hindi: Boolean,
    onBack: () -> Unit,
    onAddRule: (ruleType: String, pattern: String, label: String) -> Unit,
    onRemoveRule: (Long) -> Unit
) {
    val palette = LocalGlassPalette.current
    var selectedType by remember { mutableStateOf("FOLDER") }
    var patternText by remember { mutableStateOf("") }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        testTagName = "whitelist_back_btn"
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = FormatUtils.bilingual("Protected Whitelist", "सुरक्षित व्हाइटलिस्ट", hindi),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${rules.size} custom never-touch rule(s) active",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.success
                        )
                    }
                }
            }

            item {
                LiquidGlassCard(cornerRadius = 24.dp, elevated = true, accentBorder = palette.success) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glass3DIcon(icon = Icons.Rounded.Shield, tint = palette.success, contentDescription = null)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add Never-Touch Rule", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = "Matching files or folders are always marked PROTECTED during every scan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("FOLDER" to "Folder", "EXTENSION" to "Extension", "FILE" to "Filename").forEach { (type, label) ->
                            GlassChip(
                                label = label,
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                testTagName = "whitelist_type_${type.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    GlassInput(
                        value = patternText,
                        onValueChange = { patternText = it },
                        placeholder = when (selectedType) {
                            "FOLDER" -> "Folder path or name (e.g. WorkDocs, DCIM/Family)"
                            "EXTENSION" -> "Extension without dot (e.g. pdf, docx, mp3)"
                            else -> "Filename, wildcard (*, ?), or keyword (e.g. IMG_*.jpg)"
                        },
                        leadingIcon = Icons.Rounded.Shield,
                        testTagName = "whitelist_pattern_input"
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    GlassCTA(
                        text = "Add Protected Rule",
                        icon = Icons.Rounded.Add,
                        enabled = patternText.isNotBlank(),
                        onClick = {
                            onAddRule(selectedType, patternText, "$selectedType: ${patternText.trim()}")
                            patternText = ""
                        },
                        testTagName = "whitelist_add_btn"
                    )
                }
            }

            // Quick presets
            item {
                LiquidGlassCard(cornerRadius = 28.dp, contentPadding = 16.dp) {
                    Text("Quick One-Tap Presets", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassChip(
                            label = "+ .pdf",
                            selected = false,
                            onClick = { onAddRule("EXTENSION", "pdf", "Protect all PDFs") }
                        )
                        GlassChip(
                            label = "+ Camera",
                            selected = false,
                            onClick = { onAddRule("FOLDER", "DCIM/Camera", "Protect Camera") }
                        )
                        GlassChip(
                            label = "+ Documents",
                            selected = false,
                            onClick = { onAddRule("FOLDER", "Documents", "Protect Documents") }
                        )
                    }
                }
            }

            if (rules.isEmpty()) {
                item {
                    LiquidGlassCard(cornerRadius = 22.dp) {
                        Text("No Custom Rules Yet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note: Personal Camera photos, videos, and documents are already protected by default. Add extra custom rules above for total control.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else {
                items(rules, key = { it.id }) { rule ->
                    LiquidGlassCard(cornerRadius = 18.dp, contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.pattern, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(
                                    text = "${rule.ruleType} rule • Added ${FormatUtils.formatTimestamp(rule.createdAtMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.success
                                )
                            }
                            GlassIconButton(
                                icon = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove rule",
                                tint = palette.danger,
                                onClick = { onRemoveRule(rule.id) },
                                testTagName = "whitelist_delete_${rule.id}"
                            )
                        }
                    }
                }
            }
        }
    }
}
