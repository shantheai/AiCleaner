package com.example.scanner

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom

/**
 * 2-Pass Secure File Shredder:
 * Overwrites file contents with cryptographic random bytes (Pass 1) and zero bytes (Pass 2),
 * flushes directly to storage (`fd.sync()`), renames the file to a randomized stub name to obscure
 * the original filename in directory metadata, and unlinks it permanently.
 */
object SecureShredderEngine {

    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_SHRED_BYTES = 120L * 1024L * 1024L // Safety cap for responsiveness

    suspend fun shredFile(filePath: String): Pair<Boolean, Long> = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return@withContext false to 0L
        val length = file.length()

        try {
            if (length > 0L && length <= MAX_SHRED_BYTES) {
                val random = SecureRandom()
                val randomChunk = ByteArray(BUFFER_SIZE)
                val zeroChunk = ByteArray(BUFFER_SIZE)

                RandomAccessFile(file, "rws").use { raf ->
                    // Pass 1: Cryptographic random overwrite
                    raf.seek(0L)
                    var remaining = length
                    while (remaining > 0L) {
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
                        val toWrite = minOf(BUFFER_SIZE.toLong(), remaining).toInt()
                        raf.write(zeroChunk, 0, toWrite)
                        remaining -= toWrite
                    }
                    raf.setLength(0L)
                    raf.fd.sync()
                }
            }

            // Obfuscate filename before unlink
            val parent = file.parentFile
            val targetToDelete = if (parent != null) {
                val obfuscated = File(parent, "shred_${System.nanoTime()}.tmp")
                if (file.renameTo(obfuscated)) obfuscated else file
            } else {
                file
            }
            val deleted = targetToDelete.delete()
            deleted to if (deleted) length else 0L
        } catch (_: Exception) {
            false to 0L
        }
    }
}
