package com.example.scanner

import com.example.domain.model.FileCategory
import com.example.domain.model.ScannedFile
import com.example.domain.model.SensitiveDocCandidate
import com.example.domain.model.SensitiveDocKind
import java.util.Locale

/**
 * 100% offline Smart Sensitive Document, ID, Financial, Receipt & OTP Screenshot detector.
 * Classifies important ID/Financial files for 1-tap Protection while flagging temporary
 * OTP/Verification screenshots and old bills/tickets for optional cleanup.
 */
object DocumentIntelligenceAnalyzer {

    private val idKeywords = listOf(
        "aadhaar", "aadhar", "uidai", "pan_card", "pancard", "pan-", "passport",
        "driving", "license", "licence", "voter", "epic", "ssn", "national_id",
        "id_card", "idcard", "birth_cert", "visa", "ration_card", "marksheet", "degree"
    )

    private val financialKeywords = listOf(
        "bank", "statement", "passbook", "itr", "tax", "form16", "salary",
        "payslip", "pay_slip", "cheque", "check", "credit_card", "debit",
        "loan", "emi", "insurance", "policy", "mutual_fund", "demat", "upi_statement"
    )

    private val otpKeywords = listOf(
        "otp", "verify", "verification", "passcode", "2fa", "auth_code",
        "login_code", "confirm_code", "pin_screenshot", "code_"
    )

    private val receiptKeywords = listOf(
        "receipt", "invoice", "bill", "ticket", "boarding", "booking", "pnr",
        "order_", "amazon", "flipkart", "swiggy", "zomato", "uber", "ola",
        "irctc", "flight", "hotel", "gst", "payment_receipt", "upi"
    )

    fun analyze(files: List<ScannedFile>): List<SensitiveDocCandidate> {
        val results = mutableListOf<SensitiveDocCandidate>()
        for (file in files) {
            if (file.category !in setOf(FileCategory.DOCUMENTS, FileCategory.IMAGES, FileCategory.DOWNLOADS)) {
                continue
            }
            val haystack = "${file.name} ${file.folderLabel}".lowercase(Locale.US)

            val idMatch = idKeywords.firstOrNull { haystack.contains(it) }
            if (idMatch != null) {
                results.add(
                    SensitiveDocCandidate(
                        file = file,
                        kind = SensitiveDocKind.ID_CARD,
                        detectedHint = "Matched ID document pattern ('$idMatch') — recommend Protect or Private Vault",
                        recommendedProtect = true
                    )
                )
                continue
            }

            val finMatch = financialKeywords.firstOrNull { haystack.contains(it) }
            if (finMatch != null) {
                results.add(
                    SensitiveDocCandidate(
                        file = file,
                        kind = SensitiveDocKind.FINANCIAL,
                        detectedHint = "Matched financial record pattern ('$finMatch') — recommend Protect",
                        recommendedProtect = true
                    )
                )
                continue
            }

            val otpMatch = otpKeywords.firstOrNull { haystack.contains(it) }
            if (otpMatch != null || (file.isScreenshot && file.sizeBytes < 350_000L && haystack.contains("msg"))) {
                results.add(
                    SensitiveDocCandidate(
                        file = file,
                        kind = SensitiveDocKind.OTP_SCREENSHOT,
                        detectedHint = "Likely temporary OTP / verification screenshot — safe to review & clean",
                        recommendedProtect = false
                    )
                )
                continue
            }

            val receiptMatch = receiptKeywords.firstOrNull { haystack.contains(it) }
            if (receiptMatch != null) {
                results.add(
                    SensitiveDocCandidate(
                        file = file,
                        kind = SensitiveDocKind.RECEIPT_TICKET,
                        detectedHint = "Matched receipt / ticket pattern ('$receiptMatch') — review if still needed",
                        recommendedProtect = false
                    )
                )
            }
        }
        return results.sortedWith(
            compareByDescending<SensitiveDocCandidate> { it.recommendedProtect }
                .thenByDescending { it.file.sizeBytes }
        )
    }
}
