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

        // Trigger exponential lockout after 6 failed attempts (5 free + 1st locked)
        repeat(6) {
            assertEquals(PinAuthOutcome.INVALID, manager.authenticatePin("9999"))
        }
        assertTrue(manager.getLockoutRemainingMs() > 0L)
        assertEquals(6, manager.getFailedAttemptsCount())

        // Even the correct PIN is rejected while locked out
        assertEquals(PinAuthOutcome.INVALID, manager.authenticatePin("1357"))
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
}
