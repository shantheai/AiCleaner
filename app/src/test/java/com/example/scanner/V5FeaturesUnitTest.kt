package com.example.scanner

import com.example.data.database.AutomationRuleEntity
import com.example.data.database.StorageSnapshotEntity
import com.example.domain.model.ScanMode
import com.example.domain.model.ScannerConfig
import com.example.service.AutomationWorker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class V5FeaturesUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun magicBytesDetector_identifiesJpegPngZipPdfFromFile() {
        val jpg = tempFolder.newFile("photo.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46))
        }
        val png = tempFolder.newFile("shot.png").apply {
            writeBytes(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
        }
        val zip = tempFolder.newFile("archive.apk").apply {
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00))
        }
        val pdf = tempFolder.newFile("doc.pdf").apply {
            writeBytes(byteArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x37))
        }

        assertEquals("JPEG", MagicBytesDetector.getFileTypeFromMagicBytes(jpg))
        assertEquals("PNG", MagicBytesDetector.getFileTypeFromMagicBytes(png))
        assertEquals("ZIP/APK", MagicBytesDetector.getFileTypeFromMagicBytes(zip))
        assertEquals("PDF", MagicBytesDetector.getFileTypeFromMagicBytes(pdf))
    }

    @Test
    fun magicBytesDetector_flagsZipRenamedToJpg_andAllowsValidDocxAndApk() {
        val spoofedJpg: File = tempFolder.newFile("disguised.jpg").apply {
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00))
        }
        val validDocx: File = tempFolder.newFile("report.docx").apply {
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00))
        }
        val validJpg: File = tempFolder.newFile("real.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte(), 0x00, 0x10, 0x45, 0x78))
        }

        val (spoofedFlag, spoofedType) = MagicBytesDetector.isMisnamedFile(spoofedJpg, "jpg")
        assertTrue(spoofedFlag)
        assertEquals("ZIP/APK", spoofedType)

        val (docxFlag, docxType) = MagicBytesDetector.isMisnamedFile(validDocx, "docx")
        assertFalse(docxFlag)
        assertEquals("ZIP/APK", docxType)

        val (realJpgFlag, realJpgType) = MagicBytesDetector.isMisnamedFile(validJpg, "jpg")
        assertFalse(realJpgFlag)
        assertEquals("JPEG", realJpgType)
    }

    @Test
    fun scannerConfig_presetsDifferCorrectlyBetweenNormalAndDeep() {
        val normal = ScannerConfig.forMode(ScanMode.NORMAL)
        val deep = ScannerConfig.forMode(ScanMode.DEEP)

        assertEquals(ScanMode.NORMAL, normal.mode)
        assertFalse(normal.includeHiddenFiles)
        assertFalse(normal.checkMagicBytes)
        assertFalse(normal.parseExif)
        assertTrue(normal.maxDepth < deep.maxDepth)
        assertTrue(normal.minSizeForHashing > deep.minSizeForHashing)

        assertEquals(ScanMode.DEEP, deep.mode)
        assertTrue(deep.includeHiddenFiles)
        assertTrue(deep.checkMagicBytes)
        assertTrue(deep.parseExif)
    }

    @Test
    fun storageForecastEngine_linearRegressionPredictsDaysUntilFullAndChartPoints() {
        val gb = 1024L * 1024L * 1024L
        val dayMs = 24L * 60L * 60L * 1000L
        val baseTime = 1_700_000_000_000L
        val totalBytes = 128L * gb

        // Growing steadily at exactly +2 GB/day: 102 -> 104 -> 106 -> 108 GB used (20 GB free => 10 days until full)
        val snapshots = listOf(
            StorageSnapshotEntity(timestampMs = baseTime, totalBytes = totalBytes, usedBytes = 102L * gb, freeBytes = 26L * gb, topFolderSummary = "d0"),
            StorageSnapshotEntity(timestampMs = baseTime + dayMs, totalBytes = totalBytes, usedBytes = 104L * gb, freeBytes = 24L * gb, topFolderSummary = "d1"),
            StorageSnapshotEntity(timestampMs = baseTime + 2 * dayMs, totalBytes = totalBytes, usedBytes = 106L * gb, freeBytes = 22L * gb, topFolderSummary = "d2"),
            StorageSnapshotEntity(timestampMs = baseTime + 3 * dayMs, totalBytes = totalBytes, usedBytes = 108L * gb, freeBytes = 20L * gb, topFolderSummary = "d3")
        )

        val report = StorageForecastEngine.forecast(
            snapshots = snapshots,
            currentUsedBytes = 108L * gb,
            currentTotalBytes = totalBytes,
            recoverableBytes = 3L * gb
        )

        assertTrue(report.hasEnoughData)
        assertTrue(report.isGrowing)
        assertEquals(10, report.estimatedDaysUntilFull)
        assertEquals(3L * gb, report.recommendedCleanTodayBytes)
        assertEquals(4, report.actualPoints.size)
        assertTrue(report.projectedPoints.size >= 2)
        assertTrue(report.headline.contains("full in 10 days"))
        assertTrue(report.headline.contains("We recommend cleaning"))
    }

    @Test
    fun storageForecastEngine_handlesStableAndDecreasingTrends() {
        val gb = 1024L * 1024L * 1024L
        val dayMs = 24L * 60L * 60L * 1000L
        val baseTime = 1_700_000_000_000L
        val totalBytes = 128L * gb

        val stableSnaps = listOf(
            StorageSnapshotEntity(timestampMs = baseTime, totalBytes = totalBytes, usedBytes = 64L * gb, freeBytes = 64L * gb, topFolderSummary = "d0"),
            StorageSnapshotEntity(timestampMs = baseTime + 2 * dayMs, totalBytes = totalBytes, usedBytes = 64L * gb, freeBytes = 64L * gb, topFolderSummary = "d2")
        )
        val stableReport = StorageForecastEngine.forecast(stableSnaps, 64L * gb, totalBytes)
        assertTrue(stableReport.hasEnoughData)
        assertFalse(stableReport.isGrowing)
        assertNull(stableReport.estimatedDaysUntilFull)

        val shrinkingSnaps = listOf(
            StorageSnapshotEntity(timestampMs = baseTime, totalBytes = totalBytes, usedBytes = 80L * gb, freeBytes = 48L * gb, topFolderSummary = "d0"),
            StorageSnapshotEntity(timestampMs = baseTime + 2 * dayMs, totalBytes = totalBytes, usedBytes = 76L * gb, freeBytes = 52L * gb, topFolderSummary = "d2")
        )
        val shrinkingReport = StorageForecastEngine.forecast(shrinkingSnaps, 76L * gb, totalBytes)
        assertTrue(shrinkingReport.hasEnoughData)
        assertFalse(shrinkingReport.isGrowing)
        assertTrue(shrinkingReport.headline.contains("Healthy trend"))
    }

    @Test
    fun automationWorker_evaluatesStorageThresholdAndEnabledFlags() {
        val rule90 = AutomationRuleEntity(
            id = 1L,
            name = "Auto Trash 90%",
            isEnabled = true,
            triggerType = AutomationWorker.TRIGGER_STORAGE_THRESHOLD,
            thresholdPercent = 90,
            scheduleLabel = "Storage > 90%",
            actionType = AutomationWorker.ACTION_CLEAN_TRASH
        )

        assertFalse(AutomationWorker.shouldTriggerRule(rule90, currentUsedPercent = 85))
        assertTrue(AutomationWorker.shouldTriggerRule(rule90, currentUsedPercent = 90))
        assertTrue(AutomationWorker.shouldTriggerRule(rule90, currentUsedPercent = 96))

        val disabledRule = rule90.copy(isEnabled = false)
        assertFalse(AutomationWorker.shouldTriggerRule(disabledRule, currentUsedPercent = 99))
        assertFalse(AutomationWorker.shouldTriggerRule(disabledRule, currentUsedPercent = 99, forceRunSchedule = true))

        val scheduleRule = rule90.copy(
            triggerType = AutomationWorker.TRIGGER_TIME_OF_DAY,
            scheduleLabel = "Every Sunday"
        )
        assertTrue(AutomationWorker.shouldTriggerRule(scheduleRule, currentUsedPercent = 40, forceRunSchedule = true))
    }

    @Test
    fun magicBytesDetector_identifiesExtendedFormatsWebpHeicMp4FlacSqlite7z() {
        val webp = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray(Charsets.ISO_8859_1)
        val heic = byteArrayOf(0x00, 0x00, 0x00, 0x18) + "ftypheic".toByteArray(Charsets.US_ASCII)
        val mp4 = byteArrayOf(0x00, 0x00, 0x00, 0x18) + "ftypisom".toByteArray(Charsets.US_ASCII)
        val flac = "fLaC\u0000\u0000\u0000\u0022".toByteArray(Charsets.ISO_8859_1)
        val sqlite = "SQLite format 3\u0000".toByteArray(Charsets.ISO_8859_1)
        val sevenZ = byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C, 0x00, 0x04)

        assertEquals("WEBP", MagicBytesDetector.detectFromBytes(webp))
        assertEquals("HEIC/HEIF", MagicBytesDetector.detectFromBytes(heic))
        assertEquals("MP4/MOV", MagicBytesDetector.detectFromBytes(mp4))
        assertEquals("FLAC", MagicBytesDetector.detectFromBytes(flac))
        assertEquals("SQLITE", MagicBytesDetector.detectFromBytes(sqlite))
        assertEquals("7Z", MagicBytesDetector.detectFromBytes(sevenZ))
        assertTrue(MagicBytesDetector.isExtensionMismatched("jpg", "SQLITE"))
        assertFalse(MagicBytesDetector.isExtensionMismatched("db", "SQLITE"))
    }

    @Test
    fun mediaQualityAnalyzer_dctPHash_dualSharpness_andExposureHistogram() {
        // 1. Realistic 2D luminance scene + brightness shift should produce identical/near-identical DCT pHash
        val sceneA = DoubleArray(32 * 32) { idx ->
            val x = idx % 32
            val y = idx / 32
            (120.0 + 45.0 * kotlin.math.sin(x * 0.35) + 40.0 * kotlin.math.cos(y * 0.28) + 25.0 * kotlin.math.sin((x + y) * 0.22))
                .coerceIn(0.0, 240.0)
        }
        val sceneB = DoubleArray(32 * 32) { idx ->
            (sceneA[idx] + 12.0).coerceAtMost(255.0) // uniform brightness shift -> pHash invariant!
        }
        val pHashA = MediaQualityAnalyzer.computeDctPHashFromLuma(sceneA)
        val pHashB = MediaQualityAnalyzer.computeDctPHashFromLuma(sceneB)
        assertTrue("Expected brightness-shifted pHash distance <= 2, got ${MediaQualityAnalyzer.hammingDistance(pHashA, pHashB)}", MediaQualityAnalyzer.hammingDistance(pHashA, pHashB) <= 2)

        // 2. Sharp checkerboard vs flat blurry canvas
        val w = 32
        val h = 32
        val sharpGrid = DoubleArray(w * h) { idx ->
            val x = idx % w
            val y = idx / w
            if ((x + y) % 2 == 0) 220.0 else 30.0
        }
        val flatBlur = DoubleArray(w * h) { 128.0 }
        val sharpScore = MediaQualityAnalyzer.computeDualSharpnessFromLuma(sharpGrid, w, h)
        val blurScore = MediaQualityAnalyzer.computeDualSharpnessFromLuma(flatBlur, w, h)
        assertTrue("Sharp score ($sharpScore) must exceed blur score ($blurScore)", sharpScore > blurScore + 50.0)
        assertTrue(blurScore < MediaQualityAnalyzer.BLUR_COMBINED_THRESHOLD)

        // 3. Histogram exposure detection
        val darkPocket = IntArray(400) { 6 }
        val balancedPhoto = IntArray(400) { idx -> (idx * 255) / 400 }
        assertTrue(MediaQualityAnalyzer.computeExposureHistogramFromLuma(darkPocket).isDarkOrOverexposed)
        assertFalse(MediaQualityAnalyzer.computeExposureHistogramFromLuma(balancedPhoto).isDarkOrOverexposed)
    }

    @Test
    fun duplicateDetector_headMidTailFingerprintDistinguishesMiddleMutation() {
        val f1 = tempFolder.newFile("vid1.bin")
        val f2 = tempFolder.newFile("vid2.bin")
        val data1 = ByteArray(128 * 1024) { (it % 251).toByte() }
        val data2 = data1.copyOf()
        data2[64 * 1024] = (data2[64 * 1024].toInt() xor 0xFF).toByte() // mutate middle byte only
        f1.writeBytes(data1)
        f2.writeBytes(data2)

        val fp1 = DuplicateDetector.computeHeadMidTailFingerprint(f1)
        val fp2 = DuplicateDetector.computeHeadMidTailFingerprint(f2)
        assertTrue(fp1 != null && fp2 != null && fp1 != fp2)
    }

    @Test
    fun appTrackerDatabase_containsExpandedRegistryOver80Signatures() {
        val count = com.example.security.AppTrackerAndSignatureScanner.TRACKER_DATABASE.size
        assertTrue("Expected 80+ offline tracker signatures, found $count", count >= 80)
        val matches = com.example.security.AppTrackerAndSignatureScanner.matchTrackersInText(
            "Lcom/microsoft/clarity/Session; Lio/sentry/android/SentryAndroid; Lcom/appsflyer/AppsFlyerLib;"
        )
        assertEquals(3, matches.size)
    }
}
