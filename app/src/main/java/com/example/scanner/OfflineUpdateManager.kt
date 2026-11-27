package com.example.scanner

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.model.OfflineUpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class OfflineUpdateKind(val displayName: String, val targetFileName: String) {
    TFLITE_MODEL("On-Device AI Model (.tflite)", "custom_model.tflite"),
    TFLITE_LABELS("AI Label Pack (.txt)", "custom_labels.txt"),
    SIGNATURE_JSON("Offline Signature / Rule Pack (.json)", "custom_signatures.json")
}

data class OfflineImportOutcome(
    val success: Boolean,
    val kind: OfflineUpdateKind? = null,
    val bytesCopied: Long = 0L,
    val message: String
)

/**
 * 100% Offline SAF Update Manager:
 * Allows users without a PC or internet connection to import custom TensorFlow Lite models,
 * label packs, or local JSON signature packs via Android's Storage Access Framework (SAF).
 *
 * - Validates file headers before replacing active files so corrupt files never break the app.
 * - Uses OpenableColumns.SIZE for safe progress reporting (never divides by unreliable available()).
 * - Supports instant reset back to the bundled MobileNet V1 default.
 */
class OfflineUpdateManager(private val context: Context) {

    private val appContext = context.applicationContext

    fun getUpdatesDir(): File {
        return File(appContext.filesDir, UPDATES_DIR_NAME).apply { mkdirs() }
    }

    fun getCustomModelFile(): File = File(getUpdatesDir(), OfflineUpdateKind.TFLITE_MODEL.targetFileName)

    fun getCustomLabelsFile(): File = File(getUpdatesDir(), OfflineUpdateKind.TFLITE_LABELS.targetFileName)

    fun getCustomSignaturesFile(): File = File(getUpdatesDir(), OfflineUpdateKind.SIGNATURE_JSON.targetFileName)

    fun inspectCurrentState(): OfflineUpdateState {
        val modelFile = getCustomModelFile()
        val labelsFile = getCustomLabelsFile()
        val sigFile = getCustomSignaturesFile()
        val hasModel = modelFile.isFile && modelFile.length() > 16L
        val hasLabels = labelsFile.isFile && labelsFile.length() > 0L
        val hasSigs = sigFile.isFile && sigFile.length() > 2L
        val latestTimestamp = listOf(modelFile, labelsFile, sigFile)
            .filter { it.isFile }
            .maxOfOrNull { it.lastModified() }
            ?: 0L

        return OfflineUpdateState(
            hasCustomModel = hasModel,
            customModelSizeBytes = if (hasModel) modelFile.length() else 0L,
            hasCustomLabels = hasLabels,
            hasCustomSignatures = hasSigs,
            customSignaturesSizeBytes = if (hasSigs) sigFile.length() else 0L,
            lastUpdatedMs = latestTimestamp
        )
    }

    suspend fun importUpdateFromSaf(
        uri: Uri,
        onProgress: (Float) -> Unit
    ): OfflineImportOutcome = withContext(Dispatchers.IO) {
        try {
            val (displayName, knownSize) = queryDocumentMetadata(uri)
            val kind = detectUpdateKind(displayName, uri)
            val updatesDir = getUpdatesDir()
            val stagingFile = File(updatesDir, "${kind.targetFileName}.staging")

            val inputStream = appContext.contentResolver.openInputStream(uri)
                ?: return@withContext OfflineImportOutcome(
                    success = false,
                    message = "Could not read selected file from Android Storage Access Framework."
                )

            var totalBytes = 0L
            onProgress(0.05f)
            inputStream.use { input ->
                stagingFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        output.write(buffer, 0, bytesRead)
                        totalBytes += bytesRead
                        if (totalBytes > MAX_IMPORT_BYTES) {
                            stagingFile.delete()
                            return@withContext OfflineImportOutcome(
                                success = false,
                                message = "Import cancelled: file exceeds the 120 MB offline safety limit."
                            )
                        }
                        if (knownSize > 0L) {
                            val fraction = (totalBytes.toDouble() / knownSize.toDouble())
                                .toFloat()
                                .coerceIn(0.05f, 0.92f)
                            onProgress(fraction)
                        }
                    }
                }
            }

            if (totalBytes <= 0L) {
                stagingFile.delete()
                return@withContext OfflineImportOutcome(
                    success = false,
                    message = "Selected file is empty and was not applied."
                )
            }

