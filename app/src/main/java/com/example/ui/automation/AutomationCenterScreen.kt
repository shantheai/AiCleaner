package com.example.ui.automation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.database.AutomationRuleEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.StorageForecastReport
import com.example.scanner.SmartRulesEngine
import com.example.service.AutomationWorker
import com.example.ui.components.Glass3DIcon
import com.example.ui.components.GlassCTA
import com.example.ui.components.GlassIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.utils.FormatUtils

private data class TriggerPreset(
    val label: String,
    val triggerType: String,
    val thresholdPercent: Int,
    val scheduleHour: Int = AutomationWorker.SCHEDULE_HOUR_ANY,
    val scheduleDayOfWeek: Int = AutomationWorker.SCHEDULE_DAY_ANY
)

private data class ActionPreset(
    val label: String,
    val actionType: String
)

private val TRIGGER_PRESETS = listOf(
    TriggerPreset("Storage > 90%", AutomationWorker.TRIGGER_STORAGE_THRESHOLD, 90),
    TriggerPreset("Storage > 85%", AutomationWorker.TRIGGER_STORAGE_THRESHOLD, 85),
    TriggerPreset("Storage > 80%", AutomationWorker.TRIGGER_STORAGE_THRESHOLD, 80),
    TriggerPreset(
        label = "Every Sunday",
        triggerType = AutomationWorker.TRIGGER_TIME_OF_DAY,
        thresholdPercent = 0,
        scheduleHour = AutomationWorker.SCHEDULE_HOUR_ANY,
        scheduleDayOfWeek = java.util.Calendar.SUNDAY
    ),
    TriggerPreset(
        label = "Daily (Every 12 Hours)",
        triggerType = AutomationWorker.TRIGGER_TIME_OF_DAY,
        thresholdPercent = 0,
        scheduleHour = AutomationWorker.SCHEDULE_HOUR_ANY,
        scheduleDayOfWeek = AutomationWorker.SCHEDULE_DAY_ANY
    ),
    TriggerPreset(
        label = "Nightly (10 PM – 6 AM)",
        triggerType = AutomationWorker.TRIGGER_TIME_OF_DAY,
        thresholdPercent = 0,
        scheduleHour = AutomationWorker.SCHEDULE_HOUR_NIGHTLY,
        scheduleDayOfWeek = AutomationWorker.SCHEDULE_DAY_ANY
    )
)

private val ACTION_PRESETS = listOf(
    ActionPreset("Purge Expired Safe Trash", AutomationWorker.ACTION_CLEAN_TRASH),
    ActionPreset("Delete Empty Folders", AutomationWorker.ACTION_CLEAN_EMPTY_FOLDERS),
    ActionPreset("Sweep .thumbnails Cache", AutomationWorker.ACTION_CLEAN_THUMBNAILS)
)

