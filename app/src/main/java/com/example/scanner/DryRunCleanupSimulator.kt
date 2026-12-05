package com.example.scanner

import androidx.compose.runtime.Immutable
import com.example.data.database.WhitelistEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile

@Immutable
data class DryRunExcludedItem(
    val file: ScannedFile,
    val reason: String
)

@Immutable
data class DryRunCategoryBreakdown(
    val category: FileCategory,
    val safeTrashCount: Int,
    val safeTrashBytes: Long,
    val permanentCount: Int,
    val permanentBytes: Long,
    val excludedCount: Int
) {
    val totalActionableBytes: Long get() = safeTrashBytes + permanentBytes
    val totalActionableCount: Int get() = safeTrashCount + permanentCount
}

@Immutable
data class DryRunReport(
    val safeTrashItems: List<ScannedFile>,
    val permanentDeleteItems: List<ScannedFile>,
    val systemPromptItems: List<ScannedFile>,
    val protectedExcludedItems: List<DryRunExcludedItem>,
    val categoryBreakdowns: List<DryRunCategoryBreakdown>,
    val useSafeTrashVault: Boolean,
    val trashRetentionDays: Int
) {
    val safeTrashBytes: Long get() = safeTrashItems.sumOf { it.sizeBytes }
    val permanentDeleteBytes: Long get() = permanentDeleteItems.sumOf { it.sizeBytes }
    val systemPromptBytes: Long get() = systemPromptItems.sumOf { it.sizeBytes }
    val protectedBytes: Long get() = protectedExcludedItems.sumOf { it.file.sizeBytes }
    val totalActionableCount: Int get() = safeTrashItems.size + permanentDeleteItems.size + systemPromptItems.size
    val totalActionableBytes: Long get() = safeTrashBytes + permanentDeleteBytes + systemPromptBytes
}

/**
 * Pure, zero-mutation Dry-Run Cleanup Simulator.
 * Classifies every selected file into exact execution buckets (Safe Trash Vault,
 * Permanent Delete, Android System Delete Dialog, or Protected/Excluded) using
 * identical eligibility rules to [CleaningEngine] without touching the filesystem.
 */
object DryRunCleanupSimulator {

    fun simulate(
        selectedFiles: List<ScannedFile>,
        useSafeTrashVault: Boolean,
        trashRetentionDays: Int = 15,
        whitelistRules: List<WhitelistEntity> = emptyList(),
        allowReviewItems: Boolean = true
    ): DryRunReport {
        val safeTrash = mutableListOf<ScannedFile>()
        val permanent = mutableListOf<ScannedFile>()
        val systemPrompt = mutableListOf<ScannedFile>()
        val excluded = mutableListOf<DryRunExcludedItem>()

        for (file in selectedFiles) {
            val pathMatchesWhitelist = file.absolutePath != null &&
                StorageScannerEngine.matchesWhitelistPath(file.absolutePath, whitelistRules)

            when {
                file.riskLevel == RiskLevel.PROTECTED -> {
                    excluded.add(DryRunExcludedItem(file, "Protected by risk rules"))
                }
                pathMatchesWhitelist -> {
                    excluded.add(DryRunExcludedItem(file, "Protected by Whitelist"))
                }
                !allowReviewItems && file.riskLevel != RiskLevel.SAFE_TO_CLEAN -> {
                    excluded.add(DryRunExcludedItem(file, "Requires manual review"))
                }
                file.source == FileSource.PHOTO_PICKER -> {
                    systemPrompt.add(file)
                }
                !file.canDeleteDirectly -> {
                    excluded.add(DryRunExcludedItem(file, "Read-only / requires OS grant"))
                }
                file.source == FileSource.EXTERNAL_STORAGE && file.absolutePath.isNullOrBlank() -> {
                    excluded.add(DryRunExcludedItem(file, "Missing local file path"))
                }
                useSafeTrashVault && (
                    (file.source == FileSource.EXTERNAL_STORAGE && file.absolutePath != null) ||
                        file.source == FileSource.SAF_FOLDER
                    ) -> {
                    safeTrash.add(file)
                }
                else -> {
                    permanent.add(file)
                }
            }
        }

        val allCategories = selectedFiles.map { it.category }.distinct()
        val breakdowns = allCategories.map { cat ->
            val st = safeTrash.filter { it.category == cat }
            val perm = permanent.filter { it.category == cat } + systemPrompt.filter { it.category == cat }
            val excl = excluded.count { it.file.category == cat }
            DryRunCategoryBreakdown(
                category = cat,
                safeTrashCount = st.size,
                safeTrashBytes = st.sumOf { it.sizeBytes },
                permanentCount = perm.size,
                permanentBytes = perm.sumOf { it.sizeBytes },
                excludedCount = excl
            )
        }.sortedByDescending { it.totalActionableBytes }

        return DryRunReport(
            safeTrashItems = safeTrash,
            permanentDeleteItems = permanent,
            systemPromptItems = systemPrompt,
            protectedExcludedItems = excluded,
            categoryBreakdowns = breakdowns,
            useSafeTrashVault = useSafeTrashVault,
            trashRetentionDays = trashRetentionDays
        )
    }
}
