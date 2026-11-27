package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.SimilarMediaGroup
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * High-Accuracy On-Device Media Intelligence Engine:
 * 1. Dual Perceptual Hash Ensemble: 64-bit 2D DCT Perceptual Hash (pHash, invariant to brightness,
 *    re-encoding & mild crop) + 64-bit Difference Hash (dHash) for ultra-accurate burst clustering.
 * 2. Center-Weighted Laplacian Variance + Sobel Gradient Magnitude (128x128): prevents shallow
 *    depth-of-field portraits (sharp center subject, bokeh background) from being falsely flagged blurry.
 * 3. 256-Bin Luminance Histogram Exposure Analysis: detects clipped shadows (< 18), blown highlights
 *    (> 242), and collapsed 5th-95th percentile dynamic range instead of naive mean-only checks.
 * 4. Corrupted / unreadable image header verification.
 * Never auto-deletes personal media; surfaces recommendations for manual review only.
 */
class MediaQualityAnalyzer(private val context: Context) {

    data class MediaAnalysisResult(
        val similarGroups: List<SimilarMediaGroup>,
        val blurryFileIds: Map<String, Double>,
        val darkOrOverexposedIds: Set<String> = emptySet(),
        val corruptedFileIds: Set<String> = emptySet()
    )

    data class ExposureHistogramReport(
        val meanLuminance: Double,
        val clippedDarkRatio: Double,
        val clippedBrightRatio: Double,
        val dynamicRangeSpan: Int,
        val isDarkOrOverexposed: Boolean
    )

    private data class DualHashEntry(
        val file: ScannedFile,
        val dHash: Long,
        val pHash: Long
    )

    suspend fun analyzeImages(
        files: List<ScannedFile>,
        maxImagesToAnalyze: Int = 180
    ): MediaAnalysisResult {
        val images = files
            .filter { it.category == FileCategory.IMAGES && it.sizeBytes > 0L }
            .take(maxImagesToAnalyze)

        val hashes = mutableListOf<DualHashEntry>()
        val sharpnessMap = mutableMapOf<String, Double>()
        val exposureMap = mutableMapOf<String, ExposureHistogramReport>()
        val blurryMap = mutableMapOf<String, Double>()
        val darkOrOverexposed = HashSet<String>()
        val corruptedIds = HashSet<String>()

        for (file in images) {
            currentCoroutineContext().ensureActive()
            val decodeOutcome = decodeSmallThumbnailWithCorruptCheck(file)
            if (decodeOutcome.isCorrupted) {
                corruptedIds.add(file.id)
                continue
            }
            val bitmap = decodeOutcome.bitmap ?: continue
            try {
                val dHash = computeDHash(bitmap)
                val pHash = computePHash(bitmap)
                hashes.add(DualHashEntry(file, dHash, pHash))

                val sharpness = estimateDualSharpness(bitmap)
                sharpnessMap[file.id] = sharpness
                if (sharpness < BLUR_COMBINED_THRESHOLD) {
                    blurryMap[file.id] = sharpness
                }

                val exposure = estimateExposureHistogram(bitmap)
                exposureMap[file.id] = exposure
                if (exposure.isDarkOrOverexposed) {
                    darkOrOverexposed.add(file.id)
                }
            } finally {
                bitmap.recycle()
            }
        }

        // Cluster visually similar photos using Dual Perceptual Hash Ensemble (excluding exact SHA-256 duplicates)
        val visited = HashSet<String>()
        val groups = mutableListOf<SimilarMediaGroup>()
        for (i in hashes.indices) {
            val entryA = hashes[i]
            if (entryA.file.id in visited) continue
            val cluster = mutableListOf(entryA.file)
            for (j in (i + 1) until hashes.size) {
                val entryB = hashes[j]
                if (entryB.file.id in visited) continue
                val sameSha = entryA.file.sha256 != null && entryA.file.sha256 == entryB.file.sha256
                if (!sameSha) {
                    val dDist = hammingDistance(entryA.dHash, entryB.dHash)
                    val pDist = hammingDistance(entryA.pHash, entryB.pHash)
                    val isSimilar = (pDist <= PHASH_STRICT_THRESHOLD && dDist <= DHASH_RELAXED_THRESHOLD) ||
                        (dDist <= DHASH_STRICT_THRESHOLD && pDist <= PHASH_RELAXED_THRESHOLD)
                    if (isSimilar) {
                        cluster.add(entryB.file)
                    }
                }
            }
            if (cluster.size > 1) {
                cluster.forEach { visited.add(it.id) }
                val bestPick = cluster.maxByOrNull { candidate ->
                    val sharp = sharpnessMap[candidate.id] ?: 80.0
                    val exp = exposureMap[candidate.id]
                    val exposurePenalty = if (exp != null) {
                        abs(exp.meanLuminance - 128.0) * 0.4 +
                            (exp.clippedDarkRatio + exp.clippedBrightRatio) * 65.0
                    } else {
                        0.0
                    }
                    val dynamicBonus = (exp?.dynamicRangeSpan ?: 120) * 0.2
                    val sizeBonus = (candidate.sizeBytes.coerceAtMost(12_000_000L) / 1_000_000.0) * 6.0
                    sharp + dynamicBonus - exposurePenalty + sizeBonus
                }
                val ordered = cluster.sortedWith(
                    compareByDescending<ScannedFile> { it.id == bestPick?.id }
                        .thenByDescending { sharpnessMap[it.id] ?: 0.0 }
                )
                groups.add(
                    SimilarMediaGroup(
                        groupId = "sim_${entryA.file.id.hashCode()}",
                        files = ordered,
                        bestPickFileId = bestPick?.id,
                        reason = "Dual pHash+dHash burst match — sharpest & best-exposed frame marked as AI Best Shot"
                    )
                )
            }
        }

        return MediaAnalysisResult(
            similarGroups = groups,
            blurryFileIds = blurryMap,
            darkOrOverexposedIds = darkOrOverexposed,
            corruptedFileIds = corruptedIds
        )
    }

