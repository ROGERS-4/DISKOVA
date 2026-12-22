package com.roytech.diskova.services

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class IcsEvent(
    val title: String,
    val startMillis: Long,
    val endMillis: Long?,
    val location: String?,
    val description: String?,
    val rrule: String?,
    val timezone: String?
)

object IcsParser {
    fun parse(content: String): List<IcsEvent> {
        val events = mutableListOf<IcsEvent>()
        val unfolded = content
            .replace("\r\n ", "")
            .replace("\n ", "")
            .replace("\r\n\t", "")
            .replace("\n\t", "")

        val lines = unfolded.lines()
        var inEvent = false
        var summary = ""
        var dtStart: Long? = null
        var dtEnd: Long? = null
        var location: String? = null
        var description: String? = null
        var rrule: String? = null
        var tzid: String? = null

        for (raw in lines) {
            val line = raw.trim()
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    summary = ""
                    dtStart = null
                    dtEnd = null
                    location = null
                    description = null
                    rrule = null
                    tzid = null
                }
                line == "END:VEVENT" -> {
                    if (inEvent && dtStart != null) {
                        events.add(
                            IcsEvent(
                                title = summary.ifBlank { "Untitled Event" },
                                startMillis = dtStart,
                                endMillis = dtEnd,
                                location = location,
                                description = description,
                                rrule = rrule,
                                timezone = tzid
                            )
                        )
                    }
                    inEvent = false
                }
                inEvent && line.startsWith("SUMMARY:") -> {
                    summary = line.removePrefix("SUMMARY:").trim()
                }
                inEvent && line.startsWith("DTSTART") -> {
                    val parsed = parseDateProperty(line)
                    dtStart = parsed.first
                    tzid = parsed.second ?: tzid
                }
                inEvent && line.startsWith("DTEND") -> {
                    dtEnd = parseDateProperty(line).first
                }
                inEvent && line.startsWith("LOCATION:") -> {
                    location = line.removePrefix("LOCATION:").trim()
                }
                inEvent && line.startsWith("DESCRIPTION:") -> {
                    description = line.removePrefix("DESCRIPTION:")
                        .replace("\\n", "\n")
                        .replace("\\,", ",")
                        .trim()
                }
                inEvent && line.startsWith("RRULE:") -> {
                    rrule = line.removePrefix("RRULE:").trim()
                }
            }
        }
        return events
    }

    private fun parseDateProperty(line: String): Pair<Long?, String?> {
        val colonIdx = line.indexOf(':')
        if (colonIdx < 0) return null to null
        val params = line.substring(0, colonIdx)
        val value = line.substring(colonIdx + 1).trim()

        val tzid = Regex("TZID=([^;:]+)").find(params)?.groupValues?.getOrNull(1)
        val isDateOnly = value.length == 8

        return try {
            val tz = if (!tzid.isNullOrBlank()) TimeZone.getTimeZone(tzid) else TimeZone.getDefault()
            val pattern = if (isDateOnly) "yyyyMMdd" else if (value.endsWith("Z")) "yyyyMMdd'T'HHmmss'Z'" else "yyyyMMdd'T'HHmmss"
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = if (value.endsWith("Z")) TimeZone.getTimeZone("UTC") else tz
                isLenient = false
            }
            val date = sdf.parse(value)
            date?.time to tzid
        } catch (_: Exception) {
            null to tzid
        }
    }
}