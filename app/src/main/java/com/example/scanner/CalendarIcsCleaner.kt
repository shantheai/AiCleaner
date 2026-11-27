package com.example.scanner

import com.example.domain.model.IcsAnalysisResult

/**
 * NEW-26: Zero-Permission Calendar (.ics iCalendar) Duplicate Event Cleaner via SAF.
 * Requires ZERO READ_CALENDAR / WRITE_CALENDAR permissions.
 * Detects duplicate VEVENT blocks by matching normalized UID or (SUMMARY + DTSTART) and
 * exports a valid cleaned `.ics` file ready for re-import.
 */
object CalendarIcsCleaner {

    fun analyzeAndDeduplicate(rawIcs: String, sourceLabel: String = "calendar.ics"): IcsAnalysisResult {
        val normalized = rawIcs.replace("\r\n", "\n")
        val lines = normalized.split('\n')
        if (lines.none { it.trim().equals("BEGIN:VEVENT", ignoreCase = true) }) {
            return IcsAnalysisResult(sourceLabel = sourceLabel)
        }

        val headerLines = mutableListOf<String>()
        val keptEventBlocks = mutableListOf<String>()
        val seenKeys = HashSet<String>()
        var totalEvents = 0
        var duplicateEvents = 0

        var inEvent = false
        var seenFirstEvent = false
        var currentEvent = mutableListOf<String>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.equals("BEGIN:VEVENT", ignoreCase = true)) {
                inEvent = true
                seenFirstEvent = true
                currentEvent = mutableListOf(line)
                continue
            }
            if (inEvent) {
                currentEvent.add(line)
                if (trimmed.equals("END:VEVENT", ignoreCase = true)) {
                    inEvent = false
                    totalEvents++
                    val dedupeKey = extractEventSignature(currentEvent)
                    if (dedupeKey in seenKeys) {
                        duplicateEvents++
                    } else {
                        seenKeys.add(dedupeKey)
                        keptEventBlocks.add(currentEvent.joinToString("\r\n"))
                    }
                }
            } else if (!seenFirstEvent) {
                if (!trimmed.equals("END:VCALENDAR", ignoreCase = true)) {
                    headerLines.add(line)
                }
            }
        }

        val header = if (headerLines.any { it.trim().equals("BEGIN:VCALENDAR", ignoreCase = true) }) {
            headerLines.joinToString("\r\n")
        } else {
            "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//AI Cleaner//Offline Calendar Deduplicator//EN"
        }

        val cleaned = buildString {
            append(header.trimEnd())
            append("\r\n")
            keptEventBlocks.forEach { block ->
                append(block.trim())
                append("\r\n")
            }
            append("END:VCALENDAR\r\n")
        }

        return IcsAnalysisResult(
            sourceLabel = sourceLabel,
            totalEvents = totalEvents,
            duplicateEventCount = duplicateEvents,
            uniqueEventCount = keptEventBlocks.size,
            cleanedIcsContent = cleaned
        )
    }

    private fun extractEventSignature(eventLines: List<String>): String {
        var uid = ""
        var summary = ""
        var dtStart = ""
        for (line in eventLines) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).uppercase().trim()
            val value = line.substring(idx + 1).trim()
            when {
                key == "UID" || key.startsWith("UID;") -> uid = value.lowercase()
                key == "SUMMARY" || key.startsWith("SUMMARY;") -> summary = value.lowercase()
                key == "DTSTART" || key.startsWith("DTSTART;") -> dtStart = value.lowercase()
            }
        }
        return if (summary.isNotBlank() && dtStart.isNotBlank()) {
            "event:$summary|$dtStart"
        } else if (uid.isNotBlank()) {
            "uid:$uid"
        } else {
            eventLines.joinToString("|")
        }
    }
}
