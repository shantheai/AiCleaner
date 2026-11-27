package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import com.example.domain.model.BatchCompressionSummary
import com.example.domain.model.CompressionResult
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Honest Local On-Device Media Optimizer:
 * - Real Photo Compression (single & batch WebP/JPEG with resolution scale & quality control)
 * - Honest Fast Video Remux & Container Cleaner (strips extra container metadata/padding and
 *   optionally removes audio track without claiming false H.264 re-encoding or truncating duration).
 */
class MediaCompressorEngine(private val context: Context) {

    data class VideoInspectInfo(
        val width: Int,
        val height: Int,
        val durationMs: Long,
        val bitrateBps: Long,
        val sizeBytes: Long
    )

    suspend fun compressPhoto(
        sourceUri: Uri,
        sourcePath: String?,
        displayName: String,
        quality: Int = 78,
        scaleFactor: Float = 0.85f,
        useWebP: Boolean = false
    ): CompressionResult? = withContext(Dispatchers.IO) {
        try {
            val originalBytes = resolveSizeBytes(sourceUri, sourcePath)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(sourceUri, sourcePath)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return@withContext null

            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            val sampleSize = if (maxDim > 3840) 2 else 1
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = openStream(sourceUri, sourcePath)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@withContext null

            val clampedScale = scaleFactor.coerceIn(0.35f, 1.0f)
            val targetW = (decoded.width * clampedScale).roundToInt().coerceAtLeast(120)
            val targetH = (decoded.height * clampedScale).roundToInt().coerceAtLeast(120)
            val scaled = if (clampedScale < 0.99f) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            } else {
                decoded
            }

            val outDir = resolvePhotoOutputDir()
            val baseName = displayName.substringBeforeLast('.').ifBlank { "photo_${System.currentTimeMillis()}" }
            val ext = if (useWebP) "webp" else "jpg"
            val outFile = File(outDir, "${baseName}_q${quality}.$ext")

            val format = if (useWebP) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            } else {
                Bitmap.CompressFormat.JPEG
            }

            FileOutputStream(outFile).use { fos ->
                scaled.compress(format, quality.coerceIn(35, 95), fos)
            }

            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            val compressedBytes = outFile.length()
            val baseline = originalBytes.coerceAtLeast(compressedBytes)
            val saved = (baseline - compressedBytes).coerceAtLeast(0L)
            val percent = if (baseline > 0L) ((saved * 100.0) / baseline).roundToInt() else 0

