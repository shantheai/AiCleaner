package com.example.scanner

import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import com.example.domain.model.BestPhotoRanking
import com.example.domain.model.ScannedFile
import java.io.File

/**
 * Screen 3 — Smart Duplicate Finder ("Keep the Best") Local Ranking Algorithm.
 *
 * Compares duplicate or visually similar photos 100% locally using:
 * 1. Image resolution (width * height via BitmapFactory.Options inJustDecodeBounds = true)
 * 2. Sharpness score (Laplacian variance if computed during scan)
 * 3. EXIF camera metadata completeness (original camera capture vs stripped messenger re-send)
 * 4. File size & non-WhatsApp/non-screenshot path preference
 *
 * Automatically selects the highest-scoring photo as "Original (Keep)" and marks lower-res/blurry
 * copies as pre-selected candidates for deletion.
 */
object BestPhotoRanker {

    fun rankPhotos(files: List<ScannedFile>): BestPhotoRanking {
        if (files.isEmpty()) {
            return BestPhotoRanking(bestFileId = null)
        }
        val scores = HashMap<String, Int>()
        val resolutions = HashMap<String, String>()

        for (file in files) {
            var score = 0
            var resLabel = ""

            val path = file.absolutePath
            if (path != null && File(path).exists()) {
                val (w, h) = readDimensionsSafe(path)
                if (w > 0 && h > 0) {
                    resLabel = "${w}×${h}"
                    val megapixels = (w.toLong() * h.toLong()) / 1_000_000.0
                    score += (megapixels * 15.0).toInt().coerceAtMost(250)
                }
                if (hasOriginalCameraExif(path)) {
                    score += 45
                }
            }

            // Sharpness bonus (higher Laplacian variance = sharper focus)
            val sharp = file.sharpnessScore
            if (sharp != null && sharp > 0.0) {
                score += (sharp / 4.0).toInt().coerceAtMost(120)
            }
            if (file.isBlurryCandidate) score -= 70
            if (file.isDarkOrOverexposed) score -= 35

            // File size tie-breaker (uncompressed original tends to be larger)
            score += (file.sizeBytes / (100L * 1024L)).toInt().coerceAtMost(60)

            // Prefer DCIM/Camera over forwarded/WhatsApp copies
            val lowerPath = (file.absolutePath ?: file.folderLabel).lowercase()
            if (lowerPath.contains("dcim/camera")) score += 35
            if (lowerPath.contains("whatsapp") || lowerPath.contains("sent") || lowerPath.contains("telegram")) {
                score -= 25
            }

            scores[file.id] = score
            if (resLabel.isNotBlank()) resolutions[file.id] = resLabel
        }

        val best = files.maxByOrNull { scores[it.id] ?: 0 }
        val summary = if (best != null) {
            val res = resolutions[best.id]
            val parts = buildList {
                if (!res.isNullOrBlank()) add(res)
                if (best.sharpnessScore != null && !best.isBlurryCandidate) add("Sharp focus")
                add("Best metadata & quality")
            }
            parts.joinToString(" • ")
        } else {
            "Compared by resolution, EXIF & sharpness"
        }

        return BestPhotoRanking(
            bestFileId = best?.id,
            scoresByFileId = scores,
            resolutionsByFileId = resolutions,
            reasonSummary = summary
        )
    }

    /**
     * Pure-JVM testable scoring helper for unit tests.
     */
    fun scorePhotoMetrics(
        width: Int,
        height: Int,
        sharpnessScore: Double?,
        hasCameraExif: Boolean,
        isBlurry: Boolean,
        sizeBytes: Long,
        isCameraFolder: Boolean
    ): Int {
        var score = 0
        if (width > 0 && height > 0) {
            val mp = (width.toLong() * height.toLong()) / 1_000_000.0
            score += (mp * 15.0).toInt().coerceAtMost(250)
        }
        if (hasCameraExif) score += 45
        if (sharpnessScore != null && sharpnessScore > 0.0) {
            score += (sharpnessScore / 4.0).toInt().coerceAtMost(120)
        }
        if (isBlurry) score -= 70
        score += (sizeBytes / (100L * 1024L)).toInt().coerceAtMost(60)
        if (isCameraFolder) score += 35
        return score
    }

    private fun readDimensionsSafe(path: String): Pair<Int, Int> {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            opts.outWidth to opts.outHeight
        } catch (_: Exception) {
            0 to 0
        }
    }

    private fun hasOriginalCameraExif(path: String): Boolean {
        return try {
            val exif = ExifInterface(path)
            val make = exif.getAttribute(ExifInterface.TAG_MAKE)
            val model = exif.getAttribute(ExifInterface.TAG_MODEL)
            !make.isNullOrBlank() || !model.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }
}
