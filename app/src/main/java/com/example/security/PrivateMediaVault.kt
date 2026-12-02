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
import java.io.File
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM Hardware-Keystore Encrypted Private Vault (Files, Secure Notes, Offline TOTP 2FA).
 *
 * P1-8 Clarity:
 * - Stored in app-private internal storage (`context.filesDir/private_vault`), which Android already
 *   isolates from MediaStore and other apps. Every file, note, and TOTP secret is encrypted at rest
 *   with AES-256-GCM and a unique 96-bit IV.
 * - NEW-13: Supports separate Keystore keys for Primary Vault (`isDecoy = false`) and Decoy Vault (`isDecoy = true`).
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
            val plainBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext false to "Could not read selected file."
            if (plainBytes.size > 40 * 1024 * 1024) {
                return@withContext false to "File exceeds 40 MB Private Vault encryption limit."
            }
            encryptAndSave(
                plainBytes = plainBytes,
                displayName = displayName,
                originalPath = uri.toString(),
                mimeType = mimeType,
                isDecoy = isDecoy
            )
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
            if (src.length() > 40 * 1024 * 1024) {
                return@withContext false to "File exceeds 40 MB Private Vault limit."
            }
            val plainBytes = src.readBytes()
            val (ok, msg) = encryptAndSave(
                plainBytes = plainBytes,
                displayName = displayName,
                originalPath = filePath,
                mimeType = mimeType,
                isDecoy = isDecoy
            )
            if (ok && shredOriginal) {
                SecureShredderEngine.shredFile(filePath)
            }
            ok to msg
        } catch (e: Exception) {
            false to "Vault lock failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    private suspend fun encryptAndSave(
        plainBytes: ByteArray,
        displayName: String,
        originalPath: String,
        mimeType: String,
        isDecoy: Boolean
    ): Pair<Boolean, String> {
        val secretKey = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipherBytes = cipher.doFinal(plainBytes)

        val vaultFile = File(vaultDir, "vlt_${UUID.randomUUID()}.enc")
        vaultFile.writeBytes(cipherBytes)

        historyRepository.recordVaultItem(
            VaultItemEntity(
                displayName = displayName,
                originalPath = originalPath,
                encryptedFilePath = vaultFile.absolutePath,
                ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
                mimeType = mimeType,
                originalSizeBytes = plainBytes.size.toLong(),
                lockedAtMs = System.currentTimeMillis(),
                isDecoy = isDecoy
            )
        )
        return true to "Encrypted at rest in Private Vault: '$displayName' (AES-256-GCM)."
    }

    suspend fun decryptBytes(item: VaultItemEntity): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val file = File(item.encryptedFilePath)
            if (!file.exists()) return@withContext null
            val cipherBytes = file.readBytes()
            val iv = Base64.decode(item.ivBase64, Base64.NO_WRAP)
            // Try matching alias first, fallback to legacy alias for items locked before v3.0
            decryptWithFallback(cipherBytes, iv, item.isDecoy)
        } catch (_: Exception) {
            null
        }
    }

    private fun decryptWithFallback(cipherBytes: ByteArray, iv: ByteArray, isDecoy: Boolean): ByteArray? {
        return try {
            val key = KeystoreCryptoManager.ensureVaultKeystoreKey(isDecoy)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            if (!isDecoy) {
                try {
                    val legacyKey = KeystoreCryptoManager.ensureDeviceKeystoreKey()
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, legacyKey, GCMParameterSpec(128, iv))
                    cipher.doFinal(cipherBytes)
                } catch (_: Exception) {
                    null
                }
            } else null
        }
    }

    suspend fun decryptPreviewBitmap(item: VaultItemEntity): Bitmap? = withContext(Dispatchers.IO) {
        if (!item.mimeType.startsWith("image/")) return@withContext null
        val plain = decryptBytes(item) ?: return@withContext null
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeByteArray(plain, 0, plain.size, opts)
    }

    suspend fun restoreToDownloads(item: VaultItemEntity): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val plain = decryptBytes(item) ?: return@withContext false to "Unable to decrypt vault item."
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
            val dest = File(safeDir, item.displayName)
            dest.writeBytes(plain)
            SecureShredderEngine.shredFile(item.encryptedFilePath)
            historyRepository.removeVaultItem(item.id)
            true to "Restored '${item.displayName}' to ${safeDir.name}/"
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
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv ?: ByteArray(12).also { SecureRandom().nextBytes(it) }
        val bytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP) to Base64.encodeToString(iv, Base64.NO_WRAP)
    }

    private fun decryptString(cipherB64: String, ivB64: String, isDecoy: Boolean): String? {
        return try {
            val bytes = Base64.decode(cipherB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val plain = decryptWithFallback(bytes, iv, isDecoy) ?: return null
            String(plain, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
