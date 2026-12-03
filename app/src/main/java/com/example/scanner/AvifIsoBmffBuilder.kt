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

    /**
     * Packages an AV1 single-frame OBU bitstream into a valid ISO-BMFF `.avif` byte array.
     *
     * @param width Pixel width of the encoded still image (must be > 0).
     * @param height Pixel height of the encoded still image (must be > 0).
     * @param av1FrameBytes Raw AV1 OBU frame data from MediaCodec (must be non-empty).
     * @param av1ConfigRecord Optional 4+ byte AV1CodecConfigurationRecord (`av1C` payload);
     *        defaults to Main Profile 8-bit 4:2:0 level 4.0 when null/short.
     */
    fun buildAvifContainer(
        width: Int,
        height: Int,
        av1FrameBytes: ByteArray,
        av1ConfigRecord: ByteArray? = null
    ): ByteArray {
        require(width > 0 && height > 0) { "AVIF dimensions must be positive." }
        require(av1FrameBytes.isNotEmpty()) { "AVIF bitstream payload must not be empty." }

        val ftypBox = buildFtypBox()
        val av1cPayload = if (av1ConfigRecord != null && av1ConfigRecord.size >= 4) {
            av1ConfigRecord
        } else {
            // marker=1, version=1 (0x81)
            // seq_profile=0 (Main), seq_level_idx_0=8 (4.0) -> 0x08
            // seq_tier_0=0, high_bitdepth=0, twelve_bit=0, monochrome=0,
            // chroma_subsampling_x=1, chroma_subsampling_y=1, chroma_sample_position=0 -> 0x0C
            // initial_presentation_delay_present=0 -> 0x00
            byteArrayOf(0x81.toByte(), 0x08, 0x0C, 0x00)
        }

        // Two-pass meta construction so iloc base_offset points to exact first byte of mdat payload
        val placeholderMeta = buildMetaBox(
            width = width,
            height = height,
            av1cPayload = av1cPayload,
            mdatPayloadOffset = 0,
            mdatPayloadLength = av1FrameBytes.size
        )
        val exactMdatPayloadOffset = ftypBox.size + placeholderMeta.size + 8 // 8 = mdat box header
        val finalMeta = buildMetaBox(
            width = width,
            height = height,
            av1cPayload = av1cPayload,
            mdatPayloadOffset = exactMdatPayloadOffset,
            mdatPayloadLength = av1FrameBytes.size
        )
        val mdatBox = wrapBox("mdat", av1FrameBytes)

        val out = ByteArrayOutputStream(ftypBox.size + finalMeta.size + mdatBox.size)
        out.write(ftypBox)
        out.write(finalMeta)
        out.write(mdatBox)
        return out.toByteArray()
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

        // ipma: associate item 1 with properties 1 (non-essential), 2 (non-essential), 3 (essential)
        val ipmaBaos = ByteArrayOutputStream(16)
        val ipmaDos = DataOutputStream(ipmaBaos)
        ipmaDos.writeInt(1)   // entry_count = 1
        ipmaDos.writeShort(1) // item_ID = 1
        ipmaDos.writeByte(3)  // association_count = 3
        ipmaDos.writeByte(0x01) // prop 1 (ispe), essential=0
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
