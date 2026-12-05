package com.example.scanner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom
import java.util.UUID

/**
 * 2-Pass Secure File Shredder:
 * Overwrites file contents with cryptographic random bytes (Pass 1) and zero bytes (Pass 2),
 * flushes directly to storage (`fd.sync()`), renames the file to a randomized UUID stub name to obscure
 * the original filename in directory metadata, and unlinks it permanently.
 */
object SecureShredderEngine {

    private const val BUFFER_SIZE = 64 * 1024
    const val MAX_SHRED_BYTES = 120L * 1024L * 1024L // Safety cap for responsiveness

    data class ShredResult(
        val deleted: Boolean,
        val bytesFreed: Long,
        val wasOverwritten: Boolean,
        val exceededSizeCap: Boolean
    )

    suspend fun shredFile(filePath: String): Pair<Boolean, Long> {
        val result = shredFileDetailed(filePath)
        return result.deleted to result.bytesFreed
    }

    suspend fun shredFileDetailed(
        filePath: String,
        maxOverwriteBytes: Long = MAX_SHRED_BYTES
    ): ShredResult = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            return@withContext ShredResult(
                deleted = false,
                bytesFreed = 0L,
                wasOverwritten = false,
                exceededSizeCap = false
            )
        }
        val length = file.length()
        val exceededCap = length > maxOverwriteBytes
        var overwritten = false

        try {
            if (length == 0L) {
                overwritten = true
            } else if (!exceededCap) {
                val random = SecureRandom()
                val randomChunk = ByteArray(BUFFER_SIZE)
                val zeroChunk = ByteArray(BUFFER_SIZE)

                RandomAccessFile(file, "rws").use { raf ->
                    // Pass 1: Cryptographic random overwrite
                    raf.seek(0L)
                    var remaining = length
                    while (remaining > 0L) {
                        currentCoroutineContext().ensureActive()
                        val toWrite = minOf(BUFFER_SIZE.toLong(), remaining).toInt()
                        random.nextBytes(randomChunk)
                        raf.write(randomChunk, 0, toWrite)
                        remaining -= toWrite
                    }
                    raf.fd.sync()

                    // Pass 2: Zero-fill overwrite
                    raf.seek(0L)
                    remaining = length
                    while (remaining > 0L) {
                        currentCoroutineContext().ensureActive()
                        val toWrite = minOf(BUFFER_SIZE.toLong(), remaining).toInt()
                        raf.write(zeroChunk, 0, toWrite)
                        remaining -= toWrite
                    }
                    raf.setLength(0L)
                    raf.fd.sync()
                }
                overwritten = true
            }

            // Obfuscate filename with collision-free UUID before unlink
            val parent = file.parentFile
            val targetToDelete = if (parent != null) {
                val obfuscated = File(parent, "shred_${UUID.randomUUID()}.tmp")
                if (file.renameTo(obfuscated)) obfuscated else file
            } else {
                file
            }
            val deleted = targetToDelete.delete()
            ShredResult(
                deleted = deleted,
                bytesFreed = if (deleted) length else 0L,
                wasOverwritten = overwritten && deleted,
                exceededSizeCap = exceededCap
            )
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (_: Exception) {
            ShredResult(
                deleted = false,
                bytesFreed = 0L,
                wasOverwritten = false,
                exceededSizeCap = exceededCap
            )
        }
    }
}
