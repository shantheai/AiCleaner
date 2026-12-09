package com.example

import com.example.domain.model.DuplicateGroup
import com.example.domain.model.DuplicateWatchBaseline
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.OtherFileSafetyHint
import com.example.domain.model.PhotoCompressionFormat
import com.example.domain.model.PreEditMatchKind
import com.example.domain.model.RetentionStats
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.UserPreferences
import com.example.navigation.CleanerRoutes
import com.example.scanner.AvifIsoBmffBuilder
import com.example.scanner.DuplicateWatchEvaluator
import com.example.scanner.HeavyForgottenAppEvaluator
import com.example.scanner.MagicBytesDetector
import com.example.scanner.OtherFileExclusionPolicy
import com.example.scanner.OtherFileExplainer
import com.example.scanner.PreEditBackupAnalyzer
import com.example.utils.HonestMotivationFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM unit tests covering every Ai Cleaner v2.2.0 feature & safety invariant:
 * - FLAG_SECURE default-off & Duplicate Watch default-on preferences
 * - "Demystify Other" auto-exclusion policy & MagicBytesDetector explanation ranking
 * - Duplicate Watch hash-set diffing, baseline capping, and strict 7-day notification cap
 * - Pre-Edit Backup Analyzer strict pair matching, editor folders, and REVIEW_FIRST invariant
 * - "Heavy + Forgotten" 90+ day app filtering & size ranking
 * - Opportunistic AVIF ISO-BMFF container packaging, MagicBytesDetector round-trip, & WebP fallback
 * - Honest-Motivation Formatter equivalents, streak preservation, & transparent tagline
 * - CleanerRoutes internal-only enforcement for DEMYSTIFY_OTHER
 */
class V220FeaturesUnitTest {

    private fun testFile(
        id: String,
        name: String,
        path: String,
        sizeBytes: Long,
        category: FileCategory = FileCategory.OTHER,
        riskLevel: RiskLevel = RiskLevel.REVIEW_FIRST,
        extension: String = name.substringAfterLast('.', ""),
        sha256: String? = null
    ): ScannedFile = ScannedFile(
        id = id,
        name = name,
        uriString = "file://$path",
        absolutePath = path,
        sizeBytes = sizeBytes,
        lastModifiedMs = 1_750_000_000_000L,
        mimeType = "application/octet-stream",
        extension = extension,
        category = category,
        riskLevel = riskLevel,
        reason = "Test item",
        confidencePercent = 90,
        source = FileSource.EXTERNAL_STORAGE,
        folderLabel = path.substringBeforeLast('/'),
        canDeleteDirectly = true,
        sha256 = sha256
    )

    @Test
    fun flagSecureDefaultIsOff_andDuplicateWatchDefaultIsOn() {
        val defaults = UserPreferences()
        assertFalse(defaults.flagSecureEnabled)
        assertTrue(defaults.duplicateWatchEnabled)
    }

    @Test
    fun otherFileExclusionPolicy_excludesProtectedOsHiddenKeystoreAndDbSidecars() {
        val protectedCases = listOf(
            testFile("p1", "cache.dat", "/storage/emulated/0/Android/data/com.foo/files/cache.dat", 4_000L),
            testFile("p2", "main.obb", "/storage/emulated/0/Android/obb/com.game/main.obb", 50_000L),
            testFile("p3", "wa.dat", "/storage/emulated/0/Android/media/com.whatsapp/wa.dat", 8_000L),
            testFile("p4", "12345", "/storage/emulated/0/LOST.DIR/12345", 10_000L, extension = ""),
            testFile("p5", "build.prop", "/system/build.prop", 2_000L),
            testFile("p6", ".nomedia", "/storage/emulated/0/Pictures/.nomedia", 0L, extension = ""),
            testFile("p7", ".hidden", "/storage/emulated/0/Download/.hidden", 1_024L, extension = ""),
            testFile("p8", "upload.jks", "/storage/emulated/0/Download/upload.jks", 2_048L, extension = "jks"),
            testFile("p9", "app.db-wal", "/storage/emulated/0/Backup/app.db-wal", 8_192L, extension = "db-wal"),
            testFile("p10", "msgstore.db.crypt14", "/storage/emulated/0/Backups/msgstore.db.crypt14", 90_000L, extension = "crypt14"),
            testFile("p11", "safe.bin", "/storage/emulated/0/Download/safe.bin", 5_000L, riskLevel = RiskLevel.PROTECTED)
        )
        for (item in protectedCases) {
            assertTrue("Expected auto-excluded: ${item.absolutePath}", OtherFileExclusionPolicy.isAutoExcluded(item))
        }

        val allowedCases = listOf(
            testFile("a1", "mystery.dat", "/storage/emulated/0/Download/mystery.dat", 12_000L, extension = "dat"),
            testFile("a2", "payload.bin", "/storage/emulated/0/Documents/payload.bin", 25_000L, extension = "bin"),
            testFile("a3", "trace.log", "/storage/emulated/0/Download/trace.log", 3_000L, extension = "log")
        )
        for (item in allowedCases) {
            assertFalse("Expected allowed: ${item.absolutePath}", OtherFileExclusionPolicy.isAutoExcluded(item))
        }
    }

