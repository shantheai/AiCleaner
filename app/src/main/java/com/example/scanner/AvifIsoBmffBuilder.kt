package com.example.scanner

import com.example.domain.model.PhotoCompressionFormat
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/**
 * Pure-Kotlin ISO-BMFF (.avif) still-image container builder & capability resolver.
 *
 * Wraps a single AV1 keyframe OBU bitstream (produced by Android 14+ MediaCodec "video/av01")
 * in a MIAF/AVIF-compliant ISO Base Media File Format container:
 *   ftyp ("avif" / "mif1" / "miaf" / "MA1B")
 *   meta (hdlr "pict", pitm, iinf/infe "av01", iprp[ipco(ispe, pixi, av1C), ipma], iloc)
 *   mdat (raw AV1 OBU frame payload)
 *
 * Zero external dependencies, 16 KB page-size safe, and 100% pure-JVM unit testable.
 */
object AvifIsoBmffBuilder {

    const val MIN_AVIF_SDK_INT = 34 // Android 14 (UPSIDE_DOWN_CAKE)

    data class EffectiveFormatResolution(
        val effectiveFormat: PhotoCompressionFormat,
        val didFallbackToWebP: Boolean,
        val statusNote: String
    )

    fun resolveEffectiveFormat(
        requested: PhotoCompressionFormat,
        sdkInt: Int,
        hasAv1Encoder: Boolean
    ): EffectiveFormatResolution {
        if (requested != PhotoCompressionFormat.AVIF) {
            return EffectiveFormatResolution(
                effectiveFormat = requested,
                didFallbackToWebP = false,
                statusNote = requested.subtitle
            )
        }
        return if (sdkInt >= MIN_AVIF_SDK_INT && hasAv1Encoder) {
            EffectiveFormatResolution(
                effectiveFormat = PhotoCompressionFormat.AVIF,
                didFallbackToWebP = false,
                statusNote = "Native AV1 encoder available • encoding AVIF"
            )
        } else {
            val reason = if (sdkInt < MIN_AVIF_SDK_INT) {
                "AVIF requires Android 14+ with AV1 encoder — using WebP automatically"
            } else {
                "No AV1 encoder reported on this device — using WebP automatically"
            }
            EffectiveFormatResolution(
                effectiveFormat = PhotoCompressionFormat.WEBP,
                didFallbackToWebP = true,
                statusNote = reason
            )
        }
    }

    private const val OBU_TYPE_SEQUENCE_HEADER = 1
    private const val AV1C_MARKER_VERSION_BYTE = 0x81

    /**
     * Packages an AV1 single-frame OBU bitstream into a valid ISO-BMFF `.avif` byte array.
     *
     * Automatically ensures an AV1 `OBU_SEQUENCE_HEADER` is present in-band in `mdat` (prepending
     * one extracted from [av1ConfigRecord] or [codecConfigObus] when an encoder omits it from the
     * frame payload) and guarantees a spec-valid `av1C` box record starting with marker/version `0x81`.
     *
     * @param width Pixel width of the encoded still image (must be > 0).
     * @param height Pixel height of the encoded still image (must be > 0).
     * @param av1FrameBytes Raw AV1 OBU frame data from MediaCodec (must be non-empty).
     * @param av1ConfigRecord Optional AV1CodecConfigurationRecord (`av1C` payload) or raw codec-config OBUs.
     * @param codecConfigObus Optional additional raw codec-config OBU bytes emitted via BUFFER_FLAG_CODEC_CONFIG.
     */
    fun buildAvifContainer(
        width: Int,
        height: Int,
        av1FrameBytes: ByteArray,
        av1ConfigRecord: ByteArray? = null,
        codecConfigObus: ByteArray? = null
    ): ByteArray {
        require(width > 0 && height > 0) { "AVIF dimensions must be positive." }
        require(av1FrameBytes.isNotEmpty()) { "AVIF bitstream payload must not be empty." }

        val effectiveFrameBytes = ensureInBandSequenceHeader(
            av1FrameBytes = av1FrameBytes,
            av1ConfigRecord = av1ConfigRecord,
            codecConfigObus = codecConfigObus
        )
        val av1cPayload = normalizeAv1ConfigRecord(
            av1ConfigRecord = av1ConfigRecord,
            codecConfigObus = codecConfigObus
        )

        val ftypBox = buildFtypBox()

        // Two-pass meta construction so iloc base_offset points to exact first byte of mdat payload
        val placeholderMeta = buildMetaBox(
            width = width,
            height = height,
            av1cPayload = av1cPayload,
            mdatPayloadOffset = 0,
            mdatPayloadLength = effectiveFrameBytes.size
        )
        val exactMdatPayloadOffset = ftypBox.size + placeholderMeta.size + 8 // 8 = mdat box header
        val finalMeta = buildMetaBox(
            width = width,
            height = height,
            av1cPayload = av1cPayload,
            mdatPayloadOffset = exactMdatPayloadOffset,
            mdatPayloadLength = effectiveFrameBytes.size
        )
        val mdatBox = wrapBox("mdat", effectiveFrameBytes)

        val out = ByteArrayOutputStream(ftypBox.size + finalMeta.size + mdatBox.size)
        out.write(ftypBox)
        out.write(finalMeta)
        out.write(mdatBox)
        return out.toByteArray()
    }

