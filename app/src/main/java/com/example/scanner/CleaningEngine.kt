package com.example.scanner

import android.content.Context
import android.os.Environment
import android.os.StatFs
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
 * Three-state deletion outcome so vanished files never inflate bytesFreed.
 */
enum class SingleDeleteOutcome {
    DELETED,
    ALREADY_ABSENT,
    FAILED
}

/**
 * Safe, transparent cleaning engine.
 * - Never deletes PROTECTED files in bulk cleaning.
 * - Supports Safe Trash Vault (reversible deletion with retention period) for shared storage files.
 * - Uses three-state accounting (DELETED / ALREADY_ABSENT / FAILED) so vanished files are tracked
 *   under skippedCount instead of inflating freed bytes, and records measured StatFs free-space delta.
 */
class CleaningEngine(private val context: Context) {

    suspend fun cleanSelectedFiles(
        selectedFiles: List<ScannedFile>,
        duplicateGroupsReviewed: Int = 0,
        allowReviewItems: Boolean = true,
        useSafeTrashVault: Boolean = false,
        trashRetentionDays: Int = 15,
        trashVaultManager: TrashVaultManager? = null,
        shouldCancel: () -> Boolean = { false },
        onProgress: (CleanProgressState) -> Unit
    ): Pair<CleanResultSummary, Set<String>> = withContext(Dispatchers.IO) {
        val eligible = selectedFiles.filter { file ->
            file.riskLevel != RiskLevel.PROTECTED &&
                (allowReviewItems || file.riskLevel == RiskLevel.SAFE_TO_CLEAN) &&
                file.canDeleteDirectly &&
                file.source != FileSource.PHOTO_PICKER
        }

        val availableBeforeBytes = readAvailableDataBytes()
        val deletedIds = HashSet<String>()
        val removedFromUiIds = HashSet<String>()
        var bytesFreed = 0L
        var failedCount = 0
        var skippedCount = 0
        var movedToTrashCount = 0
        var processed = 0
        var cancelled = false

        try {
            for (file in eligible) {
                if (shouldCancel()) {
                    cancelled = true
                    break
                }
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

                val outcome = when {
                    useSafeTrashVault && trashVaultManager != null &&
                        file.source == FileSource.EXTERNAL_STORAGE && file.absolutePath != null -> {
                        val src = File(file.absolutePath)
                        if (!src.exists()) {
                            SingleDeleteOutcome.ALREADY_ABSENT
                        } else {
                            val trashed = trashVaultManager.moveToTrash(file, trashRetentionDays)
                            if (trashed) {
                                movedToTrashCount++
                                SingleDeleteOutcome.DELETED
                            } else {
                                // Do not silently permanently delete when the user opted into Safe Trash Vault
                                SingleDeleteOutcome.FAILED
                            }
                        }
                    }
                    useSafeTrashVault && trashVaultManager != null &&
                        file.source == FileSource.SAF_FOLDER -> {
                        val trashed = trashVaultManager.moveSafFileToTrash(file, trashRetentionDays)
                        if (trashed) {
                            movedToTrashCount++
                            SingleDeleteOutcome.DELETED
                        } else {
                            SingleDeleteOutcome.FAILED
                        }
                    }
                    else -> deleteSingleFile(file)
                }

                when (outcome) {
                    SingleDeleteOutcome.DELETED -> {
                        deletedIds.add(file.id)
                        removedFromUiIds.add(file.id)
                        bytesFreed += file.sizeBytes
                    }
                    SingleDeleteOutcome.ALREADY_ABSENT -> {
                        // File disappeared between scan and clean: drop from stale UI list without inflating freed bytes
                        removedFromUiIds.add(file.id)
                        skippedCount++
                    }
                    SingleDeleteOutcome.FAILED -> {
                        failedCount++
                    }
                }
                processed++
            }
        } catch (ce: CancellationException) {
            // Never swallow structured coroutine cancellation; progress reset runs in finally
            throw ce
        } finally {
            onProgress(
                CleanProgressState(
                    isCleaning = false,
                    processedCount = processed,
                    totalToClean = eligible.size,
                    freedBytesSoFar = bytesFreed
                )
            )
        }

        val availableAfterBytes = readAvailableDataBytes()
        val measuredDelta = if (availableBeforeBytes != null && availableAfterBytes != null) {
            availableAfterBytes - availableBeforeBytes
        } else {
            null
        }

        val summary = CleanResultSummary(
            timestampMs = System.currentTimeMillis(),
            filesRemoved = deletedIds.size,
            bytesFreed = bytesFreed,
            duplicateGroupsReviewed = duplicateGroupsReviewed,
            failedCount = failedCount,
            protectedFilesTouched = 0,
            movedToTrashCount = movedToTrashCount,
            wasCancelled = cancelled,
            requestedCount = eligible.size,
            skippedCount = skippedCount,
            measuredFreeSpaceDeltaBytes = measuredDelta
        )
        summary to removedFromUiIds
    }

    private fun deleteSingleFile(file: ScannedFile): SingleDeleteOutcome {
        return try {
            when (file.source) {
                FileSource.APP_CACHE, FileSource.EXTERNAL_STORAGE -> {
                    val path = file.absolutePath ?: return SingleDeleteOutcome.FAILED
                    deleteLocalFile(File(path))
                }
                FileSource.SAF_FOLDER -> {
                    val deleted = DocumentsContract.deleteDocument(context.contentResolver, file.uri)
                    if (deleted) SingleDeleteOutcome.DELETED else SingleDeleteOutcome.FAILED
                }
                FileSource.PHOTO_PICKER -> {
                    // Handled via MediaStore.createDeleteRequest() system dialog on Android 11+
                    SingleDeleteOutcome.FAILED
                }
            }
        } catch (_: java.io.FileNotFoundException) {
            SingleDeleteOutcome.ALREADY_ABSENT
        } catch (_: Exception) {
            SingleDeleteOutcome.FAILED
        }
    }

    private fun readAvailableDataBytes(): Long? {
        return try {
            StatFs(Environment.getDataDirectory().path).availableBytes
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        /**
         * Pure-JVM testable local-file deletion returning a strict three-state outcome:
         * - [SingleDeleteOutcome.ALREADY_ABSENT] when the file vanished before clean ran.
         * - [SingleDeleteOutcome.DELETED] only when [File.delete] actually removed an existing file.
         * - [SingleDeleteOutcome.FAILED] when the file could not be deleted.
         */
        fun deleteLocalFile(file: File): SingleDeleteOutcome {
            return try {
                if (!file.exists()) {
                    SingleDeleteOutcome.ALREADY_ABSENT
                } else if (file.delete()) {
                    SingleDeleteOutcome.DELETED
                } else {
                    SingleDeleteOutcome.FAILED
                }
            } catch (_: Exception) {
                SingleDeleteOutcome.FAILED
            }
        }
    }
}
