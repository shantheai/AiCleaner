package com.example.scanner

import android.content.Context
import com.example.data.database.TrashItemEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Local Safe Trash Vault allowing users to undo accidental deletions within a configurable
 * retention window (7 / 15 / 30 days) before permanent removal.
 *
 * M-4 Hardening:
 * - Stores newly trashed items inside app-private internal storage (`context.filesDir/ai_cleaner_trash`)
 *   for privacy parity with the Private Vault (isolated from MediaStore and other apps).
 * - Continues to support restoring, deleting, and sweeping any legacy items previously stored
 *   under `getExternalFilesDir(null)/ai_cleaner_trash`.
 * - Single source of truth for retention-based expiration purges (used by both UI and AutomationWorker).
 */
class TrashVaultManager(
    private val context: Context,
    private val historyRepository: CleanerHistoryRepository
) {
    private val trashRootDir: File
        get() = File(context.filesDir, "ai_cleaner_trash").apply {
            if (!exists()) mkdirs()
            val noMedia = File(this, ".nomedia")
            if (!noMedia.exists()) {
                try {
                    noMedia.createNewFile()
                } catch (_: Exception) {
                    // Best effort
                }
            }
        }

    private val legacyExternalTrashDir: File?
        get() = context.getExternalFilesDir(null)?.let { File(it, "ai_cleaner_trash") }

    suspend fun moveToTrash(file: ScannedFile, retentionDays: Int): Boolean = withContext(Dispatchers.IO) {
        val originalPath = file.absolutePath ?: return@withContext false
        val src = File(originalPath)
        if (!src.exists() || !src.isFile) return@withContext false

        val cleanLeafName = src.name.replace(Regex("[/\\\\\\x00]"), "_").ifBlank { "trashed_file" }
        val safeName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}_$cleanLeafName"
        val dest = File(trashRootDir, safeName)

        val moved = try {
            if (src.renameTo(dest)) {
                true
            } else {
                src.inputStream().use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (dest.exists() && dest.length() == src.length()) {
                    src.delete()
                } else {
                    dest.delete()
                    false
                }
            }
        } catch (_: Exception) {
            dest.delete()
            false
        }

        if (moved) {
            val now = System.currentTimeMillis()
            val expiresAt = now + retentionDays.coerceIn(1, 90) * 24L * 60L * 60L * 1000L
            historyRepository.insertTrashItem(
                TrashItemEntity(
                    fileName = file.name,
                    originalPath = originalPath,
                    trashPath = dest.absolutePath,
                    sizeBytes = file.sizeBytes,
                    categoryName = file.category.labelEn,
                    deletedAtMs = now,
                    expiresAtMs = expiresAt
                )
            )
        }
        moved
    }

    suspend fun restoreFromTrash(item: TrashItemEntity): Boolean = withContext(Dispatchers.IO) {
        val trashedFile = File(item.trashPath)
        if (!trashedFile.exists()) {
            historyRepository.deleteTrashItemById(item.id)
            return@withContext false
        }

        val targetFile = File(item.originalPath)
        targetFile.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }

        val finalTarget = if (targetFile.exists()) {
            val base = targetFile.nameWithoutExtension
            val ext = targetFile.extension
            val suffix = if (ext.isNotBlank()) "_restored.$ext" else "_restored"
            File(targetFile.parentFile, "$base$suffix")
        } else {
            targetFile
        }

        val restored = try {
            if (trashedFile.renameTo(finalTarget)) {
                true
            } else {
                trashedFile.inputStream().use { input ->
                    finalTarget.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (finalTarget.exists() && finalTarget.length() == trashedFile.length()) {
                    trashedFile.delete()
                    true
                } else {
                    finalTarget.delete()
                    false
                }
            }
        } catch (_: Exception) {
            false
        }

        if (restored) {
            historyRepository.deleteTrashItemById(item.id)
        }
        restored
    }

    suspend fun permanentlyDeleteItem(item: TrashItemEntity): Boolean = withContext(Dispatchers.IO) {
        val removedFromDisk = try {
            val trashedFile = File(item.trashPath)
            !trashedFile.exists() || trashedFile.delete()
        } catch (_: Exception) {
            false
        }
        if (removedFromDisk) {
            historyRepository.deleteTrashItemById(item.id)
        }
        removedFromDisk
    }

    suspend fun emptyTrash(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val items = historyRepository.getTrashItemsOnce()
        val trackedPaths = HashSet<String>(items.size)
        var count = 0
        var freed = 0L
        for (item in items) {
            trackedPaths.add(item.trashPath)
            val f = File(item.trashPath)
            val existed = f.exists()
            val removed = try {
                !existed || f.delete()
            } catch (_: Exception) {
                false
            }
            if (removed) {
                historyRepository.deleteTrashItemById(item.id)
                if (existed) {
                    count++
                    freed += item.sizeBytes
                }
            }
        }
        // Sweep any orphaned files in internal and legacy external trash directories
        val (orphanCount, orphanBytes) = sweepOrphanedTrashFiles(trackedPaths)
        (count + orphanCount) to (freed + orphanBytes)
    }

    suspend fun purgeExpiredItems(nowMs: Long = System.currentTimeMillis()): Int {
        return purgeExpiredItemsWithBytes(nowMs).first
    }

    /**
     * Single retention-aware purge implementation shared by foreground startup and AutomationWorker.
     * Respects each item's configured `expiresAtMs` (based on user retention setting) rather than
     * hardcoding a separate cutoff, and sweeps orphaned files from both internal and legacy trash dirs.
     */
    suspend fun purgeExpiredItemsWithBytes(
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val items = historyRepository.getTrashItemsOnce()
        val trackedPaths = items.mapTo(HashSet()) { it.trashPath }
        var purged = 0
        var freedBytes = 0L
        for (item in items) {
            if (item.expiresAtMs <= nowMs) {
                val existed = File(item.trashPath).exists()
                if (permanentlyDeleteItem(item)) {
                    if (existed) {
                        purged++
                        freedBytes += item.sizeBytes
                    }
                }
            }
        }
        val (orphanCount, orphanBytes) = sweepOrphanedTrashFiles(trackedPaths)
        (purged + orphanCount) to (freedBytes + orphanBytes)
    }

    private fun sweepOrphanedTrashFiles(trackedPaths: Set<String>): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        val dirsToSweep = listOfNotNull(
            trashRootDir,
            legacyExternalTrashDir?.takeIf { it.absolutePath != trashRootDir.absolutePath && it.exists() }
        )
        for (dir in dirsToSweep) {
            try {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile &&
                        file.name != ".nomedia" &&
                        file.absolutePath !in trackedPaths
                    ) {
                        val sz = file.length().coerceAtLeast(0L)
                        if (file.delete()) {
                            count++
                            bytes += sz
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore unreadable directory
            }
        }
        return count to bytes
    }
}