    /**
     * Inspects an AV1 OBU bitstream and returns true if an `OBU_SEQUENCE_HEADER` (type 1) is present.
     */
    fun hasSequenceHeaderObu(obuStream: ByteArray): Boolean {
        return findSequenceHeaderObu(obuStream, startOffset = 0) != null
    }

    /**
     * Extracts a size-delimited `OBU_SEQUENCE_HEADER` (type 1) from either a 4-byte-prefixed `av1C`
     * record (`0x81 ...` + configOBUs) or a raw AV1 OBU stream.
     */
    fun extractSequenceHeaderObu(codecConfig: ByteArray?): ByteArray? {
        if (codecConfig == null || codecConfig.isEmpty()) return null
        val firstByte = codecConfig[0].toInt() and 0xFF
        val startOffset = when {
            codecConfig.size > 4 && firstByte == AV1C_MARKER_VERSION_BYTE -> 4
            (firstByte and 0x80) == 0 -> 0
            else -> return null
        }
        return findSequenceHeaderObu(codecConfig, startOffset = startOffset)
    }

    /**
     * Guarantees the AV1 frame payload contains an in-band `OBU_SEQUENCE_HEADER`, prepending one
     * extracted from codec-config when an encoder emits sequence headers only out-of-band.
     */
    fun ensureInBandSequenceHeader(
        av1FrameBytes: ByteArray,
        av1ConfigRecord: ByteArray? = null,
        codecConfigObus: ByteArray? = null
    ): ByteArray {
        if (hasSequenceHeaderObu(av1FrameBytes)) return av1FrameBytes
        val seqHeader = extractSequenceHeaderObu(codecConfigObus)
            ?: extractSequenceHeaderObu(av1ConfigRecord)
            ?: return av1FrameBytes
        val combined = ByteArray(seqHeader.size + av1FrameBytes.size)
        System.arraycopy(seqHeader, 0, combined, 0, seqHeader.size)
        System.arraycopy(av1FrameBytes, 0, combined, seqHeader.size, av1FrameBytes.size)
        return combined
    }

    /**
     * Produces a valid ISO-BMFF `av1C` payload beginning with the 4-byte AV1CodecConfigurationRecord
     * header (`0x81 ...`), wrapping raw codec-config OBUs instead of emitting a malformed `av1C`.
     */
    fun normalizeAv1ConfigRecord(
        av1ConfigRecord: ByteArray? = null,
        codecConfigObus: ByteArray? = null
    ): ByteArray {
        val defaultHeader = byteArrayOf(0x81.toByte(), 0x08, 0x0C, 0x00)
        if (av1ConfigRecord != null && av1ConfigRecord.size >= 4 &&
            (av1ConfigRecord[0].toInt() and 0xFF) == AV1C_MARKER_VERSION_BYTE
        ) {
            if (av1ConfigRecord.size == 4) {
                val extraSeq = extractSequenceHeaderObu(codecConfigObus)
                if (extraSeq != null) {
                    val merged = ByteArray(4 + extraSeq.size)
                    System.arraycopy(av1ConfigRecord, 0, merged, 0, 4)
                    System.arraycopy(extraSeq, 0, merged, 4, extraSeq.size)
                    return merged
                }
            }
            return av1ConfigRecord
        }
        val rawSeq = extractSequenceHeaderObu(codecConfigObus)
            ?: extractSequenceHeaderObu(av1ConfigRecord)
            ?: return defaultHeader
        val wrapped = ByteArray(defaultHeader.size + rawSeq.size)
        System.arraycopy(defaultHeader, 0, wrapped, 0, defaultHeader.size)
        System.arraycopy(rawSeq, 0, wrapped, defaultHeader.size, rawSeq.size)
        return wrapped
    }