    @Test
    fun otherFileExplainer_identifiesTrueFormatsFromMagicBytesAndRanksLargestFirst() {
        val dbBlob = testFile("f_db", "cache.dat", "/storage/emulated/0/Download/cache.dat", 15_000_000L)
        val zipBlob = testFile("f_zip", "bundle.bin", "/storage/emulated/0/Download/bundle.bin", 45_000_000L)
        val imgBlob = testFile("f_img", "thumb_raw", "/storage/emulated/0/Pictures/thumb_raw", 3_000_000L, extension = "")
        val protectedFile = testFile("f_prot", "secret.jks", "/storage/emulated/0/Download/secret.jks", 100_000_000L, extension = "jks")
        val whitelistedFile = testFile("f_wl", "keep.dat", "/storage/emulated/0/Download/keep.dat", 50_000_000L)
        val nonOtherImage = testFile("f_jpg", "photo.jpg", "/storage/emulated/0/DCIM/photo.jpg", 9_000_000L, category = FileCategory.IMAGES)

        val magicMap = mapOf(
            "f_db" to "SQLITE",
            "f_zip" to "ZIP/APK",
            "f_img" to "JPEG"
        )

        val summary = OtherFileExplainer.inspect(
            files = listOf(dbBlob, zipBlob, imgBlob, protectedFile, whitelistedFile, nonOtherImage),
            whitelistedIds = setOf("f_wl"),
            magicTypeResolver = { magicMap[it.id] }
        )

        assertEquals(2, summary.autoExcludedCount)
        assertEquals(3, summary.removableItems.size)
        assertEquals(63_000_000L, summary.totalRemovableBytes)

        // Ranked strictly descending by file size
        assertEquals(listOf("f_zip", "f_db", "f_img"), summary.removableItems.map { it.file.id })
        assertTrue(summary.removableItems[0].formatBadge.contains("ZIP/APK"))
        assertEquals(OtherFileSafetyHint.SAFE_TO_REVIEW, summary.removableItems[0].safetyHint)
        assertEquals("SQLite Database", summary.removableItems[1].formatBadge)
        assertEquals(OtherFileSafetyHint.APP_DATA_CAUTION, summary.removableItems[1].safetyHint)
        assertEquals("Hidden JPEG Image", summary.removableItems[2].formatBadge)
    }