            CompressionResult(
                originalBytes = baseline,
                compressedBytes = compressedBytes,
                outputPath = outFile.absolutePath,
                savedBytes = saved,
                savedPercent = percent,
                operationLabel = if (useWebP) "Compressed to WebP" else "Compressed to JPEG"
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Batch optimizes multiple photos sequentially on-device with live progress callbacks.
     */
    suspend fun compressPhotoBatch(
        photos: List<ScannedFile>,
        quality: Int = 78,
        scaleFactor: Float = 0.85f,
        useWebP: Boolean = true,
        onProgress: (index: Int, total: Int, fileName: String) -> Unit = { _, _, _ -> }
    ): BatchCompressionSummary = withContext(Dispatchers.IO) {
        var succeeded = 0
        var totalOriginal = 0L
        var totalCompressed = 0L
        var totalSaved = 0L
        val processedIds = HashSet<String>()

        photos.forEachIndexed { idx, file ->
            currentCoroutineContext().ensureActive()
            onProgress(idx + 1, photos.size, file.name)
            val res = compressPhoto(
                sourceUri = file.uri,
                sourcePath = file.absolutePath,
                displayName = file.name,
                quality = quality,
                scaleFactor = scaleFactor,
                useWebP = useWebP
            )
            if (res != null) {
                succeeded++
                totalOriginal += res.originalBytes
                totalCompressed += res.compressedBytes
                totalSaved += res.savedBytes
                processedIds.add(file.id)
            }
        }

        BatchCompressionSummary(
            totalProcessed = photos.size,
            succeededCount = succeeded,
            totalOriginalBytes = totalOriginal,
            totalCompressedBytes = totalCompressed,
            totalSavedBytes = totalSaved,
            outputFolderPath = resolvePhotoOutputDir().absolutePath,
            processedFileIds = processedIds
        )
    }

    fun inspectVideo(sourceUri: Uri, sourcePath: String?): VideoInspectInfo? {
        val retriever = MediaMetadataRetriever()
        return try {
            if (!sourcePath.isNullOrBlank() && File(sourcePath).exists()) {
                retriever.setDataSource(sourcePath)
            } else {
                retriever.setDataSource(context, sourceUri)
            }
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
            val size = resolveSizeBytes(sourceUri, sourcePath)
            VideoInspectInfo(width, height, duration, bitrate, size)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Honest Fast MP4 Remux & Track Cleaner:
     * - Copies full video stream losslessly (0% quality loss, NEVER truncates duration).
     * - Strips unreferenced container padding, proprietary camera/GPS metadata atoms, and
     *   extra subtitle/data tracks.
     * - Optionally removes audio track (`stripAudio = true`) for silent screen recordings or B-roll.
     */
    suspend fun remuxCleanVideo(
        sourceUri: Uri,
        sourcePath: String?,
        displayName: String,
        stripAudio: Boolean = false
    ): CompressionResult? = withContext(Dispatchers.IO) {
        val originalBytes = resolveSizeBytes(sourceUri, sourcePath)
        val outDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
            "AICleaner_CleanRemux"
        ).let { publicDir ->
            if (publicDir.exists() || publicDir.mkdirs()) publicDir
            else File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "AICleaner_CleanRemux").apply { mkdirs() }
        }

        val baseName = displayName.substringBeforeLast('.').ifBlank { "video_${System.currentTimeMillis()}" }
        val suffix = if (stripAudio) "clean_muted" else "clean_remux"
        val outFile = File(outDir, "${baseName}_$suffix.mp4")

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            if (!sourcePath.isNullOrBlank() && File(sourcePath).exists()) {
                extractor.setDataSource(sourcePath)
            } else {
                extractor.setDataSource(context, sourceUri, null)
            }

            var videoTrackIndex = -1
            var audioTrackIndex = -1
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") && videoTrackIndex == -1) videoTrackIndex = i
                else if (!stripAudio && mime.startsWith("audio/") && audioTrackIndex == -1) audioTrackIndex = i
            }
            if (videoTrackIndex == -1) return@withContext null

            val videoFormat = extractor.getTrackFormat(videoTrackIndex)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxVideoTrack = muxer.addTrack(videoFormat)
            val muxAudioTrack = if (audioTrackIndex >= 0) {
                muxer.addTrack(extractor.getTrackFormat(audioTrackIndex))
            } else {
                -1
            }

            if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                muxer.setOrientationHint(videoFormat.getInteger(MediaFormat.KEY_ROTATION))
            }
            muxer.start()

            val maxInputSize = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(256 * 1024, 4 * 1024 * 1024)
            } else {
                1024 * 1024
            }
            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()

            // Full video track copy (zero truncation, zero quality loss)
            extractor.selectTrack(videoTrackIndex)
            while (true) {
                currentCoroutineContext().ensureActive()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = extractor.sampleTime
                bufferInfo.flags = extractor.sampleFlags
                muxer.writeSampleData(muxVideoTrack, buffer, bufferInfo)
                extractor.advance()
            }
            extractor.unselectTrack(videoTrackIndex)

            if (audioTrackIndex >= 0 && muxAudioTrack >= 0) {
                extractor.selectTrack(audioTrackIndex)
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    bufferInfo.offset = 0
                    bufferInfo.size = sampleSize
                    bufferInfo.presentationTimeUs = extractor.sampleTime
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxAudioTrack, buffer, bufferInfo)
                    extractor.advance()
                }
            }

            muxer.stop()
            muxer.release()
            muxer = null
            extractor.release()

            val outputBytes = outFile.length()
            val baseline = originalBytes.coerceAtLeast(outputBytes)
            val saved = (baseline - outputBytes).coerceAtLeast(0L)
            val percent = if (baseline > 0L) ((saved * 100.0) / baseline).roundToInt() else 0

            CompressionResult(
                originalBytes = baseline,
                compressedBytes = outputBytes,
                outputPath = outFile.absolutePath,
                savedBytes = saved,
                savedPercent = percent,
                operationLabel = if (stripAudio) "Fast Remux (Audio & Metadata Stripped)" else "Fast Remux (Metadata Cleaned)"
            )
        } catch (_: Exception) {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
            if (outFile.exists()) outFile.delete()
            null
        }
    }

    private fun resolvePhotoOutputDir(): File {
        return File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "AICleaner_Compressed"
        ).let { publicDir ->
            if (publicDir.exists() || publicDir.mkdirs()) publicDir
            else File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "AICleaner_Compressed").apply { mkdirs() }
        }
    }

    private fun openStream(uri: Uri, path: String?) = if (!path.isNullOrBlank() && File(path).exists()) {
        File(path).inputStream()
    } else {
        context.contentResolver.openInputStream(uri)
    }

    private fun resolveSizeBytes(uri: Uri, path: String?): Long {
        if (!path.isNullOrBlank()) {
            val f = File(path)
            if (f.exists()) return f.length()
        }
        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }
}
