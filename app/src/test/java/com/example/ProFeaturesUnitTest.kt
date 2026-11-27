package com.example

import com.example.data.database.WhitelistEntity
import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.InstalledAppInfo
import com.example.domain.model.MessengerApp
import com.example.domain.model.MessengerMediaKind
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.domain.model.SensitiveDocKind
import com.example.scanner.ContactsVcfCleaner
import com.example.scanner.DocumentIntelligenceAnalyzer
import com.example.scanner.ExifPrivacyScrubber
import com.example.scanner.MessengerDetector
import com.example.scanner.SecureShredderEngine
import com.example.scanner.StorageScannerEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File

class ProFeaturesUnitTest {

    @Test
    fun messengerDetector_classifiesWhatsAppBusinessAndTelegramAccurately() {
        val waSent = MessengerDetector.detect(
            absolutePath = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent/VID-20260101.mp4",
            folderLabel = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/Sent",
            fileName = "VID-20260101.mp4",
            category = FileCategory.VIDEOS
        )
        assertNotNull(waSent)
        assertEquals(MessengerApp.WHATSAPP, waSent!!.app)
        assertEquals(MessengerMediaKind.SENT_MEDIA, waSent.kind)

        val waBizVoice = MessengerDetector.detect(
            absolutePath = "/storage/emulated/0/Android/media/com.whatsapp.w4b/WhatsApp Business/Media/WhatsApp Voice Notes/PTT-01.opus",
            folderLabel = "WhatsApp Business/Media/WhatsApp Voice Notes",
            fileName = "PTT-01.opus",
            category = FileCategory.AUDIO
        )
        assertNotNull(waBizVoice)
        assertEquals(MessengerApp.WHATSAPP_BUSINESS, waBizVoice!!.app)
        assertEquals(MessengerMediaKind.VOICE_NOTES, waBizVoice.kind)

        val tgDoc = MessengerDetector.detect(
            absolutePath = "/storage/emulated/0/Telegram/Telegram Documents/report.pdf",
            folderLabel = "Telegram/Telegram Documents",
            fileName = "report.pdf",
            category = FileCategory.DOCUMENTS
        )
        assertNotNull(tgDoc)
        assertEquals(MessengerApp.TELEGRAM, tgDoc!!.app)
        assertEquals(MessengerMediaKind.DOCUMENTS, tgDoc.kind)

        val cameraPhoto = MessengerDetector.detect(
            absolutePath = "/storage/emulated/0/DCIM/Camera/IMG_001.jpg",
            folderLabel = "DCIM/Camera",
            fileName = "IMG_001.jpg",
            category = FileCategory.IMAGES
        )
        assertNull(cameraPhoto)
    }

    @Test
    fun whitelistRules_protectMatchingFoldersExtensionsAndFilenames() {
        val rules = listOf(
            WhitelistEntity(id = 1, ruleType = "FOLDER", pattern = "WorkDocs", label = "WorkDocs", createdAtMs = 0L),
            WhitelistEntity(id = 2, ruleType = "EXTENSION", pattern = "pdf", label = "PDFs", createdAtMs = 0L),
            WhitelistEntity(id = 3, ruleType = "FILE", pattern = "passport", label = "Passport", createdAtMs = 0L)
        )

        val fileInWork = ScannedFile(
            id = "a", name = "notes.tmp", uriString = "file:///a", absolutePath = "/storage/0/WorkDocs/notes.tmp",
            sizeBytes = 100L, lastModifiedMs = 0L, mimeType = "text/plain", extension = "tmp",
            category = FileCategory.JUNK, riskLevel = RiskLevel.SAFE_TO_CLEAN, reason = "", confidencePercent = 90,
            source = FileSource.EXTERNAL_STORAGE, folderLabel = "WorkDocs", canDeleteDirectly = true
        )
        val filePdf = fileInWork.copy(
            id = "b", name = "bill.pdf", absolutePath = "/storage/0/Downloads/bill.pdf",
            extension = "pdf", folderLabel = "Downloads"
        )
        val filePassport = fileInWork.copy(
            id = "c", name = "my_passport_scan.jpg", absolutePath = "/storage/0/Downloads/my_passport_scan.jpg",
            extension = "jpg", folderLabel = "Downloads"
        )
        val fileJunk = fileInWork.copy(
            id = "d", name = "cache_99.tmp", absolutePath = "/storage/0/Downloads/cache_99.tmp",
            extension = "tmp", folderLabel = "Downloads"
        )

        assertTrue(StorageScannerEngine.matchesWhitelist(fileInWork, rules))
        assertTrue(StorageScannerEngine.matchesWhitelist(filePdf, rules))
        assertTrue(StorageScannerEngine.matchesWhitelist(filePassport, rules))
        assertFalse(StorageScannerEngine.matchesWhitelist(fileJunk, rules))
    }

    @Test
    fun installedAppInfo_detectsDormantUserAppsOnly() {
        val now = 1_750_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L

        val dormantUserApp = InstalledAppInfo(
            packageName = "com.old.game", appName = "Old Game", versionName = "1.0",
            apkSizeBytes = 100_000_000L, isSystemApp = false, lastUpdatedMs = now - 60 * dayMs,
            lastUsedMs = now - 45 * dayMs
        )
        val activeUserApp = dormantUserApp.copy(packageName = "com.active.app", lastUsedMs = now - 2 * dayMs)
        val dormantSystemApp = dormantUserApp.copy(packageName = "com.android.sys", isSystemApp = true)

        assertTrue(dormantUserApp.isDormant(daysThreshold = 30, nowMs = now))
        assertFalse(activeUserApp.isDormant(daysThreshold = 30, nowMs = now))
        assertFalse(dormantSystemApp.isDormant(daysThreshold = 30, nowMs = now))
    }