    @Test
    fun duplicateWatchEvaluator_hashSetDiffingIgnoresMovesFlagsReappearedAndEnforces7DayCap() {
        val longHashA = "A".repeat(64)
        val longHashB = "B".repeat(64)
        val longHashC = "C".repeat(64)
        val longHashD = "D".repeat(64)

        assertEquals("a".repeat(32), DuplicateWatchEvaluator.normalizeFingerprint(longHashA))

        fun dupGroup(hash: String, path1: String, path2: String, sizeBytes: Long, category: FileCategory = FileCategory.IMAGES): DuplicateGroup {
            val f1 = testFile("1_$hash", "img1.jpg", path1, sizeBytes, category = category, sha256 = hash)
            val f2 = testFile("2_$hash", "img2.jpg", path2, sizeBytes, category = category, sha256 = hash)
            return DuplicateGroup(hash = hash, files = listOf(f1, f2), reliableOriginalId = f1.id)
        }

        val groupA = dupGroup(longHashA, "/DCIM/a1.jpg", "/Download/a2.jpg", 4_000_000L)
        val groupB = dupGroup(longHashB, "/DCIM/b1.jpg", "/Download/b2.jpg", 3_000_000L)
        val groupC = dupGroup(longHashC, "/DCIM/c1.jpg", "/Download/c2.jpg", 2_000_000L)
        val groupD = dupGroup(longHashD, "/DCIM/d1.jpg", "/Download/d2.jpg", 5_000_000L)

        // Deterministic baseline cap (sorted lexicographically -> A, B, C kept when maxEntries = 3)
        val capped = DuplicateWatchEvaluator.captureBaselineHashes(listOf(groupD, groupB, groupA, groupC), maxEntries = 3)
        assertEquals(3, capped.size)
        assertTrue(DuplicateWatchEvaluator.normalizeFingerprint(longHashA) in capped)
        assertTrue(DuplicateWatchEvaluator.normalizeFingerprint(longHashB) in capped)
        assertTrue(DuplicateWatchEvaluator.normalizeFingerprint(longHashC) in capped)
        assertFalse(DuplicateWatchEvaluator.normalizeFingerprint(longHashD) in capped)

        // Before first baseline is captured -> empty alert
        val noBaselineAlert = DuplicateWatchEvaluator.evaluate(listOf(groupA), DuplicateWatchBaseline())
        assertFalse(noBaselineAlert.hasNewDuplicates)

        // Move/rename keeps same content hash -> zero false alarm
        val baselineWithA = DuplicateWatchBaseline(
            baselineHashes = DuplicateWatchEvaluator.captureBaselineHashes(listOf(groupA)),
            baselineCapturedAtMs = 1_750_000_000_000L
        )
        val movedGroupA = dupGroup(longHashA, "/Pictures/Renamed/new_1.jpg", "/Pictures/Renamed/new_2.jpg", 4_000_000L)
        val moveAlert = DuplicateWatchEvaluator.evaluate(listOf(movedGroupA), baselineWithA)
        assertFalse(moveAlert.hasNewDuplicates)

        // Cleaned-then-reappeared hash (absent from recaptured baseline) -> accurately flagged
        val alertWithNewD = DuplicateWatchEvaluator.evaluate(listOf(movedGroupA, groupD), baselineWithA)
        assertTrue(alertWithNewD.hasNewDuplicates)
        assertEquals(1, alertWithNewD.newDuplicateGroupsCount)
        assertEquals(1, alertWithNewD.newDuplicateFilesCount)
        assertEquals(5_000_000L, alertWithNewD.newDuplicateBytes)
        assertEquals(1, alertWithNewD.photoCount)

        // Strict 7-day notification cap & toggle enforcement
        val t0 = 1_750_000_000_000L
        val cooldown = DuplicateWatchEvaluator.NOTIFICATION_COOLDOWN_MS
        assertFalse(DuplicateWatchEvaluator.shouldNotify(alertWithNewD, enabled = false, lastNotifiedAtMs = 0L, nowMs = t0))
        assertTrue(DuplicateWatchEvaluator.shouldNotify(alertWithNewD, enabled = true, lastNotifiedAtMs = 0L, nowMs = t0))
        assertFalse(DuplicateWatchEvaluator.shouldNotify(alertWithNewD, enabled = true, lastNotifiedAtMs = t0, nowMs = t0 + cooldown - 1L))
        assertTrue(DuplicateWatchEvaluator.shouldNotify(alertWithNewD, enabled = true, lastNotifiedAtMs = t0, nowMs = t0 + cooldown))
    }

