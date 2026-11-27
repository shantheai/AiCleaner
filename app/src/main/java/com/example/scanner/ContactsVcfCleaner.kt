package com.example.scanner

import com.example.domain.model.VcfAnalysisResult
import com.example.domain.model.VcfContactEntry

/**
 * Zero-Permission Contacts Cleaner (.vcf vCard Processor):
 * Works completely via user-selected .vcf exports/imports through Android SAF —
 * requires ZERO READ_CONTACTS or WRITE_CONTACTS permissions!
 *
 * Detects:
 * - Duplicate phone numbers (normalized digits)
 * - Duplicate contact names
 * - Empty contacts (no phone number & no email)
 * Merges duplicates into a clean ready-to-reimport .vcf file.
 */
object ContactsVcfCleaner {

    fun analyzeAndDeduplicate(rawVcf: String, sourceLabel: String = "contacts.vcf"): VcfAnalysisResult {
        val blocks = splitVCardBlocks(rawVcf)
        if (blocks.isEmpty()) {
            return VcfAnalysisResult(sourceLabel = sourceLabel)
        }

        val parsed = blocks.map { parseCard(it) }
        val seenPhones = HashSet<String>()
        val seenNames = HashSet<String>()

        var duplicatePhones = 0
        var duplicateNames = 0
        var emptyContacts = 0
        val keptCards = mutableListOf<VcfContactEntry>()

        for (entry in parsed) {
            if (entry.phones.isEmpty() && entry.emails.isEmpty()) {
                emptyContacts++
                continue
            }

            val normalizedPhones = entry.phones.map { normalizePhone(it) }.filter { it.length >= 6 }
            val normalizedName = entry.fullName.trim().lowercase()

            val hasDupPhone = normalizedPhones.isNotEmpty() && normalizedPhones.any { it in seenPhones }
            val hasDupName = normalizedPhones.isEmpty() && normalizedName.isNotBlank() && normalizedName in seenNames

            when {
                hasDupPhone -> duplicatePhones++
                hasDupName -> duplicateNames++
                else -> {
                    keptCards.add(entry)
                    normalizedPhones.forEach { seenPhones.add(it) }
                    if (normalizedName.isNotBlank()) seenNames.add(normalizedName)
                }
            }
        }

        val cleanedVcf = keptCards.joinToString("\r\n") { it.rawCard.trim() } +
            if (keptCards.isNotEmpty()) "\r\n" else ""

        return VcfAnalysisResult(
            sourceLabel = sourceLabel,
            totalContacts = parsed.size,
            duplicateNumberCount = duplicatePhones,
            duplicateNameCount = duplicateNames,
            emptyContactCount = emptyContacts,
            uniqueMergedCount = keptCards.size,
            cleanedVcfContent = cleanedVcf
        )
    }

    private fun splitVCardBlocks(raw: String): List<String> {
        val result = mutableListOf<String>()
        val lines = raw.replace("\r\n", "\n").split('\n')
        var current = StringBuilder()
        var inCard = false

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.equals("BEGIN:VCARD", ignoreCase = true)) {
                current = StringBuilder()
                inCard = true
            }
            if (inCard) {
                current.append(line).append("\r\n")
            }
            if (trimmed.equals("END:VCARD", ignoreCase = true) && inCard) {
                result.add(current.toString())
                inCard = false
            }
        }
        return result
    }

    private fun parseCard(block: String): VcfContactEntry {
        var fullName = ""
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()

        block.replace("\r\n", "\n").split('\n').forEach { line ->
            val trimmed = line.trim()
            val colonIdx = trimmed.indexOf(':')
            if (colonIdx <= 0) return@forEach
            val key = trimmed.substring(0, colonIdx).uppercase()
            val value = trimmed.substring(colonIdx + 1).trim()
            if (value.isBlank()) return@forEach

            when {
                key == "FN" || key.startsWith("FN;") -> fullName = value
                (key == "N" || key.startsWith("N;")) && fullName.isBlank() -> {
                    fullName = value.split(';').filter { it.isNotBlank() }.reversed().joinToString(" ")
                }
                key == "TEL" || key.startsWith("TEL;") -> phones.add(value)
                key == "EMAIL" || key.startsWith("EMAIL;") -> emails.add(value)
            }
        }
        return VcfContactEntry(rawCard = block, fullName = fullName, phones = phones, emails = emails)
    }

    private fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}
