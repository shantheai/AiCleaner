package com.example.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PART 8 (P0-6) Security Engines Unit Tests:
 * - DuressPinManager (PBKDF2WithHmacSHA256 zero-knowledge PIN hashing & isolation)
 * - OfflineTotpGenerator (RFC 6238 TOTP generation, Base32 decoding, otpauth:// parser)
 * - SecureClipboardManager (OTP clipboard detection)
 */
class SecurityEnginesUnitTest {

    @Test
    fun pbkdf2PinHash_verifiesMatchingPinAndRejectsWrongPin() {
        val salt = DuressPinManager.generateSalt()
        val hash = DuressPinManager.derivePinHash("246810", salt, iterations = 10_000)

        assertTrue(DuressPinManager.verifyHash("246810", salt, hash, iterations = 10_000))
        assertFalse(DuressPinManager.verifyHash("246811", salt, hash, iterations = 10_000))
        assertFalse(DuressPinManager.verifyHash("", salt, hash, iterations = 10_000))
    }

    @Test
    fun pbkdf2PinHash_primaryAndDuressSaltsProduceDistinctHashes() {
        val saltA = DuressPinManager.generateSalt()
        val saltB = DuressPinManager.generateSalt()
        val hashPrimary = DuressPinManager.derivePinHash("1234", saltA, iterations = 5_000)
        val hashDuress = DuressPinManager.derivePinHash("9999", saltB, iterations = 5_000)
        val hashSamePinDifferentSalt = DuressPinManager.derivePinHash("1234", saltB, iterations = 5_000)

        assertFalse(hashPrimary.contentEquals(hashDuress))
        assertFalse(hashPrimary.contentEquals(hashSamePinDifferentSalt))
    }

    @Test
    fun offlineTotp_matchesRfc6238TestVectorAtTime59Seconds() {
        // RFC 6238 Appendix B SHA1 secret "12345678901234567890" -> Base32: GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ
        // At T = 59s (counter = 1), 8-digit TOTP is 94287082, 6-digit TOTP is 287082.
        val rfcSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val code8 = OfflineTotpGenerator.generateCode(
            secretBase32 = rfcSecret,
            timeMillis = 59_000L,
            periodSec = 30,
            digits = 8
        )
        val code6 = OfflineTotpGenerator.generateCode(
            secretBase32 = rfcSecret,
            timeMillis = 59_000L,
            periodSec = 30,
            digits = 6
        )

        assertEquals("94287082", code8)
        assertEquals("287082", code6)
    }

    @Test
    fun offlineTotp_parsesValidOtpAuthUriAndRejectsInvalidOnes() {
        val uri = "otpauth://totp/GitHub:dev%40example.com?secret=JBSWY3DPEHPK3PXP&issuer=GitHub&digits=6&period=30"
        val parsed = OfflineTotpGenerator.parseOtpAuthUri(uri)

        assertNotNull(parsed)
        assertEquals("GitHub", parsed?.issuer)
        assertEquals("dev@example.com", parsed?.accountLabel)
        assertEquals("JBSWY3DPEHPK3PXP", parsed?.secretBase32)
        assertEquals(6, parsed?.digits)
        assertEquals(30, parsed?.periodSec)

        assertNull(OfflineTotpGenerator.parseOtpAuthUri("https://example.com/not-otp"))
        assertNull(OfflineTotpGenerator.parseOtpAuthUri("otpauth://totp/Test?secret=INVALID!!"))
    }

    @Test
    fun offlineTotp_secondsRemainingAlwaysWithinPeriod() {
        val rem = OfflineTotpGenerator.secondsRemaining(timeMillis = 45_000L, periodSec = 30)
        assertEquals(15, rem)
        assertNotEquals(0, OfflineTotpGenerator.secondsRemaining(timeMillis = 60_000L, periodSec = 30))
    }

    @Test
    fun secureClipboard_detectsOtpStringsAccurately() {
        assertTrue(SecureClipboardManager.looksLikeOtpString("482910"))
        assertTrue(SecureClipboardManager.looksLikeOtpString("1234"))
        assertTrue(SecureClipboardManager.looksLikeOtpString("Your bank OTP is 987654. Do not share."))
        assertTrue(SecureClipboardManager.looksLikeOtpString("Verification code: 554433"))

        assertFalse(SecureClipboardManager.looksLikeOtpString("Hello world"))
        assertFalse(SecureClipboardManager.looksLikeOtpString("Meeting at 10am tomorrow"))
        assertFalse(SecureClipboardManager.looksLikeOtpString(null))
        assertFalse(SecureClipboardManager.looksLikeOtpString(""))
    }
}
