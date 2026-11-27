package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return when {
            digitGroups == 0 -> "$bytes B"
            value >= 100 -> String.format(Locale.US, "%.0f %s", value, units[digitGroups])
            value >= 10 -> String.format(Locale.US, "%.1f %s", value, units[digitGroups])
            else -> String.format(Locale.US, "%.2f %s", value, units[digitGroups])
        }
    }

    fun formatAge(lastModifiedMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (lastModifiedMs <= 0L) return "Unknown age"
        val diffMs = (nowMs - lastModifiedMs).coerceAtLeast(0L)
        val days = diffMs / (1000L * 60 * 60 * 24)
        return when {
            days < 1L -> "Today"
            days == 1L -> "1 day ago"
            days < 30L -> "$days days ago"
            days < 365L -> "${days / 30} mo ago"
            else -> "${days / 365} yr ago"
        }
    }

    fun formatTimestamp(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Never"
        val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return formatter.format(Date(timestampMs))
    }

    fun getGreeting(hindi: Boolean, hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String {
        return when (hourOfDay) {
            in 5..11 -> if (hindi) "शुभ प्रभात" else "Good morning"
            in 12..16 -> if (hindi) "नमस्ते" else "Good afternoon"
            else -> if (hindi) "शुभ संध्या" else "Good evening"
        }
    }

    fun getLocalizedGreeting(
        language: com.example.domain.model.AppLanguage,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): String {
        return when (language) {
            com.example.domain.model.AppLanguage.ENGLISH -> getGreeting(false, hourOfDay)
            com.example.domain.model.AppLanguage.HINDI -> getGreeting(true, hourOfDay)
            com.example.domain.model.AppLanguage.MARATHI -> when (hourOfDay) {
                in 5..11 -> "शुभ प्रभात"
                in 12..16 -> "नमस्कार"
                else -> "शुभ संध्याकाळ"
            }
            com.example.domain.model.AppLanguage.TAMIL -> when (hourOfDay) {
                in 5..11 -> "காலை வணக்கம்"
                in 12..16 -> "வணக்கம்"
                else -> "மாலை வணக்கம்"
            }
            com.example.domain.model.AppLanguage.BENGALI -> when (hourOfDay) {
                in 5..11 -> "সুপ্রভাত"
                in 12..16 -> "নমস্কার"
                else -> "শুভ সন্ধ্যা"
            }
        }
    }

    fun bilingual(en: String, hi: String, hindi: Boolean): String = if (hindi) hi else en
}
