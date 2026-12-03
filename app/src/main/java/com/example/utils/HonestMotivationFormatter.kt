package com.example.utils

import com.example.domain.model.HonestMotivationSummary
import com.example.domain.model.RetentionStats
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Honest-Motivation Layer formatter.
 *
 * Transforms verified RetentionStats (currentWeeklyStreak + lifetimeBytesReclaimed) into calm,
 * relatable real-world storage equivalents without fake urgency or dark patterns.
 */
object HonestMotivationFormatter {

    const val TAGLINE_EN = "See every file before it's gone"
    const val TAGLINE_HI = "हटाने से पहले हर फ़ाइल स्पष्ट देखें"

    // Conservative real-world baselines:
    // ~1.3 GB per hour of 1080p 30fps smartphone video
    private const val BYTES_PER_HOUR_1080P_VIDEO = 1.3 * 1024.0 * 1024.0 * 1024.0
    // ~4 MB per typical smartphone camera JPEG
    private const val BYTES_PER_PHOTO = 4.0 * 1024.0 * 1024.0
    // ~5 MB per typical audio track / long voice note
    private const val BYTES_PER_SONG = 5.0 * 1024.0 * 1024.0

    fun build(
        retentionStats: RetentionStats,
        totalHistoryBytesFreed: Long = 0L
    ): HonestMotivationSummary {
        val effectiveBytes = maxOf(
            retentionStats.lifetimeBytesReclaimed.coerceAtLeast(0L),
            totalHistoryBytesFreed.coerceAtLeast(0L)
        )
        val streak = retentionStats.currentWeeklyStreak.coerceAtLeast(0)
        val formattedTotal = FormatUtils.formatBytes(effectiveBytes)

        val (equivEn, equivHi) = formatRealWorldEquivalent(effectiveBytes)
        val headlineEn = if (effectiveBytes > 0L) {
            "You've freed $formattedTotal total"
        } else {
            "Ready for your first transparent clean"
        }
        val headlineHi = if (effectiveBytes > 0L) {
            "आपने कुल $formattedTotal खाली किया"
        } else {
            "अपनी पहली पारदर्शी सफाई के लिए तैयार"
        }

        return HonestMotivationSummary(
            totalBytesFreed = effectiveBytes,
            currentWeeklyStreak = streak,
            longestWeeklyStreak = retentionStats.longestWeeklyStreak.coerceAtLeast(0),
            totalSessionsCompleted = retentionStats.totalSessionsCompleted.coerceAtLeast(0),
            headlineEn = headlineEn,
            headlineHi = headlineHi,
            equivalentEn = equivEn,
            equivalentHi = equivHi,
            taglineEn = TAGLINE_EN,
            taglineHi = TAGLINE_HI
        )
    }

    fun formatRealWorldEquivalent(bytes: Long): Pair<String, String> {
        val safe = bytes.coerceAtLeast(0L)
        if (safe == 0L) {
            return "Every file is shown clearly before anything moves" to
                "कुछ भी हटाने से पहले हर फ़ाइल स्पष्ट दिखाई जाती है"
        }

        val gbBytes = 1024L * 1024L * 1024L
        val twentyMb = 20L * 1024L * 1024L
        val fiveMb = 5L * 1024L * 1024L

        return when {
            safe >= gbBytes -> {
                val hours = safe.toDouble() / BYTES_PER_HOUR_1080P_VIDEO
                val hoursFormatted = if (hours >= 10.0) {
                    "${hours.roundToInt()} hours"
                } else {
                    String.format(Locale.US, "%.1f hours", hours.coerceAtLeast(0.8))
                }
                val hoursHi = if (hours >= 10.0) {
                    "${hours.roundToInt()} घंटे"
                } else {
                    String.format(Locale.US, "%.1f घंटे", hours.coerceAtLeast(0.8))
                }
                "≈ $hoursFormatted of 1080p video" to "≈ $hoursHi का 1080p वीडियो"
            }
            safe >= twentyMb -> {
                val photos = (safe.toDouble() / BYTES_PER_PHOTO).roundToInt().coerceAtLeast(5)
                "≈ $photos high-res photos" to "≈ $photos उच्च-रिज़ॉल्यूशन फ़ोटो"
            }
            safe >= fiveMb -> {
                val songs = (safe.toDouble() / BYTES_PER_SONG).roundToInt().coerceAtLeast(1)
                val unitEn = if (songs == 1) "song" else "songs"
                "≈ $songs $unitEn or voice notes" to "≈ $songs गाने या वॉइस नोट्स"
            }
            else -> {
                "Off to a clean start" to "स्वच्छ शुरुआत हो चुकी है"
            }
        }
    }
}
