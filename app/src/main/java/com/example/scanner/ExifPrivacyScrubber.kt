package com.example.scanner

import android.os.Environment
import androidx.exifinterface.media.ExifInterface
import com.example.domain.model.ExifMetadataSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Pure-Kotlin Lossless JPEG EXIF / GPS / Camera Metadata Scrubber backed by AndroidX ExifInterface.
 *
 * - Uses modern `androidx.exifinterface.media.ExifInterface` for safe HEIC/WebP/PNG/JPEG inspection
 *   without throwing errors on Android 10+ scoped storage or modern image containers.
 * - Parses JPEG marker segments directly without decoding or re-encoding image pixels:
 *   0% visual quality loss (100% lossless pixel bitstream preservation).
 * - Strips APP1 (EXIF/XMP/GPS), APP13 (IPTC), and COM (comments) while keeping image scan data intact.
 */
object ExifPrivacyScrubber {

    fun inspectJpegBytes(bytes: ByteArray): ExifMetadataSummary {
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) {
            return ExifMetadataSummary(hasExif = false, hasGps = false, hasCameraTag = false, exifBytesEstimate = 0)
        }
        var offset = 2
        var hasExif = false
        var hasGps = false
        var hasCamera = false
        var metaBytes = 0

        while (offset + 4 <= bytes.size) {
            if (bytes[offset] != 0xFF.toByte()) break
            while (offset < bytes.size && bytes[offset] == 0xFF.toByte()) {
                offset++
            }
            if (offset >= bytes.size) break
            val marker = bytes[offset].toInt() and 0xFF
            offset++

            if (marker == 0xDA || marker == 0xD9) break
            if (marker in 0xD0..0xD8 || marker == 0x01) continue

            if (offset + 2 > bytes.size) break
            val segLen = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
            if (segLen < 2 || offset + segLen > bytes.size) break

            if (marker == 0xE1 || marker == 0xED || marker == 0xFE) {
                hasExif = true
                metaBytes += segLen + 2
                val payload = String(bytes, offset + 2, (segLen - 2).coerceAtMost(4096), Charsets.ISO_8859_1)
                if (payload.contains("GPS", ignoreCase = true)) {
                    hasGps = true
                }
                if (payload.contains("Samsung", true) || payload.contains("Google", true) ||
                    payload.contains("Apple", true) || payload.contains("Xiaomi", true) ||
                    payload.contains("OnePlus", true) || payload.contains("Canon", true) ||
                    payload.contains("Exif", false)
                ) {
                    hasCamera = true
                }
            }
            offset += segLen
        }

