package com.example.scanner

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.core.graphics.get
import androidx.core.graphics.scale
import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.VideoSimilarGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Offline Hidden Video Duplicate & Similar Clip Matcher.
 * Extracts real duration + 1-second frame thumbnail via [MediaMetadataRetriever],
 * computes a 64-bit perceptual dHash, and clusters forwarded / re-compressed duplicate videos
 * even when WhatsApp or Telegram changed their resolution or bitrate.
 */
class VideoSimilarityAnalyzer(private val context: Context) {

    private data class VideoFingerprint(
        val file: ScannedFile,
        val durationSec: Long,
        val frameDHash: Long
    )

    suspend fun findSimilarVideos(
        files: List<ScannedFile>,
        maxVideosToAnalyze: Int = 45
    ): List<VideoSimilarGroup> = withContext(Dispatchers.Default) {
        val candidates = files
            .filter { it.category == FileCategory.VIDEOS && it.sizeBytes >= 200_000L }
            .sortedByDescending { it.sizeBytes }
            .take(maxVideosToAnalyze)

        if (candidates.size < 2) return@withContext emptyList()

        val fingerprints = mutableListOf<VideoFingerprint>()
        val retriever = MediaMetadataRetriever()
        try {
            for (video in candidates) {
                currentCoroutineContext().ensureActive()
                try {
                    if (!video.absolutePath.isNullOrBlank()) {
                        retriever.setDataSource(video.absolutePath)
                    } else {
                        retriever.setDataSource(context, video.uri)
                    }
                    val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: continue
                    if (durationMs < 1000L) continue

                    val frameTimeUs = (durationMs * 1000L / 4L).coerceIn(500_000L, 5_000_000L)
                    val frame = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: continue
                    val dHash = computeDHash(frame)
                    frame.recycle()

                    fingerprints.add(
                        VideoFingerprint(
                            file = video,
                            durationSec = (durationMs / 1000L).coerceAtLeast(1L),
                            frameDHash = dHash
                        )
                    )
                } catch (_: Exception) {
                    // Skip unreadable/DRM videos safely
                }
            }
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val visited = HashSet<String>()
        val groups = mutableListOf<VideoSimilarGroup>()
        var groupIndex = 1

        for (i in fingerprints.indices) {
            val base = fingerprints[i]
            if (base.file.id in visited) continue

            val cluster = mutableListOf(base)
            for (j in i + 1 until fingerprints.size) {
                val other = fingerprints[j]
                if (other.file.id in visited) continue

                val durationClose = abs(base.durationSec - other.durationSec) <= 2L
                val hamming = java.lang.Long.bitCount(base.frameDHash xor other.frameDHash)
                if (durationClose && hamming <= 10) {
                    cluster.add(other)
                }
            }

            if (cluster.size >= 2) {
                cluster.forEach { visited.add(it.file.id) }
                // Highest bitrate/size version is usually the original; suggest keeping it
                val sorted = cluster.sortedByDescending { it.file.sizeBytes }
                val best = sorted.first()
                groups.add(
                    VideoSimilarGroup(
                        groupId = "vid_sim_${groupIndex++}",
                        files = sorted.map { it.file },
                        durationSec = best.durationSec,
                        bestPickFileId = best.file.id,
                        reason = "Matching ${best.durationSec}s clip & visual frame (likely re-encoded or forwarded copy)"
                    )
                )
            }
        }

        groups.sortedByDescending { it.potentialSavingsBytes }
    }

    private fun computeDHash(bitmap: Bitmap): Long {
        val scaled = bitmap.scale(9, 8)
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luminance(scaled[x, y])
                val right = luminance(scaled[x + 1, y])
                if (left > right) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        if (scaled != bitmap) scaled.recycle()
        return hash
    }

    private fun luminance(pixel: Int): Int {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return (r * 299 + g * 587 + b * 114) / 1000
    }
}
