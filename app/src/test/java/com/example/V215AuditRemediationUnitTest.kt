package com.example

import com.example.data.database.AutomationRuleEntity
import com.example.data.database.WhitelistEntity
import com.example.data.storage.DeviceStorageProvider
import com.example.domain.model.ScanMode
import com.example.domain.model.ScannerConfig
import com.example.navigation.CleanerRoutes
import com.example.scanner.CleaningEngine
import com.example.scanner.SingleDeleteOutcome
import com.example.scanner.StorageScannerEngine
import com.example.security.KeystoreCryptoManager
import com.example.security.PrivateMediaVault
import com.example.service.AutomationWorker
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator

/**
 * Pure-JVM unit tests verifying v2.1.5 Engineering Audit Remediations:
 * - M-1: Three-state local file deletion accounting (DELETED vs ALREADY_ABSENT)
 * - M-2: Encrypted backup V2 KDF hardening constants
 * - M-7: Explicit Quick vs Deep external file scan caps
 * - L-1: Vault restore filename sanitization & canonical directory containment
 * - L-2: Streaming AES-256-GCM vault encryption/decryption (multi-chunk & tamper rejection)
 * - L-3: Whitelist glob wildcard matching (* and ?)
 * - L-8: Locale-independent structured AutomationRuleEntity schedules
 * - L-10: Accurate archive MIME mapping (.rar, .7z, .tar, .gz, .bz2, .xz, .iso)
 */
class V215AuditRemediationUnitTest {

    @Test
    fun m1_cleaningEngine_deleteLocalFile_distinguishesDeletedVsAlreadyAbsent() {
        val tempFile = File.createTempFile("aicleaner_m1_", ".tmp")
        tempFile.writeText("temporary junk payload")
        assertTrue(tempFile.exists())

        // First delete physically removes the file -> DELETED
        assertEquals(SingleDeleteOutcome.DELETED, CleaningEngine.deleteLocalFile(tempFile))
        assertFalse(tempFile.exists())

        // Second delete on an already-vanished file -> ALREADY_ABSENT (never inflated as bytesFreed)
        assertEquals(SingleDeleteOutcome.ALREADY_ABSENT, CleaningEngine.deleteLocalFile(tempFile))
    }

    @Test
    fun m2_keystoreCryptoManager_v2ConstantsHardenKdfIterations() {
        assertEquals("AI_CLEANER_ENC_V2", KeystoreCryptoManager.BACKUP_FORMAT_V2)
        assertEquals("AI_CLEANER_ENC_V1", KeystoreCryptoManager.BACKUP_FORMAT_V1)
        assertTrue(KeystoreCryptoManager.BACKUP_KDF_ITERATIONS_V2 >= 100_000)
        assertEquals(65_536, KeystoreCryptoManager.BACKUP_KDF_ITERATIONS_V1)
    }

    @Test
    fun m7_scannerConfig_setsExplicitQuickAndDeepScanCaps() {
        val quick = ScannerConfig.forMode(ScanMode.NORMAL)
        val deep = ScannerConfig.forMode(ScanMode.DEEP)

        assertEquals(ScannerConfig.QUICK_MAX_FILES, quick.maxExternalFiles)
        assertEquals(ScannerConfig.DEEP_MAX_FILES, deep.maxExternalFiles)
        assertTrue(deep.maxExternalFiles > quick.maxExternalFiles)
    }

