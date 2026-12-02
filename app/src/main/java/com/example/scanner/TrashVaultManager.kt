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
 */
class TrashVaultManager(
    private val context: Context,
    private val historyRepository: CleanerHistoryRepository
) {
    private val trashRootDir: File
        get() = File(context.getExternalFilesDir(null) ?: context.filesDir, "ai_cleaner_trash").apply {
            if (!exists()) mkdirs()
        }

    suspend fun moveToTrash(file: ScannedFile, retentionDays: Int): Boolean = withContext(Dispatchers.IO) {
        val originalPath = file.absolutePath ?: return@withContext false
        val src = File(originalPath)
        if (!src.exists() || !src.isFile) return@withContext false

        val safeName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}_${src.name}"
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
            val removed = try {
                val f = File(item.trashPath)
                !f.exists() || f.delete()
            } catch (_: Exception) {
                false
            }
            if (removed) {
                historyRepository.deleteTrashItemById(item.id)
                count++
                freed += item.sizeBytes
            }
        }
        // Sweep any orphaned files left in trashRootDir without a matching Room record
        val (orphanCount, orphanBytes) = sweepOrphanedTrashFiles(trackedPaths)
        (count + orphanCount) to (freed + orphanBytes)
    }

    suspend fun purgeExpiredItems(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val items = historyRepository.getTrashItemsOnce()
        val trackedPaths = items.mapTo(HashSet()) { it.trashPath }
        var purged = 0
        for (item in items) {
            if (item.expiresAtMs <= now) {
                if (permanentlyDeleteItem(item)) {
                    purged++
                }
            }
        }
        val (orphanCount, _) = sweepOrphanedTrashFiles(trackedPaths)
        purged + orphanCount
    }

    private fun sweepOrphanedTrashFiles(trackedPaths: Set<String>): Pair<Int, Long> {
        var count = 0
        var bytes = 0L
        try {
            trashRootDir.listFiles()?.forEach { file ->
                if (file.isFile && file.absolutePath !in trackedPaths) {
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
        return count to bytes
    }
}
