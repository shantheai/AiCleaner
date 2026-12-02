package com.example.security

import com.example.domain.model.LinkSanitizeResult
import com.example.domain.model.ScannedFile
import com.example.domain.model.SuspiciousPayloadFinding
import java.io.File
import java.io.RandomAccessFile
import java.net.URI
import java.net.URLDecoder

/**
 * 100% Offline Privacy & Threat Analyzers (Zero Internet Permission):
 * 1. Offline Link Tracker Stripper — strips 55+ tracking query parameters, Amazon /ref= tails,
 *    and unwraps common social redirect wrappers (l.facebook.com, l.instagram.com, google.com/url).
 * 2. Hidden Payload / Polyglot & Extension-Spoof File Detector — reads binary magic bytes &
 *    image EOF trailers (JPEG FF D9 / PNG IEND) to flag spoofed extensions, double-extension lures,
 *    and appended ZIP/RAR/ELF/DEX polyglot payloads.
 */
object OfflinePrivacyAnalyzers {

    // Unambiguously tracking-only query parameters across all domains
    private val TRACKING_EXACT_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid",
        "igshid", "igsh", "ref_src", "ref_url", "referrer",
        "mc_cid", "mc_eid", "spm", "scm", "ved", "ei",
        "_hsenc", "_hsmi", "hsctatracking", "mkt_tok", "vero_id", "vero_conv",
        "wickedid", "rb_clickid", "oly_anon_id", "oly_enc_id", "epik", "pin_unauth",
        "tt_medium", "tt_content", "is_from_webapp", "sender_device", "web_id",
        "linkcode", "camp", "creative", "creativeasin", "pd_rd_w", "pd_rd_r",
        "pd_rd_wg", "pf_rd_p", "pf_rd_r", "pf_rd_s", "pf_rd_t", "pf_rd_i",
        "sprefix", "crid", "dib", "dib_tag", "content-id",
        "trk", "trkid", "lipi", "licu", "midtoken", "mide", "share_id", "app_clickref"
    )

    // Generic parameter names that are functional on many sites (?s= search, ?t= YouTube timestamp, ?ref= git branch)
    // and should ONLY be stripped on specific domains where they act as share trackers.
    private fun isHostScopedTracker(hostLower: String, key: String): Boolean {
        return when (key) {
            "s", "t" -> hostLower == "x.com" || hostLower.endsWith(".x.com") ||
                hostLower == "twitter.com" || hostLower.endsWith(".twitter.com")
            "si", "feature", "pp" -> hostLower.contains("youtube.com") || hostLower == "youtu.be" ||
                hostLower.contains("spotify.com")
            "tag", "ref", "th", "sr", "psc", "qid" -> hostLower.contains("amazon.") || hostLower == "amzn.to"
            "source", "ot" -> hostLower.contains("google.") || hostLower.contains("medium.com") ||
                hostLower.contains("reddit.com")
            else -> false
        }
    }

    private val TRACKING_PREFIXES = listOf(
        "utm_", "ga_", "hsa_", "pk_", "mtm_", "matomo_", "piwik_", "mc_", "oly_", "pd_rd_", "pf_rd_"
    )

    private val DOUBLE_EXT_DANGER = listOf(
        ".pdf.apk", ".jpg.apk", ".jpeg.apk", ".png.apk", ".mp4.apk", ".doc.apk", ".docx.apk",
        ".pdf.exe", ".jpg.exe", ".png.exe", ".doc.exe", ".mp3.exe", ".pdf.scr", ".jpg.bat"
    )

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private val DOC_EXTS = setOf("pdf", "txt", "csv", "doc", "docx")

    /**
     * Extracts the first HTTP(S) URL from shared text (e.g., WhatsApp/X/Instagram share intent),
     * unwraps known redirectors, removes Amazon `/ref=...` tails, and strips tracking query params.
     */
    fun sanitizeLink(rawInput: String): LinkSanitizeResult {
        val trimmed = rawInput.trim()
        val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        val extracted = urlRegex.find(trimmed)?.value ?: trimmed
        if (!extracted.startsWith("http://", ignoreCase = true) &&
            !extracted.startsWith("https://", ignoreCase = true)
        ) {
            return LinkSanitizeResult(
                originalInput = trimmed,
                cleanedUrl = trimmed,
                removedParams = emptyList(),
                unwrappedRedirect = false,
                hadTrackers = false
            )
        }

        val removed = mutableListOf<String>()
        var workingUrl = extracted
        var unwrapped = false

        // 1. Unwrap common tracking redirectors (l.facebook.com, l.instagram.com, google.com/url)
        try {
            val uri = URI(workingUrl)
            val host = uri.host?.lowercase().orEmpty()
            val path = uri.path.orEmpty()
            val query = uri.rawQuery.orEmpty()
            if (host.endsWith("facebook.com") && host.startsWith("l.") ||
                host.endsWith("instagram.com") && host.startsWith("l.")
            ) {
                val inner = extractQueryParam(query, "u")
                if (inner != null && inner.startsWith("http", ignoreCase = true)) {
                    workingUrl = inner
                    unwrapped = true
                    removed.add("redirect:$host")
                }
            } else if (host.contains("google.") && path == "/url") {
                val inner = extractQueryParam(query, "q") ?: extractQueryParam(query, "url")
                if (inner != null && inner.startsWith("http", ignoreCase = true)) {
                    workingUrl = inner
                    unwrapped = true
                    removed.add("redirect:google/url")
                }
            }
        } catch (_: Exception) {
        }

        // 2. Strip Amazon /ref=... path tracking segment & query tracking parameters
        val cleaned = try {
            val uri = URI(workingUrl)
            var cleanPath = uri.rawPath.orEmpty()
            val refIdx = cleanPath.indexOf("/ref=")
            if (refIdx >= 0) {
                removed.add("path:/ref=")
                cleanPath = cleanPath.substring(0, refIdx)
            }

            val hostLower = uri.host?.lowercase().orEmpty()
            val rawQuery = uri.rawQuery
            val keptParams = mutableListOf<String>()
            if (!rawQuery.isNullOrBlank()) {
                for (pair in rawQuery.split('&')) {
                    if (pair.isBlank()) continue
                    val key = pair.substringBefore('=').lowercase()
                    val isTracker = key in TRACKING_EXACT_PARAMS ||
                        isHostScopedTracker(hostLower, key) ||
                        TRACKING_PREFIXES.any { key.startsWith(it) }
                    if (isTracker) {
                        removed.add(key)
                    } else {
                        keptParams.add(pair)
                    }
                }
            }

            buildString {
                append(uri.scheme ?: "https")
                append("://")
                if (!uri.rawAuthority.isNullOrBlank()) append(uri.rawAuthority)
                append(cleanPath)
                if (keptParams.isNotEmpty()) {
                    append('?')
                    append(keptParams.joinToString("&"))
                }
                if (!uri.rawFragment.isNullOrBlank()) {
                    append('#')
                    append(uri.rawFragment)
                }
            }
        } catch (_: Exception) {
            workingUrl
        }

        return LinkSanitizeResult(
            originalInput = trimmed,
            cleanedUrl = cleaned,
            removedParams = removed.distinct(),
            unwrappedRedirect = unwrapped,
            hadTrackers = removed.isNotEmpty()
        )
    }

    private fun extractQueryParam(rawQuery: String, keyName: String): String? {
        for (pair in rawQuery.split('&')) {
            val k = pair.substringBefore('=')
            if (k.equals(keyName, ignoreCase = true) && pair.contains('=')) {
                return try {
                    URLDecoder.decode(pair.substringAfter('='), "UTF-8")
                } catch (_: Exception) {
                    pair.substringAfter('=')
                }
            }
        }
        return null
    }

    /**
     * Scans accessible files on local storage for:
     * 1. Double-extension lure names (e.g., invoice.pdf.apk)
     * 2. Extension spoofing (declared .jpg/.png/.pdf whose actual magic header is ELF/DEX/PE/ZIP)
     * 3. Image polyglot hidden trailers (ZIP/RAR/7z/large payload appended after JPEG EOI or PNG IEND)
     */
    fun scanFilesForHiddenPayloads(
        files: List<ScannedFile>,
        maxFilesToInspect: Int = 250
    ): List<SuspiciousPayloadFinding> {
        val findings = mutableListOf<SuspiciousPayloadFinding>()
        var inspected = 0

        for (f in files) {
            val lowerName = f.name.lowercase()
            // 1. Double-extension lure check (instant, no disk I/O needed)
            val matchedDoubleExt = DOUBLE_EXT_DANGER.firstOrNull { lowerName.endsWith(it) }
            if (matchedDoubleExt != null) {
                findings.add(
                    SuspiciousPayloadFinding(
                        file = f,
                        severity = "HIGH",
                        findingType = "Double-Extension Lure",
                        detail = "Filename ends with deceptive double extension '$matchedDoubleExt'."
                    )
                )
                continue
            }

            val path = f.absolutePath ?: continue
            val ext = f.extension.lowercase()
            if (ext !in IMAGE_EXTS && ext !in DOC_EXTS) continue
            if (inspected >= maxFilesToInspect) continue

            val diskFile = File(path)
            if (!diskFile.exists() || !diskFile.isFile || diskFile.length() < 16L) continue
            inspected++

            inspectBinaryMagicAndTrailer(f, diskFile)?.let { findings.add(it) }
        }

        return findings.sortedByDescending { if (it.severity == "HIGH") 2 else 1 }
    }

    fun inspectBinaryMagicAndTrailer(scanned: ScannedFile, file: File): SuspiciousPayloadFinding? {
        return try {
            val ext = scanned.extension.lowercase()
            val len = file.length()
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(16)
                val read = raf.read(header)
                if (read < 8) return null

                val actualType = detectMagicType(header)

                // Check extension spoofing: executable/archive masquerading as image or PDF/text
                if (actualType in setOf("ELF Executable", "Android DEX", "Windows PE/EXE")) {
                    return SuspiciousPayloadFinding(
                        file = scanned,
                        severity = "HIGH",
                        findingType = "Extension Spoofing",
                        detail = "File claims to be .${ext.uppercase()} but binary header is $actualType."
                    )
                }
                if (actualType == "ZIP / APK Archive" && (ext in IMAGE_EXTS || ext == "pdf" || ext == "txt")) {
                    return SuspiciousPayloadFinding(
                        file = scanned,
                        severity = "HIGH",
                        findingType = "Spoofed Archive / APK",
                        detail = "File uses .${ext.uppercase()} extension but starts with PK\\x03\\x04 (ZIP/APK archive header)."
                    )
                }

                // Check JPEG polyglot trailing payload after EOI (FF D9) via chunked backwards scan (up to 1 MB)
                if ((ext == "jpg" || ext == "jpeg") && actualType == "JPEG Image" && len > 4096L) {
                    val eoiPos = findLastJpegEoiInFile(raf, len, maxScanBytes = 1024L * 1024L)
                    if (eoiPos >= 0L) {
                        val trailingStart = eoiPos + 2L
                        val trailingBytes = (len - trailingStart).coerceAtLeast(0L)
                        if (trailingBytes > 4L) {
                            val probeLen = minOf(trailingBytes, 65_536L).toInt()
                            val probe = ByteArray(probeLen)
                            raf.seek(trailingStart)
                            raf.readFully(probe)
                            val hasEmbeddedArchive = containsArchiveMagic(probe, 0)
                            if (hasEmbeddedArchive) {
                                return SuspiciousPayloadFinding(
                                    file = scanned,
                                    severity = "HIGH",
                                    findingType = "JPEG Polyglot Payload",
                                    detail = "Hidden ZIP/RAR/7z archive signature detected after JPEG End-Of-Image marker ($trailingBytes trailing bytes)."
                                )
                            } else if (trailingBytes > 32 * 1024L) {
                                return SuspiciousPayloadFinding(
                                    file = scanned,
                                    severity = "MEDIUM",
                                    findingType = "Large Hidden Trailing Data",
                                    detail = "${trailingBytes / 1024} KB of unexpected trailing data found after JPEG EOI marker (FF D9)."
                                )
                            }
                        }
                    }
                }

                // Check PNG polyglot trailing payload after IEND chunk
                if (ext == "png" && actualType == "PNG Image" && len > 4096L) {
                    val tailSize = minOf(len, 65_536L).toInt()
                    val tail = ByteArray(tailSize)
                    raf.seek(len - tailSize)
                    raf.readFully(tail)
                    val iendEnd = findPngIendEnd(tail)
                    if (iendEnd >= 0) {
                        val trailingBytes = tailSize - iendEnd
                        if (containsArchiveMagic(tail, iendEnd)) {
                            return SuspiciousPayloadFinding(
                                file = scanned,
                                severity = "HIGH",
                                findingType = "PNG Polyglot Payload",
                                detail = "Hidden archive header detected appended after PNG IEND chunk ($trailingBytes trailing bytes)."
                            )
                        } else if (trailingBytes > 32 * 1024) {
                            return SuspiciousPayloadFinding(
                                file = scanned,
                                severity = "MEDIUM",
                                findingType = "Trailing PNG Data",
                                detail = "${trailingBytes / 1024} KB of extra trailing bytes detected after PNG IEND chunk."
                            )
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun detectMagicType(header: ByteArray): String {
        if (header.size < 4) return "Unknown"
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        return when {
            b0 == 0x7F && b1 == 0x45 && b2 == 0x4C && b3 == 0x46 -> "ELF Executable"
            b0 == 0x64 && b1 == 0x65 && b2 == 0x78 && b3 == 0x0A -> "Android DEX"
            b0 == 0x4D && b1 == 0x5A -> "Windows PE/EXE"
            b0 == 0x50 && b1 == 0x4B && (b2 == 0x03 || b2 == 0x05) -> "ZIP / APK Archive"
            b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF -> "JPEG Image"
            b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47 -> "PNG Image"
            b0 == 0x25 && b1 == 0x50 && b2 == 0x44 && b3 == 0x46 -> "PDF Document"
            else -> "Other"
        }
    }

    private fun findLastJpegEoiInFile(raf: RandomAccessFile, fileLen: Long, maxScanBytes: Long): Long {
        val chunkSize = 65_536
        val minOffset = (fileLen - maxScanBytes).coerceAtLeast(0L)
        var cursorEnd = fileLen
        val buf = ByteArray(chunkSize + 1)
        while (cursorEnd > minOffset) {
            val start = (cursorEnd - chunkSize).coerceAtLeast(minOffset)
            // Overlap by 1 byte with next chunk so FF D9 split across boundary is never missed
            val readLen = ((cursorEnd + if (cursorEnd < fileLen) 1L else 0L) - start).toInt()
            raf.seek(start)
            raf.readFully(buf, 0, readLen)
            for (i in readLen - 2 downTo 0) {
                if ((buf[i].toInt() and 0xFF) == 0xFF && (buf[i + 1].toInt() and 0xFF) == 0xD9) {
                    return start + i
                }
            }
            cursorEnd = start
        }
        return -1L
    }

    private fun findPngIendEnd(buf: ByteArray): Int {
        // PNG IEND chunk signature: 49 45 4E 44 AE 42 60 82
        val sig = intArrayOf(0x49, 0x45, 0x4E, 0x44, 0xAE, 0x42, 0x60, 0x82)
        for (i in 0..(buf.size - sig.size)) {
            var ok = true
            for (j in sig.indices) {
                if ((buf[i + j].toInt() and 0xFF) != sig[j]) {
                    ok = false
                    break
                }
            }
            if (ok) return i + sig.size
        }
        return -1
    }

    private fun containsArchiveMagic(buf: ByteArray, startOffset: Int): Boolean {
        if (startOffset < 0 || startOffset >= buf.size - 4) return false
        for (i in startOffset until buf.size - 4) {
            val b0 = buf[i].toInt() and 0xFF
            val b1 = buf[i + 1].toInt() and 0xFF
            val b2 = buf[i + 2].toInt() and 0xFF
            val b3 = buf[i + 3].toInt() and 0xFF
            // PK\x03\x04 (ZIP/APK), Rar! (RAR), 7z\xBC\xAF (7-Zip)
            if ((b0 == 0x50 && b1 == 0x4B && b2 == 0x03 && b3 == 0x04) ||
                (b0 == 0x52 && b1 == 0x61 && b2 == 0x72 && b3 == 0x21) ||
                (b0 == 0x37 && b1 == 0x7A && b2 == 0xBC && b3 == 0xAF)
            ) {
                return true
            }
        }
        return false
    }
}
