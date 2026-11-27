package com.example.scanner

import com.example.data.apps.PermissionWatcherEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * PART 8 (P0-6) Unit Tests for:
 * - CalendarIcsCleaner (zero-permission .ics deduplication)
 * - DataIntegrityVerifier (SHA-256 deterministic checksum & tamper detection)
 * - PermissionWatcherEngine (newly added dangerous permission diff)
 */
class CalendarAndIntegrityTest {

    @Test
    fun calendarIcsCleaner_removesDuplicateEventsAndPreservesUniqueOnes() {
        val sampleIcs = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Test//Calendar//EN
            BEGIN:VEVENT
            UID:evt-1
            DTSTART:20261125T100000Z
            SUMMARY:Doctor Appointment
            END:VEVENT
            BEGIN:VEVENT
            UID:evt-2
            DTSTART:20261125T100000Z
            SUMMARY:Doctor Appointment
            END:VEVENT
            BEGIN:VEVENT
            UID:evt-3
            DTSTART:20261126T150000Z
            SUMMARY:Team Standup
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val result = CalendarIcsCleaner.analyzeAndDeduplicate(sampleIcs, "my_cal.ics")

        assertEquals(3, result.totalEvents)
        assertEquals(1, result.duplicateEventCount)
        assertEquals(2, result.uniqueEventCount)
        assertTrue(result.cleanedIcsContent.contains("BEGIN:VCALENDAR"))
        assertTrue(result.cleanedIcsContent.contains("END:VCALENDAR"))
        assertTrue(result.cleanedIcsContent.contains("Team Standup"))
    }

