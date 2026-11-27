package com.example.rules

import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.scanner.SmartRulesEngine
import com.example.scanner.StorageForecastEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PART 8 (P0-6) Smart Rules Engine & Predictive Storage Forecast Unit Tests.
 */
class SmartRulesAndForecastTest {

    private fun fakeFile(
        id: String,
        name: String,
        path: String,
        category: FileCategory,
        risk: RiskLevel,
        ageDays: Long,
        nowMs: Long,
        sizeBytes: Long = 2_000_000L,
        isThumbnail: Boolean = false
    ): ScannedFile {
        val ext = name.substringAfterLast('.', "")
        return ScannedFile(
            id = id,
            name = name,
            uriString = "file://$path",
            absolutePath = path,
            sizeBytes = sizeBytes,
            lastModifiedMs = nowMs - (ageDays * 24L * 60L * 60L * 1000L),
            mimeType = "application/octet-stream",
            extension = ext,
            category = category,
            riskLevel = risk,
            reason = "Test fixture",
            confidencePercent = 90,
            source = FileSource.EXTERNAL_STORAGE,
            folderLabel = path.substringBeforeLast('/'),
            canDeleteDirectly = true,
            isThumbnailBloat = isThumbnail
        )
    }

    @Test
    fun smartRules_neverMatchesProtectedPathsOrProtectedRiskLevel() {
        val now = 1_700_000_000_000L
        val rule = SmartRulesEngine.defaultNightlyRule()

        val files = listOf(
            fakeFile(
                id = "cam",
                name = "IMG_001.jpg",
                path = "/storage/emulated/0/DCIM/Camera/IMG_001.jpg",
                category = FileCategory.DOWNLOADS,
                risk = RiskLevel.REVIEW_FIRST,
                ageDays = 120,
                nowMs = now
            ),
            fakeFile(
                id = "doc",
                name = "tax.pdf",
                path = "/storage/emulated/0/Documents/tax.pdf",
                category = FileCategory.DOWNLOADS,
                risk = RiskLevel.REVIEW_FIRST,
                ageDays = 120,
                nowMs = now
            ),
            fakeFile(
                id = "prot",
                name = "aadhaar.pdf",
                path = "/storage/emulated/0/Download/aadhaar.pdf",
                category = FileCategory.DOWNLOADS,
                risk = RiskLevel.PROTECTED,
                ageDays = 120,
                nowMs = now
            ),
            fakeFile(
                id = "old_dl",
                name = "old_brochure.pdf",
                path = "/storage/emulated/0/Download/old_brochure.pdf",
                category = FileCategory.DOWNLOADS,
                risk = RiskLevel.REVIEW_FIRST,
                ageDays = 90,
                nowMs = now,
                sizeBytes = 5_000_000L
            ),
            fakeFile(
                id = "thumb",
                name = ".thumbdata4",
                path = "/storage/emulated/0/Cache/.thumbdata4",
                category = FileCategory.JUNK,
                risk = RiskLevel.SAFE_TO_CLEAN,
                ageDays = 2,
                nowMs = now,
                sizeBytes = 3_000_000L,
                isThumbnail = true
            )
        )

        val preview = SmartRulesEngine.evaluateRule(
            rule = rule,
            scannedFiles = files,
            emptyFolders = listOf(
                "/storage/emulated/0/DCIM/EmptyAlbum",
                "/storage/emulated/0/TempLeftover"
            ),
            currentStoragePercent = 88,
            nowMs = now,
            currentHour24 = 23
        )

        assertTrue(preview.storageConditionMet)
        assertTrue(preview.timeWindowMet)
        assertTrue(preview.wouldTriggerAutomatically)

        val matchedIds = preview.matchedFiles.map { it.id }.toSet()
        assertEquals(setOf("old_dl", "thumb"), matchedIds)
        assertEquals(8_000_000L, preview.estimatedReclaimBytes)
        assertEquals(listOf("/storage/emulated/0/TempLeftover"), preview.matchedEmptyFolders)
    }

    @Test
    fun smartRules_timeWindowHandlesOvernightAndDaytimeWindows() {
        assertTrue(SmartRulesEngine.isHourInWindow(23, 22, 6))
        assertTrue(SmartRulesEngine.isHourInWindow(3, 22, 6))
        assertFalse(SmartRulesEngine.isHourInWindow(12, 22, 6))

        assertTrue(SmartRulesEngine.isHourInWindow(10, 9, 17))
        assertFalse(SmartRulesEngine.isHourInWindow(20, 9, 17))

        assertTrue(SmartRulesEngine.isHourInWindow(14, 0, 0))
    }

    @Test
    fun databaseMigration6To7_isDefinedWithVersion7Bounds() {
        val m = com.example.data.database.CleanerDatabase.MIGRATION_6_7
        assertEquals(6, m.startVersion)
        assertEquals(7, m.endVersion)
    }

    @Test
    fun storageForecast_linearRegressionEstimatesDaysUntilFull() {
        val dayMs = 24L * 60L * 60L * 1000L
        val gb = 1024L * 1024L * 1024L
        val total = 100L * gb
        val t0 = 1_700_000_000_000L

        // Growing cleanly at +2 GB/day: 60 GB -> 62 GB -> 64 GB -> 66 GB
        val snapshots = listOf(
            StorageSnapshotEntity(1, t0, total, 60L * gb, 40L * gb, ""),
            StorageSnapshotEntity(2, t0 + dayMs, total, 62L * gb, 38L * gb, ""),
            StorageSnapshotEntity(3, t0 + 2 * dayMs, total, 64L * gb, 36L * gb, ""),
            StorageSnapshotEntity(4, t0 + 3 * dayMs, total, 66L * gb, 34L * gb, "")
        )

        val report = StorageForecastEngine.forecast(
            snapshots = snapshots,
            currentUsedBytes = 66L * gb,
            currentTotalBytes = total
        )

        assertTrue(report.hasEnoughData)
        assertTrue(report.isGrowing)
        assertNotNull(report.estimatedDaysUntilFull)
        // 34 GB free / 2 GB/day = ~17 days
        assertEquals(17, report.estimatedDaysUntilFull)
    }

    @Test
    fun storageForecast_handlesInsufficientOrShrinkingDataGracefully() {
        val gb = 1024L * 1024L * 1024L
        val dayMs = 24L * 60L * 60L * 1000L
        val t0 = 1_700_000_000_000L

        val single = StorageForecastEngine.forecast(
            snapshots = listOf(StorageSnapshotEntity(1, t0, 64L * gb, 30L * gb, 34L * gb, "")),
            currentUsedBytes = 30L * gb,
            currentTotalBytes = 64L * gb
        )
        assertFalse(single.hasEnoughData)
        assertNull(single.estimatedDaysUntilFull)

        val shrinking = StorageForecastEngine.forecast(
            snapshots = listOf(
                StorageSnapshotEntity(1, t0, 64L * gb, 40L * gb, 24L * gb, ""),
                StorageSnapshotEntity(2, t0 + dayMs, 64L * gb, 38L * gb, 26L * gb, "")
            ),
            currentUsedBytes = 38L * gb,
            currentTotalBytes = 64L * gb
        )
        assertTrue(shrinking.hasEnoughData)
        assertFalse(shrinking.isGrowing)
        assertNull(shrinking.estimatedDaysUntilFull)
    }
}
