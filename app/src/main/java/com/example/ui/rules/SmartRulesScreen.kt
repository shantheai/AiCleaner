package com.example.ui.rules

import androidx.compose.runtime.Composable
import com.example.data.database.AutomationRuleEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.DeviceStorageSummary
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.StorageForecastReport
import com.example.scanner.SmartRulesEngine
import com.example.ui.automation.AutomationCenterScreen

/**
 * Unified Automation & Smart Rules Screen entry point backed exclusively by [AutomationRuleEntity].
 * Delegates directly to [AutomationCenterScreen] so Storage Forecast, 12-hour WorkManager rules,
 * and safe Trash-only dry-run previews live in one cohesive Room v7 interface.
 */
@Composable
fun SmartRulesScreen(
    rules: List<AutomationRuleEntity>,
    storageSummary: DeviceStorageSummary,
    scanResult: ScanResultSummary,
    snapshots: List<StorageSnapshotEntity>,
    forecastReport: StorageForecastReport,
    automationRunning: Boolean = false,
    hindi: Boolean,
    onBack: () -> Unit,
    onSaveRule: (AutomationRuleEntity) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onRunEnabledNow: () -> Unit = {},
    onRunRuleToTrash: (SmartRulesEngine.RuleEvaluationPreview) -> Unit
) {
    AutomationCenterScreen(
        rules = rules,
        storageSummary = storageSummary,
        scanResult = scanResult,
        snapshots = snapshots,
        forecastReport = forecastReport,
        automationRunning = automationRunning,
        hindi = hindi,
        onBack = onBack,
        onCreateRule = onSaveRule,
        onToggleRule = onToggleRule,
        onDeleteRule = onDeleteRule,
        onRunEnabledNow = onRunEnabledNow,
        onRunRuleToTrash = onRunRuleToTrash
    )
}
