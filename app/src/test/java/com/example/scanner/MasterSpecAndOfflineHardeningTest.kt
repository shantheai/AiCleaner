package com.example.scanner

import com.example.domain.model.CleanResultSummary
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.OfflineUpdateState
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScanMode
import com.example.domain.model.ScanResultSummary
import com.example.domain.model.ScannedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MasterSpecAndOfflineHardeningTest {

    @Test
    fun tfliteHeaderValidationAcceptsTfl3AndRejectsCorruptFiles() {
        val validHeader = byteArrayOf(0x18, 0x00, 0x00, 0x00, 'T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte(), '3'.code.toByte(), 0x00)
        val wrongMagic = byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00)
        val tooShort = byteArrayOf('T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte())

        assertTrue(OfflineUpdateManager.isValidTfliteHeader(validHeader))
        assertFalse(OfflineUpdateManager.isValidTfliteHeader(wrongMagic))
        assertFalse(OfflineUpdateManager.isValidTfliteHeader(tooShort))
    }

    @Test
    fun offlineUpdateKindDetectionHandlesTfliteJsonAndLabels() {
        assertEquals(
            OfflineUpdateKind.TFLITE_MODEL,
            OfflineUpdateManager.detectUpdateKind("mobilenet_v2_custom.tflite")
        )
        assertEquals(
            OfflineUpdateKind.SIGNATURE_JSON,
            OfflineUpdateManager.detectUpdateKind("tracker_signatures_v3.json")
        )
        assertEquals(
            OfflineUpdateKind.TFLITE_LABELS,
            OfflineUpdateManager.detectUpdateKind("imagenet_labels.txt")
        )
    }

    @Test
    fun stagingFileValidationRejectsInvalidTfliteAndEmptyLabels() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "ai_cleaner_update_test_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        try {
            val badModel = File(tempDir, "bad.tflite").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)) }
            val goodModel = File(tempDir, "good.tflite").apply {
                writeBytes(byteArrayOf(0x18, 0x00, 0x00, 0x00, 'T'.code.toByte(), 'F'.code.toByte(), 'L'.code.toByte(), '3'.code.toByte(), 0x01))
            }
            val emptyLabels = File(tempDir, "empty.txt").apply { writeText("   \n  \n") }
            val validLabels = File(tempDir, "labels.txt").apply { writeText("background\ncat\ndog\n") }

            assertTrue(OfflineUpdateManager.validateStagingFile(badModel, OfflineUpdateKind.TFLITE_MODEL) != null)
            assertNull(OfflineUpdateManager.validateStagingFile(goodModel, OfflineUpdateKind.TFLITE_MODEL))
            assertTrue(OfflineUpdateManager.validateStagingFile(emptyLabels, OfflineUpdateKind.TFLITE_LABELS) != null)
            assertNull(OfflineUpdateManager.validateStagingFile(validLabels, OfflineUpdateKind.TFLITE_LABELS))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun scanAndCleanResultModelsPreserveTruthfulMetrics() {
        val scan = ScanResultSummary(
            hasCompletedScan = true,
            scanMode = ScanMode.DEEP,
            elapsedDurationMs = 2450L,
            coverageSummary = "Deep Scan completed in 2.5s across 420 files.",
            skippedCategoriesNote = "Android/data and /data/data are restricted by Android OS."
        )
        assertEquals(2450L, scan.elapsedDurationMs)
        assertTrue(scan.coverageSummary.contains("420 files"))
        assertTrue(scan.skippedCategoriesNote.orEmpty().contains("Android OS"))

        val clean = CleanResultSummary(
            requestedCount = 12,
            filesRemoved = 10,
            bytesFreed = 15_728_640L,
            movedToTrashCount = 0,
            skippedCount = 1,
            failedCount = 1,
            measuredFreeSpaceDeltaBytes = 15_700_000L
        )
        assertEquals(12, clean.requestedCount)
        assertEquals(10, clean.filesRemoved)
        assertEquals(1, clean.skippedCount)
        assertEquals(1, clean.failedCount)
        assertEquals(15_700_000L, clean.measuredFreeSpaceDeltaBytes)

        val updateState = OfflineUpdateState(hasCustomModel = true, customModelSizeBytes = 4_200_000L)
        assertTrue(updateState.hasCustomModel)
        assertFalse(updateState.hasCustomSignatures)
    }

    @Test
    fun tfliteFallbackHeuristicClassifiesWithoutNativeModel() {
        val screenshot = ScannedFile(
            id = "s1",
            name = "Screenshot_20261125.png",
            uriString = "file:///storage/emulated/0/Pictures/Screenshots/Screenshot_20261125.png",
            absolutePath = "/storage/emulated/0/Pictures/Screenshots/Screenshot_20261125.png",
            sizeBytes = 520_000L,
            lastModifiedMs = 1_700_000_000_000L,
            mimeType = "image/png",
            extension = "png",
            category = FileCategory.IMAGES,
            riskLevel = RiskLevel.REVIEW_FIRST,
            reason = "Screenshot",
            confidencePercent = 85,
            source = FileSource.APP_CACHE,
            folderLabel = "Pictures/Screenshots",
            canDeleteDirectly = true,
            isScreenshot = true
        )
        val invoice = ScannedFile(
            id = "s2",
            name = "hotel_receipt_2026.jpg",
            uriString = "file:///storage/emulated/0/Download/hotel_receipt_2026.jpg",
            absolutePath = "/storage/emulated/0/Download/hotel_receipt_2026.jpg",
            sizeBytes = 240_000L,
            lastModifiedMs = 1_700_000_000_000L,
            mimeType = "image/jpeg",
            extension = "jpg",
            category = FileCategory.IMAGES,
            riskLevel = RiskLevel.REVIEW_FIRST,
            reason = "Receipt photo",
            confidencePercent = 80,
            source = FileSource.APP_CACHE,
            folderLabel = "Download",
            canDeleteDirectly = true
        )

        val screenResult = TFLitePhotoClassifier.fallbackHeuristic(screenshot)
        val invoiceResult = TFLitePhotoClassifier.fallbackHeuristic(invoice)

        assertFalse(screenResult.usedTFLiteModel)
        assertEquals("Screen / Device", screenResult.smartCategory)
        assertFalse(invoiceResult.usedTFLiteModel)
        assertEquals("Document / Text", invoiceResult.smartCategory)
    }
}