    @Test
    fun l1_privateMediaVault_sanitizeAndResolveRestorePath_blocksTraversal() {
        val safeDir = File.createTempFile("vault_restore_dir_", "").apply {
            delete()
            mkdirs()
        }
        try {
            assertEquals("passwd", PrivateMediaVault.sanitizeRestoreFileName("../../etc/passwd"))
            assertEquals("secret.jpg", PrivateMediaVault.sanitizeRestoreFileName("..\\..\\Windows\\secret.jpg"))
            assertEquals("restored_vault_item", PrivateMediaVault.sanitizeRestoreFileName(".."))
            assertEquals("restored_vault_item", PrivateMediaVault.sanitizeRestoreFileName("   \u0000  "))

            val resolved = PrivateMediaVault.resolveSafeRestoreFile(safeDir, "../../../Downloads/photo.jpg")
            assertEquals(safeDir.canonicalFile, resolved.parentFile?.canonicalFile)
            assertEquals("photo.jpg", resolved.name)

            // Collision creates a unique sibling still strictly inside safeDir
            resolved.writeText("existing")
            val sibling = PrivateMediaVault.resolveSafeRestoreFile(safeDir, "../../../Downloads/photo.jpg")
            assertEquals(safeDir.canonicalFile, sibling.parentFile?.canonicalFile)
            assertTrue(sibling.name != resolved.name)
            assertTrue(sibling.name.endsWith(".jpg"))
        } finally {
            safeDir.deleteRecursively()
        }
    }

    @Test
    fun l2_privateMediaVault_streamingAesGcm_roundTripsMultiChunkPayloadAndRejectsTamper() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        // 300 KB payload crosses multiple 64 KB streaming chunks
        val plaintext = ByteArray(300 * 1024) { idx -> ((idx * 31) and 0xFF).toByte() }
        val explicitIv = ByteArray(12) { idx -> (idx + 7).toByte() }

        val encryptedOut = ByteArrayOutputStream()
        val (returnedIv, bytesRead) = PrivateMediaVault.encryptStream(
            input = ByteArrayInputStream(plaintext),
            output = encryptedOut,
            key = key,
            explicitIv = explicitIv
        )
        assertArrayEquals(explicitIv, returnedIv)
        assertEquals(plaintext.size.toLong(), bytesRead)

        val ciphertext = encryptedOut.toByteArray()
        assertTrue(ciphertext.size == plaintext.size + 16) // AES-GCM 128-bit auth tag

        val decryptedOut = ByteArrayOutputStream()
        val written = PrivateMediaVault.decryptStream(
            input = ByteArrayInputStream(ciphertext),
            output = decryptedOut,
            key = key,
            iv = returnedIv
        )
        assertEquals(plaintext.size.toLong(), written)
        assertArrayEquals(plaintext, decryptedOut.toByteArray())