            // Validate format integrity before promoting staging file into active location
            val validationError = validateStagingFile(stagingFile, kind)
            if (validationError != null) {
                stagingFile.delete()
                return@withContext OfflineImportOutcome(
                    success = false,
                    message = validationError
                )
            }

            onProgress(0.96f)
            val finalTarget = File(updatesDir, kind.targetFileName)
            if (finalTarget.exists()) finalTarget.delete()
            val moved = stagingFile.renameTo(finalTarget)
            if (!moved) {
                stagingFile.copyTo(finalTarget, overwrite = true)
                stagingFile.delete()
            }

            onProgress(1f)
            OfflineImportOutcome(
                success = true,
                kind = kind,
                bytesCopied = totalBytes,
                message = "${kind.displayName} applied safely (${displayName.ifBlank { kind.targetFileName }})."
            )
        } catch (e: Exception) {
            OfflineImportOutcome(
                success = false,
                message = "Offline update failed safely: ${e.message ?: "unreadable file"}"
            )
        }
    }

    fun resetCustomUpdates(): Boolean {
        return try {
            val dir = getUpdatesDir()
            dir.listFiles()?.forEach { it.delete() }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDocumentMetadata(uri: Uri): Pair<String, Long> {
        var name = ""
        var size = -1L
        try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        name = cursor.getString(nameIdx) ?: ""
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        } catch (_: Exception) {
        }
        if (name.isBlank()) {
            name = uri.lastPathSegment?.substringAfterLast('/') ?: ""
        }
        return name to size
    }

    companion object {
        const val UPDATES_DIR_NAME = "updates"
        private const val MAX_IMPORT_BYTES = 120L * 1024L * 1024L

        fun detectUpdateKind(displayName: String, uri: Uri? = null): OfflineUpdateKind {
            val lower = displayName.lowercase(Locale.US)
            val pathLower = uri?.toString()?.lowercase(Locale.US).orEmpty()
            return when {
                lower.endsWith(".tflite") || lower.endsWith(".lite") || pathLower.endsWith(".tflite") ->
                    OfflineUpdateKind.TFLITE_MODEL
                lower.endsWith(".json") || pathLower.endsWith(".json") ->
                    OfflineUpdateKind.SIGNATURE_JSON
                lower.endsWith(".txt") || lower.endsWith(".labels") || pathLower.endsWith(".txt") ->
                    OfflineUpdateKind.TFLITE_LABELS
                else -> OfflineUpdateKind.TFLITE_MODEL
            }
        }

        fun isValidTfliteHeader(headerBytes: ByteArray): Boolean {
            if (headerBytes.size < 8) return false
            // Standard TensorFlow Lite FlatBuffer identifier is "TFL3" at bytes 4..7
            return headerBytes[4] == 'T'.code.toByte() &&
                headerBytes[5] == 'F'.code.toByte() &&
                headerBytes[6] == 'L'.code.toByte() &&
                headerBytes[7] == '3'.code.toByte()
        }

        fun isValidJsonPayload(rawText: String): Boolean {
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) return false
            return try {
                when {
                    trimmed.startsWith("{") -> {
                        JSONObject(trimmed)
                        true
                    }
                    trimmed.startsWith("[") -> {
                        JSONArray(trimmed)
                        true
                    }
                    else -> false
                }
            } catch (_: Exception) {
                false
            }
        }

        fun validateStagingFile(file: File, kind: OfflineUpdateKind): String? {
            return when (kind) {
                OfflineUpdateKind.TFLITE_MODEL -> {
                    val header = ByteArray(8)
                    val read = file.inputStream().use { it.read(header) }
                    if (read < 8 || !isValidTfliteHeader(header)) {
                        "Invalid .tflite model file (missing TFL3 FlatBuffer header). Bundled MobileNet V1 remains active."
                    } else {
                        null
                    }
                }
                OfflineUpdateKind.SIGNATURE_JSON -> {
                    val text = file.readText(Charsets.UTF_8)
                    if (!isValidJsonPayload(text)) {
                        "Invalid JSON signature pack. Existing offline rules were kept unchanged."
                    } else {
                        null
                    }
                }
                OfflineUpdateKind.TFLITE_LABELS -> {
                    val hasNonBlank = file.bufferedReader().useLines { lines ->
                        lines.any { it.trim().isNotEmpty() }
                    }
                    if (!hasNonBlank) {
                        "Label file contains no readable entries. Bundled ImageNet labels remain active."
                    } else {
                        null
                    }
                }
            }
        }
    }
}