    @Test
    fun documentIntelligenceAnalyzer_classifiesIdsFinancialOtpAndReceipts() {
        val base = ScannedFile(
            id = "1", name = "aadhaar_front.jpg", uriString = "file:///1",
            absolutePath = "/storage/0/Documents/aadhaar_front.jpg", sizeBytes = 400_000L,
            lastModifiedMs = 0L, mimeType = "image/jpeg", extension = "jpg",
            category = FileCategory.IMAGES, riskLevel = RiskLevel.SAFE_TO_CLEAN,
            reason = "", confidencePercent = 80, source = FileSource.EXTERNAL_STORAGE,
            folderLabel = "Documents", canDeleteDirectly = true
        )
        val files = listOf(
            base,
            base.copy(id = "2", name = "hdfc_bank_statement_2026.pdf", category = FileCategory.DOCUMENTS, extension = "pdf"),
            base.copy(id = "3", name = "Screenshot_otp_login.png", category = FileCategory.IMAGES, isScreenshot = true),
            base.copy(id = "4", name = "amazon_invoice_8842.pdf", category = FileCategory.DOWNLOADS, extension = "pdf")
        )

        val candidates = DocumentIntelligenceAnalyzer.analyze(files)
        assertEquals(4, candidates.size)

        val byId = candidates.associateBy { it.file.id }
        assertEquals(SensitiveDocKind.ID_CARD, byId["1"]?.kind)
        assertTrue(byId["1"]!!.recommendedProtect)

        assertEquals(SensitiveDocKind.FINANCIAL, byId["2"]?.kind)
        assertTrue(byId["2"]!!.recommendedProtect)

        assertEquals(SensitiveDocKind.OTP_SCREENSHOT, byId["3"]?.kind)
        assertFalse(byId["3"]!!.recommendedProtect)

        assertEquals(SensitiveDocKind.RECEIPT_TICKET, byId["4"]?.kind)
        assertFalse(byId["4"]!!.recommendedProtect)
    }

    @Test
    fun contactsVcfCleaner_removesDuplicatePhonesDuplicateNamesAndEmptyCards() {
        val rawVcf = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Aarav Sharma
            TEL;TYPE=CELL:+91 98765-43210
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            FN:Aarav Duplicate
            TEL;TYPE=CELL:9876543210
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            FN:Priya Email
            EMAIL:priya@example.com
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            FN:priya email
            EMAIL:priya2@example.com
            END:VCARD
            BEGIN:VCARD
            VERSION:3.0
            FN:Empty Contact
            END:VCARD
        """.trimIndent()

        val result = ContactsVcfCleaner.analyzeAndDeduplicate(rawVcf, "test.vcf")
        assertEquals(5, result.totalContacts)
        assertEquals(1, result.duplicateNumberCount)
        assertEquals(1, result.duplicateNameCount)
        assertEquals(1, result.emptyContactCount)
        assertEquals(2, result.uniqueMergedCount)
        assertTrue(result.cleanedVcfContent.contains("Aarav Sharma"))
        assertTrue(result.cleanedVcfContent.contains("Priya Email"))
        assertFalse(result.cleanedVcfContent.contains("Empty Contact"))
    }

    @Test
    fun exifPrivacyScrubber_detectsAndLosslesslyStripsApp1ExifGpsSegment() {
        val exifPayload = "Exif\u0000\u0000Samsung GPSLat=28.6139".toByteArray(Charsets.ISO_8859_1)
        val segLen = exifPayload.size + 2
        val sosAndPixels = byteArrayOf(
            0xFF.toByte(), 0xDA.toByte(), 0x00, 0x04, 0x11, 0x22, 0x33, 0x44,
            0xFF.toByte(), 0xD9.toByte()
        )

        val syntheticJpeg = ByteArrayOutputStream().apply {
            write(0xFF); write(0xD8) // SOI
            write(0xFF); write(0xE1) // APP1 EXIF marker
            write((segLen shr 8) and 0xFF); write(segLen and 0xFF)
            write(exifPayload)
            write(sosAndPixels)
        }.toByteArray()

        val before = ExifPrivacyScrubber.inspectJpegBytes(syntheticJpeg)
        assertTrue(before.hasExif)
        assertTrue(before.hasGps)
        assertTrue(before.hasCameraTag)
        assertTrue(before.exifBytesEstimate > 0)

        val scrubbed = ExifPrivacyScrubber.stripJpegMetadataBytes(syntheticJpeg)
        val after = ExifPrivacyScrubber.inspectJpegBytes(scrubbed)
        assertFalse(after.hasExif)
        assertFalse(after.hasGps)

        val expectedClean = byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + sosAndPixels
        assertArrayEquals(expectedClean, scrubbed)
    }

    @Test
    fun secureShredderEngine_overwritesAndDeletesTempFile() = runBlocking {
        val tempFile = File.createTempFile("ai_cleaner_shred_test_", ".dat")
        val content = "TOP_SECRET_FINANCIAL_DATA_1234567890".toByteArray()
        tempFile.writeBytes(content)
        assertTrue(tempFile.exists())

        val (deleted, bytesShredded) = SecureShredderEngine.shredFile(tempFile.absolutePath)
        assertTrue(deleted)
        assertEquals(content.size.toLong(), bytesShredded)
        assertFalse(tempFile.exists())
    }
}

