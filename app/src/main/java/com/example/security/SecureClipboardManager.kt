package com.example.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * NEW-16: Secure Clipboard with automatic clear timer (default 20s) and Android 13+ sensitive flag.
 * Also supports detecting & clearing OTP-like strings when the app is in the foreground.
 */
object SecureClipboardManager {

    private var clearJob: Job? = null

    fun copySensitive(
        context: Context,
        label: String,
        value: String,
        autoClearSeconds: Int,
        scope: CoroutineScope,
        onCleared: (() -> Unit)? = null
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText(label, value).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)

        clearJob?.cancel()
        if (autoClearSeconds > 0) {
            clearJob = scope.launch {
                delay(autoClearSeconds * 1000L)
                clearClipboardNow(context)
                onCleared?.invoke()
            }
        }
    }

    fun clearClipboardNow(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    /**
     * Pure-JVM testable detector for 4-to-8-digit OTP / verification codes on clipboard.
     */
    fun looksLikeOtpString(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val trimmed = text.trim()
        if (trimmed.length in 4..8 && trimmed.all { it.isDigit() }) return true
        val otpRegex = Regex("\\b\\d{6}\\b")
        val lower = trimmed.lowercase()
        return (lower.contains("otp") || lower.contains("verification") || lower.contains("passcode")) &&
            otpRegex.containsMatchIn(trimmed)
    }

    fun clearClipboardIfOtp(context: Context): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        val clipText = try {
            clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        } catch (_: Exception) {
            null
        }
        if (looksLikeOtpString(clipText)) {
            clearClipboardNow(context)
            return true
        }
        return false
    }
}