    @Test
    fun preEditBackupAnalyzer_matchesStrictPairsAndEditorFolders_alwaysReviewFirst_skipsProtectedAndWhitelist() {
        val originalCam = testFile(
            id = "orig_1",
            name = "IMG_1234.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_1234.jpg",
            sizeBytes = 6_200_000L,
            category = FileCategory.IMAGES,
            riskLevel = RiskLevel.SAFE_TO_CLEAN, // Analyzer MUST force REVIEW_FIRST
            sha256 = "hash_orig_1"
        )
        val editedCam = testFile(
            id = "edit_1",
            name = "IMG_1234_edited.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_1234_edited.jpg",
            sizeBytes = 4_800_000L,
            category = FileCategory.IMAGES,
            sha256 = "hash_edit_1"
        )
        val identicalDupOrig = testFile(
            id = "dup_orig",
            name = "IMG_5555.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_5555.jpg",
            sizeBytes = 3_000_000L,
            category = FileCategory.IMAGES,
            sha256 = "same_sha256"
        )
        val identicalDupEdit = testFile(
            id = "dup_edit",
            name = "IMG_5555_edited.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_5555_edited.jpg",
            sizeBytes = 3_000_000L,
            category = FileCategory.IMAGES,
            sha256 = "same_sha256"
        )
        val editorFolderBackup = testFile(
            id = "snapseed_bak",
            name = "portrait_backup.dng",
            path = "/storage/emulated/0/Pictures/Snapseed/portrait_backup.dng",
            sizeBytes = 18_500_000L,
            category = FileCategory.IMAGES,
            extension = "dng"
        )
        val dedicatedOriginalsDir = testFile(
            id = "dcim_orig",
            name = "PXL_0099.jpg",
            path = "/storage/emulated/0/DCIM/.originals/PXL_0099.jpg",
            sizeBytes = 7_100_000L,
            category = FileCategory.IMAGES
        )
        val unrelatedPhoto = testFile(
            id = "unrelated",
            name = "IMG_9999.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_9999.jpg",
            sizeBytes = 5_000_000L,
            category = FileCategory.IMAGES
        )
        val protectedOrig = testFile(
            id = "prot_orig",
            name = "IMG_7777.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_7777.jpg",
            sizeBytes = 5_200_000L,
            category = FileCategory.IMAGES,
            riskLevel = RiskLevel.PROTECTED
        )
        val protectedEdit = testFile(
            id = "prot_edit",
            name = "IMG_7777_edited.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_7777_edited.jpg",
            sizeBytes = 4_100_000L,
            category = FileCategory.IMAGES
        )
        val whitelistedOrig = testFile(
            id = "wl_orig",
            name = "IMG_8888.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_8888.jpg",
            sizeBytes = 5_400_000L,
            category = FileCategory.IMAGES
        )
        val whitelistedEdit = testFile(
            id = "wl_edit",
            name = "IMG_8888_edited.jpg",
            path = "/storage/emulated/0/DCIM/Camera/IMG_8888_edited.jpg",
            sizeBytes = 4_200_000L,
            category = FileCategory.IMAGES
        )

        val candidates = PreEditBackupAnalyzer.analyze(
            files = listOf(
                originalCam, editedCam,
                identicalDupOrig, identicalDupEdit,
                editorFolderBackup, dedicatedOriginalsDir,
                unrelatedPhoto,
                protectedOrig, protectedEdit,
                whitelistedOrig, whitelistedEdit
            ),
            whitelistedIds = setOf("wl_orig")
        )

        assertEquals(listOf("snapseed_bak", "dcim_orig", "orig_1"), candidates.map { it.file.id })
        assertEquals(PreEditMatchKind.EDITOR_BACKUP_FOLDER, candidates[0].matchKind)
        assertEquals("Snapseed", candidates[0].editorLabel)
        assertEquals(PreEditMatchKind.EDITOR_BACKUP_FOLDER, candidates[1].matchKind)
        assertEquals(PreEditMatchKind.STRICT_PAIR, candidates[2].matchKind)
        assertEquals("IMG_1234_edited.jpg", candidates[2].pairedEditedFileName)

        // Safety invariant: every candidate MUST be REVIEW_FIRST
        assertTrue(candidates.all { it.file.riskLevel == RiskLevel.REVIEW_FIRST })
    }

