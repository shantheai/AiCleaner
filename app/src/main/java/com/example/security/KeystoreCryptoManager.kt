package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.data.database.CleanHistoryEntity
import com.example.data.database.ScanHistoryEntity
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.ChargingAnimStyle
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
 * Uses Android Keystore for device-bound secrets and PBKDF2WithHmacSHA256 (100,000 iterations)
 * for portable passphrase-encrypted local backup files exported via SAF.
 *
 * M-2 Hardening:
 * - Versioned envelope `AI_CLEANER_ENC_V2` serializes all UserPreferences fields at 100,000 PBKDF2 iterations.
 * - Preserves full backward-compatible decryption of `AI_CLEANER_ENC_V1` backups (65,536 iterations).
 * - Tracks exact `presentPreferenceKeys` on import so missing keys never overwrite existing DataStore settings.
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

    const val BACKUP_FORMAT_V1 = "AI_CLEANER_ENC_V1"
    const val BACKUP_FORMAT_V2 = "AI_CLEANER_ENC_V2"
    const val BACKUP_KDF_ITERATIONS_V1 = 65_536
    const val BACKUP_KDF_ITERATIONS_V2 = 100_000

    data class BackupPayload(
        val preferences: UserPreferences,
        val scanHistory: List<ScanHistoryEntity>,
        val cleanHistory: List<CleanHistoryEntity>,
        val presentPreferenceKeys: Set<String> = emptySet()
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
        val secretKey = deriveKey(passphrase, salt, BACKUP_KDF_ITERATIONS_V2)

        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainJson)

        val envelope = JSONObject().apply {
            put("format", BACKUP_FORMAT_V2)
            put("kdfIterations", BACKUP_KDF_ITERATIONS_V2)
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("data", Base64.encodeToString(cipherBytes, Base64.NO_WRAP))
        }
        return envelope.toString().toByteArray(Charsets.UTF_8)
    }

    fun decryptBackup(encryptedBytes: ByteArray, passphrase: String): BackupPayload {
        val envelope = JSONObject(String(encryptedBytes, Charsets.UTF_8))
        val format = envelope.optString("format")
        require(format == BACKUP_FORMAT_V1 || format == BACKUP_FORMAT_V2) {
            "Unsupported backup file format."
        }
        val iterations = when (format) {
            BACKUP_FORMAT_V1 -> BACKUP_KDF_ITERATIONS_V1
            else -> envelope.optInt("kdfIterations", BACKUP_KDF_ITERATIONS_V2).coerceIn(10_000, 1_000_000)
        }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
        val cipherBytes = Base64.decode(envelope.getString("data"), Base64.NO_WRAP)
        val secretKey = deriveKey(passphrase, salt, iterations)

        val cipher = Cipher.getInstance(AES_GCM)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plainJson = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        return deserializePayload(plainJson)
    }

    private fun deriveKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int = BACKUP_KDF_ITERATIONS_V2
    ): SecretKey {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    internal fun serializePayload(payload: BackupPayload): String {
        val root = JSONObject()
        val p = payload.preferences
        root.put(
            "preferences",
            JSONObject().apply {
                put("themeMode", p.themeMode.id)
                put("reducedTransparency", p.reducedTransparency)
                put("reducedMotion", p.reducedMotion)
                put("performanceMode", p.performanceMode)
                put("highContrast", p.highContrast)
                put("hindiEnabled", p.hindiEnabled)
                put("appLanguage", p.appLanguage.code)
                put("chargingAnimStyle", p.chargingAnimStyle.id)
                put("alert85Enabled", p.alert85Enabled)
                put("alert95Enabled", p.alert95Enabled)
                put("weeklySummaryEnabled", p.weeklySummaryEnabled)
                put("biometricLockEnabled", p.biometricLockEnabled)
                put("confirmBeforeClean", p.confirmBeforeClean)
                put("useSafeTrashVault", p.useSafeTrashVault)
                put("trashRetentionDays", p.trashRetentionDays)
                put("scheduledMonitorEnabled", p.scheduledMonitorEnabled)
                put("onboardingCompleted", p.onboardingCompleted)
                put("safOnlyMode", p.safOnlyMode)
                put("flagSecureEnabled", p.flagSecureEnabled)
                put("duplicateWatchEnabled", p.duplicateWatchEnabled)
                put("clipboardAutoClearSec", p.clipboardAutoClearSec)
                put("autoLockTimeoutSec", p.autoLockTimeoutSec)
                put("deadManSwitchDays", p.deadManSwitchDays)
                put("intruderLogEnabled", p.intruderLogEnabled)
                put("batteryChargeTargetReminderEnabled", p.batteryChargeTargetReminderEnabled)
                put("batteryChargeTargetPercent", p.batteryChargeTargetPercent)
                put("batteryLowAlertEnabled", p.batteryLowAlertEnabled)
                put("batteryLowThresholdPercent", p.batteryLowThresholdPercent)
                put("batteryHighTempAlertEnabled", p.batteryHighTempAlertEnabled)
                put("batteryHighTempThresholdC", p.batteryHighTempThresholdC)
                put("batteryTempRecoveryAlertEnabled", p.batteryTempRecoveryAlertEnabled)
                put("batteryUnusualDrainAlertEnabled", p.batteryUnusualDrainAlertEnabled)
                put("batterySlowChargingAlertEnabled", p.batterySlowChargingAlertEnabled)
                put("batteryHistoryRetentionDays", p.batteryHistoryRetentionDays)
                put("storageDisclosureAccepted", p.storageDisclosureAccepted)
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
                            put("scanMode", s.scanMode)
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

    internal fun deserializePayload(json: String): BackupPayload {
        val root = JSONObject(json)
        val pObj = root.getJSONObject("preferences")
        val presentKeys = HashSet<String>()
        val keyIter = pObj.keys()
        while (keyIter.hasNext()) {
            presentKeys.add(keyIter.next())
        }
        if ("batteryLimit80AlertEnabled" in presentKeys) {
            presentKeys.add("batteryChargeTargetReminderEnabled")
        }

        val defaults = UserPreferences()
        val themeId = pObj.optString("themeMode", defaults.themeMode.id)
        val hindiFlag = pObj.optBoolean("hindiEnabled", defaults.hindiEnabled)
        val langCode = pObj.optString(
            "appLanguage",
            if (hindiFlag) AppLanguage.HINDI.code else defaults.appLanguage.code
        )
        val language = AppLanguage.entries.find { it.code == langCode } ?: AppLanguage.ENGLISH
        val animStyleId = pObj.optString("chargingAnimStyle", defaults.chargingAnimStyle.id)
        val animStyle = ChargingAnimStyle.entries.find { it.id == animStyleId } ?: ChargingAnimStyle.LIQUID_WAVE

        val prefs = UserPreferences(
            themeMode = AppThemeMode.entries.find { it.id == themeId } ?: AppThemeMode.AMOLED_BLACK,
            reducedTransparency = pObj.optBoolean("reducedTransparency", defaults.reducedTransparency),
            reducedMotion = pObj.optBoolean("reducedMotion", defaults.reducedMotion),
            performanceMode = pObj.optBoolean("performanceMode", defaults.performanceMode),
            highContrast = pObj.optBoolean("highContrast", defaults.highContrast),
            hindiEnabled = hindiFlag || language == AppLanguage.HINDI,
            appLanguage = language,
            chargingAnimStyle = animStyle,
            alert85Enabled = pObj.optBoolean("alert85Enabled", defaults.alert85Enabled),
            alert95Enabled = pObj.optBoolean("alert95Enabled", defaults.alert95Enabled),
            weeklySummaryEnabled = pObj.optBoolean("weeklySummaryEnabled", defaults.weeklySummaryEnabled),
            biometricLockEnabled = pObj.optBoolean("biometricLockEnabled", defaults.biometricLockEnabled),
            confirmBeforeClean = pObj.optBoolean("confirmBeforeClean", defaults.confirmBeforeClean),
            useSafeTrashVault = pObj.optBoolean("useSafeTrashVault", defaults.useSafeTrashVault),
            trashRetentionDays = pObj.optInt("trashRetentionDays", defaults.trashRetentionDays).coerceIn(1, 90),
            scheduledMonitorEnabled = pObj.optBoolean("scheduledMonitorEnabled", defaults.scheduledMonitorEnabled),
            onboardingCompleted = pObj.optBoolean("onboardingCompleted", true),
            safOnlyMode = pObj.optBoolean("safOnlyMode", defaults.safOnlyMode),
            flagSecureEnabled = pObj.optBoolean("flagSecureEnabled", defaults.flagSecureEnabled),
            duplicateWatchEnabled = pObj.optBoolean("duplicateWatchEnabled", defaults.duplicateWatchEnabled),
            clipboardAutoClearSec = pObj.optInt("clipboardAutoClearSec", defaults.clipboardAutoClearSec).coerceIn(0, 300),
            autoLockTimeoutSec = pObj.optInt("autoLockTimeoutSec", defaults.autoLockTimeoutSec).coerceIn(0, 600),
            deadManSwitchDays = pObj.optInt("deadManSwitchDays", defaults.deadManSwitchDays).coerceIn(0, 365),
            intruderLogEnabled = pObj.optBoolean("intruderLogEnabled", defaults.intruderLogEnabled),
            batteryChargeTargetReminderEnabled = when {
                pObj.has("batteryChargeTargetReminderEnabled") ->
                    pObj.optBoolean("batteryChargeTargetReminderEnabled", defaults.batteryChargeTargetReminderEnabled)
                pObj.has("batteryLimit80AlertEnabled") ->
                    pObj.optBoolean("batteryLimit80AlertEnabled", defaults.batteryChargeTargetReminderEnabled)
                else -> defaults.batteryChargeTargetReminderEnabled
            },
            batteryChargeTargetPercent = pObj.optInt("batteryChargeTargetPercent", defaults.batteryChargeTargetPercent).coerceIn(80, 100),
            batteryLowAlertEnabled = pObj.optBoolean("batteryLowAlertEnabled", defaults.batteryLowAlertEnabled),
            batteryLowThresholdPercent = pObj.optInt("batteryLowThresholdPercent", defaults.batteryLowThresholdPercent).coerceIn(10, 25),
            batteryHighTempAlertEnabled = pObj.optBoolean("batteryHighTempAlertEnabled", defaults.batteryHighTempAlertEnabled),
            batteryHighTempThresholdC = pObj.optInt("batteryHighTempThresholdC", defaults.batteryHighTempThresholdC).coerceIn(38, 46),
            batteryTempRecoveryAlertEnabled = pObj.optBoolean("batteryTempRecoveryAlertEnabled", defaults.batteryTempRecoveryAlertEnabled),
            batteryUnusualDrainAlertEnabled = pObj.optBoolean("batteryUnusualDrainAlertEnabled", defaults.batteryUnusualDrainAlertEnabled),
            batterySlowChargingAlertEnabled = pObj.optBoolean("batterySlowChargingAlertEnabled", defaults.batterySlowChargingAlertEnabled),
            batteryHistoryRetentionDays = pObj.optInt("batteryHistoryRetentionDays", defaults.batteryHistoryRetentionDays).coerceIn(7, 30),
            storageDisclosureAccepted = pObj.optBoolean("storageDisclosureAccepted", defaults.storageDisclosureAccepted)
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
                    duplicateGroups = o.optInt("duplicateGroups"),
                    scanMode = o.optString("scanMode", "NORMAL")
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
        return BackupPayload(prefs, scans, cleans, presentKeys)
    }
}
