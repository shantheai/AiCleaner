package com.example.security

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * NEW-20: 100% Offline RFC 6238 TOTP Authenticator Generator & `otpauth://` URI Parser.
 * Pure Kotlin — requires zero network access and zero third-party crypto dependencies.
 */
object OfflineTotpGenerator {

    data class ParsedOtpAuth(
        val issuer: String,
        val accountLabel: String,
        val secretBase32: String,
        val periodSec: Int = 30,
        val digits: Int = 6
    )

    fun generateCode(
        secretBase32: String,
        timeMillis: Long = System.currentTimeMillis(),
        periodSec: Int = 30,
        digits: Int = 6
    ): String {
        val keyBytes = decodeBase32(secretBase32)
        if (keyBytes.isEmpty()) return "------"
        val counter = (timeMillis / 1000L) / periodSec.coerceAtLeast(1)
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()

        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(counterBytes)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary =
            ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)

        val mod = 10.0.pow(digits.coerceIn(6, 8)).toInt()
        val otp = binary % mod
        return otp.toString().padStart(digits.coerceIn(6, 8), '0')
    }

    fun secondsRemaining(
        timeMillis: Long = System.currentTimeMillis(),
        periodSec: Int = 30
    ): Int {
        val p = periodSec.coerceAtLeast(1)
        val elapsed = ((timeMillis / 1000L) % p).toInt()
        return p - elapsed
    }

    /**
     * Parses `otpauth://totp/Issuer:user@example.com?secret=BASE32&issuer=Issuer&digits=6&period=30`
     */
    fun parseOtpAuthUri(raw: String): ParsedOtpAuth? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("otpauth://totp/", ignoreCase = true)) return null
        val afterScheme = trimmed.substring("otpauth://totp/".length)
        val qIdx = afterScheme.indexOf('?')
        if (qIdx < 0) return null

        val labelRaw = java.net.URLDecoder.decode(afterScheme.substring(0, qIdx), "UTF-8")
        val queryStr = afterScheme.substring(qIdx + 1)
        val params = queryStr.split('&').mapNotNull { pair ->
            val eq = pair.indexOf('=')
            if (eq <= 0) null
            else pair.substring(0, eq).lowercase() to java.net.URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
        }.toMap()

        val secret = params["secret"]?.replace(" ", "")?.uppercase()?.trim().orEmpty()
        if (secret.length < 8 || decodeBase32(secret).isEmpty()) return null

        val colonIdx = labelRaw.indexOf(':')
        val labelIssuer = if (colonIdx > 0) labelRaw.substring(0, colonIdx).trim() else ""
        val account = if (colonIdx > 0) labelRaw.substring(colonIdx + 1).trim() else labelRaw.trim()
        val issuer = params["issuer"]?.takeIf { it.isNotBlank() } ?: labelIssuer.ifBlank { "Offline 2FA" }
        val period = params["period"]?.toIntOrNull()?.coerceIn(15, 120) ?: 30
        val digits = params["digits"]?.toIntOrNull()?.coerceIn(6, 8) ?: 6

        return ParsedOtpAuth(
            issuer = issuer,
            accountLabel = account.ifBlank { "Account" },
            secretBase32 = secret,
            periodSec = period,
            digits = digits
        )
    }

    fun decodeBase32(input: String): ByteArray {
        val cleaned = input.uppercase().replace("=", "").replace(" ", "").replace("-", "")
        if (cleaned.isEmpty()) return ByteArray(0)
        val out = ArrayList<Byte>(cleaned.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0

        for (ch in cleaned) {
            val value = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in '2'..'7' -> ch - '2' + 26
                else -> return ByteArray(0)
            }
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