    private fun findSequenceHeaderObu(bytes: ByteArray, startOffset: Int): ByteArray? {
        var pos = startOffset
        while (pos < bytes.size) {
            val obuStart = pos
            val header = bytes[pos].toInt() and 0xFF
            if ((header and 0x80) != 0) return null // obu_forbidden_bit must be 0
            val obuType = (header ushr 3) and 0x0F
            val hasExt = (header and 0x04) != 0
            val hasSize = (header and 0x02) != 0
            pos++
            if (hasExt) {
                if (pos >= bytes.size) return null
                pos++
            }
            val payloadStart: Int
            val obuEnd: Int
            if (hasSize) {
                var size = 0L
                var shift = 0
                var lebBytes = 0
                var terminated = false
                while (pos < bytes.size && lebBytes < 8) {
                    val b = bytes[pos].toInt() and 0xFF
                    pos++
                    lebBytes++
                    size = size or ((b and 0x7F).toLong() shl shift)
                    if ((b and 0x80) == 0) {
                        terminated = true
                        break
                    }
                    shift += 7
                }
                if (!terminated || size < 0L || size > (bytes.size - pos).toLong()) return null
                payloadStart = pos
                obuEnd = pos + size.toInt()
            } else {
                payloadStart = pos
                obuEnd = bytes.size
            }

            if (obuType == OBU_TYPE_SEQUENCE_HEADER) {
                return if (hasSize) {
                    bytes.copyOfRange(obuStart, obuEnd)
                } else {
                    // Add obu_has_size_field = 1 + LEB128 size so prepending before a frame is valid
                    val payloadLen = obuEnd - payloadStart
                    val leb = encodeLeb128(payloadLen)
                    val headerLen = payloadStart - obuStart
                    val out = ByteArray(headerLen + leb.size + payloadLen)
                    out[0] = (header or 0x02).toByte()
                    if (hasExt) out[1] = bytes[obuStart + 1]
                    System.arraycopy(leb, 0, out, headerLen, leb.size)
                    System.arraycopy(bytes, payloadStart, out, headerLen + leb.size, payloadLen)
                    out
                }
            }
            if (!hasSize) return null
            pos = obuEnd
        }
        return null
    }

    private fun encodeLeb128(value: Int): ByteArray {
        val baos = ByteArrayOutputStream(4)
        var v = value
        do {
            var b = v and 0x7F
            v = v ushr 7
            if (v != 0) b = b or 0x80
            baos.write(b)
        } while (v != 0)
        return baos.toByteArray()
    }

    private fun buildFtypBox(): ByteArray {
        val baos = ByteArrayOutputStream(32)
        val dos = DataOutputStream(baos)
        dos.writeBytes("avif") // major_brand
        dos.writeInt(0)        // minor_version
        dos.writeBytes("avif") // compatible_brands
        dos.writeBytes("mif1")
        dos.writeBytes("miaf")
        dos.writeBytes("MA1B")
        return wrapBox("ftyp", baos.toByteArray())
    }

    private fun buildMetaBox(
        width: Int,
        height: Int,
        av1cPayload: ByteArray,
        mdatPayloadOffset: Int,
        mdatPayloadLength: Int
    ): ByteArray {
        val hdlr = buildHdlrBox()
        val pitm = buildPitmBox()
        val iinf = buildIinfBox()
        val iprp = buildIprpBox(width, height, av1cPayload)
        val iloc = buildIlocBox(mdatPayloadOffset, mdatPayloadLength)

        val content = ByteArrayOutputStream(hdlr.size + pitm.size + iinf.size + iprp.size + iloc.size)
        content.write(hdlr)
        content.write(pitm)
        content.write(iinf)
        content.write(iprp)
        content.write(iloc)
        return wrapFullBox("meta", version = 0, flags = 0, payload = content.toByteArray())
    }

    private fun buildHdlrBox(): ByteArray {
        val baos = ByteArrayOutputStream(24)
        val dos = DataOutputStream(baos)
        dos.writeInt(0)        // pre_defined
        dos.writeBytes("pict") // handler_type
        dos.writeInt(0)        // reserved[0]
        dos.writeInt(0)        // reserved[1]
        dos.writeInt(0)        // reserved[2]
        dos.writeByte(0)       // null-terminated name
        return wrapFullBox("hdlr", version = 0, flags = 0, payload = baos.toByteArray())
    }

    private fun buildPitmBox(): ByteArray {
        val baos = ByteArrayOutputStream(4)
        val dos = DataOutputStream(baos)
        dos.writeShort(1) // item_ID = 1
        return wrapFullBox("pitm", version = 0, flags = 0, payload = baos.toByteArray())
    }

