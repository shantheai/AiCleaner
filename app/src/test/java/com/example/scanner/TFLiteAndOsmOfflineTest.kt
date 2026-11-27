package com.example.scanner

import com.example.domain.model.FileCategory
import com.example.domain.model.FileSource
import com.example.domain.model.RiskLevel
import com.example.domain.model.ScannedFile
import com.example.ui.tools.formatLatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TFLiteAndOsmOfflineTest {

    @Test
    fun tfliteQuantizedDecoder_skipsBackgroundAndMapsSmartCategory() {
        val labels = listOf("background", "golden retriever", "web site", "espresso")
        val rawOutput = byteArrayOf(
            240.toByte(), // background (should be skipped)
            210.toByte(), // golden retriever (~82%)
            40.toByte(),
            12.toByte()
        )

        val result = TFLitePhotoClassifier.decodeQuantizedTopPrediction(rawOutput, labels)
        assertNotNull(result)
        assertEquals("Golden Retriever", result!!.rawLabel)
        assertEquals("Pet / Animal", result.smartCategory)
        assertTrue(result.confidencePercent in 80..85)
        assertTrue(result.usedTFLiteModel)
    }

    @Test
    fun tfliteLabelCategoryMapping_classifiesCommonPhonePhotoTypes() {
        assertEquals("Document / Text", TFLitePhotoClassifier.mapLabelToSmartCategory("Envelope"))
        assertEquals("Screen / Device", TFLitePhotoClassifier.mapLabelToSmartCategory("Laptop Computer"))
        assertEquals("Food & Drink", TFLitePhotoClassifier.mapLabelToSmartCategory("Pizza"))
        assertEquals("Vehicle", TFLitePhotoClassifier.mapLabelToSmartCategory("Sports Car"))
        assertEquals("Nature / Travel", TFLitePhotoClassifier.mapLabelToSmartCategory("Seashore"))
        assertEquals("Portrait / Apparel", TFLitePhotoClassifier.mapLabelToSmartCategory("Sunglasses"))
        assertEquals("Object / Scene", TFLitePhotoClassifier.mapLabelToSmartCategory("Acoustic Guitar"))
    }

    @Test
    fun tfliteFallbackHeuristic_handlesScreenshotsAndReceiptsGracefully() {
        val screenshot = ScannedFile(
            id = "s1",
            name = "Screenshot_2026.png",
            uriString = "file:///tmp/Screenshot_2026.png",
            sizeBytes = 420_000L,
            lastModifiedMs = 1_700_000_000_000L,
            mimeType = "image/png",
            extension = "png",
            category = FileCategory.IMAGES,
            riskLevel = RiskLevel.REVIEW_FIRST,
            reason = "Screenshot",
            confidencePercent = 80,
            source = FileSource.EXTERNAL_STORAGE,
            folderLabel = "Pictures/Screenshots",
            canDeleteDirectly = true,
            isScreenshot = true
        )

        val fallback = TFLitePhotoClassifier.fallbackHeuristic(screenshot)
        assertEquals("Screen / Device", fallback.smartCategory)
        assertEquals(false, fallback.usedTFLiteModel)
        assertTrue(fallback.confidencePercent >= 60)
    }

    @Test
    fun offlineMapCoordinateFormatter_formatsHemispheresAccurately() {
        assertEquals("37.7749°N, 122.4194°W", formatLatLng(37.7749, -122.4194))
        assertEquals("33.8688°S, 151.2093°E", formatLatLng(-33.8688, 151.2093))
    }
}