    @Test
    fun heavyForgottenAppEvaluator_filters90DaysExcludesSystemAndRanksLargestFirst() {
        val dayMs = 24L * 60L * 60L * 1000L
        val nowMs = 1_760_000_000_000L

        val app89Days = InstalledAppInfo("com.a", "Active89", "1.0", 500_000_000L, isSystemApp = false, lastUpdatedMs = nowMs, lastUsedMs = nowMs - 89L * dayMs)
        val app90DaysSmall = InstalledAppInfo("com.b", "Old90Small", "1.0", 200_000_000L, appDataBytes = 50_000_000L, isSystemApp = false, lastUpdatedMs = nowMs, lastUsedMs = nowMs - 90L * dayMs)
        val app120DaysHuge = InstalledAppInfo("com.c", "Old120Huge", "1.0", 1_200_000_000L, appDataBytes = 400_000_000L, cacheBytes = 100_000_000L, isSystemApp = false, lastUpdatedMs = nowMs, lastUsedMs = nowMs - 120L * dayMs)
        val systemOldApp = InstalledAppInfo("com.sys", "SystemHuge", "1.0", 2_000_000_000L, isSystemApp = true, lastUpdatedMs = nowMs, lastUsedMs = nowMs - 180L * dayMs)
        val unknownUsageApp = InstalledAppInfo("com.unknown", "NoUsage", "1.0", 900_000_000L, isSystemApp = false, lastUpdatedMs = nowMs, lastUsedMs = 0L)

        val result = HeavyForgottenAppEvaluator.findHeavyForgottenApps(
            installedApps = listOf(app89Days, app90DaysSmall, app120DaysHuge, systemOldApp, unknownUsageApp),
            nowMs = nowMs
        )

        assertEquals(listOf("com.c", "com.b"), result.map { it.app.packageName })
        assertEquals(120, result[0].daysUnused)
        assertEquals(90, result[1].daysUnused)
    }

    @Test
    fun avifIsoBmffBuilder_buildsValidAvifRecognizedByMagicBytesDetector_andResolvesFallbacks() {
        val sampleObu = byteArrayOf(0x12, 0x00, 0x0A, 0x01, 0x02, 0x03, 0x04)
        val avifBytes = AvifIsoBmffBuilder.buildAvifContainer(width = 64, height = 64, av1FrameBytes = sampleObu)

        assertEquals("AVIF", MagicBytesDetector.detectFromBytes(avifBytes))
        val asciiDump = String(avifBytes, Charsets.ISO_8859_1)
        assertTrue(asciiDump.contains("ftypavif"))
        assertTrue(asciiDump.contains("meta"))
        assertTrue(asciiDump.contains("av01"))
        assertTrue(asciiDump.contains("av1C"))
        assertTrue(asciiDump.contains("mdat"))

        // Android 14+ with AV1 encoder -> AVIF
        val avifSupported = AvifIsoBmffBuilder.resolveEffectiveFormat(PhotoCompressionFormat.AVIF, sdkInt = 34, hasAv1Encoder = true)
        assertEquals(PhotoCompressionFormat.AVIF, avifSupported.effectiveFormat)
        assertFalse(avifSupported.didFallbackToWebP)

        // Android 13 (API 33) -> automatic WebP fallback
        val api33Fallback = AvifIsoBmffBuilder.resolveEffectiveFormat(PhotoCompressionFormat.AVIF, sdkInt = 33, hasAv1Encoder = true)
        assertEquals(PhotoCompressionFormat.WEBP, api33Fallback.effectiveFormat)
        assertTrue(api33Fallback.didFallbackToWebP)

        // Android 14+ without AV1 encoder -> automatic WebP fallback
        val noCodecFallback = AvifIsoBmffBuilder.resolveEffectiveFormat(PhotoCompressionFormat.AVIF, sdkInt = 34, hasAv1Encoder = false)
        assertEquals(PhotoCompressionFormat.WEBP, noCodecFallback.effectiveFormat)
        assertTrue(noCodecFallback.didFallbackToWebP)

        // Non-AVIF format passes through unchanged
        val jpegDirect = AvifIsoBmffBuilder.resolveEffectiveFormat(PhotoCompressionFormat.JPEG, sdkInt = 34, hasAv1Encoder = true)
        assertEquals(PhotoCompressionFormat.JPEG, jpegDirect.effectiveFormat)
        assertFalse(jpegDirect.didFallbackToWebP)
    }

    @Test
    fun honestMotivationFormatter_formatsWeeklyStreakAndRealWorldEquivalents_andTagline() {
        assertEquals("See every file before it's gone", HonestMotivationFormatter.TAGLINE_EN)

        val zero = HonestMotivationFormatter.formatRealWorldEquivalent(0L)
        assertTrue(zero.first.contains("Every file"))

        val songs = HonestMotivationFormatter.formatRealWorldEquivalent(10L * 1024L * 1024L)
        assertTrue(songs.first.contains("songs"))

        val photos = HonestMotivationFormatter.formatRealWorldEquivalent(80L * 1024L * 1024L)
        assertTrue(photos.first.contains("photos"))

        val videoHours = HonestMotivationFormatter.formatRealWorldEquivalent(12L * 1024L * 1024L * 1024L)
        assertTrue(videoHours.first.contains("1080p video"))

        val summary = HonestMotivationFormatter.build(
            retentionStats = RetentionStats(
                lifetimeBytesReclaimed = 2L * 1024L * 1024L * 1024L,
                currentWeeklyStreak = 4,
                longestWeeklyStreak = 6,
                totalSessionsCompleted = 12
            ),
            totalHistoryBytesFreed = 5L * 1024L * 1024L * 1024L
        )
        assertEquals(5L * 1024L * 1024L * 1024L, summary.totalBytesFreed)
        assertEquals(4, summary.currentWeeklyStreak)
        assertEquals(6, summary.longestWeeklyStreak)
        assertEquals(HonestMotivationFormatter.TAGLINE_EN, summary.taglineEn)
        assertTrue(summary.equivalentEn.contains("1080p video"))
    }

