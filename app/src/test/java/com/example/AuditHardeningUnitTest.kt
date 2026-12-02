package com.example

import com.example.data.database.WhitelistEntity
import com.example.data.storage.RawFileMetadata
import com.example.domain.model.AppLanguage
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.MemoryTrimResult
import com.example.domain.model.RiskLevel
import com.example.scanner.EmptyFolderSweeper
import com.example.scanner.ExifPrivacyScrubber
import com.example.scanner.FileClassifier
import com.example.scanner.ResidualLeftoverHunter
import com.example.scanner.SecureShredderEngine
import com.example.scanner.StorageScannerEngine
import com.example.scanner.TFLitePhotoClassifier
import com.example.security.DuressPinManager
import com.example.security.OfflinePrivacyAnalyzers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Automated JVM unit tests verifying v2.1.4 security, data-safety, privacy, and reliability fixes.
 */
class AuditHardeningUnitTest {

    private fun rawFile(
        name: String,
        path: String,
        folderLabel: String,
        sizeBytes: Long = 1024L,
        mimeType: String = "application/octet-stream",
        source: FileSource = FileSource.EXTERNAL_STORAGE
    ): RawFileMetadata = RawFileMetadata(
        id = path,
        name = name,
        uriString = "file://$path",
        absolutePath = path,
        sizeBytes = sizeBytes,
        lastModifiedMs = System.currentTimeMillis(),
        mimeType = mimeType,
        source = source,
        folderLabel = folderLabel,
        canDeleteDirectly = true
    )

    @Test
    fun fileClassifier_protectsNomediaAndRequiresReviewForBackupAndContextualLogs() {
        val nomedia = FileClassifier.classify(
            rawFile(
                name = ".nomedia",
                path = "/storage/emulated/0/Pictures/Private/.nomedia",
                folderLabel = "Pictures/Private",
                sizeBytes = 0L
            )
        )
        assertEquals(RiskLevel.PROTECTED, nomedia.riskLevel)

        val bakFile = FileClassifier.classify(
            rawFile(
                name = "whatsapp_db.bak",
                path = "/storage/emulated/0/Documents/whatsapp_db.bak",
                folderLabel = "Documents",
                sizeBytes = 4096L
            )
        )
        assertEquals(RiskLevel.REVIEW_FIRST, bakFile.riskLevel)

        val oldFile = FileClassifier.classify(
            rawFile(
                name = "notes.old",
                path = "/storage/emulated/0/Documents/notes.old",
                folderLabel = "Documents",
                sizeBytes = 2048L
            )
        )
        assertEquals(RiskLevel.REVIEW_FIRST, oldFile.riskLevel)

        val userLog = FileClassifier.classify(
            rawFile(
                name = "workout_session.log",
                path = "/storage/emulated/0/Documents/workout_session.log",
                folderLabel = "Documents",
                mimeType = "text/plain"
            )
        )
        assertEquals(RiskLevel.REVIEW_FIRST, userLog.riskLevel)

        val cacheLog = FileClassifier.classify(
            rawFile(
                name = "crash.log",
                path = "/storage/emulated/0/cache/crash.log",
                folderLabel = "cache",
                mimeType = "text/plain"
            )
        )
        assertEquals(RiskLevel.SAFE_TO_CLEAN, cacheLog.riskLevel)
        assertEquals(FileCategory.JUNK, cacheLog.category)
    }

    @Test
    fun residualLeftoverHunter_packageNameValidatorRejectsNonPackages() {
        assertTrue(ResidualLeftoverHunter.isValidPackageFolderName("com.whatsapp.w4b"))
        assertTrue(ResidualLeftoverHunter.isValidPackageFolderName("org.telegram.messenger"))
        assertFalse(ResidualLeftoverHunter.isValidPackageFolderName("v1.2"))
        assertFalse(ResidualLeftoverHunter.isValidPackageFolderName("backup.2025"))
        assertFalse(ResidualLeftoverHunter.isValidPackageFolderName("com.123.invalid"))
        assertFalse(ResidualLeftoverHunter.isValidPackageFolderName(".hidden.pkg.name"))
    }

    @Test
    fun whitelistPathMatching_enforcesDirectoryBoundaries() {
        val rules = listOf(
            WhitelistEntity(
                ruleType = "FOLDER",
                pattern = "/storage/emulated/0/Documents/Tax",
                label = "Tax",
                createdAtMs = System.currentTimeMillis()
            )
        )
        assertTrue(
            StorageScannerEngine.matchesWhitelistPath(
                "/storage/emulated/0/Documents/Tax/2025.pdf",
                rules
            )
        )
        assertTrue(
            StorageScannerEngine.matchesWhitelistPath(
                "/storage/emulated/0/documents/tax",
                rules
            )
        )
        assertFalse(
            StorageScannerEngine.matchesWhitelistPath(
                "/storage/emulated/0/Documents/TaxReturnBackup/2025.pdf",
                rules
            )
        )
    }

