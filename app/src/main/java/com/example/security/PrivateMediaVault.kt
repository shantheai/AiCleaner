package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.util.Base64
import com.example.data.database.VaultItemEntity
import com.example.data.database.VaultNoteEntity
import com.example.data.database.VaultTotpEntity
import com.example.data.repository.CleanerHistoryRepository
import com.example.domain.model.DecryptedTotpEntry
import com.example.domain.model.DecryptedVaultNote
import com.example.scanner.SecureShredderEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM Hardware-Keystore Encrypted Private Vault (Files, Secure Notes, Offline TOTP 2FA).
 *
 * Security & Memory Hardening (v2.1.5):
 * - Stored in app-private internal storage (`context.filesDir/private_vault`), isolated from
 *   MediaStore and other apps. Every file, note, and TOTP secret is encrypted at rest with
 *   AES-256-GCM and a unique 96-bit IV.
 * - L-2 Streaming Encryption/Decryption: streams files in 64 KB chunks via CipherOutputStream /
 *   CipherInputStream, eliminating full-file heap doubling while preserving 100% compatibility
 *   with existing encrypted vault files.
 * - L-1 Path-Safe Restore: strictly sanitizes restored filenames and verifies canonical output
 *   containment inside the Downloads restore folder.
 */
class PrivateMediaVault(
    private val context: Context,
    private val historyRepository: CleanerHistoryRepository
) {
    private val vaultDir: File
        get() = File(context.filesDir, "private_vault").apply {
            if (!exists()) mkdirs()
        }

    suspend fun lockFromUri(
        uri: Uri,
        displayName: String,
        mimeType: String,
        isDecoy: Boolean = false
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext false to "Could not read selected file."
            stream.use { input ->
                encryptStreamAndSave(
                    input = input,
                    displayName = displayName,
                    originalPath = uri.toString(),
                    mimeType = mimeType,
                    isDecoy = isDecoy
                )
            }
        } catch (e: Exception) {
            false to "Vault lock failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    suspend fun lockFromFilePath(
        filePath: String,
        displayName: String,
        mimeType: String,
        shredOriginal: Boolean = false,
        isDecoy: Boolean = false
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val src = File(filePath)
            if (!src.exists() || !src.isFile) return@withContext false to "File not found."
            val (ok, msg) = src.inputStream().use { input ->
                encryptStreamAndSave(
                    input = input,
                    displayName = displayName,
                    originalPath = filePath,
                    mimeType = mimeType,
                    isDecoy = isDecoy
                )
            }
            if (ok && shredOriginal) {
                SecureShredderEngine.shredFile(filePath)
            }
            ok to msg
        } catch (e: Exception) {
            false to "Vault lock failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    private suspend fun encryptStreamAndSave(
        input: InputStream,
        displayName: String,
        originalPath: String,
        mimeType: String,
        isDecoy: Boolean
    ): Pair<Boolean, String> {
        val secretKey = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
        val vaultFile = File(vaultDir, "vlt_${UUID.randomUUID()}.enc")
        return try {
            val (iv, totalBytes) = vaultFile.outputStream().use { rawOut ->
                encryptStream(input, rawOut, secretKey)
            }
            historyRepository.recordVaultItem(
                VaultItemEntity(
                    displayName = sanitizeRestoreFileName(displayName),
                    originalPath = originalPath,
                    encryptedFilePath = vaultFile.absolutePath,
                    ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                    mimeType = mimeType,
                    originalSizeBytes = totalBytes,
                    lockedAtMs = System.currentTimeMillis(),
                    isDecoy = isDecoy
                )
            )
            true to "Encrypted at rest in Private Vault: '$displayName' (AES-256-GCM streaming)."
        } catch (e: Exception) {
            vaultFile.delete()
            false to "Vault encryption failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    suspend fun decryptBytes(item: VaultItemEntity): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val file = File(item.encryptedFilePath)
            if (!file.exists()) return@withContext null
            val iv = Base64.decode(item.ivBase64, Base64.NO_WRAP)
            val baos = ByteArrayOutputStream()
            val ok = decryptFileToStreamWithFallback(file, iv, item.isDecoy, baos)
            if (ok) baos.toByteArray() else null
        } catch (_: Exception) {
            null
        }
    }

    private fun decryptFileToStreamWithFallback(
        encryptedFile: File,
        iv: ByteArray,
        isDecoy: Boolean,
        output: OutputStream
    ): Boolean {
        val primaryKey = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
        val primaryOk = try {
            encryptedFile.inputStream().use { rawIn ->
                decryptStream(rawIn, output, primaryKey, iv)
            }
            true
        } catch (_: Exception) {
            false
        }
        if (primaryOk) return true
        if (!isDecoy) {
            val legacyKey = KeystoreCryptoManager.ensureDeviceKeystoreKey()
            return try {
                encryptedFile.inputStream().use { rawIn ->
                    decryptStream(rawIn, output, legacyKey, iv)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
        return false
    }

    private fun decryptBytesWithFallback(cipherBytes: ByteArray, iv: ByteArray, isDecoy: Boolean): ByteArray? {
        return try {
            val key = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            if (!isDecoy) {
                try {
                    val legacyKey = KeystoreCryptoManager.ensureDeviceKeystoreKey()
                    val cipher = Cipher.getInstance(AES_GCM)
                    cipher.init(Cipher.DECRYPT_MODE, legacyKey, GCMParameterSpec(GCM_TAG_BITS, iv))
                    cipher.doFinal(cipherBytes)
                } catch (_: Exception) {
                    null
                }
            } else null
        }
    }

    suspend fun decryptPreviewBitmap(item: VaultItemEntity): Bitmap? = withContext(Dispatchers.IO) {
        if (!item.mimeType.startsWith("image/")) return@withContext null
        if (item.originalSizeBytes > MAX_PREVIEW_BYTES) return@withContext null
        val plain = decryptBytes(item) ?: return@withContext null
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeByteArray(plain, 0, plain.size, opts)
    }

    suspend fun restoreToDownloads(item: VaultItemEntity): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val encFile = File(item.encryptedFilePath)
        if (!encFile.exists()) return@withContext false to "Encrypted vault file not found."
        val iv = try {
            Base64.decode(item.ivBase64, Base64.NO_WRAP)
        } catch (_: Exception) {
            return@withContext false to "Invalid vault encryption metadata."
        }
        try {
            val outDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "AICleaner_Restored"
            ).apply { mkdirs() }
            val safeDir = if (outDir.exists() && outDir.canWrite()) {
                outDir
            } else {
                File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Restored").apply { mkdirs() }
            }
            val dest = resolveSafeRestoreFile(safeDir, item.displayName)
            val tempDest = File(safeDir, ".restore_${UUID.randomUUID()}.tmp")

            val decrypted = try {
                // Stream primary key decryption to temp file; retry with legacy key cleanly on failure
                var ok = try {
                    tempDest.outputStream().use { out ->
                        encFile.inputStream().use { rawIn ->
                            decryptStream(rawIn, out, KeystoreCryptoManager.ensureVaultKeystoreKey(item.isDecoy), iv)
                        }
                    }
                    true
                } catch (_: Exception) {
                    tempDest.delete()
                    false
                }
                if (!ok && !item.isDecoy) {
                    ok = try {
                        tempDest.outputStream().use { out ->
                            encFile.inputStream().use { rawIn ->
                                decryptStream(rawIn, out, KeystoreCryptoManager.ensureDeviceKeystoreKey(), iv)
                            }
                        }
                        true
                    } catch (_: Exception) {
                        tempDest.delete()
                        false
                    }
                }
                ok
            } catch (_: Exception) {
                tempDest.delete()
                false
            }

            if (!decrypted || !tempDest.exists()) {
                tempDest.delete()
                return@withContext false to "Unable to decrypt vault item."
            }

            if (!tempDest.renameTo(dest)) {
                tempDest.inputStream().use { input ->
                    dest.outputStream().use { output -> input.copyTo(output, STREAM_BUFFER_BYTES) }
                }
                tempDest.delete()
            }

            SecureShredderEngine.shredFile(item.encryptedFilePath)
            historyRepository.removeVaultItem(item.id)
            true to "Restored '${dest.name}' to ${safeDir.name}/"
        } catch (e: Exception) {
            false to "Restore failed: ${e.localizedMessage ?: "Storage permission needed"}"
        }
    }

    suspend fun shredVaultItem(item: VaultItemEntity): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        SecureShredderEngine.shredFile(item.encryptedFilePath)
        historyRepository.removeVaultItem(item.id)
        true to "Overwritten & removed '${item.displayName}' from Private Vault."
    }

    // ---- NEW-19: Encrypted Secure Notes ----
    suspend fun saveSecureNote(
        title: String,
        body: String,
        isDecoy: Boolean,
        existingId: Long = 0L
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val (tCipher, tIv) = encryptString(title.trim().ifBlank { "Untitled Note" }, isDecoy)
            val (bCipher, bIv) = encryptString(body, isDecoy)
            historyRepository.insertVaultNote(
                VaultNoteEntity(
                    id = existingId,
                    titleCipherBase64 = tCipher,
                    titleIvBase64 = tIv,
                    bodyCipherBase64 = bCipher,
                    bodyIvBase64 = bIv,
                    updatedAtMs = System.currentTimeMillis(),
                    isDecoy = isDecoy
                )
            )
            true to "Encrypted note saved (AES-256-GCM)."
        } catch (e: Exception) {
            false to "Could not encrypt note: ${e.localizedMessage ?: "Error"}"
        }
    }

    suspend fun decryptNotes(entities: List<VaultNoteEntity>, isDecoy: Boolean): List<DecryptedVaultNote> =
        withContext(Dispatchers.IO) {
            entities.filter { it.isDecoy == isDecoy }.mapNotNull { entity ->
                val title = decryptString(entity.titleCipherBase64, entity.titleIvBase64, isDecoy) ?: return@mapNotNull null
                val body = decryptString(entity.bodyCipherBase64, entity.bodyIvBase64, isDecoy) ?: ""
                DecryptedVaultNote(
                    id = entity.id,
                    title = title,
                    body = body,
                    updatedAtMs = entity.updatedAtMs,
                    isDecoy = entity.isDecoy
                )
            }
        }

    // ---- NEW-20: Encrypted Offline TOTP 2FA Secrets ----
    suspend fun saveTotpEntry(
        issuer: String,
        accountLabel: String,
        secretBase32: String,
        periodSec: Int = 30,
        digits: Int = 6,
        isDecoy: Boolean = false
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val cleanSecret = secretBase32.uppercase().replace(" ", "").replace("-", "").trim()
        if (cleanSecret.length < 8 || OfflineTotpGenerator.decodeBase32(cleanSecret).isEmpty()) {
            return@withContext false to "Invalid Base32 TOTP secret key."
        }
        try {
            val (sCipher, sIv) = encryptString(cleanSecret, isDecoy)
            historyRepository.insertVaultTotp(
                VaultTotpEntity(
                    issuer = issuer.trim().ifBlank { "Offline 2FA" },
                    accountLabel = accountLabel.trim().ifBlank { "Account" },
                    secretCipherBase64 = sCipher,
                    secretIvBase64 = sIv,
                    periodSec = periodSec.coerceIn(15, 120),
                    digits = digits.coerceIn(6, 8),
                    createdAtMs = System.currentTimeMillis(),
                    isDecoy = isDecoy
                )
            )
            true to "Saved offline 2FA account '${issuer.ifBlank { accountLabel }}' (AES-256-GCM)."
        } catch (e: Exception) {
            false to "Failed to encrypt TOTP secret: ${e.localizedMessage ?: "Error"}"
        }
    }

    suspend fun decryptTotps(entities: List<VaultTotpEntity>, isDecoy: Boolean): List<DecryptedTotpEntry> =
        withContext(Dispatchers.IO) {
            entities.filter { it.isDecoy == isDecoy }.mapNotNull { entity ->
                val secret = decryptString(entity.secretCipherBase64, entity.secretIvBase64, isDecoy) ?: return@mapNotNull null
                DecryptedTotpEntry(
                    id = entity.id,
                    issuer = entity.issuer,
                    accountLabel = entity.accountLabel,
                    secretBase32 = secret,
                    periodSec = entity.periodSec,
                    digits = entity.digits,
                    isDecoy = entity.isDecoy
                )
            }
        }

    /**
     * Overwrites and deletes every encrypted file on disk inside `filesDir/private_vault`
     * AND clears all Room vault metadata tables (`vault_items`, `vault_notes`, `vault_totp`).
     * Used by Privacy Center "Delete all app data" and confirmed Dead Man's Switch wipe.
     */
    suspend fun wipeAllVaultFiles() = withContext(Dispatchers.IO) {
        vaultDir.listFiles()?.forEach { file ->
            if (file.isFile) {
                SecureShredderEngine.shredFile(file.absolutePath)
            }
        }
        historyRepository.clearAllVaultTables()
    }

    private fun encryptString(plain: String, isDecoy: Boolean): Pair<String, String> {
        val key = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
        val bytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
    }

    private fun decryptString(cipherB64: String, ivB64: String, isDecoy: Boolean): String? {
        return try {
            val bytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val plain = decryptBytesWithFallback(bytes, iv, isDecoy) ?: return null
            String(plain, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val AES_GCM = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val STREAM_BUFFER_BYTES = 64 * 1024
        private const val MAX_PREVIEW_BYTES = 40L * 1024L * 1024L

        /**
         * L-1 Path Sanitization: strips directory separators, traversal segments (`..`),
         * and control characters so restored filenames can never escape the Downloads restore folder.
         */
        fun sanitizeRestoreFileName(displayName: String): String {
            val leaf = displayName
                .replace('\\', '/')
                .substringAfterLast('/')
                .replace(Regex("[\\x00-\\x1F\\x7F]"), "")
                .replace(Regex("[:*?\"<>|]"), "_")
                .trim()
                .trimStart('.')
            val cleaned = leaf.replace("..", "_").trim()
            return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
                "restored_vault_item"
            } else {
                cleaned.take(180)
            }
        }

        /**
         * Resolves a collision-safe destination inside [targetDir] and enforces canonical path containment.
         */
        fun resolveSafeRestoreFile(targetDir: File, displayName: String): File {
            val safeName = sanitizeRestoreFileName(displayName)
            var candidate = File(targetDir, safeName)
            val canonicalDir = targetDir.canonicalFile
            val dirPrefix = canonicalDir.path.trimEnd(File.separatorChar) + File.separatorChar
            require(candidate.canonicalFile.path.startsWith(dirPrefix)) {
                "Resolved restore path escapes target directory."
            }
            if (candidate.exists()) {
                val base = candidate.nameWithoutExtension.ifBlank { "restored_vault_item" }
                val ext = candidate.extension
                val suffix = System.currentTimeMillis().toString().takeLast(6)
                val uniqueName = if (ext.isNotBlank()) "${base}_$suffix.$ext" else "${base}_$suffix"
                candidate = File(targetDir, uniqueName)
                require(candidate.canonicalFile.path.startsWith(dirPrefix)) {
                    "Resolved unique restore path escapes target directory."
                }
            }
            return candidate
        }

        /**
         * L-2 Streaming AES-256-GCM encryption in 64 KB chunks (returns IV + plaintext byte count).
         */
        fun encryptStream(
            input: InputStream,
            output: OutputStream,
            key: SecretKey,
            explicitIv: ByteArray? = null
        ): Pair<ByteArray, Long> {
            val cipher = Cipher.getInstance(AES_GCM)
            if (explicitIv != null) {
                cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, explicitIv))
            } else {
                cipher.init(Cipher.ENCRYPT_MODE, key)
            }
            val iv = cipher.iv ?: explicitIv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
            var totalRead = 0L
            val buffer = ByteArray(STREAM_BUFFER_BYTES)
            CipherOutputStream(output, cipher).use { cos ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    cos.write(buffer, 0, read)
                    totalRead += read
                }
                cos.flush()
            }
            return iv to totalRead
        }

        /**
         * L-2 Streaming AES-256-GCM decryption in 64 KB chunks (verifies GCM authentication tag on close).
         */
        fun decryptStream(
            input: InputStream,
            output: OutputStream,
            key: SecretKey,
            iv: ByteArray
        ): Long {
            val cipher = Cipher.getInstance(AES_GCM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            var totalWritten = 0L
            val buffer = ByteArray(STREAM_BUFFER_BYTES)
            CipherInputStream(input, cipher).use { cis ->
                while (true) {
                    val read = cis.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    totalWritten += read
                }
            }
            output.flush()
            return totalWritten
        }
    }
}