    @Test
    fun cleanerRoutes_demystifyOtherIsStrictlyInternalOnly() {
        assertEquals(6, CleanerRoutes.ALLOWED_EXTERNAL_SHORTCUT_ROUTES.size)
        assertFalse(CleanerRoutes.DEMYSTIFY_OTHER in CleanerRoutes.ALLOWED_EXTERNAL_SHORTCUT_ROUTES)
        assertNull(CleanerRoutes.resolveAllowedExternalRoute(CleanerRoutes.DEMYSTIFY_OTHER))
    }

    @Test
    fun avifIsoBmffBuilder_marksIspeEssential0x81_andInjectsOutOfBandSequenceHeaderObu() {
        // OBU_SEQUENCE_HEADER (type=1, has_size=1 -> 0x0A), size=3, payload=0x11, 0x22, 0x33
        val seqHeaderObu = byteArrayOf(0x0A, 0x03, 0x11, 0x22, 0x33)
        // OBU_FRAME (type=6, has_size=1 -> 0x32), size=4, payload=0xAA, 0xBB, 0xCC, 0xDD
        val frameOnlyObu = byteArrayOf(0x32, 0x04, 0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(), 0xDD.toByte())

        assertFalse(AvifIsoBmffBuilder.hasSequenceHeaderObu(frameOnlyObu))

        // Case 1: Sequence header emitted inside av1C (0x81 + 3 bytes + configOBUs)
        val av1cWithSeq = byteArrayOf(0x81.toByte(), 0x08, 0x0C, 0x00) + seqHeaderObu
        val mergedFromAv1c = AvifIsoBmffBuilder.ensureInBandSequenceHeader(frameOnlyObu, av1ConfigRecord = av1cWithSeq)
        assertTrue(AvifIsoBmffBuilder.hasSequenceHeaderObu(mergedFromAv1c))
        assertEquals(seqHeaderObu.size + frameOnlyObu.size, mergedFromAv1c.size)

        // Idempotency: already in-band frame must NOT be double-prepended
        val idempotent = AvifIsoBmffBuilder.ensureInBandSequenceHeader(mergedFromAv1c, av1ConfigRecord = av1cWithSeq)
        assertEquals(mergedFromAv1c.size, idempotent.size)

        // Case 2: Raw OBU stream emitted via BUFFER_FLAG_CODEC_CONFIG without av1C 4-byte header
        val avifBytes = AvifIsoBmffBuilder.buildAvifContainer(
            width = 128,
            height = 96,
            av1FrameBytes = frameOnlyObu,
            av1ConfigRecord = null,
            codecConfigObus = seqHeaderObu
        )
        assertEquals("AVIF", MagicBytesDetector.detectFromBytes(avifBytes))

        // Verify ipma property associations: 0x81 (ispe essential), 0x02 (pixi), 0x83 (av1C essential)
        val ipmaIdx = indexOfAscii(avifBytes, "ipma")
        assertTrue("Expected ipma box in AVIF container", ipmaIdx > 0)
        // ipma payload after 'ipma'(4) + version/flags(4) + entry_count(4) + item_ID(2) + assoc_count(1) = +15
        val assocStart = ipmaIdx + 15
        assertEquals(0x81, avifBytes[assocStart].toInt() and 0xFF)
        assertEquals(0x02, avifBytes[assocStart + 1].toInt() and 0xFF)
        assertEquals(0x83, avifBytes[assocStart + 2].toInt() and 0xFF)

        // Verify av1C box begins with 0x81 marker/version and carries the seqHeaderObu
        val av1cIdx = indexOfAscii(avifBytes, "av1C")
        assertTrue("Expected av1C box in AVIF container", av1cIdx > 0)
        assertEquals(0x81, avifBytes[av1cIdx + 4].toInt() and 0xFF)

        // Verify mdat payload starts with the injected seqHeaderObu followed by frameOnlyObu
        val mdatIdx = indexOfAscii(avifBytes, "mdat")
        assertTrue("Expected mdat box in AVIF container", mdatIdx > 0)
        val mdatPayload = avifBytes.copyOfRange(mdatIdx + 4, avifBytes.size)
        assertTrue(AvifIsoBmffBuilder.hasSequenceHeaderObu(mdatPayload))
        assertEquals(seqHeaderObu.size + frameOnlyObu.size, mdatPayload.size)
    }