    @Test
    fun exifPrivacyScrubber_rejectsNonJpegWithoutCorruption() = runBlocking {
        val tempPng = File.createTempFile("audit_test_", ".png")
        try {
            val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00)
            tempPng.writeBytes(pngBytes)

            assertFalse(ExifPrivacyScrubber.isJpegHeader(pngBytes))
            val (ok, msg) = ExifPrivacyScrubber.scrubFile(tempPng.absolutePath, overwriteOriginal = true)
            assertFalse(ok)
            assertTrue(msg.contains("JPEG", ignoreCase = true))
            assertTrue(tempPng.readBytes().contentEquals(pngBytes))
        } finally {
            tempPng.delete()
        }
    }

    @Test
    fun secureShredder_reportsOverwrittenAccurately() = runBlocking {
        val tempFile = File.createTempFile("audit_shred_", ".bin")
        tempFile.writeBytes(ByteArray(4096) { 0x42 })
        val result = SecureShredderEngine.shredFileDetailed(tempFile.absolutePath)

        assertTrue(result.deleted)
        assertTrue(result.wasOverwritten)
        assertFalse(result.exceededSizeCap)
        assertEquals(4096L, result.bytesFreed)
        assertFalse(tempFile.exists())
    }

    @Test
    fun linkSanitizer_preservesFunctionalParamsOnNonMatchingHostsAndStripsTrackers() {
        val yt = OfflinePrivacyAnalyzers.sanitizeLink("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=120s&si=track123&utm_source=share")
        assertTrue(yt.cleanedUrl.contains("v=dQw4w9WgXcQ"))
        assertTrue(yt.cleanedUrl.contains("t=120s"))
        assertFalse(yt.cleanedUrl.contains("si="))
        assertFalse(yt.cleanedUrl.contains("utm_source="))

        val wp = OfflinePrivacyAnalyzers.sanitizeLink("https://example.org/?s=kotlin+compose&fbclid=abc123")
        assertTrue(wp.cleanedUrl.contains("s=kotlin+compose"))
        assertFalse(wp.cleanedUrl.contains("fbclid="))

        val gh = OfflinePrivacyAnalyzers.sanitizeLink("https://github.com/org/repo/blob/file.kt?ref=main")
        assertTrue(gh.cleanedUrl.contains("ref=main"))
        assertFalse(gh.hadTrackers)

        val xLink = OfflinePrivacyAnalyzers.sanitizeLink("https://x.com/user/status/12345?s=20&t=trackingToken")
        assertFalse(xLink.cleanedUrl.contains("s=20"))
        assertFalse(xLink.cleanedUrl.contains("t=trackingToken"))
        assertTrue(xLink.hadTrackers)

        val amzn = OfflinePrivacyAnalyzers.sanitizeLink("https://www.amazon.com/dp/B000123?tag=aff-20&ref=sr_1_1&qid=999")
        assertFalse(amzn.cleanedUrl.contains("tag="))
        assertFalse(amzn.cleanedUrl.contains("ref="))
        assertFalse(amzn.cleanedUrl.contains("qid="))
        assertTrue(amzn.hadTrackers)
    }

    @Test
    fun tfliteConfidenceFloor_rejectsLowConfidencePredictions() {
        val labels = listOf("background", "cat", "dog")
        val weakQuant = byteArrayOf(10, 25, 15) // max = 25/255 = 9% < 20%
        assertNull(TFLitePhotoClassifier.decodeQuantizedTopPrediction(weakQuant, labels))

        val strongQuant = byteArrayOf(10, 180.toByte(), 15) // 180/255 = 70%
        val strongRes = TFLitePhotoClassifier.decodeQuantizedTopPrediction(strongQuant, labels)
        assertNotNull(strongRes)
        assertEquals("Cat", strongRes?.rawLabel)
        assertTrue((strongRes?.confidencePercent ?: 0) >= 70)

        val weakFloat = floatArrayOf(0.05f, 0.14f, 0.10f)
        assertNull(TFLitePhotoClassifier.decodeFloatTopPrediction(weakFloat, labels))
    }

    @Test
    fun duressPinManager_exponentialBackoffEscalatesAndCapsAtFiveMinutes() {
        assertEquals(0L, DuressPinManager.computeBackoffMs(0))
        assertEquals(0L, DuressPinManager.computeBackoffMs(4))
        assertEquals(30_000L, DuressPinManager.computeBackoffMs(5))
        assertEquals(60_000L, DuressPinManager.computeBackoffMs(6))
        assertEquals(120_000L, DuressPinManager.computeBackoffMs(7))
        assertEquals(240_000L, DuressPinManager.computeBackoffMs(8))
        assertEquals(300_000L, DuressPinManager.computeBackoffMs(9))
        assertEquals(300_000L, DuressPinManager.computeBackoffMs(20))
    }

    @Test
    fun emptyFolderSweeper_respectsWhitelistAndProtectedTrashFolders() = runBlocking {
        val root = File.createTempFile("sweeper_jvm_root_", "").apply {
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
    fun memoryTrimResult_exposesSignedDeltaAndClampedReclaimed() {
        val dropped = MemoryTrimResult(
            packagesTrimmed = 5,
            availableBeforeBytes = 2_000_000_000L,
            availableAfterBytes = 1_900_000_000L
        )
        assertEquals(-100_000_000L, dropped.signedDeltaBytes)
        assertEquals(0L, dropped.reclaimedBytes)

        val gained = MemoryTrimResult(
            packagesTrimmed = 5,
            availableBeforeBytes = 1_500_000_000L,
            availableAfterBytes = 1_750_000_000L
        )
        assertEquals(250_000_000L, gained.signedDeltaBytes)
        assertEquals(250_000_000L, gained.reclaimedBytes)
    }

    @Test
    fun appLanguages_onlyExposeImplementedEnglishAndHindi() {
        assertEquals(listOf(AppLanguage.ENGLISH, AppLanguage.HINDI), AppLanguage.entries)
    }
}
