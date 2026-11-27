package com.example.scanner

import java.io.File
import java.io.FileInputStream
import java.util.Locale

/**
 * High-accuracy forensic Magic Bytes detector (32-byte header inspection, 30+ binary signatures).
 * Identifies a file's true format regardless of its declared extension to catch misnamed,
 * corrupted, or spoofed files (e.g., an APK/ZIP renamed to .jpg, or an SQLite DB renamed to .png).
 */
object MagicBytesDetector {

    private val ZIP_COMPATIBLE_EXTENSIONS = setOf(
        "zip", "apk", "aab", "jar", "docx", "xlsx", "pptx", "odt", "ods", "odp", "epub", "cbz", "xapk", "apks", "kmz"
    )
    private val JPEG_EXTENSIONS = setOf("jpg", "jpeg", "jfif", "jpe")
    private val PNG_EXTENSIONS = setOf("png")
    private val GIF_EXTENSIONS = setOf("gif")
    private val WEBP_EXTENSIONS = setOf("webp")
    private val BMP_EXTENSIONS = setOf("bmp", "dib")
    private val TIFF_EXTENSIONS = setOf("tif", "tiff", "dng")
    private val HEIC_EXTENSIONS = setOf("heic", "heif", "hif")
    private val AVIF_EXTENSIONS = setOf("avif")
    private val MP4_EXTENSIONS = setOf("mp4", "m4v", "m4a", "mov", "3gp", "3g2", "f4v", "qt")
    private val MKV_EXTENSIONS = setOf("mkv", "webm", "mka", "mks")
    private val AVI_EXTENSIONS = setOf("avi")
    private val WAV_EXTENSIONS = setOf("wav")
    private val FLAC_EXTENSIONS = setOf("flac")
    private val OGG_EXTENSIONS = setOf("ogg", "oga", "ogv", "opus")
    private val MP3_EXTENSIONS = setOf("mp3")
    private val PDF_EXTENSIONS = setOf("pdf")
    private val ARCHIVE_EXTENSIONS = setOf("rar", "7z", "gz", "tgz", "bz2", "xz", "tar")
    private val SQLITE_EXTENSIONS = setOf("db", "sqlite", "sqlite3", "db3", "realm", "crypt14", "crypt15")
    private val MEDIA_DOC_SENSITIVE_EXTS = JPEG_EXTENSIONS + PNG_EXTENSIONS + GIF_EXTENSIONS + WEBP_EXTENSIONS + PDF_EXTENSIONS + setOf("txt", "mp4", "mp3")

    /**
     * Reads up to the first 32 bytes of [file] and returns its detected binary format label.
     */
    fun getFileTypeFromMagicBytes(file: File): String? {
        if (!file.exists() || !file.isFile || !file.canRead() || file.length() < 4L) return null
        return try {
            val header = ByteArray(32)
            val bytesRead = FileInputStream(file).use { input ->
                input.read(header, 0, header.size)
            }
            if (bytesRead < 3) return null
            detectFromBytes(header, bytesRead)
        } catch (_: Exception) {
            null
        }
    }

    /** Pure-JVM helper for unit testing 30+ binary magic byte signatures directly on byte arrays. */
    fun detectFromBytes(header: ByteArray, length: Int = header.size): String? {
        val len = minOf(length, header.size)
        if (len < 3) return null
        fun b(i: Int): Int = if (i < len) header[i].toInt() and 0xFF else -1
        fun ascii(start: Int, count: Int): String {
            if (start + count > len) return ""
            return String(header, start, count, Charsets.ISO_8859_1)
        }

        val b0 = b(0)
        val b1 = b(1)
        val b2 = b(2)
        val b3 = b(3)

        // Images
        if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return "JPEG"
        if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return "PNG"
        if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) return "GIF"
        if (b0 == 0x42 && b1 == 0x4D && len >= 6) return "BMP"
        if ((b0 == 0x49 && b1 == 0x49 && b2 == 0x2A && b3 == 0x00) ||
            (b0 == 0x4D && b1 == 0x4D && b2 == 0x00 && b3 == 0x2A)
        ) return "TIFF"
        if (ascii(0, 4) == "8BPS") return "PSD"

        // RIFF containers (WEBP, WAV, AVI)
        if (ascii(0, 4) == "RIFF" && len >= 12) {
            return when (ascii(8, 4)) {
                "WEBP" -> "WEBP"
                "WAVE" -> "WAV"
                "AVI " -> "AVI"
                else -> "RIFF"
            }
        }

        // ISO Base Media File Format (ftyp box at offset 4: HEIC, AVIF, MP4, MOV, 3GP)
        if (len >= 12 && ascii(4, 4) == "ftyp") {
            val brand = ascii(8, 4).lowercase(Locale.US)
            return when (brand) {
                "heic", "heix", "hevc", "hevx", "mif1", "msf1" -> "HEIC/HEIF"
                "avif", "avis" -> "AVIF"
                "isom", "iso2", "mp41", "mp42", "m4v ", "m4a ", "qt  ", "3gp4", "3gp5", "avc1" -> "MP4/MOV"
                else -> "MP4/MOV"
            }
        }

