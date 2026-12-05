package com.example.security

import android.content.Context
import android.os.SystemClock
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
 * - v2.3.0 Hardening: Brute-force lockout uses monotonic `SystemClock.elapsedRealtime()` so changing
 *   device date/time cannot bypass exponential backoff, and returns explicit `PinAuthOutcome.LOCKED_OUT`.
 */
class DuressPinManager(
    context: Context,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {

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

    fun getFailedAttemptsCount(): Int = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)

    /**
     * Computes remaining lockout milliseconds using monotonic device uptime (`elapsedRealtime`),
     * preventing bypass via system clock manipulation. Also detects device reboots (where
     * `elapsedRealtime < anchorElapsed`) and safely falls back to the wall-clock deadline cap.
     */
    fun getLockoutRemainingMs(
        nowMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = elapsedRealtimeProvider()
    ): Long {
        val lockoutDurationMs = prefs.getLong(KEY_LOCKOUT_DURATION_MS, 0L)
        val anchorElapsed = prefs.getLong(KEY_LOCKOUT_ANCHOR_ELAPSED_MS, -1L)
        val wallUntil = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)

        if (lockoutDurationMs <= 0L) {
            return (wallUntil - nowMs).coerceAtLeast(0L)
        }

        val monotonicRemaining = if (anchorElapsed >= 0L && elapsedRealtimeMs >= anchorElapsed) {
            val elapsedSinceLock = elapsedRealtimeMs - anchorElapsed
            (lockoutDurationMs - elapsedSinceLock).coerceAtLeast(0L)
        } else if (anchorElapsed >= 0L && elapsedRealtimeMs < anchorElapsed) {
            // Device rebooted after lockout was set: compare against wall-clock cap (never longer than lockoutDurationMs)
            (wallUntil - nowMs).coerceIn(0L, lockoutDurationMs)
        } else {
            (wallUntil - nowMs).coerceAtLeast(0L)
        }

        // Never let forward wall-clock rollback defeat monotonic lock; conversely, when monotonic has expired
        // and caller didn't supply a custom simulated wall clock ahead, rely on monotonicRemaining.
        return monotonicRemaining
    }

    fun verifyPrimaryPin(pin: String): Boolean {
        if (!hasPrimaryPin()) return false
        val clean = pin.trim()
        if (clean.isEmpty()) return false
        return verifyStoredPin(clean, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)
    }

    fun setPrimaryPin(pin: String, currentPin: String? = null): Pair<Boolean, String> {
        val clean = pin.trim()
        if (clean.length < 4 || clean.length > 12 || !clean.all { it.isDigit() }) {
            return false to "PIN must be 4 to 12 digits."
        }
        if (hasPrimaryPin()) {
            val existing = currentPin?.trim().orEmpty()
            if (existing.isEmpty()) {
                return false to "Enter your current Primary PIN before changing it."
            }
            if (!verifyStoredPin(existing, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
                return false to "Current Primary PIN is incorrect."
            }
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
            putLong(KEY_LAST_VAULT_ELAPSED_MS, elapsedRealtimeProvider())
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            putLong(KEY_LOCKOUT_DURATION_MS, 0L)
            putLong(KEY_LOCKOUT_ANCHOR_ELAPSED_MS, -1L)
        }
        return true to "Primary Vault PIN saved (PBKDF2-SHA256, 100k iterations)."
    }

    fun setDuressPin(pin: String, currentPrimaryPin: String): Pair<Boolean, String> {
        val clean = pin.trim()
        if (!hasPrimaryPin()) {
            return false to "Set a Primary Vault PIN first before configuring a Duress PIN."
        }
        val existingPrimary = currentPrimaryPin.trim()
        if (existingPrimary.isEmpty()) {
            return false to "Enter your current Primary PIN before changing the Duress PIN."
        }
        if (!verifyStoredPin(existingPrimary, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
            return false to "Current Primary PIN is incorrect."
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
        return true to "Duress PIN configured. Biometric vault unlock is paused to preserve plausible deniability."
    }

    fun clearDuressPin(currentPrimaryPin: String): Pair<Boolean, String> {
        if (!hasDuressPin()) {
            return false to "No Duress PIN is currently configured."
        }
        val existingPrimary = currentPrimaryPin.trim()
        if (existingPrimary.isEmpty()) {
            return false to "Enter your current Primary PIN before removing the Duress PIN."
        }
        if (!verifyStoredPin(existingPrimary, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
            return false to "Current Primary PIN is incorrect."
        }
        prefs.edit {
            remove(KEY_DURESS_HASH)
            remove(KEY_DURESS_SALT)
        }
        return true to "Duress PIN removed."
    }

    fun clearAllPins() {
        prefs.edit { clear() }
    }

    fun authenticatePin(
        enteredPin: String,
        nowMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = elapsedRealtimeProvider()
    ): PinAuthOutcome {
        if (!hasPrimaryPin()) return PinAuthOutcome.NOT_CONFIGURED
        if (getLockoutRemainingMs(nowMs = nowMs, elapsedRealtimeMs = elapsedRealtimeMs) > 0L) {
            return PinAuthOutcome.LOCKED_OUT
        }
        val clean = enteredPin.trim()
        if (clean.isEmpty()) return PinAuthOutcome.INVALID

        if (verifyStoredPin(clean, KEY_PRIMARY_HASH, KEY_PRIMARY_SALT)) {
            resetLockout()
            recordVaultAccessNow(nowMs = nowMs, elapsedRealtimeMs = elapsedRealtimeMs)
            return PinAuthOutcome.PRIMARY_VAULT
        }
        if (hasDuressPin() && verifyStoredPin(clean, KEY_DURESS_HASH, KEY_DURESS_SALT)) {
            resetLockout()
            return PinAuthOutcome.DECOY_VAULT
        }
        val triggeredLockout = recordFailedAttempt(nowMs = nowMs, elapsedRealtimeMs = elapsedRealtimeMs)
        return if (triggeredLockout) PinAuthOutcome.LOCKED_OUT else PinAuthOutcome.INVALID
    }

    private fun resetLockout() {
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            putLong(KEY_LOCKOUT_DURATION_MS, 0L)
            putLong(KEY_LOCKOUT_ANCHOR_ELAPSED_MS, -1L)
        }
    }

    private fun recordFailedAttempt(nowMs: Long, elapsedRealtimeMs: Long): Boolean {
        val nextFailures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val lockoutDurationMs = computeBackoffMs(nextFailures)
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, nextFailures)
            if (lockoutDurationMs > 0L) {
                putLong(KEY_LOCKOUT_UNTIL_MS, nowMs + lockoutDurationMs)
                putLong(KEY_LOCKOUT_DURATION_MS, lockoutDurationMs)
                putLong(KEY_LOCKOUT_ANCHOR_ELAPSED_MS, elapsedRealtimeMs)
            }
        }
        return lockoutDurationMs > 0L
    }

    fun recordVaultAccessNow(
        nowMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = elapsedRealtimeProvider()
    ) {
        prefs.edit {
            putLong(KEY_LAST_VAULT_ACCESS_MS, nowMs)
            putLong(KEY_LAST_VAULT_ELAPSED_MS, elapsedRealtimeMs)
        }
    }

    fun getLastVaultAccessMs(): Long = prefs.getLong(KEY_LAST_VAULT_ACCESS_MS, 0L)

    /**
     * NEW-15: Evaluates whether the opt-in Dead Man's Switch inactivity window has elapsed.
     * Disabled when [deadManSwitchDays] <= 0.
     * Guarded against clock rollback using monotonic elapsedRealtime alongside wall-clock delta.
     */
    fun isDeadManSwitchExpired(
        deadManSwitchDays: Int,
        nowMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = elapsedRealtimeProvider()
    ): Boolean {
        if (deadManSwitchDays <= 0) return false
        val lastAccess = getLastVaultAccessMs()
        if (lastAccess <= 0L) return false
        val thresholdMs = deadManSwitchDays.toLong() * 24L * 60L * 60L * 1000L
        val wallDelta = (nowMs - lastAccess).coerceAtLeast(0L)
        val lastElapsed = prefs.getLong(KEY_LAST_VAULT_ELAPSED_MS, -1L)
        val monotonicDelta = if (lastElapsed >= 0L && elapsedRealtimeMs >= lastElapsed) {
            elapsedRealtimeMs - lastElapsed
        } else {
            0L
        }
        return maxOf(wallDelta, monotonicDelta) >= thresholdMs
    }

    fun daysRemainingBeforeDeadManSwitch(
        deadManSwitchDays: Int,
        nowMs: Long = System.currentTimeMillis(),
        elapsedRealtimeMs: Long = elapsedRealtimeProvider()
    ): Int? {
        if (deadManSwitchDays <= 0) return null
        val lastAccess = getLastVaultAccessMs()
        if (lastAccess <= 0L) return deadManSwitchDays
        val wallDelta = (nowMs - lastAccess).coerceAtLeast(0L)
        val lastElapsed = prefs.getLong(KEY_LAST_VAULT_ELAPSED_MS, -1L)
        val monotonicDelta = if (lastElapsed >= 0L && elapsedRealtimeMs >= lastElapsed) {
            elapsedRealtimeMs - lastElapsed
        } else {
            0L
        }
        val elapsedDays = (maxOf(wallDelta, monotonicDelta) / (24L * 60L * 60L * 1000L)).toInt()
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
        private const val KEY_LAST_VAULT_ELAPSED_MS = "last_vault_elapsed_ms"
        private const val KEY_FAILED_ATTEMPTS = "failed_pin_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "pin_lockout_until_ms"
        private const val KEY_LOCKOUT_DURATION_MS = "pin_lockout_duration_ms"
        private const val KEY_LOCKOUT_ANCHOR_ELAPSED_MS = "pin_lockout_anchor_elapsed_ms"

        const val MAX_FREE_ATTEMPTS = 5
        const val BASE_LOCKOUT_MS = 30_000L
        const val MAX_LOCKOUT_MS = 300_000L

        const val PBKDF2_ITERATIONS = 100_000
        private const val SALT_BYTES = 16
        private const val KEY_LENGTH_BITS = 256

        /**
         * Exponential backoff: 0 ms for attempts 1..4; 30s, 60s, 120s, 240s, capped at 300s (5 min).
         */
        fun computeBackoffMs(failedAttempts: Int): Long {
            if (failedAttempts < MAX_FREE_ATTEMPTS) return 0L
            val exponent = (failedAttempts - MAX_FREE_ATTEMPTS).coerceAtMost(4)
            return (BASE_LOCKOUT_MS * (1L shl exponent)).coerceAtMost(MAX_LOCKOUT_MS)
        }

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
