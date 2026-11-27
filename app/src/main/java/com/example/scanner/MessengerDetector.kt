package com.example.scanner

import com.example.domain.model.FileCategory
import com.example.domain.model.MessengerApp
import com.example.domain.model.MessengerMediaKind
import java.util.Locale

/**
 * Pure-logic path/folder classifier for WhatsApp, WhatsApp Business, and Telegram media.
 */
object MessengerDetector {

    data class MessengerMatch(
        val app: MessengerApp,
        val kind: MessengerMediaKind
    )

    fun detect(
        absolutePath: String?,
        folderLabel: String,
        fileName: String,
        category: FileCategory
    ): MessengerMatch? {
        val normalized = "${absolutePath.orEmpty()}/$folderLabel/$fileName".lowercase(Locale.US)
        val app = when {
            normalized.contains("com.whatsapp.w4b") || normalized.contains("whatsapp business") ->
                MessengerApp.WHATSAPP_BUSINESS
            normalized.contains("com.whatsapp") || normalized.contains("/whatsapp/") || normalized.contains("whatsapp ") ->
                MessengerApp.WHATSAPP
            normalized.contains("org.telegram") || normalized.contains("/telegram/") || normalized.contains("telegram ") ->
                MessengerApp.TELEGRAM
            else -> return null
        }

        val kind = when {
            normalized.contains("/sent/") || normalized.contains("/sent") || normalized.contains("whatsapp images/sent") ||
                normalized.contains("whatsapp video/sent") -> MessengerMediaKind.SENT_MEDIA
            normalized.contains("voice notes") || normalized.contains("whatsapp audio") ||
                normalized.contains("telegram audio") || normalized.endsWith(".opus") ||
                category == FileCategory.AUDIO -> MessengerMediaKind.VOICE_NOTES
            normalized.contains("stickers") || normalized.contains(".statuses") ||
                normalized.contains("/statuses") || normalized.endsWith(".webp") -> MessengerMediaKind.STICKERS_STATUS
            normalized.contains("documents") || normalized.contains("telegram documents") ||
                category == FileCategory.DOCUMENTS || category == FileCategory.ARCHIVES -> MessengerMediaKind.DOCUMENTS
            else -> MessengerMediaKind.RECEIVED_MEDIA
        }

        return MessengerMatch(app = app, kind = kind)
    }
}