        // Video & Audio containers
        if (b0 == 0x1A && b1 == 0x45 && b2 == 0xDF && b3 == 0xA3) return "MKV/WEBM"
        if (ascii(0, 4) == "fLaC") return "FLAC"
        if (ascii(0, 4) == "OggS") return "OGG"
        if (ascii(0, 3) == "ID3" || (b0 == 0xFF && (b1 == 0xFB || b1 == 0xF3 || b1 == 0xF2))) return "MP3"

        // Archives & Packages
        if (b0 == 0x50 && b1 == 0x4B && (
                (b2 == 0x03 && b3 == 0x04) ||
                (b2 == 0x05 && b3 == 0x06) ||
                (b2 == 0x07 && b3 == 0x08)
            )
        ) return "ZIP/APK"
        if (b0 == 0x52 && b1 == 0x61 && b2 == 0x72 && b3 == 0x21 && b(4) == 0x1A && b(5) == 0x07) return "RAR"
        if (b0 == 0x37 && b1 == 0x7A && b2 == 0xBC && b3 == 0xAF && b(4) == 0x27 && b(5) == 0x1C) return "7Z"
        if (b0 == 0x1F && b1 == 0x8B && b2 == 0x08) return "GZIP"
        if (ascii(0, 3) == "BZh" && b3 in 0x31..0x39) return "BZIP2"
        if (b0 == 0xFD && b1 == 0x37 && b2 == 0x7A && b3 == 0x58 && b(4) == 0x5A && b(5) == 0x00) return "XZ"

        // Documents, Databases & Fonts
        if (b0 == 0x25 && b1 == 0x50 && b2 == 0x44 && b3 == 0x46) return "PDF"
        if (len >= 16 && ascii(0, 15) == "SQLite format 3") return "SQLITE"
        if (ascii(0, 5) == "{\\rtf") return "RTF"
        if (ascii(0, 4) == "wOF2") return "WOFF2"

        // Executables & Android Bytecode
        if (ascii(0, 4) == "dex\n") return "DEX"
        if (b0 == 0x7F && b1 == 0x45 && b2 == 0x4C && b3 == 0x46) return "ELF"
        if (b0 == 0x4D && b1 == 0x5A) return "EXE/PE"

        return null
    }

    /**
     * Checks whether a file's declared extension conflicts with its actual binary magic bytes.
     * Returns `(isMisnamed, detectedMagicType)`.
     */
    fun isMisnamedFile(file: File, declaredExtension: String): Pair<Boolean, String?> {
        val ext = declaredExtension.trim().lowercase(Locale.US).removePrefix(".")
        if (ext.isBlank()) return false to null
        val detected = getFileTypeFromMagicBytes(file) ?: return false to null
        val misnamed = isExtensionMismatched(ext, detected)
        return misnamed to detected
    }

    fun isExtensionMismatched(declaredExtLower: String, detectedMagicType: String): Boolean {
        val ext = declaredExtLower.lowercase(Locale.US)
        return when (detectedMagicType) {
            "ZIP/APK" -> ext !in ZIP_COMPATIBLE_EXTENSIONS && ext in MEDIA_DOC_SENSITIVE_EXTS
            "RAR", "7Z", "GZIP", "BZIP2", "XZ" -> ext !in ARCHIVE_EXTENSIONS && ext in MEDIA_DOC_SENSITIVE_EXTS
            "PDF" -> ext !in PDF_EXTENSIONS && (ext in JPEG_EXTENSIONS || ext in PNG_EXTENSIONS || ext in GIF_EXTENSIONS || ext == "zip" || ext == "apk")
            "JPEG" -> ext !in JPEG_EXTENSIONS && (ext in PDF_EXTENSIONS || ext == "zip" || ext == "apk")
            "PNG" -> ext !in PNG_EXTENSIONS && (ext in PDF_EXTENSIONS || ext == "zip" || ext == "apk")
            "WEBP" -> ext !in WEBP_EXTENSIONS && (ext in PDF_EXTENSIONS || ext == "zip" || ext == "apk")
            "HEIC/HEIF" -> ext !in HEIC_EXTENSIONS && (ext in PDF_EXTENSIONS || ext == "zip" || ext == "apk")
            "AVIF" -> ext !in AVIF_EXTENSIONS && (ext in PDF_EXTENSIONS || ext == "zip" || ext == "apk")
            "MP4/MOV" -> ext !in MP4_EXTENSIONS && (ext in JPEG_EXTENSIONS || ext in PNG_EXTENSIONS || ext in PDF_EXTENSIONS || ext == "apk")
            "MKV/WEBM" -> ext !in MKV_EXTENSIONS && (ext in JPEG_EXTENSIONS || ext in PNG_EXTENSIONS || ext in PDF_EXTENSIONS || ext == "apk")
            "SQLITE" -> ext !in SQLITE_EXTENSIONS && ext in MEDIA_DOC_SENSITIVE_EXTS
            "DEX", "ELF", "EXE/PE" -> ext in MEDIA_DOC_SENSITIVE_EXTS
            else -> false
        }
    }
}
