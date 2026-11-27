package com.example.scanner

import com.example.data.database.AppSizeSnapshotEntity
import com.example.diagnostics.DeviceHealthProvider
import com.example.diagnostics.HardwareLabAudioEngine
import com.example.domain.model.AppLanguage
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.security.AppTrackerAndSignatureScanner
import com.example.security.OfflinePrivacyAnalyzers
import com.example.utils.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory

class V4FeaturesUnitTest {

    @Test
    fun sanitizeLink_stripsUtmFbclidAmazonRefAndUnwrapsRedirect() {
        val raw = "Check this out! https://l.facebook.com/l.php?u=https%3A%2F%2Fwww.amazon.in%2Fdp%2FB0TEST1234%2Fref%3Dsr_1_1%3Futm_source%3Dwhatsapp%26fbclid%3DABC123%26tag%3Daff-21%26keep%3Dyes"
        val res = OfflinePrivacyAnalyzers.sanitizeLink(raw)
        assertTrue(res.unwrappedRedirect)
        assertTrue(res.hadTrackers)
        assertEquals("https://www.amazon.in/dp/B0TEST1234?keep=yes", res.cleanedUrl)
        assertTrue(res.removedParams.contains("utm_source"))
        assertTrue(res.removedParams.contains("fbclid"))
        assertTrue(res.removedParams.contains("path:/ref="))
    }

