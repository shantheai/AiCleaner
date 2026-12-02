package com.example.scanner

import android.content.Context
import android.provider.DocumentsContract
import com.example.domain.model.CleanProgressState
import com.example.domain.model.CleanResultSummary
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Safe, transparent cleaning engine.
 * - Never deletes PROTECTED files in bulk cleaning.
 * - Supports Safe Trash Vault (reversible deletion with retention period) for shared storage files.
 * - Never fakes deletion success; verifies real Android API deletion result.
 */
class CleaningEngine(private val context: Context) {

    suspend fun cleanSelectedFiles(
        selectedFiles: List<ScannedFile>,
        duplicateGroupsReviewed: Int = 0,
        allowReviewItems: Boolean = true,
        useSafeTrashVault: Boolean = false,
        trashRetentionDays: Int = 15,
        trashVaultManager: TrashVaultManager? = null,
        onProgress: (CleanProgressState) -> Unit
    ): Pair<CleanResultSummary, Set<String>> = withContext(Dispatchers.IO) {
        val eligible = selectedFiles.filter { file ->
            file.riskLevel != RiskLevel.PROTECTED &&
                (allowReviewItems || file.riskLevel == RiskLevel.SAFE_TO_CLEAN) &&
                file.canDeleteDirectly &&
                file.source != FileSource.PHOTO_PICKER
        }

        val deletedIds = HashSet<String>()
        var bytesFreed = 0L
        var failedCount = 0
        var movedToTrashCount = 0
        var processed = 0
        var cancelled = false

        try {
            for (file in eligible) {
                currentCoroutineContext().ensureActive()
                onProgress(
                    CleanProgressState(
                        isCleaning = true,
                        processedCount = processed,
                        totalToClean = eligible.size,
                        freedBytesSoFar = bytesFreed,
                        currentItemName = file.name
                    )
                )

                val vault = if (useSafeTrashVault &&
                    file.source == FileSource.EXTERNAL_STORAGE &&
                    file.absolutePath != null
                ) trashVaultManager else null

                val removed = if (vault != null) {
                    val trashed = vault.moveToTrash(file, trashRetentionDays)
                    if (trashed) {
                        movedToTrashCount++
                        true
                    } else {
                        // Do not silently permanently delete when the user opted into Safe Trash Vault
                        false
                    }
                } else {
                    deleteSingleFile(file)
                }

                if (removed) {
                    deletedIds.add(file.id)
                    bytesFreed += file.sizeBytes
                } else {
                    failedCount++
                }
                processed++
            }
        } catch (_: CancellationException) {
            cancelled = true
        }

        onProgress(
            CleanProgressState(
                isCleaning = false,
                processedCount = processed,
                totalToClean = eligible.size,
                freedBytesSoFar = bytesFreed
            )
        )

        val summary = CleanResultSummary(
            timestampMs = System.currentTimeMillis(),
            filesRemoved = deletedIds.size,
            bytesFreed = bytesFreed,
            duplicateGroupsReviewed = duplicateGroupsReviewed,
            failedCount = failedCount,
            protectedFilesTouched = 0,
            movedToTrashCount = movedToTrashCount,
            wasCancelled = cancelled
        )
        summary to deletedIds
    }

    private fun deleteSingleFile(file: ScannedFile): Boolean {
        return try {
            when (file.source) {
                FileSource.APP_CACHE, FileSource.EXTERNAL_STORAGE -> {
                    val path = file.absolutePath ?: return false
                    val f = File(path)
                    if (!f.exists()) true else f.delete()
                }
                FileSource.SAF_FOLDER -> {
                    DocumentsContract.deleteDocument(context.contentResolver, file.uri)
                }
                FileSource.PHOTO_PICKER -> {
                    // Handled via MediaStore.createDeleteRequest() system dialog on Android 11+
                    false
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}
