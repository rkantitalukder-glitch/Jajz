package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object UserkeyCodec {

    private val validHwidRegex = Regex("^[A-Z0-9._:-]+$")

    fun normalizeHwid(raw: String): String {
        val beforePipe = raw.substringBefore('|')
        return beforePipe.trim().uppercase(Locale.US)
    }

    fun isValidHwid(hwid: String): Boolean {
        return hwid.isNotBlank() && validHwidRegex.matches(hwid)
    }

    fun parse(rawContent: String): List<ParsedLicenseLine> {
        val ordered = LinkedHashMap<String, ParsedLicenseLine>()
        rawContent.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                return@forEach
            }
            val pipeIndex = trimmed.indexOf('|')
            if (pipeIndex < 0) {
                val hwid = normalizeHwid(trimmed)
                if (isValidHwid(hwid)) {
                    ordered[hwid] = ParsedLicenseLine(hwid = hwid, expiryEpochMs = null)
                }
            } else {
                val hwid = normalizeHwid(trimmed.substring(0, pipeIndex))
                val suffix = trimmed.substring(pipeIndex + 1).trim()
                if (!isValidHwid(hwid)) return@forEach

                when {
                    suffix.isEmpty() || suffix.equals("LIFETIME", ignoreCase = true) -> {
                        ordered[hwid] = ParsedLicenseLine(hwid = hwid, expiryEpochMs = null)
                    }
                    else -> {
                        val epochMs = suffix.toLongOrNull()
                        if (epochMs != null && epochMs > 0L) {
                            ordered[hwid] = ParsedLicenseLine(hwid = hwid, expiryEpochMs = epochMs)
                        }
                    }
                }
            }
        }
        return ordered.values.toList()
    }

    fun serialize(entries: List<ParsedLicenseLine>): String {
        if (entries.isEmpty()) return ""
        return entries.joinToString(separator = "\n", postfix = "\n") { line ->
            if (line.expiryEpochMs == null) {
                line.hwid
            } else {
                "${line.hwid}|${line.expiryEpochMs}"
            }
        }
    }

    fun computeExpiryEpochMs(duration: LicenseDuration, nowMs: Long = System.currentTimeMillis()): Long? {
        return duration.durationMillis?.let { nowMs + it }
    }

    fun formatRemainingTime(expiryEpochMs: Long?, nowMs: Long = System.currentTimeMillis()): String {
        if (expiryEpochMs == null) return "Lifetime"
        val remaining = expiryEpochMs - nowMs
        if (remaining <= 0L) return "EXPIRED"

        val totalMinutes = remaining / 60_000L
        if (totalMinutes < 1L) return "<1m left"

        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes % (60L * 24L)) / 60L
        val minutes = totalMinutes % 60L

        return when {
            days > 0L -> "${days}d ${hours}h left"
            hours > 0L -> "${hours}h ${minutes}m left"
            else -> "${minutes}m left"
        }
    }

    fun formatIsoUtc(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }
}