        // Flip 1 bit in ciphertext -> GCM authentication tag must reject it!
        val tampered = ciphertext.copyOf()
        tampered[tampered.size / 2] = (tampered[tampered.size / 2].toInt() xor 0x01).toByte()
        var failed = false
        try {
            PrivateMediaVault.decryptStream(
                input = ByteArrayInputStream(tampered),
                output = ByteArrayOutputStream(),
                key = key,
                iv = returnedIv
            )
        } catch (e: Exception) {
            failed = e is AEADBadTagException || e.cause is AEADBadTagException || e is java.io.IOException
        }
        assertTrue("Tampered ciphertext must fail GCM authentication", failed)
    }

    @Test
    fun l3_storageScanner_matchesWhitelist_supportsGlobWildcards() {
        val rules = listOf(
            WhitelistEntity(ruleType = "FILE", pattern = "IMG_*.jpg", label = "Camera JPG", createdAtMs = 1L),
            WhitelistEntity(ruleType = "FILE", pattern = "tax_202?.pdf", label = "Tax PDFs", createdAtMs = 2L),
            WhitelistEntity(ruleType = "FILE", pattern = "passport", label = "Passport Keyword", createdAtMs = 3L)
        )

        assertTrue(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Download/IMG_20260101.jpg", rules))
        assertFalse(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Download/IMG_20260101.png", rules))
        assertTrue(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Documents/tax_2026.pdf", rules))
        assertFalse(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Documents/tax_20260.pdf", rules))
        assertTrue(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Docs/my_passport_scan.pdf", rules))
        assertFalse(StorageScannerEngine.matchesWhitelistPath("/storage/emulated/0/Download/random_cache.tmp", rules))
    }

    @Test
    fun l8_automationWorker_shouldTriggerRule_usesStructuredScheduleIndependentOfLabelText() {
        // Non-English label that would break naive string matching, paired with structured Sunday + 2 AM
        val sundayRule = AutomationRuleEntity(
            name = "रविवार सफाई",
            isEnabled = true,
            triggerType = AutomationWorker.TRIGGER_TIME_OF_DAY,
            thresholdPercent = 0,
            scheduleLabel = "हर रविवार",
            actionType = AutomationWorker.ACTION_CLEAN_TRASH,
            scheduleHour = AutomationWorker.SCHEDULE_HOUR_NIGHTLY,
            scheduleDayOfWeek = Calendar.SUNDAY
        )

        val sunday2am = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 2, 0, 0) // Dec 6, 2026 is a Sunday
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sundayNoon = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monday2am = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 2, 0, 0) // Monday
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertTrue(AutomationWorker.shouldTriggerRule(sundayRule, currentUsedPercent = 40, nowMs = sunday2am))
        assertFalse(AutomationWorker.shouldTriggerRule(sundayRule, currentUsedPercent = 40, nowMs = sundayNoon))
        assertFalse(AutomationWorker.shouldTriggerRule(sundayRule, currentUsedPercent = 40, nowMs = monday2am))
    }

    @Test
    fun l10_deviceStorageProvider_guessMimeFromName_mapsArchivesAccurately() {
        assertEquals("application/vnd.rar", DeviceStorageProvider.guessMimeFromName("backup.rar"))
        assertEquals("application/x-7z-compressed", DeviceStorageProvider.guessMimeFromName("archive.7z"))
        assertEquals("application/x-tar", DeviceStorageProvider.guessMimeFromName("logs.tar"))
        assertEquals("application/gzip", DeviceStorageProvider.guessMimeFromName("dump.gz"))
        assertEquals("application/x-bzip2", DeviceStorageProvider.guessMimeFromName("data.bz2"))
        assertEquals("application/x-xz", DeviceStorageProvider.guessMimeFromName("pkg.xz"))
        assertEquals("application/x-iso9660-image", DeviceStorageProvider.guessMimeFromName("disk.iso"))
        assertEquals("application/zip", DeviceStorageProvider.guessMimeFromName("bundle.zip"))
    }

    @Test
    fun p1_externalShortcutRoutes_acceptOnlyAllowlistedDestinationsAndRejectPrivateOrMalformed() {
        // Exactly the 6 public launcher shortcut & home widget routes must be accepted
        assertEquals(CleanerRoutes.CLEAN, CleanerRoutes.resolveAllowedExternalRoute("clean"))
        assertEquals(CleanerRoutes.CHARGING_STUDIO, CleanerRoutes.resolveAllowedExternalRoute("  charging_studio  "))
        assertEquals(CleanerRoutes.DEVICE_HEALTH, CleanerRoutes.resolveAllowedExternalRoute("device_health"))
        assertEquals(CleanerRoutes.HARDWARE_LAB, CleanerRoutes.resolveAllowedExternalRoute("hardware_lab"))
        assertEquals(CleanerRoutes.THREAT_LAB, CleanerRoutes.resolveAllowedExternalRoute("threat_lab"))
        assertEquals(CleanerRoutes.SWIPE_REVIEW, CleanerRoutes.resolveAllowedExternalRoute("swipe_review"))
        assertEquals(6, CleanerRoutes.ALLOWED_EXTERNAL_SHORTCUT_ROUTES.size)

        // Private / sensitive internal screens must be rejected
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.PRIVATE_VAULT))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.TRASH_VAULT))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.SETTINGS))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.PRIVACY_CENTER))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.WHITELIST))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("category/JUNK"))

        // Malformed, unknown, null, blank, or oversized inputs must be rejected (zero crash vector)
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(null))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(""))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("   "))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("nonexistent_route"))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("../private_vault"))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("clean?bypass=true"))
        assertNull(CleanerRoutes.resolveAllowedExternalRoute("a".repeat(200)))
    }
}