    @Test
    fun dataIntegrityVerifier_computesExactSha256AndDetectsModification() {
        val temp = File.createTempFile("integrity_test_", ".txt")
        try {
            temp.writeText("abc")
            val sha1 = DataIntegrityVerifier.computeSha256(temp)
            // Known standard SHA-256 of "abc"
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha1)

            temp.writeText("abd")
            val sha2 = DataIntegrityVerifier.computeSha256(temp)
            assertNotNull(sha2)
            assertNotEquals(sha1, sha2)
        } finally {
            temp.delete()
        }
    }

    @Test
    fun permissionWatcher_detectsNewlyGainedDangerousPermissions() {
        val prev = setOf("android.permission.CAMERA")
        val curr = setOf(
            "android.permission.CAMERA",
            "android.permission.READ_SMS",
            "android.permission.ACCESS_FINE_LOCATION"
        )

        val added = PermissionWatcherEngine.diffAddedPermissions(prev, curr)
        assertEquals(
            setOf("android.permission.READ_SMS", "android.permission.ACCESS_FINE_LOCATION"),
            added
        )
    }

    @Test
    fun bestPhotoRanker_prefersHighResolutionSharpOriginalOverLowResCopy() {
        val originalScore = BestPhotoRanker.scorePhotoMetrics(
            width = 4032,
            height = 3024,
            sharpnessScore = 320.0,
            hasCameraExif = true,
            isBlurry = false,
            sizeBytes = 4_200_000L,
            isCameraFolder = true
        )
        val compressedCopyScore = BestPhotoRanker.scorePhotoMetrics(
            width = 800,
            height = 600,
            sharpnessScore = 35.0,
            hasCameraExif = false,
            isBlurry = true,
            sizeBytes = 140_000L,
            isCameraFolder = false
        )
        assertTrue("Original photo should outrank compressed blurry copy", originalScore > compressedCopyScore)
    }

    @Test
    fun squarifiedTreemap_computesValidProportionalBlocksWithinCanvas() {
        val folders = listOf(
            com.example.domain.model.FolderSizeInfo("/WhatsApp/Media", 420, 4_000_000_000L, 1_200_000_000L),
            com.example.domain.model.FolderSizeInfo("/DCIM/Camera", 310, 2_500_000_000L, 500_000_000L),
            com.example.domain.model.FolderSizeInfo("/Download", 65, 1_000_000_000L, 400_000_000L)
        )
        val colors = listOf(
            androidx.compose.ui.graphics.Color(0xFF00D4FF),
            androidx.compose.ui.graphics.Color(0xFF9B7BFF),
            androidx.compose.ui.graphics.Color(0xFF2EE6A6)
        )
        val rects = com.example.ui.components.computeTreemapLayout(
            folders = folders,
            width = 600f,
            height = 300f,
            paletteColors = colors
        )
        assertEquals(3, rects.size)
        val totalArea = rects.sumOf { (it.rect.width * it.rect.height).toDouble() }
        assertEquals(600.0 * 300.0, totalArea, 25.0)
        assertTrue(rects.all { it.rect.width > 0f && it.rect.height > 0f })
        assertTrue(rects[0].rect.width * rects[0].rect.height > rects[2].rect.width * rects[2].rect.height)
    }

    @Test
    fun deviceHealth_formatsExactBatteryCurrentMaAndClassifiesStorageTiers() {
        assertEquals("450.5 mA", com.example.diagnostics.DeviceHealthProvider.formatBatteryCurrentMa(450_500))
        assertEquals("-1250.0 mA", com.example.diagnostics.DeviceHealthProvider.formatBatteryCurrentMa(-1_250_000))
        assertEquals("12.3 mA", com.example.diagnostics.DeviceHealthProvider.formatBatteryCurrentMa(12_300))

        assertTrue(com.example.diagnostics.DeviceHealthProvider.classifyStorageTier(820.0).contains("UFS 4.0"))
        assertTrue(com.example.diagnostics.DeviceHealthProvider.classifyStorageTier(360.0).contains("UFS 3.x"))
        assertTrue(com.example.diagnostics.DeviceHealthProvider.classifyStorageTier(180.0).contains("UFS 2.x"))
        assertTrue(com.example.diagnostics.DeviceHealthProvider.classifyStorageTier(65.0).contains("eMMC"))
    }

    @Test
    fun storageAgingAnalyzer_bucketsByAgeRanksExtensionsAndProtectsSensitiveFiles() {
        val now = 1_800_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val files = listOf(
            com.example.domain.model.ScannedFile(
                id = "f1",
                name = "old_movie.mp4",
                uriString = "file:///Download/old_movie.mp4",
                absolutePath = "/Download/old_movie.mp4",
                sizeBytes = 120_000_000L,
                lastModifiedMs = now - 400L * dayMs,
                mimeType = "video/mp4",
                extension = "mp4",
                category = com.example.domain.model.FileCategory.VIDEOS,
                riskLevel = com.example.domain.model.RiskLevel.REVIEW_FIRST,
                reason = "Large old download",
                confidencePercent = 85,
                source = com.example.domain.model.FileSource.EXTERNAL_STORAGE,
                folderLabel = "Download",
                canDeleteDirectly = true
            ),
            com.example.domain.model.ScannedFile(
                id = "f2",
                name = "protected_tax.pdf",
                uriString = "file:///Documents/protected_tax.pdf",
                absolutePath = "/Documents/protected_tax.pdf",
                sizeBytes = 25_000_000L,
                lastModifiedMs = now - 500L * dayMs,
                mimeType = "application/pdf",
                extension = "pdf",
                category = com.example.domain.model.FileCategory.DOCUMENTS,
                riskLevel = com.example.domain.model.RiskLevel.PROTECTED,
                reason = "Protected document",
                confidencePercent = 99,
                source = com.example.domain.model.FileSource.EXTERNAL_STORAGE,
                folderLabel = "Documents",
                canDeleteDirectly = false
            ),
            com.example.domain.model.ScannedFile(
                id = "f3",
                name = "fresh_photo.jpg",
                uriString = "file:///DCIM/fresh_photo.jpg",
                absolutePath = "/DCIM/fresh_photo.jpg",
                sizeBytes = 4_000_000L,
                lastModifiedMs = now - 5L * dayMs,
                mimeType = "image/jpeg",
                extension = "jpg",
                category = com.example.domain.model.FileCategory.IMAGES,
                riskLevel = com.example.domain.model.RiskLevel.REVIEW_FIRST,
                reason = "Recent photo",
                confidencePercent = 60,
                source = com.example.domain.model.FileSource.EXTERNAL_STORAGE,
                folderLabel = "Camera",
                canDeleteDirectly = true
            )
        )

        val buckets = StorageAgingAnalyzer.computeAgeBuckets(files, nowMs = now)
        assertEquals(5, buckets.size)
        assertEquals(1, buckets.first { it.key == "fresh" }.fileCount)
        assertEquals(2, buckets.first { it.key == "forgotten" }.fileCount)

        val exts = StorageAgingAnalyzer.computeExtensionStats(files)
        assertEquals(".mp4", exts.first().extension)

        val forgottenHeavy = StorageAgingAnalyzer.findForgottenHeavyFiles(files, nowMs = now)
        assertEquals(1, forgottenHeavy.size)
        assertEquals("f1", forgottenHeavy.first().id)
    }
}

