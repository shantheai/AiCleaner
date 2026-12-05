package com.example

import com.example.data.apps.AppArchiverHelper
import com.example.data.database.WhitelistEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.FolderSizeInfo
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.SwipeSessionSnapshot
import com.example.scanner.DryRunCleanupSimulator
import com.example.scanner.ResidualLeftoverHunter
import com.example.scanner.TrashVaultManager
import com.example.ui.clean.MessengerAgeFilter
import com.example.ui.clean.MessengerFilterHelper
import com.example.ui.storage.SquarifiedTreemapLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class V230AuditAndFeaturesUnitTest {

    private fun sampleFile(
        id: String,
        name: String = "$id.jpg",
        sizeBytes: Long = 1024L * 1024L,
        category: FileCategory = FileCategory.IMAGES,
        riskLevel: RiskLevel = RiskLevel.REVIEW_FIRST,
        source: FileSource = FileSource.EXTERNAL_STORAGE,
        absolutePath: String? = "/storage/emulated/0/Download/$name",
        mimeType: String = "image/jpeg",
        extension: String = "jpg",
        lastModifiedMs: Long = 1_700_000_000_000L,
        canDeleteDirectly: Boolean = true
    ) = ScannedFile(
        id = id,
        name = name,
        uriString = "file://${absolutePath ?: "/tmp/$name"}",
        absolutePath = absolutePath,
        sizeBytes = sizeBytes,
        lastModifiedMs = lastModifiedMs,
        mimeType = mimeType,
        extension = extension,
        category = category,
        riskLevel = riskLevel,
        reason = "Test item",
        confidencePercent = 90,
        source = source,
        folderLabel = "Download",
        canDeleteDirectly = canDeleteDirectly
    )

    @Test
    fun squarifiedTreemapLayout_conservesAreaHasNoOverlapsAndSupportsDrillDown() {
        val folders = listOf(
            FolderSizeInfo("DCIM/Camera", fileCount = 120, totalBytes = 600_000_000L, recoverableBytes = 150_000_000L),
            FolderSizeInfo("DCIM/Screenshots", fileCount = 80, totalBytes = 200_000_000L, recoverableBytes = 100_000_000L),
            FolderSizeInfo("Download", fileCount = 45, totalBytes = 300_000_000L, recoverableBytes = 250_000_000L),
            FolderSizeInfo("WhatsApp/Media/Images", fileCount = 200, totalBytes = 100_000_000L, recoverableBytes = 90_000_000L)
        )

        val rootNodes = SquarifiedTreemapLayout.buildLevelNodes(folders, prefix = "")
        assertEquals(3, rootNodes.size)
        assertEquals("DCIM", rootNodes[0].label)
        assertEquals(800_000_000L, rootNodes[0].bytes)
        assertTrue(rootNodes[0].hasChildren)

        val dcimChildren = SquarifiedTreemapLayout.buildLevelNodes(folders, prefix = "DCIM")
        assertEquals(2, dcimChildren.size)
        assertEquals("Camera", dcimChildren[0].label)
        assertEquals("Screenshots", dcimChildren[1].label)

        val canvasW = 400f
        val canvasH = 260f
        val rects = SquarifiedTreemapLayout.compute(rootNodes, width = canvasW, height = canvasH)
        assertEquals(rootNodes.size, rects.size)

        val totalArea = rects.sumOf { it.area.toDouble() }
        assertTrue(
            "Treemap area should match canvas area",
            abs(totalArea - (canvasW * canvasH)) < 2.0
        )

        // Verify pairwise non-overlap and bounds containment
        for (i in rects.indices) {
            val a = rects[i]
            assertTrue(a.left >= -0.01f && a.top >= -0.01f)
            assertTrue(a.right <= canvasW + 0.01f && a.bottom <= canvasH + 0.01f)
            for (j in i + 1 until rects.size) {
                val b = rects[j]
                val overlapX = minOf(a.right, b.right) - maxOf(a.left, b.left)
                val overlapY = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
                assertTrue(
                    "Tiles ${a.node.label} and ${b.node.label} must not overlap",
                    overlapX <= 0.5f || overlapY <= 0.5f
                )
            }
        }

        // Verify hit-testing hits exact center of each tile and misses outside
        rects.forEach { tile ->
            val hit = SquarifiedTreemapLayout.hitTest(
                rects,
                x = (tile.left + tile.right) / 2f,
                y = (tile.top + tile.bottom) / 2f
            )
            assertNotNull(hit)
            assertEquals(tile.node.id, hit!!.node.id)
        }
        assertNull(SquarifiedTreemapLayout.hitTest(rects, -5f, -5f))
    }

    @Test
    fun squarifiedTreemapLayout_rollsTailIntoOtherNodeWhenExceedingMaxTiles() {
        val manyFolders = (1..20).map { idx ->
            FolderSizeInfo(
                folderPath = "Dir$idx",
                fileCount = idx,
                totalBytes = (21 - idx) * 10_000_000L,
                recoverableBytes = 1_000_000L
            )
        }
        val nodes = SquarifiedTreemapLayout.buildLevelNodes(manyFolders, maxTiles = 6)
        assertEquals(6, nodes.size)
        assertTrue(nodes.last().label.startsWith("Other (15)"))
    }

    @Test
    fun dryRunCleanupSimulator_classifiesBucketsWithoutMutatingFiles() {
        val extFile = sampleFile(id = "ext_1", sizeBytes = 5_000_000L, source = FileSource.EXTERNAL_STORAGE)
        val safFile = sampleFile(id = "saf_1", sizeBytes = 4_000_000L, source = FileSource.SAF_FOLDER, absolutePath = null)
        val pickerFile = sampleFile(id = "pick_1", sizeBytes = 3_000_000L, source = FileSource.PHOTO_PICKER, absolutePath = null)
        val cacheFile = sampleFile(id = "cache_1", sizeBytes = 2_000_000L, source = FileSource.APP_CACHE, category = FileCategory.JUNK)
        val protectedFile = sampleFile(id = "prot_1", sizeBytes = 9_000_000L, riskLevel = RiskLevel.PROTECTED)
        val whitelistedFile = sampleFile(
            id = "wl_1",
            name = "keep_tax.pdf",
            sizeBytes = 6_000_000L,
            absolutePath = "/storage/emulated/0/Download/keep_tax.pdf"
        )
        val rules = listOf(
            WhitelistEntity(
                ruleType = "FILE",
                pattern = "keep_tax*",
                label = "Tax Docs",
                createdAtMs = 1_700_000_000_000L
            )
        )

        val reportWithTrash = DryRunCleanupSimulator.simulate(
            selectedFiles = listOf(extFile, safFile, pickerFile, cacheFile, protectedFile, whitelistedFile),
            useSafeTrashVault = true,
            trashRetentionDays = 15,
            whitelistRules = rules
        )
        assertEquals(2, reportWithTrash.safeTrashItems.size) // extFile + safFile
        assertEquals(9_000_000L, reportWithTrash.safeTrashBytes)
        assertEquals(1, reportWithTrash.permanentDeleteItems.size) // cacheFile
        assertEquals(1, reportWithTrash.systemPromptItems.size) // pickerFile
        assertEquals(2, reportWithTrash.protectedExcludedItems.size) // protectedFile + whitelistedFile
        assertEquals(15_000_000L, reportWithTrash.protectedBytes)
        assertEquals(4, reportWithTrash.totalActionableCount)

        // With Safe Trash disabled, external + SAF files move to permanent delete bucket
        val reportPermanent = DryRunCleanupSimulator.simulate(
            selectedFiles = listOf(extFile, safFile),
            useSafeTrashVault = false,
            whitelistRules = emptyList()
        )
        assertEquals(0, reportPermanent.safeTrashItems.size)
        assertEquals(2, reportPermanent.permanentDeleteItems.size)

        // Parity with CleaningEngine: EXTERNAL_STORAGE file with null path must be excluded, never permanent delete
        val nullPathExt = sampleFile(
            id = "ext_null_path",
            sizeBytes = 1_500_000L,
            source = FileSource.EXTERNAL_STORAGE,
            absolutePath = null
        )
        val reportNullPath = DryRunCleanupSimulator.simulate(
            selectedFiles = listOf(nullPathExt),
            useSafeTrashVault = true,
            whitelistRules = emptyList()
        )
        assertEquals(0, reportNullPath.safeTrashItems.size)
        assertEquals(0, reportNullPath.permanentDeleteItems.size)
        assertEquals(1, reportNullPath.protectedExcludedItems.size)
        assertEquals("Missing local file path", reportNullPath.protectedExcludedItems.first().reason)
    }

    @Test
    fun trashVaultManager_resolveNonCollidingRestoreTargetNeverOverwritesExisting() {
        val tempDir = File.createTempFile("trash_restore_test_", "").apply {
            delete()
            mkdirs()
        }
        try {
            val desired = File(tempDir, "vacation.jpg")
            // 1. Target doesn't exist -> returns original path
            assertEquals("vacation.jpg", TrashVaultManager.resolveNonCollidingRestoreTarget(desired).name)

            // 2. Original exists -> returns vacation_restored.jpg
            desired.writeText("existing")
            val first = TrashVaultManager.resolveNonCollidingRestoreTarget(desired)
            assertEquals("vacation_restored.jpg", first.name)

            // 3. _restored exists -> returns vacation_restored_1.jpg
            first.writeText("restored-0")
            val second = TrashVaultManager.resolveNonCollidingRestoreTarget(desired)
            assertEquals("vacation_restored_1.jpg", second.name)

            // 4. _restored_1 exists -> returns vacation_restored_2.jpg
            second.writeText("restored-1")
            val third = TrashVaultManager.resolveNonCollidingRestoreTarget(desired)
            assertEquals("vacation_restored_2.jpg", third.name)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun residualLeftoverHunter_blocksSystemPrefixesAndSensitivePaths() {
        assertTrue(ResidualLeftoverHunter.isSystemPackageName("android"))
        assertTrue(ResidualLeftoverHunter.isSystemPackageName("com.android.providers.media"))
        assertTrue(ResidualLeftoverHunter.isSystemPackageName("com.google.android.gms"))
        assertTrue(ResidualLeftoverHunter.isSystemPackageName("com.samsung.android.messaging"))
        assertFalse(ResidualLeftoverHunter.isSystemPackageName("com.example.oldgame"))

        val root = File("/storage/emulated/0")
        assertFalse(
            ResidualLeftoverHunter.isSafeResidualTargetPath(
                "/storage/emulated/0/Android/media/com.google.android.gms",
                storageRoot = root
            )
        )
        assertFalse(
            ResidualLeftoverHunter.isSafeResidualTargetPath(
                "/storage/emulated/0/Android/data/com.android.systemui",
                storageRoot = root
            )
        )
        assertTrue(
            ResidualLeftoverHunter.isSafeResidualTargetPath(
                "/storage/emulated/0/Android/media/com.example.oldgame",
                storageRoot = root
            )
        )
    }

    @Test
    fun messengerFilterHelper_filtersByAgeAndIdentifiesCompressiblePhotos() {
        val now = 1_750_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val recentPhoto = sampleFile(id = "m1", lastModifiedMs = now - 5L * dayMs)
        val old45Photo = sampleFile(id = "m2", lastModifiedMs = now - 45L * dayMs)
        val old120Video = sampleFile(
            id = "m3",
            name = "clip.mp4",
            mimeType = "video/mp4",
            extension = "mp4",
            lastModifiedMs = now - 120L * dayMs
        )
        val old200Photo = sampleFile(id = "m4", lastModifiedMs = now - 200L * dayMs)
        val all = listOf(recentPhoto, old45Photo, old120Video, old200Photo)

        assertEquals(4, MessengerFilterHelper.filterByAge(all, MessengerAgeFilter.ALL, now).size)
        assertEquals(3, MessengerFilterHelper.filterByAge(all, MessengerAgeFilter.DAYS_30, now).size)
        assertEquals(2, MessengerFilterHelper.filterByAge(all, MessengerAgeFilter.DAYS_90, now).size)
        assertEquals(1, MessengerFilterHelper.filterByAge(all, MessengerAgeFilter.DAYS_180, now).size)

        assertTrue(MessengerFilterHelper.isCompressiblePhoto(recentPhoto))
        assertFalse(MessengerFilterHelper.isCompressiblePhoto(old120Video))
    }

    @Test
    fun swipeSessionSnapshot_tracksSavedProgressAccurately() {
        val empty = SwipeSessionSnapshot()
        assertFalse(empty.hasSavedProgress)

        val withReviewed = SwipeSessionSnapshot(reviewedIds = setOf("img_1"))
        assertTrue(withReviewed.hasSavedProgress)

        val withTrashQueue = SwipeSessionSnapshot(queuedTrashIds = setOf("img_2"))
        assertTrue(withTrashQueue.hasSavedProgress)

        val withVaultCount = SwipeSessionSnapshot(vaultedCount = 2)
        assertTrue(withVaultCount.hasSavedProgress)
    }

    @Test
    fun appArchiverHelper_checksAndroid15AndSystemEligibility() {
        assertTrue(
            AppArchiverHelper.canRequestNativeArchive(
                sdkInt = 35,
                isSystemApp = false,
                packageName = "com.vendor.heavygame",
                selfPackageName = "com.aicleaner.shan"
            )
        )
        assertFalse(
            AppArchiverHelper.canRequestNativeArchive(
                sdkInt = 34,
                isSystemApp = false,
                packageName = "com.vendor.heavygame",
                selfPackageName = "com.aicleaner.shan"
            )
        )
        assertFalse(
            AppArchiverHelper.canRequestNativeArchive(
                sdkInt = 36,
                isSystemApp = true,
                packageName = "com.android.settings",
                selfPackageName = "com.aicleaner.shan"
            )
        )
        assertFalse(
            AppArchiverHelper.canRequestNativeArchive(
                sdkInt = 36,
                isSystemApp = false,
                packageName = "com.aicleaner.shan",
                selfPackageName = "com.aicleaner.shan"
            )
        )
    }
}