    private fun buildIinfBox(): ByteArray {
        val infeBaos = ByteArrayOutputStream(20)
        val infeDos = DataOutputStream(infeBaos)
        infeDos.writeShort(1)      // item_ID = 1
        infeDos.writeShort(0)      // item_protection_index = 0
        infeDos.writeBytes("av01") // item_type = av01
        infeDos.writeBytes("Image")
        infeDos.writeByte(0)
        val infeBox = wrapFullBox("infe", version = 2, flags = 0, payload = infeBaos.toByteArray())

        val iinfBaos = ByteArrayOutputStream(2 + infeBox.size)
        val iinfDos = DataOutputStream(iinfBaos)
        iinfDos.writeShort(1) // entry_count = 1
        iinfDos.write(infeBox)
        return wrapFullBox("iinf", version = 0, flags = 0, payload = iinfBaos.toByteArray())
    }

    private fun buildIprpBox(width: Int, height: Int, av1cPayload: ByteArray): ByteArray {
        // Property 1: ispe (Image Spatial Extents)
        val ispeBaos = ByteArrayOutputStream(8)
        val ispeDos = DataOutputStream(ispeBaos)
        ispeDos.writeInt(width)
        ispeDos.writeInt(height)
        val ispeBox = wrapFullBox("ispe", version = 0, flags = 0, payload = ispeBaos.toByteArray())

        // Property 2: pixi (Pixel Information: 3 channels, 8-bit each)
        val pixiBaos = ByteArrayOutputStream(4)
        pixiBaos.write(3)
        pixiBaos.write(8)
        pixiBaos.write(8)
        pixiBaos.write(8)
        val pixiBox = wrapFullBox("pixi", version = 0, flags = 0, payload = pixiBaos.toByteArray())

        // Property 3: av1C (AV1 Codec Configuration Box)
        val av1cBox = wrapBox("av1C", av1cPayload)

        val ipcoContent = ByteArrayOutputStream(ispeBox.size + pixiBox.size + av1cBox.size)
        ipcoContent.write(ispeBox)
        ipcoContent.write(pixiBox)
        ipcoContent.write(av1cBox)
        val ipcoBox = wrapBox("ipco", ipcoContent.toByteArray())

        // ipma: associate item 1 with properties 1 (essential per HEIF/AVIF), 2 (non-essential), 3 (essential)
        val ipmaBaos = ByteArrayOutputStream(16)
        val ipmaDos = DataOutputStream(ipmaBaos)
        ipmaDos.writeInt(1)   // entry_count = 1
        ipmaDos.writeShort(1) // item_ID = 1
        ipmaDos.writeByte(3)  // association_count = 3
        ipmaDos.writeByte(0x81) // prop 1 (ispe), essential=1
        ipmaDos.writeByte(0x02) // prop 2 (pixi), essential=0
        ipmaDos.writeByte(0x83) // prop 3 (av1C), essential=1
        val ipmaBox = wrapFullBox("ipma", version = 0, flags = 0, payload = ipmaBaos.toByteArray())

        val iprpContent = ByteArrayOutputStream(ipcoBox.size + ipmaBox.size)
        iprpContent.write(ipcoBox)
        iprpContent.write(ipmaBox)
        return wrapBox("iprp", iprpContent.toByteArray())
    }

    private fun buildIlocBox(mdatPayloadOffset: Int, mdatPayloadLength: Int): ByteArray {
        val baos = ByteArrayOutputStream(24)
        val dos = DataOutputStream(baos)
        dos.writeByte(0x44) // offset_size=4, length_size=4
        dos.writeByte(0x00) // base_offset_size=0, reserved=0
        dos.writeShort(1)   // item_count = 1
        dos.writeShort(1)   // item_ID = 1
        dos.writeShort(0)   // data_reference_index = 0 (same file)
        dos.writeShort(1)   // extent_count = 1
        dos.writeInt(mdatPayloadOffset)
        dos.writeInt(mdatPayloadLength)
        return wrapFullBox("iloc", version = 0, flags = 0, payload = baos.toByteArray())
    }

    private fun wrapBox(type: String, payload: ByteArray): ByteArray {
        require(type.length == 4)
        val baos = ByteArrayOutputStream(8 + payload.size)
        val dos = DataOutputStream(baos)
        dos.writeInt(8 + payload.size)
        dos.writeBytes(type)
        dos.write(payload)
        return baos.toByteArray()
    }

    private fun wrapFullBox(type: String, version: Int, flags: Int, payload: ByteArray): ByteArray {
        require(type.length == 4)
        val baos = ByteArrayOutputStream(12 + payload.size)
        val dos = DataOutputStream(baos)
        dos.writeInt(12 + payload.size)
        dos.writeBytes(type)
        dos.writeInt(((version and 0xFF) shl 24) or (flags and 0x00FFFFFF))
        dos.write(payload)
        return baos.toByteArray()
    }
}