/**
 * Unified Automation Center (Room v7 — Single Source of Truth `AutomationRuleEntity`):
 * - Combines Predictive 14-Day Storage Forecast chart, WorkManager 12-Hour periodic background rules,
 *   and Safe Dry-Run Previews (moves matched files to Safe Trash Vault only — never auto-shreds).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationCenterScreen(
    rules: List<AutomationRuleEntity>,
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary = ScanResultSummary(),
    snapshots: List<StorageSnapshotEntity> = emptyList(),
    forecastReport: StorageForecastReport = StorageForecastReport(),
    automationRunning: Boolean,
    hindi: Boolean,
    onBack: () -> Unit,
    onCreateRule: (AutomationRuleEntity) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onRunEnabledNow: () -> Unit,
    onRunRuleToTrash: (SmartRulesEngine.RuleEvaluationPreview) -> Unit = {}
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    var showCreateSheet by remember { mutableStateOf(false) }
    var previewTarget by remember { mutableStateOf<SmartRulesEngine.RuleEvaluationPreview?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var ruleName by remember { mutableStateOf("Auto Trash Purge (90%+)") }
    var selectedTrigger by remember { mutableStateOf(TRIGGER_PRESETS.first()) }
    var selectedAction by remember { mutableStateOf(ACTION_PRESETS.first()) }
    var triggerExpanded by remember { mutableStateOf(false) }
    var actionExpanded by remember { mutableStateOf(false) }

    val enabledCount = rules.count { it.isEnabled }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = palette.primary,
                contentColor = palette.onPrimaryButton,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("automation_add_rule_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Automation Rule")
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        GlassIconButton(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTagName = "automation_back_btn"
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = FormatUtils.bilingual("Automation & Forecast", "ऑटोमेशन और अनुमान", hindi),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "12h WorkManager • Safe dry-run previews • 14-day forecast",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary
                            )
                        }
                    }
                }

                // 1. Predictive Storage Forecast Card with 14-Day Projection
                item {
                    val forecastAccent = if (forecastReport.isGrowing && (forecastReport.estimatedDaysUntilFull ?: 999) <= 21) {
                        palette.warning
                    } else {
                        palette.primary
                    }
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        elevated = true,
                        accentBorder = forecastAccent,
                        modifier = Modifier.testTag("automation_forecast_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(icon = Icons.Rounded.Timeline, tint = forecastAccent, contentDescription = "Storage forecast")
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Predictive Storage Forecast", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(forecastReport.headline, style = MaterialTheme.typography.bodySmall, color = forecastAccent)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        UnifiedForecastTrendCanvas(
                            snapshots = snapshots,
                            storageSummary = storageSummary,
                            dailyGrowthBytes = forecastReport.dailyGrowthBytes,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Solid = recorded snapshots (${snapshots.size}) • Dashed = 14-day linear projection • Lines = 85% & 95%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }

                // 2. Scheduler Status & Instant Execution Card
                item {
                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        elevated = true,
                        accentBorder = if (enabledCount > 0) palette.success else palette.primary
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glass3DIcon(
                                icon = Icons.Rounded.AutoMode,
                                tint = if (enabledCount > 0) palette.success else palette.primary,
                                contentDescription = "Automation status"
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (enabledCount > 0) {
                                        "$enabledCount Active Rule(s) Scheduled"
                                    } else {
                                        "Automation Paused"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Current storage: ${storageSummary.usedPercent}% used • Checks every 12h when battery is not low. Safe Trash Vault only.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    AutomationWorker.schedulePeriodic(context)
                                    onRunEnabledNow()
                                },
                                enabled = !automationRunning && enabledCount > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("automation_run_now_btn")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (automationRunning) "Running..." else "Run Enabled Now",
                                    color = palette.primary
                                )
                            }
                        }
                    }
                }

                // 3. Active Unified Automation Rules List with Dry-Run Previews
                if (rules.isEmpty()) {
                    item {
                        LiquidGlassCard(cornerRadius = 22.dp) {
                            Text(
                                text = "No automation rules yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Create a hands-free rule or load the Nightly Low-Space Rescue preset. Rules skip /DCIM/Camera & /Documents and never auto-shred.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            GlassCTA(
                                text = "Create First Rule",
                                icon = Icons.Rounded.Add,
                                onClick = { showCreateSheet = true },
                                testTagName = "automation_empty_create_btn"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onCreateRule(SmartRulesEngine.defaultNightlyRule())
                                    AutomationWorker.schedulePeriodic(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("automation_add_default_btn")
                            ) {
                                Text("Add Nightly Rescue Preset (>85%)", color = palette.primary)
                            }
                        }
                    }
                } else {
                    items(rules, key = { "auto_rule_${it.id}" }) { rule ->
                        val isThreshold = rule.triggerType == AutomationWorker.TRIGGER_STORAGE_THRESHOLD
                        val accent = if (rule.isEnabled) {
                            if (isThreshold) palette.warning else palette.primary
                        } else {
                            palette.textMuted
                        }
                        val actionDisplay = ACTION_PRESETS.firstOrNull { it.actionType == rule.actionType }?.label
                            ?: rule.actionType
                        val eval = remember(rule, scanResult, storageSummary) {
                            SmartRulesEngine.evaluateRule(
                                rule = rule,
                                scannedFiles = scanResult.files,
                                emptyFolders = scanResult.emptyFolders,
                                currentStoragePercent = storageSummary.usedPercent
                            )
                        }

                        LiquidGlassCard(
                            cornerRadius = 22.dp,
                            contentPadding = 16.dp,
                            accentBorder = if (rule.isEnabled) accent.copy(alpha = 0.65f) else null
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Glass3DIcon(
                                    icon = if (isThreshold) Icons.Rounded.Storage else Icons.Rounded.Schedule,
                                    tint = accent,
                                    containerSize = 42.dp,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Trigger: ${rule.scheduleLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                    Text(
                                        text = "Action: $actionDisplay",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                                Switch(
                                    checked = rule.isEnabled,
                                    onCheckedChange = { enabled ->
                                        onToggleRule(rule.id, enabled)
                                        if (enabled) AutomationWorker.schedulePeriodic(context)
                                    },
                                    modifier = Modifier.testTag("automation_toggle_${rule.id}")
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Dry-run: ${eval.matchedFiles.size} file(s) (${FormatUtils.formatBytes(eval.estimatedReclaimBytes)}) + ${eval.matchedEmptyFolders.size} empty folder(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            Text(
                                text = if (rule.lastRunMs > 0L) {
                                    "Last run (${FormatUtils.formatAge(rule.lastRunMs)}): ${rule.lastResultSummary}"
                                } else {
                                    rule.lastResultSummary
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { previewTarget = eval },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("automation_preview_${rule.id}")
                                ) {
                                    Icon(Icons.Rounded.Preview, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preview", color = palette.primary)
                                }
                                OutlinedButton(
                                    onClick = { onRunRuleToTrash(eval) },
                                    enabled = eval.matchedFiles.isNotEmpty() || eval.matchedEmptyFolders.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("automation_run_safe_${rule.id}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Run Safe", color = palette.success)
                                }
                                IconButton(
                                    onClick = { onDeleteRule(rule.id) },
                                    modifier = Modifier.testTag("automation_delete_${rule.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Rule",
                                        tint = palette.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewTarget?.let { eval ->
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            title = { Text("Dry-Run Preview: ${eval.rule.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Matched ${eval.matchedFiles.size} file(s) (${FormatUtils.formatBytes(eval.estimatedReclaimBytes)}) and ${eval.matchedEmptyFolders.size} empty folder(s). All files move to Safe Trash Vault only (never shredded) and /DCIM/Camera, /Pictures, /Documents are always skipped.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    eval.matchedFiles.take(8).forEach { f ->
                        Text("• ${f.name} (${FormatUtils.formatBytes(f.sizeBytes)})", style = MaterialTheme.typography.labelSmall)
                    }
                    if (eval.matchedFiles.size > 8) {
                        Text("+ ${eval.matchedFiles.size - 8} more file(s)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = eval.matchedFiles.isNotEmpty() || eval.matchedEmptyFolders.isNotEmpty(),
                    onClick = {
                        onRunRuleToTrash(eval)
                        previewTarget = null
                    }
                ) { Text("Move to Trash Vault", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { previewTarget = null }) { Text("Close") }
            }
        )
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
            containerColor = palette.glassElevated,
            contentColor = palette.textPrimary
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "New Automation Rule",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
                Text(
                    text = "Runs automatically every 12 hours via Android WorkManager. Safe-only actions — never touches personal photos or documents.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )

                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = { Text("Rule Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("automation_rule_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = triggerExpanded,
                    onExpandedChange = { triggerExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedTrigger.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Trigger Condition") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = triggerExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("automation_trigger_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = triggerExpanded,
                        onDismissRequest = { triggerExpanded = false }
                    ) {
                        TRIGGER_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label) },
                                onClick = {
                                    selectedTrigger = preset
                                    triggerExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = actionExpanded,
                    onExpandedChange = { actionExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAction.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Cleaning Action") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("automation_action_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = actionExpanded,
                        onDismissRequest = { actionExpanded = false }
                    ) {
                        ACTION_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label) },
                                onClick = {
                                    selectedAction = preset
                                    actionExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                GlassCTA(
                    text = "Save & Schedule (12h WorkManager)",
                    icon = Icons.Rounded.AutoMode,
                    onClick = {
                        val finalName = ruleName.trim().ifBlank { "${selectedAction.label} (${selectedTrigger.label})" }
                        onCreateRule(
                            AutomationRuleEntity(
                                name = finalName,
                                isEnabled = true,
                                triggerType = selectedTrigger.triggerType,
                                thresholdPercent = selectedTrigger.thresholdPercent,
                                scheduleLabel = selectedTrigger.label,
                                actionType = selectedAction.actionType,
                                scheduleHour = selectedTrigger.scheduleHour,
                                scheduleDayOfWeek = selectedTrigger.scheduleDayOfWeek
                            )
                        )
                        AutomationWorker.schedulePeriodic(context)
                        showCreateSheet = false
                    },
                    testTagName = "automation_save_rule_btn"
                )
            }
        }
    }
}

@Composable
internal fun UnifiedForecastTrendCanvas(
    snapshots: List<StorageSnapshotEntity>,
    storageSummary: DeviceStorageSummary,
    dailyGrowthBytes: Long,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Canvas(modifier = modifier) {
        val total = storageSummary.totalBytes.coerceAtLeast(1L).toFloat()
        val ordered = snapshots.sortedBy { it.timestampMs }.takeLast(14)
        val actualValues = if (ordered.size >= 2) {
            ordered.map { (it.usedBytes.toFloat() / total).coerceIn(0.05f, 1f) }
        } else {
            val pct = (storageSummary.usedPercent / 100f).coerceIn(0.05f, 1f)
            listOf((pct - 0.03f).coerceAtLeast(0.05f), pct)
        }

        val w = size.width
        val h = size.height
        val pad = 12f
        val usableW = (w - pad * 2f).coerceAtLeast(1f)
        val usableH = (h - pad * 2f).coerceAtLeast(1f)

        val y85 = pad + usableH * (1f - 0.85f)
        val y95 = pad + usableH * (1f - 0.95f)
        drawLine(palette.warning.copy(alpha = 0.45f), Offset(pad, y85), Offset(w - pad, y85), strokeWidth = 2f)
        drawLine(palette.danger.copy(alpha = 0.45f), Offset(pad, y95), Offset(w - pad, y95), strokeWidth = 2f)

        val splitX = pad + usableW * 0.72f
        val stepX = if (actualValues.size > 1) (splitX - pad) / (actualValues.size - 1) else 0f

        var prev: Offset? = null
        actualValues.forEachIndexed { idx, ratio ->
            val pt = Offset(pad + idx * stepX, pad + usableH * (1f - ratio))
            prev?.let { previousPt ->
                drawLine(palette.primary, previousPt, pt, strokeWidth = 5f, cap = StrokeCap.Round)
            }
            drawCircle(palette.primary, radius = 5f, center = pt)
            prev = pt
        }

        val lastPt = prev ?: Offset(splitX, pad + usableH * 0.5f)
        val projectedBytes = (storageSummary.usedBytes + dailyGrowthBytes * 14L).coerceIn(0L, storageSummary.totalBytes)
        val projRatio = (projectedBytes.toFloat() / total).coerceIn(0.05f, 1f)
        val endPt = Offset(w - pad, pad + usableH * (1f - projRatio))
        drawLine(
            color = palette.secondary,
            start = lastPt,
            end = endPt,
            strokeWidth = 4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )
    }
}
