package com.example.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.WhitelistEntity
import com.example.domain.model.PinAuthOutcome
import com.example.scanner.EmptyFolderSweeper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Robolectric tests verifying Vault PIN brute-force backoff, Primary PIN change authentication,
 * Dead Man's Switch expiration window, and EmptyFolderSweeper whitelist & protected-root enforcement.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultSecurityRobolectricTest {

    @Test
    fun duressPinManager_requiresCurrentPinToChangeAndEnforcesBruteForceLockout() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DuressPinManager(context)

        // Initial PIN setup succeeds without currentPin
        val (created, _) = manager.setPrimaryPin("2468")
        assertTrue(created)
        assertTrue(manager.hasPrimaryPin())

        // Changing PIN without valid currentPin must fail
        val (badChange, badMsg) = manager.setPrimaryPin("1357", currentPin = "0000")
        assertFalse(badChange)
        assertTrue(badMsg.contains("incorrect", ignoreCase = true))

        // Changing PIN with valid currentPin succeeds
        val (goodChange, _) = manager.setPrimaryPin("1357", currentPin = "2468")
        assertTrue(goodChange)
        assertTrue(manager.verifyPrimaryPin("1357"))

        // Trigger exponential lockout on the 5th failed attempt (MAX_FREE_ATTEMPTS = 5 -> 30s lockout)
        val baseTime = System.currentTimeMillis()
        var monotonicMs = 100_000L
        repeat(4) {
            assertEquals(
                PinAuthOutcome.INVALID,
                manager.authenticatePin("9999", nowMs = baseTime, elapsedRealtimeMs = monotonicMs)
            )
        }
        assertEquals(
            PinAuthOutcome.LOCKED_OUT,
            manager.authenticatePin("9999", nowMs = baseTime, elapsedRealtimeMs = monotonicMs)
        )
        assertEquals(5, manager.getFailedAttemptsCount())
        assertTrue(
            manager.getLockoutRemainingMs(nowMs = baseTime, elapsedRealtimeMs = monotonicMs) >= DuressPinManager.BASE_LOCKOUT_MS
        )

        // Clock-tamper check: advancing wall clock by 1 hour while monotonic uptime only moves 1s MUST NOT bypass lockout
        assertEquals(
            PinAuthOutcome.LOCKED_OUT,
            manager.authenticatePin("9999", nowMs = baseTime + 3_600_000L, elapsedRealtimeMs = monotonicMs + 1_000L)
        )
        assertEquals(
            PinAuthOutcome.LOCKED_OUT,
            manager.authenticatePin("1357", nowMs = baseTime + 3_600_000L, elapsedRealtimeMs = monotonicMs + 1_000L)
        )
        assertEquals(5, manager.getFailedAttemptsCount())

        // After monotonic lockout expires, another failed attempt increments to 6 and escalates lockout to 60s
        val afterFirstLockoutWall = baseTime + DuressPinManager.BASE_LOCKOUT_MS + 1_000L
        monotonicMs += DuressPinManager.BASE_LOCKOUT_MS + 1_000L
        assertEquals(
            PinAuthOutcome.LOCKED_OUT,
            manager.authenticatePin("9999", nowMs = afterFirstLockoutWall, elapsedRealtimeMs = monotonicMs)
        )
        assertEquals(6, manager.getFailedAttemptsCount())
        assertTrue(
            manager.getLockoutRemainingMs(nowMs = afterFirstLockoutWall, elapsedRealtimeMs = monotonicMs) >= DuressPinManager.BASE_LOCKOUT_MS * 2
        )
    }

    @Test
    fun duressPinManager_deadManSwitchExpiresAfterConfiguredDays() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DuressPinManager(context)
        manager.recordVaultAccessNow()

        assertFalse(manager.isDeadManSwitchExpired(0))
        assertFalse(manager.isDeadManSwitchExpired(30, nowMs = System.currentTimeMillis() + 5L * 86_400_000L))
        assertTrue(manager.isDeadManSwitchExpired(30, nowMs = System.currentTimeMillis() + 31L * 86_400_000L))
    }

    @Test
    fun emptyFolderSweeper_respectsWhitelistAndProtectedTrashFolders() = runBlocking {
        val root = File.createTempFile("sweeper_root_", "").apply {
            delete()
            mkdirs()
        }
        try {
            val safeEmpty = File(root, "temp_empty_dir").apply { mkdirs() }
            val whitelistedEmpty = File(root, "keep_me_empty").apply { mkdirs() }
            val trashEmpty = File(root, "ai_cleaner_trash").apply { mkdirs() }

            val rules = listOf(
                WhitelistEntity(
                    ruleType = "FOLDER",
                    pattern = whitelistedEmpty.absolutePath,
                    label = "Keep Me",
                    createdAtMs = System.currentTimeMillis()
                )
            )

            val deleted = EmptyFolderSweeper.deleteEmptyFolders(
                paths = listOf(
                    safeEmpty.absolutePath,
                    whitelistedEmpty.absolutePath,
                    trashEmpty.absolutePath
                ),
                whitelistRules = rules
            )

            assertEquals(1, deleted)
            assertFalse(safeEmpty.exists())
            assertTrue(whitelistedEmpty.exists())
            assertTrue(trashEmpty.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun duressPinManager_requiresVerifiedPrimaryPinForSetAndClearDuressPin() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = DuressPinManager(context)
        val (created, _) = manager.setPrimaryPin("2468")
        assertTrue(created)

        // Setting Duress PIN with blank or wrong Primary PIN must fail (M-5)
        assertFalse(manager.setDuressPin("9876", "").first)
        assertFalse(manager.setDuressPin("9876", "0000").first)
        assertFalse(manager.hasDuressPin())

        // Setting Duress PIN equal to Primary PIN must fail
        assertFalse(manager.setDuressPin("2468", "2468").first)

        // Setting Duress PIN with verified Primary PIN succeeds
        assertTrue(manager.setDuressPin("9876", "2468").first)
        assertTrue(manager.hasDuressPin())
        assertEquals(PinAuthOutcome.DECOY_VAULT, manager.authenticatePin("9876"))

        // Clearing Duress PIN without valid Primary PIN must fail (M-5)
        assertFalse(manager.clearDuressPin("").first)
        assertFalse(manager.clearDuressPin("9876").first) // Decoy PIN must NOT clear Duress PIN
        assertTrue(manager.hasDuressPin())

        // Clearing Duress PIN with verified Primary PIN succeeds
        assertTrue(manager.clearDuressPin("2468").first)
        assertFalse(manager.hasDuressPin())
    }

    @Test
    fun keystoreCryptoManager_v2FullPreferencesRoundTripAndV1PartialCompatibility() {
        val customPrefs = com.example.domain.model.UserPreferences(
            themeMode = com.example.domain.model.AppThemeMode.LIQUID_GLASS,
            reducedTransparency = true,
            reducedMotion = true,
            performanceMode = true,
            highContrast = true,
            hindiEnabled = true,
            appLanguage = com.example.domain.model.AppLanguage.HINDI,
            chargingAnimStyle = com.example.domain.model.ChargingAnimStyle.NEON_PLASMA,
            alert85Enabled = false,
            alert95Enabled = false,
            weeklySummaryEnabled = true,
            biometricLockEnabled = true,
            confirmBeforeClean = false,
            useSafeTrashVault = false,
            trashRetentionDays = 7,
            scheduledMonitorEnabled = false,
            onboardingCompleted = true,
            safOnlyMode = true,
            flagSecureEnabled = false,
            duplicateWatchEnabled = false,
            clipboardAutoClearSec = 90,
            autoLockTimeoutSec = 120,
            deadManSwitchDays = 45,
            intruderLogEnabled = false,
            batteryChargeTargetReminderEnabled = true,
            batteryChargeTargetPercent = 85,
            batteryLowAlertEnabled = false,
            batteryLowThresholdPercent = 15,
            batteryHighTempAlertEnabled = false,
            batteryHighTempThresholdC = 44,
            batteryTempRecoveryAlertEnabled = false,
            batteryUnusualDrainAlertEnabled = false,
            batterySlowChargingAlertEnabled = true,
            batteryHistoryRetentionDays = 14,
            storageDisclosureAccepted = true
        )

        val payload = KeystoreCryptoManager.BackupPayload(
            preferences = customPrefs,
            scanHistory = emptyList(),
            cleanHistory = emptyList()
        )
        val encrypted = KeystoreCryptoManager.encryptBackup(payload, "StrongPass#2026")
        val envelopeText = String(encrypted, Charsets.UTF_8)
        assertTrue(envelopeText.contains(KeystoreCryptoManager.BACKUP_FORMAT_V2))

        val restored = KeystoreCryptoManager.decryptBackup(encrypted, "StrongPass#2026")
        assertEquals(customPrefs, restored.preferences)
        assertTrue("safOnlyMode" in restored.presentPreferenceKeys)
        assertTrue("flagSecureEnabled" in restored.presentPreferenceKeys)
        assertTrue("duplicateWatchEnabled" in restored.presentPreferenceKeys)
        assertTrue("batteryChargeTargetReminderEnabled" in restored.presentPreferenceKeys)
        assertTrue("batteryChargeTargetPercent" in restored.presentPreferenceKeys)

        // Legacy partial JSON with old key name must still restore cleanly and map to canonical key
        val legacyPartialJson = """{"version":1,"preferences":{"themeMode":"amoled_black","trashRetentionDays":15,"batteryLimit80AlertEnabled":true},"scans":[],"cleans":[]}"""
        val partial = KeystoreCryptoManager.deserializePayload(legacyPartialJson)
        assertTrue(partial.preferences.batteryChargeTargetReminderEnabled)
        assertTrue("batteryChargeTargetReminderEnabled" in partial.presentPreferenceKeys)
        assertTrue("themeMode" in partial.presentPreferenceKeys)
        assertTrue("trashRetentionDays" in partial.presentPreferenceKeys)
        assertFalse("safOnlyMode" in partial.presentPreferenceKeys)
        assertFalse("duplicateWatchEnabled" in partial.presentPreferenceKeys)
        assertTrue(partial.preferences.duplicateWatchEnabled)
    }
}