    private data class DecodeOutcome(val bitmap: Bitmap?, val isCorrupted: Boolean)

    private fun decodeSmallThumbnailWithCorruptCheck(file: ScannedFile): DecodeOutcome {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val stream = openStream(file) ?: return DecodeOutcome(null, false)
            stream.use { BitmapFactory.decodeStream(it, null, opts) }
            if (opts.outWidth <= 0 || opts.outHeight <= 0) {
                val ext = file.extension.lowercase()
                val isStandardRaster = ext in setOf("jpg", "jpeg", "png", "webp", "bmp")
                return DecodeOutcome(null, isStandardRaster && file.sizeBytes > 0L)
            }
            val sample = (maxOf(opts.outWidth, opts.outHeight) / 160).coerceAtLeast(1)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = openStream(file)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            DecodeOutcome(bmp, bmp == null)
        } catch (_: Exception) {
            DecodeOutcome(null, false)
        }
    }

    private fun openStream(file: ScannedFile) = if (file.absolutePath != null) {
        File(file.absolutePath).takeIf { it.exists() }?.inputStream()
    } else {
        context.contentResolver.openInputStream(file.uri)
    }

    companion object {
        const val SIMILAR_HAMMING_THRESHOLD = 10
        const val PHASH_STRICT_THRESHOLD = 8
        const val DHASH_STRICT_THRESHOLD = 8
        const val PHASH_RELAXED_THRESHOLD = 12
        const val DHASH_RELAXED_THRESHOLD = 14
        const val BLUR_VARIANCE_THRESHOLD = 65.0
        const val BLUR_COMBINED_THRESHOLD = 72.0
        const val DARK_LUMINANCE_THRESHOLD = 24.0
        const val OVEREXPOSED_LUMINANCE_THRESHOLD = 236.0

        private const val DCT_N = 32
        private const val DCT_LOW = 8

        // Precomputed 32x32 1D DCT cosine basis matrix for fast zero-allocation pHash
        private val DCT_COS: Array<DoubleArray> = Array(DCT_LOW) { u ->
            DoubleArray(DCT_N) { x ->
                cos(((2.0 * x + 1.0) * u * PI) / (2.0 * DCT_N))
            }
        }
        private val DCT_ALPHA: DoubleArray = DoubleArray(DCT_LOW) { u ->
            if (u == 0) sqrt(1.0 / DCT_N) else sqrt(2.0 / DCT_N)
        }

        fun computeDHash(source: Bitmap): Long {
            val scaled = Bitmap.createScaledBitmap(source, 9, 8, true)
            var hash = 0L
            var bit = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val left = luminance(scaled.getPixel(x, y))
                    val right = luminance(scaled.getPixel(x + 1, y))
                    if (left > right) {
                        hash = hash or (1L shl bit)
                    }
                    bit++
                }
            }
            if (scaled !== source) scaled.recycle()
            return hash
        }

        /** Computes 64-bit 2D DCT Perceptual Hash (pHash) on a 32x32 grayscale reduction. */
        fun computePHash(source: Bitmap): Long {
            val scaled = Bitmap.createScaledBitmap(source, DCT_N, DCT_N, true)
            val luma = DoubleArray(DCT_N * DCT_N)
            for (y in 0 until DCT_N) {
                for (x in 0 until DCT_N) {
                    luma[y * DCT_N + x] = luminance(scaled.getPixel(x, y)).toDouble()
                }
            }
            if (scaled !== source) scaled.recycle()
            return computeDctPHashFromLuma(luma)
        }

        /**
         * Pure-JVM 64-bit 2D DCT Perceptual Hash from a 32x32 (length 1024) luminance array.
         * Separable row-then-column 8x8 low-frequency DCT; compares coefficients against median
         * (excluding DC coefficient [0,0]) for strong brightness/contrast shift invariance.
         */
        fun computeDctPHashFromLuma(luma32x32: DoubleArray): Long {
            require(luma32x32.size == DCT_N * DCT_N) { "Expected 32x32 luminance array" }
            // Step 1: 1D DCT along rows for first 8 frequency columns
            val temp = DoubleArray(DCT_N * DCT_LOW)
            for (y in 0 until DCT_N) {
                val rowOff = y * DCT_N
                for (u in 0 until DCT_LOW) {
                    var sum = 0.0
                    val cosRow = DCT_COS[u]
                    for (x in 0 until DCT_N) {
                        sum += luma32x32[rowOff + x] * cosRow[x]
                    }
                    temp[y * DCT_LOW + u] = DCT_ALPHA[u] * sum
                }
            }
            // Step 2: 1D DCT along columns for first 8 frequency rows -> 8x8 low-frequency block
            val coeffs = DoubleArray(DCT_LOW * DCT_LOW)
            for (v in 0 until DCT_LOW) {
                val cosCol = DCT_COS[v]
                for (u in 0 until DCT_LOW) {
                    var sum = 0.0
                    for (y in 0 until DCT_N) {
                        sum += temp[y * DCT_LOW + u] * cosCol[y]
                    }
                    coeffs[v * DCT_LOW + u] = DCT_ALPHA[v] * sum
                }
            }
            // Step 3: Median of the 63 AC coefficients (skip DC at index 0) with 1e-6 epsilon stability
            val acOnly = coeffs.copyOfRange(1, coeffs.size).sortedArray()
            val median = acOnly[acOnly.size / 2]

            var hash = 0L
            for (i in 1 until 64) {
                if (coeffs[i] > median + 1e-6) {
                    hash = hash or (1L shl i)
                }
            }
            return hash
        }

        fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

        /**
         * Center-weighted Laplacian Variance + Sobel Gradient Magnitude sharpness score (128x128).
         */
        fun estimateDualSharpness(source: Bitmap): Double {
            val w = 128
            val h = 128
            val scaled = Bitmap.createScaledBitmap(source, w, h, true)
            val gray = DoubleArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    gray[y * w + x] = luminance(scaled.getPixel(x, y)).toDouble()
                }
            }
            if (scaled !== source) scaled.recycle()
            return computeDualSharpnessFromLuma(gray, w, h)
        }

        /**
         * Pure-JVM dual sharpness estimator (Center-Weighted Laplacian Variance + Sobel Gradient).
         * Pixels in the inner 50% subject zone receive 2.2x weight to protect bokeh portraits.
         */
        fun computeDualSharpnessFromLuma(gray: DoubleArray, w: Int, h: Int): Double {
            if (w < 3 || h < 3 || gray.size < w * h) return 100.0
            val xMinCenter = w / 4
            val xMaxCenter = (w * 3) / 4
            val yMinCenter = h / 4
            val yMaxCenter = (h * 3) / 4

            var weightSum = 0.0
            var lapSum = 0.0
            var lapSqSum = 0.0
            var sobelWeightedSum = 0.0

            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val weight = if (x in xMinCenter..xMaxCenter && y in yMinCenter..yMaxCenter) 2.2 else 1.0
                    val c = gray[y * w + x]
                    val top = gray[(y - 1) * w + x]
                    val bot = gray[(y + 1) * w + x]
                    val left = gray[y * w + (x - 1)]
                    val right = gray[y * w + (x + 1)]

                    val lap = -4.0 * c + top + bot + left + right
                    lapSum += lap * weight
                    lapSqSum += lap * lap * weight

                    val tl = gray[(y - 1) * w + (x - 1)]
                    val tr = gray[(y - 1) * w + (x + 1)]
                    val bl = gray[(y + 1) * w + (x - 1)]
                    val br = gray[(y + 1) * w + (x + 1)]
                    val gx = -tl + tr - 2.0 * left + 2.0 * right - bl + br
                    val gy = -tl - 2.0 * top - tr + bl + 2.0 * bot + br
                    val gradMag = sqrt(gx * gx + gy * gy)
                    sobelWeightedSum += gradMag * weight
                    weightSum += weight
                }
            }
            if (weightSum <= 0.0) return 100.0
            val meanLap = lapSum / weightSum
            val lapVariance = ((lapSqSum / weightSum) - (meanLap * meanLap)).coerceAtLeast(0.0)
            val meanSobel = sobelWeightedSum / weightSum
            // Combined calibrated score: Laplacian variance + weighted Sobel edge energy
            return (lapVariance * 0.65) + (meanSobel * 0.85)
        }

        fun estimateExposureHistogram(source: Bitmap): ExposureHistogramReport {
            val w = 64
            val h = 64
            val scaled = Bitmap.createScaledBitmap(source, w, h, true)
            val samples = IntArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    samples[y * w + x] = luminance(scaled.getPixel(x, y))
                }
            }
            if (scaled !== source) scaled.recycle()
            return computeExposureHistogramFromLuma(samples)
        }

        /**
         * Pure-JVM 256-bin luminance histogram exposure analyzer.
         * Flags genuine pocket/blown shots where >72% of pixels clip at either extreme OR
         * extreme mean luminance coincides with collapsed 5th-95th percentile dynamic range.
         */
        fun computeExposureHistogramFromLuma(lumaSamples: IntArray): ExposureHistogramReport {
            if (lumaSamples.isEmpty()) {
                return ExposureHistogramReport(128.0, 0.0, 0.0, 200, false)
            }
            val hist = IntArray(256)
            var sum = 0L
            var clippedDark = 0
            var clippedBright = 0
            for (v in lumaSamples) {
                val c = v.coerceIn(0, 255)
                hist[c]++
                sum += c
                if (c < 18) clippedDark++
                if (c > 242) clippedBright++
            }
            val n = lumaSamples.size.toDouble()
            val mean = sum / n
            val darkRatio = clippedDark / n
            val brightRatio = clippedBright / n

            val p5Target = (lumaSamples.size * 0.05).toInt()
            val p95Target = (lumaSamples.size * 0.95).toInt()
            var acc = 0
            var p5 = 0
            var p95 = 255
            var foundP5 = false
            for (bin in 0..255) {
                acc += hist[bin]
                if (!foundP5 && acc >= p5Target) {
                    p5 = bin
                    foundP5 = true
                }
                if (acc >= p95Target) {
                    p95 = bin
                    break
                }
            }
            val dynamicSpan = (p95 - p5).coerceAtLeast(0)
            val flagged = darkRatio >= 0.72 ||
                brightRatio >= 0.72 ||
                (mean < DARK_LUMINANCE_THRESHOLD && dynamicSpan < 55) ||
                (mean > OVEREXPOSED_LUMINANCE_THRESHOLD && dynamicSpan < 55)

            return ExposureHistogramReport(
                meanLuminance = mean,
                clippedDarkRatio = darkRatio,
                clippedBrightRatio = brightRatio,
                dynamicRangeSpan = dynamicSpan,
                isDarkOrOverexposed = flagged
            )
        }

        fun estimateMeanLuminance(source: Bitmap): Double = estimateExposureHistogram(source).meanLuminance

        fun estimateLaplacianVariance(source: Bitmap): Double = estimateDualSharpness(source)

        private fun luminance(pixel: Int): Int {
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)
            return (0.299 * r + 0.587 * g + 0.114 * b).toInt()
        }
    }
}