    @Test
    fun hiddenPayloadScanner_detectsDoubleExtSpoofAndJpegPolyglot() {
        val tempDir = createTempDirectory(prefix = "aicleaner_payload_test").toFile()
        try {
            // 1. Double extension lure
            val lure = File(tempDir, "invoice_2026.pdf.apk").apply { writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04)) }
            // 2. Extension spoof: .jpg file starting with ZIP magic bytes
            val spoof = File(tempDir, "family_photo.jpg").apply {
                writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00, 0x08, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00))
            }
            // 3. JPEG Polyglot (>4 KB): valid JPEG SOI..body..EOI + appended ZIP signature
            val polyglot = File(tempDir, "wallpaper.jpg").apply {
                val head = byteArrayOf(
                    0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10,
                    0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
                )
                val body = ByteArray(4500) { 0x11 }
                val tail = byteArrayOf(
                    0xFF.toByte(), 0xD9.toByte(), // JPEG EOI
                    0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x00, 0x00 // Hidden ZIP appended
                )
                writeBytes(head + body + tail)
            }

            val scanned = listOf(
                makeScanned(lure, "apk", FileCategory.ARCHIVES),
                makeScanned(spoof, "jpg", FileCategory.IMAGES),
                makeScanned(polyglot, "jpg", FileCategory.IMAGES)
            )
            val findings = OfflinePrivacyAnalyzers.scanFilesForHiddenPayloads(scanned)
            assertEquals(3, findings.size)
            assertTrue(findings.any { it.file.name == "invoice_2026.pdf.apk" && it.severity == "HIGH" })
            assertTrue(findings.any { it.file.name == "family_photo.jpg" && it.detail.contains("ZIP", ignoreCase = true) })
            assertTrue(findings.any { it.file.name == "wallpaper.jpg" && it.findingType.contains("Polyglot", ignoreCase = true) })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun trackerDatabase_matchesKnownSdksAndFormatsSha256() {
        val dexSample = "Lcom/google/firebase/analytics/FirebaseAnalytics; Lcom/appsflyer/AppsFlyerLib; Lcom/facebook/ads/AdView;"
        val matched = AppTrackerAndSignatureScanner.matchTrackersInText(dexSample)
        val names = matched.map { it.name }
        assertTrue(names.contains("Google Firebase Analytics"))
        assertTrue(names.contains("AppsFlyer"))
        assertTrue(names.contains("Meta / Facebook SDK"))

        val fp = AppTrackerAndSignatureScanner.formatSha256ColonHex("test-cert".toByteArray())
        assertEquals(32, fp.split(':').size)
    }

    @Test
    fun smartClutterAnalyzers_detectsExtractedZipVoiceNotesScreenshotsAndAppGrowth() {
        val tempDir = createTempDirectory(prefix = "aicleaner_clutter_test").toFile()
        try {
            val zipFile = File(tempDir, "notes_pack.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                zos.putNextEntry(ZipEntry("chapter1.txt"))
                zos.write("hello".toByteArray())
                zos.closeEntry()
            }
            val extractedDir = File(tempDir, "notes_pack").apply { mkdirs() }
            File(extractedDir, "chapter1.txt").writeText("hello")

            val now = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L

            val files = listOf(
                makeScanned(zipFile, "zip", FileCategory.ARCHIVES, lastModifiedMs = now - 5 * dayMs),
                ScannedFile(
                    id = "v1",
                    name = "PTT-20260101-WA0001.opus",
                    uriString = "file:///storage/emulated/0/WhatsApp/PTT-20260101-WA0001.opus",
                    sizeBytes = 420_000L,
                    lastModifiedMs = now - 120 * dayMs,
                    mimeType = "audio/ogg",
                    extension = "opus",
                    category = FileCategory.AUDIO,
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    reason = "Voice note",
                    confidencePercent = 85,
                    source = FileSource.EXTERNAL_STORAGE,
                    folderLabel = "WhatsApp Voice Notes",
                    canDeleteDirectly = true
                ),
                ScannedFile(
                    id = "s1",
                    name = "Screenshot_20261122_191946_Instagram.jpg",
                    uriString = "file:///storage/emulated/0/Pictures/Screenshots/Screenshot_20261122_191946_Instagram.jpg",
                    sizeBytes = 850_000L,
                    lastModifiedMs = now - 45 * dayMs,
                    mimeType = "image/jpeg",
                    extension = "jpg",
                    category = FileCategory.IMAGES,
                    riskLevel = RiskLevel.REVIEW_FIRST,
                    reason = "Screenshot",
                    confidencePercent = 85,
                    source = FileSource.EXTERNAL_STORAGE,
                    folderLabel = "Pictures/Screenshots",
                    canDeleteDirectly = true,
                    isScreenshot = true
                )
            )

            val archives = SmartClutterAnalyzers.findRedundantArchives(files, nowMs = now)
            assertEquals(1, archives.size)
            assertTrue(archives.first().isAlreadyExtracted)

            val voices = SmartClutterAnalyzers.analyzeVoiceNotes(files, nowMs = now)
            assertEquals(1, voices.size)
            assertEquals("90d_plus", voices.first().bucketKey)

            val albums = SmartClutterAnalyzers.organizeScreenshotsByApp(files)
            assertEquals(1, albums.size)
            assertEquals("Instagram", albums.first().sourceAppLabel)

            val oldScreenshotIds = SmartClutterAnalyzers.selectOldScreenshotIds(files, minAgeDays = 30, nowMs = now)
            assertTrue(oldScreenshotIds.contains("s1"))

            val apps = listOf(
                InstalledAppInfo(
                    packageName = "com.social.app",
                    appName = "SocialApp",
                    versionName = "1.0",
                    apkSizeBytes = 100L * 1024 * 1024,
                    appDataBytes = 320L * 1024 * 1024,
                    cacheBytes = 100L * 1024 * 1024,
                    isSystemApp = false,
                    lastUpdatedMs = now - 2 * dayMs,
                    lastUsedMs = now - dayMs
                )
            )
            val snaps = listOf(
                AppSizeSnapshotEntity(
                    packageName = "com.social.app",
                    appName = "SocialApp",
                    totalBytes = 300L * 1024 * 1024,
                    capturedAtMs = now - 5 * dayMs
                )
            )
            val deltas = SmartClutterAnalyzers.computeAppGrowthDeltas(apps, snaps)
            assertEquals(1, deltas.size)
            assertEquals(220L * 1024 * 1024, deltas.first().deltaBytes)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun chargingWattageAndBadCableClassifier_handlesFastBadCableAndTrickle() {
        val wattsFast = DeviceHealthProvider.computeWattageWatts(voltageMv = 4200, currentMa = 4500f)
        assertNotNull(wattsFast)
        assertEquals(18.9f, wattsFast!!, 0.1f)

        val (fastLabel, fastBad) = DeviceHealthProvider.classifyChargingSpeed(
            isCharging = true, isFull = false, levelPercent = 40, plugTypeLabel = "AC Charger", wattageWatts = wattsFast
        )
        assertEquals("Fast Charge", fastLabel)
        assertFalse(fastBad)

        val (slowLabel, slowBad) = DeviceHealthProvider.classifyChargingSpeed(
            isCharging = true, isFull = false, levelPercent = 35, plugTypeLabel = "AC Charger", wattageWatts = 2.8f
        )
        assertTrue(slowLabel.contains("Bad Cable"))
        assertTrue(slowBad)

        val (trickleLabel, trickleBad) = DeviceHealthProvider.classifyChargingSpeed(
            isCharging = true, isFull = false, levelPercent = 92, plugTypeLabel = "AC Charger", wattageWatts = 3.2f
        )
        assertTrue(trickleLabel.contains("Trickle"))
        assertFalse(trickleBad)
    }

    @Test
    fun hardwareAudioEngine_isolatesLeftRightChannelsAndGeneratesWave() {
        val leftChunk = HardwareLabAudioEngine.generatePcmStereoChunk(
            frequencyHz = 440.0,
            sampleCount = 256,
            startSampleIndex = 0L,
            channelMode = HardwareLabAudioEngine.ChannelMode.LEFT
        )
        assertEquals(512, leftChunk.size)
        var leftNonZero = 0
        var rightNonZero = 0
        for (i in 0 until 256) {
            if (leftChunk[i * 2].toInt() != 0) leftNonZero++
            if (leftChunk[i * 2 + 1].toInt() != 0) rightNonZero++
        }
        assertTrue(leftNonZero > 100)
        assertEquals(0, rightNonZero)

        val rightChunk = HardwareLabAudioEngine.generatePcmStereoChunk(
            frequencyHz = 165.0,
            sampleCount = 256,
            startSampleIndex = 0L,
            channelMode = HardwareLabAudioEngine.ChannelMode.RIGHT,
            pulseModulationHz = 2.5
        )
        var rLeftNonZero = 0
        var rRightNonZero = 0
        for (i in 0 until 256) {
            if (rightChunk[i * 2].toInt() != 0) rLeftNonZero++
            if (rightChunk[i * 2 + 1].toInt() != 0) rRightNonZero++
        }
        assertEquals(0, rLeftNonZero)
        assertTrue(rRightNonZero > 100)
    }

    @Test
    fun localizedGreetings_supportAllFiveIndianLanguages() {
        for (lang in AppLanguage.entries) {
            val g = FormatUtils.getLocalizedGreeting(lang)
            assertTrue(g.isNotBlank())
        }
    }

    private fun makeScanned(
        file: File,
        ext: String,
        cat: FileCategory,
        lastModifiedMs: Long = System.currentTimeMillis()
    ) = ScannedFile(
        id = file.absolutePath,
        name = file.name,
        uriString = file.toURI().toString(),
        absolutePath = file.absolutePath,
        sizeBytes = file.length(),
        lastModifiedMs = lastModifiedMs,
        mimeType = "application/octet-stream",
        extension = ext,
        category = cat,
        riskLevel = RiskLevel.REVIEW_FIRST,
        reason = "Unit test file",
        confidencePercent = 90,
        source = FileSource.EXTERNAL_STORAGE,
        folderLabel = file.parentFile?.name.orEmpty(),
        canDeleteDirectly = true
    )
}
