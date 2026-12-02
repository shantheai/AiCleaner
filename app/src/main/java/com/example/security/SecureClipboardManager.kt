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
 * Write-only Secure Clipboard helper with Android 13+ EXTRA_IS_SENSITIVE masking
 * and optional auto-clear timer for values explicitly copied by the user inside the app.
 * Never reads the user's system clipboard.
 */
object SecureClipboardManager {

    private var clearJob: Job? = null
    @Volatile
    private var hasSensitiveClip: Boolean = false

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
        hasSensitiveClip = true

        clearJob?.cancel()
        if (autoClearSeconds > 0) {
            clearJob = scope.launch {
                delay(autoClearSeconds * 1000L)
                clearClipboardNow(context)
                onCleared?.invoke()
            }
        }
    }

    fun clearIfSensitiveOnBackground(context: Context) {
        if (!hasSensitiveClip) return
        clearJob?.cancel()
        clearJob = null
        clearClipboardNow(context)
    }

    fun clearClipboardNow(context: Context) {
        hasSensitiveClip = false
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
}