        return ExifMetadataSummary(
            hasExif = hasExif,
            hasGps = hasGps,
            hasCameraTag = hasCamera,
            exifBytesEstimate = metaBytes
        )
    }

    /**
     * Losslessly strips APP1 (EXIF/XMP/GPS), APP13 (IPTC/Photoshop), and COM comment segments
     * from a JPEG byte array while keeping all image pixel scan data untouched.
     */
    fun stripJpegMetadataBytes(bytes: ByteArray): ByteArray {
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) {
            return bytes
        }
        val out = ByteArrayOutputStream(bytes.size)
        out.write(0xFF)
        out.write(0xD8)

        var offset = 2
        while (offset < bytes.size) {
            if (bytes[offset] != 0xFF.toByte()) {
                out.write(bytes, offset, bytes.size - offset)
                break
            }
            val markerStart = offset
            while (offset < bytes.size && bytes[offset] == 0xFF.toByte()) {
                offset++
            }
            if (offset >= bytes.size) break
            val marker = bytes[offset].toInt() and 0xFF
            offset++

            if (marker == 0xDA) {
                out.write(0xFF)
                out.write(0xDA)
                out.write(bytes, offset, bytes.size - offset)
                break
            }
            if (marker == 0xD9) {
                out.write(0xFF)
                out.write(0xD9)
                break
            }
            if (marker in 0xD0..0xD8 || marker == 0x01) {
                out.write(0xFF)
                out.write(marker)
                continue
            }
            if (offset + 2 > bytes.size) break
            val segLen = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
            if (segLen < 2 || offset + segLen > bytes.size) {
                out.write(bytes, markerStart, bytes.size - markerStart)
                break
            }

            val shouldStrip = marker == 0xE1 || marker == 0xED || marker == 0xFE
            if (!shouldStrip) {
                out.write(0xFF)
                out.write(marker)
                out.write(bytes, offset, segLen)
            }
            offset += segLen
        }
        return out.toByteArray()
    }

    suspend fun inspectFile(filePath: String): ExifMetadataSummary = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists() || !file.isFile || file.length() > 35L * 1024L * 1024L) {
                return@withContext ExifMetadataSummary(false, false, false, 0)
            }
            val headerLen = file.length().coerceAtMost(128 * 1024L).toInt()
            val header = ByteArray(headerLen)
            file.inputStream().use { it.read(header) }
            val jpegSummary = inspectJpegBytes(header)

            // Also inspect via modern AndroidX ExifInterface (handles HEIC/WebP/PNG & exact GPS tags)
            val exif = file.inputStream().use { ExifInterface(it) }
            val coords = exif.latLong
            val lat = coords?.getOrNull(0)?.takeIf { it.isFinite() && it in -90.0..90.0 && (it != 0.0 || (coords.getOrNull(1) ?: 0.0) != 0.0) }
            val lng = coords?.getOrNull(1)?.takeIf { it.isFinite() && it in -180.0..180.0 && (lat != null) }
            val hasGps = jpegSummary.hasGps || (lat != null && lng != null)
            val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
            val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
            val cameraLabel = listOf(make, model).filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { null }
            val hasCamera = jpegSummary.hasCameraTag || cameraLabel != null
            val hasExif = jpegSummary.hasExif || hasGps || hasCamera ||
                !exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL).isNullOrBlank()

            ExifMetadataSummary(
                hasExif = hasExif,
                hasGps = hasGps,
                hasCameraTag = hasCamera,
                exifBytesEstimate = jpegSummary.exifBytesEstimate,
                latitude = lat,
                longitude = lng,
                cameraModel = cameraLabel
            )
        } catch (_: Exception) {
            ExifMetadataSummary(false, false, false, 0)
        }
    }

    const val MAX_SCRUB_BYTES: Long = 35L * 1024L * 1024L

    fun isJpegHeader(bytes: ByteArray): Boolean =
        bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()

    suspend fun scrubFile(
        filePath: String,
        overwriteOriginal: Boolean = false
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val src = File(filePath)
            if (!src.exists() || !src.isFile) return@withContext false to "File no longer exists."
            val size = src.length()
            if (size <= 0L) return@withContext false to "File is empty."
            if (size > MAX_SCRUB_BYTES) {
                return@withContext false to "File exceeds 35 MB safe in-memory EXIF scrubbing limit."
            }

            // Read 4-byte magic header first so non-JPEG containers (PNG/WebP/HEIC) are reported honestly
            val magic = ByteArray(4)
            val magicRead = src.inputStream().use { it.read(magic) }
            if (magicRead < 3 || !isJpegHeader(magic)) {
                val extLabel = src.extension.ifBlank { "unknown" }.uppercase()
                return@withContext false to "Lossless EXIF scrubbing supports JPEG files only ($extLabel was left unmodified)."
            }

            val originalBytes = src.readBytes()
            val summary = inspectJpegBytes(originalBytes)
            if (!summary.hasExif) {
                return@withContext true to "${src.name} already has no JPEG EXIF/GPS metadata."
            }
            val cleanedBytes = stripJpegMetadataBytes(originalBytes)
            val bytesRemoved = (originalBytes.size - cleanedBytes.size).coerceAtLeast(0)

            val targetFile = if (overwriteOriginal) {
                src
            } else {
                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "AICleaner_PrivacySafe"
                ).apply { mkdirs() }
                File(outDir, "clean_${src.name}")
            }

            // Atomic write: write to sibling temp file, fsync to disk, then rename over target
            val parentDir = targetFile.parentFile ?: src.parentFile
            val tempFile = File(parentDir, ".exif_tmp_${System.nanoTime()}_${targetFile.name}")
            try {
                java.io.FileOutputStream(tempFile).use { fos ->
                    fos.write(cleanedBytes)
                    fos.flush()
                    fos.fd.sync()
                }
                val replaced = if (tempFile.renameTo(targetFile)) {
                    true
                } else {
                    // Fallback on filesystems that disallow rename-over-existing
                    if (targetFile.exists()) targetFile.delete()
                    tempFile.renameTo(targetFile)
                }
                if (!replaced) {
                    tempFile.delete()
                    return@withContext false to "Could not atomically save scrubbed image."
                }
            } catch (e: Exception) {
                if (tempFile.exists()) tempFile.delete()
                throw e
            }

            true to "Scrubbed $bytesRemoved bytes of EXIF/GPS metadata -> ${targetFile.name}"
        } catch (e: Exception) {
            false to "Failed to scrub EXIF: ${e.localizedMessage ?: "Permission or format error"}"
        }
    }
}