    @Test
    fun duplicateWatchEvaluator_countsOnlyActualPhotoExtrasInMixedGroups() {
        val hash = "e".repeat(64)
        val originalPhoto = testFile("orig_img", "pic.jpg", "/DCIM/pic.jpg", 4_000_000L, category = FileCategory.IMAGES, sha256 = hash)
        val extraDocCopy = testFile("dup_doc", "pic.bin", "/Download/pic.bin", 4_000_000L, category = FileCategory.OTHER, sha256 = hash)
        val extraPhotoCopy = testFile("dup_img", "pic_copy.jpg", "/Download/pic_copy.jpg", 4_000_000L, category = FileCategory.IMAGES, sha256 = hash)

        val mixedGroup = DuplicateGroup(
            hash = hash,
            files = listOf(originalPhoto, extraDocCopy, extraPhotoCopy),
            reliableOriginalId = originalPhoto.id
        )
        val baseline = DuplicateWatchBaseline(baselineHashes = emptySet(), baselineCapturedAtMs = 1_750_000_000_000L)
        val alert = DuplicateWatchEvaluator.evaluate(listOf(mixedGroup), baseline)

        // 2 total extras (1 OTHER + 1 IMAGES) -> photoCount must be 1, NOT 2
        assertEquals(2, alert.newDuplicateFilesCount)
        assertEquals(1, alert.photoCount)
        val msg = DuplicateWatchEvaluator.formatAlertMessage(alert, "8.0 MB", hindi = false)
        assertTrue("Mixed group should say 'new duplicate files', got: $msg", msg.contains("new duplicate files"))
    }

    @Test
    fun otherFileExplainer_inspectWithCacheReusesUnchangedAndInvalidatesModifiedOrRemoved() {
        val f1 = testFile("other_1", "a.dat", "/storage/emulated/0/Download/a.dat", 10_000L)
        val f2 = testFile("other_2", "b.bin", "/storage/emulated/0/Download/b.bin", 20_000L)
        val cache = HashMap<String, String>()
        var diskReadCount = 0
        val resolver: (ScannedFile) -> String? = { file ->
            diskReadCount++
            if (file.id == "other_1") "SQLITE" else null
        }

        // First run reads both files (including negative null result cached via sentinel)
        val first = OtherFileExplainer.inspectWithCache(listOf(f1, f2), cache, magicTypeResolver = resolver)
        assertEquals(2, diskReadCount)
        assertEquals(2, first.removableItems.size)
        assertEquals(2, cache.size)

        // Second run with identical files performs ZERO disk reads
        val second = OtherFileExplainer.inspectWithCache(listOf(f1, f2), cache, magicTypeResolver = resolver)
        assertEquals(2, diskReadCount)
        assertEquals("SQLite Database", second.removableItems.first { it.file.id == "other_1" }.formatBadge)

        // Removing f2 and modifying f1's size invalidates f1 and prunes f2 -> exactly 1 disk read
        val f1Modified = f1.copy(sizeBytes = 12_500L)
        OtherFileExplainer.inspectWithCache(listOf(f1Modified), cache, magicTypeResolver = resolver)
        assertEquals(3, diskReadCount)
        assertEquals(1, cache.size)
    }

    private fun indexOfAscii(haystack: ByteArray, needle: String): Int {
        val pattern = needle.toByteArray(Charsets.ISO_8859_1)
        outer@ for (i in 0..(haystack.size - pattern.size)) {
            for (j in pattern.indices) {
                if (haystack[i + j] != pattern[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
