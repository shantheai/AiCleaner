package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local-only AES-256-GCM encryption for AI Cleaner backup export/import.
 * Uses Android Keystore for device-bound secrets and PBKDF2WithHmacSHA256 for
 * portable passphrase-encrypted local backup files exported via SAF.
 * Never logs sensitive backup payloads.
 */
object KeystoreCryptoManager {

    private const val KEYSTORE_ALIAS = "ai_cleaner_local_aes_key"
    const val PRIMARY_VAULT_ALIAS = "ai_cleaner_primary_vault_v3"
    const val DECOY_VAULT_ALIAS = "ai_cleaner_decoy_vault_v3"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val AES_GCM = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val SALT_LEN = 16
    private const val IV_LEN = 12

    data class BackupPayload(
        val preferences: UserPreferences,
        val scanHistory: List<ScanHistoryEntity>,
        val cleanHistory: List<CleanHistoryEntity>
    )

    fun ensureDeviceKeystoreKey(): SecretKey = ensureKeyForAlias(KEYSTORE_ALIAS)

    /**
     * Separate hardware-backed Android Keystore AES-256-GCM keys for Primary Vault vs Decoy Vault.
     */
    fun ensureVaultKeystoreKey(isDecoy: Boolean): SecretKey =
        ensureKeyForAlias(if (isDecoy) DECOY_VAULT_ALIAS else PRIMARY_VAULT_ALIAS)

    private fun ensureKeyForAlias(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    /**
     * Privacy Center PART 4.4: Inventory of Keystore alias names only (NEVER returns key material).
     */
    fun listKeystoreAliases(): List<String> {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val result = mutableListOf<String>()
            val aliases = keyStore.aliases()
            while (aliases.hasMoreElements()) {
                result.add(aliases.nextElement())
            }
            result.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Privacy Center PART 4.4: Irreversibly deletes all AI Cleaner Keystore aliases during full wipe.
     */
    fun deleteAllAppKeystoreKeys() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            listOf(KEYSTORE_ALIAS, PRIMARY_VAULT_ALIAS, DECOY_VAULT_ALIAS).forEach { alias ->
                if (keyStore.containsAlias(alias)) {
                    keyStore.deleteEntry(alias)
                }
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun encryptBackup(payload: BackupPayload, passphrase: String): ByteArray {
        val plainJson = serializePayload(payload).toByteArray(Charsets.UTF_8)
        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val secretKey = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson)

        val envelope = JSONObject().apply {
            put("format", "AI_CLEANER_ENC_V1")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("data", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }
        return envelope.toString().toByteArray(Charsets.UTF_8)
    }

    fun decryptBackup(encryptedBytes: ByteArray, passphrase: String): BackupPayload {
        val envelope = JSONObject(String(encryptedBytes, Charsets.UTF_8))
        require(envelope.optString("format") == "AI_CLEANER_ENC_V1") {
            "Unsupported backup file format."
        }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val cipherBytes = Base64.decode(envelope.getString("data"), Base64.NO_WRAP)
        val secretKey = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plainJson = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        return deserializePayload(plainJson)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun serializePayload(payload: BackupPayload): String {
        val root = JSONObject()
        val p = payload.preferences
        root.put(
            "preferences",
            JSONObject().apply {
                put("themeMode", p.themeMode.id)
                put("reducedTransparency", p.reducedTransparency)
                put("reducedMotion", p.reducedMotion)
                put("performanceMode", p.performanceMode)
                put("hindiEnabled", p.hindiEnabled)
                put("alert85Enabled", p.alert85Enabled)
                put("alert95Enabled", p.alert95Enabled)
                put("weeklySummaryEnabled", p.weeklySummaryEnabled)
                put("biometricLockEnabled", p.biometricLockEnabled)
                put("confirmBeforeClean", p.confirmBeforeClean)
                put("onboardingCompleted", p.onboardingCompleted)
            }
        )
        root.put(
            "scans",
            JSONArray().apply {
                payload.scanHistory.forEach { s ->
                    put(
                        JSONObject().apply {
                            put("timestampMs", s.timestampMs)
                            put("filesScanned", s.filesScanned)
                            put("safeBytes", s.safeBytes)
                            put("reviewBytes", s.reviewBytes)
                            put("protectedBytes", s.protectedBytes)
                            put("duplicateGroups", s.duplicateGroups)
                        }
                    )
                }
            }
        )
        root.put(
            "cleans",
            JSONArray().apply {
                payload.cleanHistory.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("timestampMs", c.timestampMs)
                            put("filesRemoved", c.filesRemoved)
                            put("bytesFreed", c.bytesFreed)
                            put("duplicatesReviewed", c.duplicatesReviewed)
                            put("protectedTouched", c.protectedTouched)
                        }
                    )
                }
            }
        )
        return root.toString()
    }

    private fun deserializePayload(json: String): BackupPayload {
        val root = JSONObject(json)
        val pObj = root.getJSONObject("preferences")
        val themeId = pObj.optString("themeMode", AppThemeMode.CRYSTAL_LIGHT.id)
        val prefs = UserPreferences(
            themeMode = AppThemeMode.entries.find { it.id == themeId } ?: AppThemeMode.CRYSTAL_LIGHT,
            reducedTransparency = pObj.optBoolean("reducedTransparency", false),
            reducedMotion = pObj.optBoolean("reducedMotion", false),
            performanceMode = pObj.optBoolean("performanceMode", false),
            hindiEnabled = pObj.optBoolean("hindiEnabled", false),
            alert85Enabled = pObj.optBoolean("alert85Enabled", true),
            alert95Enabled = pObj.optBoolean("alert95Enabled", true),
            weeklySummaryEnabled = pObj.optBoolean("weeklySummaryEnabled", false),
            biometricLockEnabled = pObj.optBoolean("biometricLockEnabled", false),
            confirmBeforeClean = pObj.optBoolean("confirmBeforeClean", true),
            onboardingCompleted = pObj.optBoolean("onboardingCompleted", true)
        )
        val scans = mutableListOf<ScanHistoryEntity>()
        val scanArr = root.optJSONArray("scans") ?: JSONArray()
        for (i in 0 until scanArr.length()) {
            val o = scanArr.getJSONObject(i)
            scans.add(
                ScanHistoryEntity(
                    timestampMs = o.optLong("timestampMs"),
                    filesScanned = o.optInt("filesScanned"),
                    safeBytes = o.optLong("safeBytes"),
                    reviewBytes = o.optLong("reviewBytes"),
                    protectedBytes = o.optLong("protectedBytes"),
                    duplicateGroups = o.optInt("duplicateGroups")
                )
            )
        }
        val cleans = mutableListOf<CleanHistoryEntity>()
        val cleanArr = root.optJSONArray("cleans") ?: JSONArray()
        for (i in 0 until cleanArr.length()) {
            val o = cleanArr.getJSONObject(i)
            cleans.add(
                CleanHistoryEntity(
                    timestampMs = o.optLong("timestampMs"),
                    filesRemoved = o.optInt("filesRemoved"),
                    bytesFreed = o.optLong("bytesFreed"),
                    duplicatesReviewed = o.optInt("duplicatesReviewed"),
                    protectedTouched = o.optInt("protectedTouched")
                )
            )
        }
        return BackupPayload(prefs, scans, cleans)
    }
}
