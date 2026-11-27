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
        try {
            val trashedFile = File(item.trashPath)
            if (trashedFile.exists()) trashedFile.delete()
        } catch (_: Exception) {
            // Best-effort file deletion
        }
        historyRepository.deleteTrashItemById(item.id)
        true
    }

    suspend fun emptyTrash(): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val items = historyRepository.getTrashItemsOnce()
        var count = 0
        var freed = 0L
        for (item in items) {
            try {
                val f = File(item.trashPath)
                if (f.exists()) f.delete()
            } catch (_: Exception) {
                // Skip locked files
            }
            count++
            freed += item.sizeBytes
        }
        historyRepository.clearAllTrashItems()
        count to freed
    }

    suspend fun purgeExpiredItems(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val items = historyRepository.getTrashItemsOnce()
        var purged = 0
        for (item in items) {
            if (item.expiresAtMs <= now) {
                permanentlyDeleteItem(item)
                purged++
            }
        }
        purged
    }
}
