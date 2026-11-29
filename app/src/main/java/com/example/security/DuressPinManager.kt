package com.example.security

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import com.example.domain.model.PinAuthOutcome
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * NEW-13 & NEW-15: Zero-Knowledge Primary PIN + Duress PIN (Decoy Vault) & Dead Man's Switch Manager.
 *
 * Security design:
 * - Primary PIN unlocks real Private Vault (`PRIMARY_VAULT_ALIAS`).
 * - Duress PIN seamlessly opens the plausible Decoy Vault (`DECOY_VAULT_ALIAS`) while real vault stays encrypted.
 * - Uses PBKDF2WithHmacSHA256 (100,000 iterations + unique 16-byte SecureRandom salt) and stores ONLY
 *   the derived salted hash — NEVER stores plaintext PINs.
 * - Constant-time byte comparison (`MessageDigest.isEqual`) prevents timing side-channels.
 */
class DuressPinManager(context: Context) {

    private val appContext = context.applicationContext

    // Lazy initialization prevents main-thread disk reads during ViewModel startup
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun hasPrimaryPin(): Boolean =
        !prefs.getString(KEY_PRIMARY_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PRIMARY_SALT, null).isNullOrBlank()

    fun hasDuressPin(): Boolean =
        !prefs.getString(KEY_DURESS_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_DURESS_SALT, null).isNullOrBlank()

    fun setPrimaryPin(pin: String): Pair<Boolean, String> {
        val clean = pin.trim()
        if (clean.length < 4 || clean.length > 12 || !clean.all { it.isDigit() }) {
            return false to "PIN must be 4 to 12 digits."
        }
        if (hasDuressPin() && verifyStoredPin(clean, KEY_DURESS_HASH, KEY_DURESS_SALT)) {
            return false to "Primary PIN cannot be the same as your Duress PIN."
        }
        val salt = generateSalt()
        val hash = derivePinHash(clean, salt)
        prefs.edit {
            putString(KEY_PRIMARY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            putString(KEY_PRIMARY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            putLong(KEY_LAST_VAULT_ACCESS_MS, System.currentTimeMillis())
        }
        return true to "Primary Vault PIN saved (PBKDF2-SHA256, 100k iterations)."
    }

    fun setDuressPin(pin: String): Pair<Boolean, String> {
        val clean = pin.trim()
        if (!hasPrimaryPin()) {
            return false to "Set a Primary Vault PIN first before configuring a Duress PIN."
        }
        if (clean.length < 4 || clean.length > 12 || !clean.all { it.isDigit() }) {
            return false to "Duress PIN must be 4 to 12 digits."
        }
        if (verifyStoredPin(clean, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
            return false to "Duress PIN must be different from your Primary PIN."
        }
        val salt = generateSalt()
        val hash = derivePinHash(clean, salt)
        prefs.edit {
            putString(KEY_DURESS_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            putString(KEY_DURESS_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
        }
        return true to "Duress PIN configured. Entering it opens the isolated Decoy Vault."
    }

    fun clearDuressPin() {
        prefs.edit {
            remove(KEY_DURESS_HASH)
            remove(KEY_DURESS_SALT)
        }
    }

    fun clearAllPins() {
        prefs.edit { clear() }
    }

    fun authenticatePin(enteredPin: String): PinAuthOutcome {
        if (!hasPrimaryPin()) return PinAuthOutcome.NOT_CONFIGURED
        val clean = enteredPin.trim()
        if (clean.isEmpty()) return PinAuthOutcome.INVALID

        if (verifyStoredPin(clean, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
            recordVaultAccessNow()
            return PinAuthOutcome.PRIMARY_VAULT
        }
        if (hasDuressPin() && verifyStoredPin(clean, KEY_DURESS_HASH, KEY_DURESS_SALT)) {
            return PinAuthOutcome.DECOY_VAULT
        }
        return PinAuthOutcome.INVALID
    }

    fun recordVaultAccessNow() {
        prefs.edit { putLong(KEY_LAST_VAULT_ACCESS_MS, System.currentTimeMillis()) }
    }

    fun getLastVaultAccessMs(): Long = prefs.getLong(KEY_LAST_VAULT_ACCESS_MS, 0L)

    /**
     * NEW-15: Evaluates whether the opt-in Dead Man's Switch inactivity window has elapsed.
     * Disabled when [deadManSwitchDays] <= 0.
     */
    fun isDeadManSwitchExpired(deadManSwitchDays: Int, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (deadManSwitchDays <= 0) return false
        val lastAccess = getLastVaultAccessMs()
        if (lastAccess <= 0L) return false
        val thresholdMs = deadManSwitchDays.toLong() * 24L * 60L * 60L * 1000L
        return (nowMs - lastAccess) >= thresholdMs
    }

    fun daysRemainingBeforeDeadManSwitch(deadManSwitchDays: Int, nowMs: Long = System.currentTimeMillis()): Int? {
        if (deadManSwitchDays <= 0) return null
        val lastAccess = getLastVaultAccessMs()
        if (lastAccess <= 0L) return deadManSwitchDays
        val elapsedDays = ((nowMs - lastAccess) / (24L * 60L * 60L * 1000L)).toInt()
        return (deadManSwitchDays - elapsedDays).coerceAtLeast(0)
    }

    private fun verifyStoredPin(pin: String, hashKey: String, saltKey: String): Boolean {
        val hashB64 = prefs.getString(hashKey, null) ?: return false
        val saltB64 = prefs.getString(saltKey, null) ?: return false
        val storedHash = Base64.decode(hashB64, Base64.NO_WRAP)
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        return verifyHash(pin, salt, storedHash)
    }

    companion object {
        private const val PREFS_NAME = "ai_cleaner_vault_pins_zk"
        private const val KEY_PRIMARY_HASH = "primary_pin_hash"
        private const val KEY_PRIMARY_SALT = "primary_pin_salt"
        private const val KEY_DURESS_HASH = "duress_pin_hash"
        private const val KEY_DURESS_SALT = "duress_pin_salt"
        private const val KEY_LAST_VAULT_ACCESS_MS = "last_vault_access_ms"

        const val PBKDF2_ITERATIONS = 100_000
        private const val SALT_BYTES = 16
        private const val KEY_LENGTH_BITS = 256

        fun generateSalt(): ByteArray = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }

        /**
         * Pure-JVM testable PBKDF2WithHmacSHA256 + SHA-256 zero-knowledge PIN verifier hash.
         */
        fun derivePinHash(pin: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): ByteArray {
            val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            val md = MessageDigest.getInstance("SHA-256")
            md.update(derived)
            md.update(salt)
            return md.digest()
        }

        fun verifyHash(pin: String, salt: ByteArray, expectedHash: ByteArray, iterations: Int = PBKDF2_ITERATIONS): Boolean {
            val actual = derivePinHash(pin, salt, iterations)
            return MessageDigest.isEqual(actual, expectedHash)
        }
    }
}
