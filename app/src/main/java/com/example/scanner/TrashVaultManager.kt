package com.example.scanner

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import com.example.data.database.TrashItemEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

sealed class TrashRestoreResult {
    data class RestoredDirect(val targetPath: String) : TrashRestoreResult()
    data class RequiresSafSaveAs(
        val item: TrashItemEntity,
        val suggestedFileName: String,
        val mimeType: String
    ) : TrashRestoreResult()
    data object MissingFile : TrashRestoreResult()
    data class Failed(val reason: String) : TrashRestoreResult()
}

/**
 * Local Safe Trash Vault allowing users to undo accidental deletions within a configurable
 * retention window (7 / 15 / 30 days) before permanent removal.
 *
 * Hardening:
 * - Stores newly trashed items inside app-private internal storage (`context.filesDir/ai_cleaner_trash`)
 *   for privacy parity with the Private Vault (isolated from MediaStore and other apps).
 * - Continues to support restoring, deleting, and sweeping any legacy items previously stored
 *   under `getExternalFilesDir(null)/ai_cleaner_trash`.
 * - Atomic DB-before-delete ordering for SAF documents so a trashed copy is never left untracked
 *   for the orphan sweeper if Room insertion fails, and DB/copy are rolled back if SAF delete fails.
 * - Automatic SAF `CreateDocument` ("Save As") restore fallback on Android 7-10 (API 24-29) and
 *   SAF-only Android 11+ devices where direct filesystem writes are unavailable.
 */
class TrashVaultManager(
    private val context: Context,
    private val historyRepository: CleanerHistoryRepository,
    private val safDocumentDeleter: (Context, Uri) -> Boolean = { ctx, uri ->
        DocumentsContract.deleteDocument(ctx.contentResolver, uri)
    },
    private val sdkIntProvider: () -> Int = { Build.VERSION.SDK_INT },
    private val allFilesAccessProvider: () -> Boolean = {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()
    }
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

        if (!moved) return@withContext false

        val now = System.currentTimeMillis()
        val expiresAt = now + retentionDays.coerceIn(1, 90) * 24L * 60L * 60L * 1000L
        return@withContext try {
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
            true
        } catch (_: Exception) {
            // Atomic rollback: move file back to its original path so it is never orphaned in trash
            rollbackTrashMove(dest, src)
            false
        }
    }

    /**
     * Copies a SAF-backed document into the internal Safe Trash Vault, inserts its tracked Room
     * row BEFORE removing the source document via DocumentsContract, and rolls back both the
     * Room row and trash copy if source deletion fails. This guarantees no deleted SAF document
     * ever sits untracked in the trash directory.
     */
    suspend fun moveSafFileToTrash(file: ScannedFile, retentionDays: Int): Boolean = withContext(Dispatchers.IO) {
        val cleanLeafName = file.name.replace(Regex("[/\\\\\\x00]"), "_").ifBlank { "trashed_saf_file" }
        val safeName = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}_$cleanLeafName"
        val dest = File(trashRootDir, safeName)

        val copiedBytes = try {
            context.contentResolver.openInputStream(file.uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext false
        } catch (_: Exception) {
            dest.delete()
            return@withContext false
        }

        if (!dest.exists() || (file.sizeBytes > 0L && copiedBytes <= 0L)) {
            dest.delete()
            return@withContext false
        }

        val fallbackRestoreDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "AiCleaner_Restored"
        )
        val restorePath = File(fallbackRestoreDir, cleanLeafName).absolutePath
        val now = System.currentTimeMillis()
        val expiresAt = now + retentionDays.coerceIn(1, 90) * 24L * 60L * 60L * 1000L

        // Step 1: Insert tracked Room row BEFORE deleting source SAF document
        val insertedRowId = try {
            historyRepository.insertTrashItem(
                TrashItemEntity(
                    fileName = file.name,
                    originalPath = restorePath,
                    trashPath = dest.absolutePath,
                    sizeBytes = copiedBytes.coerceAtLeast(file.sizeBytes),
                    categoryName = file.category.labelEn,
                    deletedAtMs = now,
                    expiresAtMs = expiresAt
                )
            )
        } catch (_: Exception) {
            // DB insert failed before touching source: remove temporary copy cleanly
            dest.delete()
            return@withContext false
        }

        // Step 2: Delete source SAF document now that the trash copy is safely tracked
        val deletedSource = try {
            safDocumentDeleter(context, file.uri)
        } catch (_: Exception) {
            false
        }

        if (!deletedSource) {
            // Source could not be removed; roll back both the pending DB row and trash copy
            try {
                historyRepository.deleteTrashItemById(insertedRowId)
            } catch (_: Exception) {
                // Best effort rollback
            }
            dest.delete()
            return@withContext false
        }

        true
    }

    private fun rollbackTrashMove(trashedFile: File, originalFile: File) {
        try {
            if (!trashedFile.exists()) return
            originalFile.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
            if (trashedFile.renameTo(originalFile)) return
            trashedFile.inputStream().use { input ->
                originalFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (originalFile.exists() && originalFile.length() == trashedFile.length()) {
                trashedFile.delete()
            }
        } catch (_: Exception) {
            // Leave trashedFile intact for orphan sweeper rather than deleting user data
        }
    }

    /**
     * Checks whether [targetFile] can be written directly via raw [File] APIs without legacy
     * storage permissions. Returns false for shared external storage on Android 7-10 (API 24-29)
     * or Android 11+ without All Files Access so callers can automatically route to SAF Save-As.
     */
    fun canWriteDirectRestoreTarget(targetFile: File): Boolean {
        val canonicalTarget = try {
            targetFile.canonicalPath
        } catch (_: Exception) {
            targetFile.absolutePath
        }
        val appPrivateRoots = listOfNotNull(
            context.filesDir,
            context.cacheDir,
            context.getExternalFilesDir(null)
        ).map { dir ->
            try {
                dir.canonicalPath
            } catch (_: Exception) {
                dir.absolutePath
            }.trimEnd(File.separatorChar) + File.separatorChar
        }
        if (appPrivateRoots.any { canonicalTarget.startsWith(it) }) {
            return true
        }
        return sdkIntProvider() >= Build.VERSION_CODES.R && allFilesAccessProvider()
    }

    suspend fun restoreFromTrashDetailed(item: TrashItemEntity): TrashRestoreResult = withContext(Dispatchers.IO) {
        val trashedFile = File(item.trashPath)
        if (!trashedFile.exists()) {
            historyRepository.deleteTrashItemById(item.id)
            return@withContext TrashRestoreResult.MissingFile
        }

        val targetFile = File(item.originalPath)
        if (!canWriteDirectRestoreTarget(targetFile)) {
            return@withContext TrashRestoreResult.RequiresSafSaveAs(
                item = item,
                suggestedFileName = sanitizeSuggestedFileName(item.fileName),
                mimeType = inferMimeType(item.fileName)
            )
        }

        try {
            targetFile.parentFile?.let { parent ->
                if (!parent.exists()) parent.mkdirs()
            }
        } catch (_: Exception) {
            return@withContext TrashRestoreResult.RequiresSafSaveAs(
                item = item,
                suggestedFileName = sanitizeSuggestedFileName(item.fileName),
                mimeType = inferMimeType(item.fileName)
            )
        }

        val finalTarget = resolveNonCollidingRestoreTarget(targetFile)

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
            try {
                if (finalTarget.exists() && trashedFile.exists()) finalTarget.delete()
            } catch (_: Exception) {
                // Ignore cleanup error
            }
            false
        }

        if (restored) {
            historyRepository.deleteTrashItemById(item.id)
            TrashRestoreResult.RestoredDirect(finalTarget.absolutePath)
        } else if (trashedFile.exists()) {
            // Direct filesystem restore blocked (e.g., read-only volume / OEM restriction): offer SAF Save-As
            TrashRestoreResult.RequiresSafSaveAs(
                item = item,
                suggestedFileName = sanitizeSuggestedFileName(item.fileName),
                mimeType = inferMimeType(item.fileName)
            )
        } else {
            TrashRestoreResult.Failed("Could not restore ${item.fileName}.")
        }
    }

    suspend fun restoreFromTrash(item: TrashItemEntity): Boolean {
        return restoreFromTrashDetailed(item) is TrashRestoreResult.RestoredDirect
    }

    /**
     * Streams a trashed file to a user-selected SAF destination URI (from `CreateDocument`),
     * removing the internal trash copy and Room row only after verified write completion.
     */
    suspend fun restoreFromTrashToUri(
        item: TrashItemEntity,
        destinationUri: Uri
    ): Boolean = withContext(Dispatchers.IO) {
        val trashedFile = File(item.trashPath)
        if (!trashedFile.exists()) {
            historyRepository.deleteTrashItemById(item.id)
            return@withContext false
        }

        val expectedBytes = trashedFile.length()
        val writtenBytes = try {
            val outStream = context.contentResolver.openOutputStream(destinationUri, "w")
                ?: context.contentResolver.openOutputStream(destinationUri)
                ?: return@withContext false
            trashedFile.inputStream().use { input ->
                outStream.use { output ->
                    val copied = input.copyTo(output)
                    output.flush()
                    copied
                }
            }
        } catch (_: Exception) {
            return@withContext false
        }

        if (expectedBytes > 0L && writtenBytes < expectedBytes) {
            // Incomplete copy: keep trashedFile & DB entry intact so user data is never lost
            return@withContext false
        }

        try {
            trashedFile.delete()
        } catch (_: Exception) {
            // Orphan sweeper will reclaim if delete is deferred
        }
        historyRepository.deleteTrashItemById(item.id)
        true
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

    companion object {
        fun sanitizeSuggestedFileName(fileName: String): String {
            return fileName.replace(Regex("[/\\\\\\x00]"), "_").ifBlank { "restored_file" }
        }

        fun inferMimeType(fileName: String): String {
            val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
            if (ext.isBlank()) return "*/*"
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        }

        /**
         * Pure-JVM testable non-colliding restore path resolver.
         * Returns [targetFile] if free; otherwise tries `_restored`, `_restored_1`, `_restored_2`, ...
         * so repeated restores never silently overwrite an existing file.
         */
        fun resolveNonCollidingRestoreTarget(targetFile: File): File {
            if (!targetFile.exists()) return targetFile
            val parent = targetFile.parentFile
            val base = targetFile.nameWithoutExtension
            val ext = targetFile.extension
            val firstSuffix = if (ext.isNotBlank()) "_restored.$ext" else "_restored"
            val firstCandidate = File(parent, "$base$firstSuffix")
            if (!firstCandidate.exists()) return firstCandidate
            var counter = 1
            while (counter <= 10_000) {
                val suffix = if (ext.isNotBlank()) "_restored_${counter}.$ext" else "_restored_$counter"
                val candidate = File(parent, "$base$suffix")
                if (!candidate.exists()) return candidate
                counter++
            }
            val fallbackSuffix = if (ext.isNotBlank()) "_restored_${UUID.randomUUID().toString().take(8)}.$ext" else "_restored_${UUID.randomUUID().toString().take(8)}"
            return File(parent, "$base$fallbackSuffix")
        }
    }
}
