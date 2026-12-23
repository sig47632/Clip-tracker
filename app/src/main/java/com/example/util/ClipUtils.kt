package com.example.util

import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ClipUtils {
    private val TIMESTAMP_REGEX = Regex("""^\d{2}:[0-5]\d:[0-5]\d$""")
    private val SHORT_TIMESTAMP_REGEX = Regex("""^[0-5]?\d:[0-5]\d$""")

    fun isValidTimestamp(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return true // Treated as 00:00:00
        return TIMESTAMP_REGEX.matches(trimmed) || SHORT_TIMESTAMP_REGEX.matches(trimmed)
    }

    fun normalizeTimestamp(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "00:00:00"
        if (TIMESTAMP_REGEX.matches(trimmed)) return trimmed
        if (SHORT_TIMESTAMP_REGEX.matches(trimmed)) {
            val parts = trimmed.split(":")
            val mm = parts[0].padStart(2, '0')
            val ss = parts[1].padStart(2, '0')
            return "00:$mm:$ss"
        }
        return trimmed
    }

    fun parseTimestampToSeconds(timestamp: String): Long {
        val normalized = normalizeTimestamp(timestamp)
        val parts = normalized.split(":")
        if (parts.size != 3) return 0L
        val h = parts[0].toLongOrNull() ?: 0L
        val m = parts[1].toLongOrNull() ?: 0L
        val s = parts[2].toLongOrNull() ?: 0L
        return (h * 3600L) + (m * 60L) + s
    }

    fun isValidYouTubeUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return true
        return extractYouTubeVideoId(trimmed) != null
    }

    /**
     * Supports:
     * - https://www.youtube.com/watch?v=VIDEO_ID
     * - https://m.youtube.com/watch?v=VIDEO_ID
     * - https://youtu.be/VIDEO_ID
     * - https://www.youtube.com/live/VIDEO_ID
     * - https://www.youtube.com/shorts/VIDEO_ID
     */
    fun extractYouTubeVideoId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.") ?: return null
        return when (host) {
            "youtu.be" -> {
                uri.pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
            }
            "youtube.com", "youtube-nocookie.com" -> {
                val segments = uri.pathSegments
                when {
                    uri.path == "/watch" -> uri.getQueryParameter("v")?.takeIf { it.isNotBlank() }
                    segments.size >= 2 && (segments[0] == "live" || segments[0] == "shorts" || segments[0] == "embed") ->
                        segments[1].takeIf { it.isNotBlank() }
                    else -> null
                }
            }
            else -> null
        }
    }

    fun buildYouTubeTimestampUrl(rawUrl: String, timestamp: String): String? {
        val videoId = extractYouTubeVideoId(rawUrl) ?: return null
        val seconds = parseTimestampToSeconds(timestamp)
        val trimmed = rawUrl.trim()
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) trimmed else "https://$trimmed"
        val uri = runCatching { Uri.parse(withScheme) }.getOrNull()
        val host = uri?.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.")
        val segments = uri?.pathSegments.orEmpty()

        // Preserve canonical style while replacing any existing t parameter cleanly.
        val baseUrl = when {
            host == "youtu.be" -> "https://youtu.be/$videoId"
            host == "youtube.com" && segments.firstOrNull() == "live" -> "https://www.youtube.com/live/$videoId"
            host == "youtube.com" && segments.firstOrNull() == "shorts" -> "https://www.youtube.com/shorts/$videoId"
            else -> "https://www.youtube.com/watch?v=$videoId"
        }

        return if (seconds > 0L) {
            val separator = if (baseUrl.contains("?")) "&" else "?"
            "${baseUrl}${separator}t=${seconds}s"
        } else {
            baseUrl
        }
    }

    fun buildCaption(hook: String, vodTitle: String): String {
        val cleanHook = hook.trim()
        val cleanVod = vodTitle.trim()
        return "$cleanHook - $cleanVod #windahbasudara #clips #shorts #tiktok"
    }

    fun formatScheduledDisplay(scheduledAt: String): String {
        val trimmed = scheduledAt.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val date = parser.parse(trimmed) ?: return trimmed
            val out = SimpleDateFormat("d MMM • HH:mm", Locale("id", "ID"))
            out.format(date)
        }.getOrDefault(trimmed)
    }

    /** Returns `yyyy-MM-dd` from a stored `yyyy-MM-dd HH:mm` string, or null if blank/invalid. */
    fun extractDateKey(scheduledAt: String): String? {
        val trimmed = scheduledAt.trim()
        if (trimmed.length < 10) return null
        val key = trimmed.substring(0, 10)
        return if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(key)) key else null
    }

    /** Returns `HH:mm` from a stored `yyyy-MM-dd HH:mm` string, or empty if absent. */
    fun extractTimePart(scheduledAt: String): String {
        val trimmed = scheduledAt.trim()
        return if (trimmed.length >= 16) trimmed.substring(11, 16) else ""
    }

    fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun formatDateKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, dayOfMonth)

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
        }
        return SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(cal.time)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }
    }

    fun formatFullDateFromKey(dateKey: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEEE, d MMM yyyy", Locale("id", "ID")).format(date)
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }
        }.getOrDefault(dateKey)
    }

    /** Builds Monday-first calendar grid cells (null = leading/trailing empty slot). */
    fun buildMonthGridCells(year: Int, monthZeroBased: Int): List<Int?> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 ... Sat=7
        val leadingEmpty = (firstDayOfWeek + 5) % 7 // Mon=0 ... Sun=6
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = MutableList<Int?>(leadingEmpty) { null }
        for (day in 1..daysInMonth) {
            cells.add(day)
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    /** Formats caption using a custom template supporting {hook}, {vod}, {category}, {platform}. */
    fun buildCaptionFromTemplate(
        hook: String,
        vodTitle: String,
        category: String,
        platform: String,
        template: String
    ): String {
        val cleanHook = hook.trim()
        val cleanVod = vodTitle.trim()
        val cleanTemplate = template.trim().ifEmpty {
            "$cleanHook - $cleanVod #windahbasudara #clips #shorts #tiktok"
        }
        return cleanTemplate
            .replace("{hook}", cleanHook)
            .replace("{vod}", cleanVod)
            .replace("{category}", category.trim())
            .replace("{platform}", platform.trim())
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    /** Extracts a YouTube URL (and optional suggested title) from shared plain text. */
    data class SharedYouTubePayload(val url: String, val suggestedTitle: String)

    fun extractSharedYouTube(sharedText: String?): SharedYouTubePayload? {
        if (sharedText.isNullOrBlank()) return null
        val urlRegex = Regex("""https?://\S+""")
        val urls = urlRegex.findAll(sharedText).map { it.value.trimEnd('.', ',', ')', ']') }.toList()
        val ytUrl = urls.firstOrNull { isValidYouTubeUrl(it) } ?: return null
        val titleCandidate = sharedText
            .replace(ytUrl, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('-', '|', ':')
            .trim()
        return SharedYouTubePayload(
            url = ytUrl,
            suggestedTitle = titleCandidate.take(100)
        )
    }

    fun parseScheduledEpochMillis(scheduledAt: String): Long? {
        val trimmed = scheduledAt.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            parser.isLenient = false
            parser.parse(trimmed)?.time
        }.getOrNull()
    }

    fun epochToDateKey(epochMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(epochMillis))

    fun formatCompactNumber(value: Long): String {
        return when {
            value >= 1_000_000L -> {
                val m = value / 1_000_000.0
                if (m % 1.0 == 0.0) "${m.toInt()}Jt" else String.format(Locale.US, "%.1fJt", m)
            }
            value >= 1_000L -> {
                val k = value / 1_000.0
                if (k % 1.0 == 0.0) "${k.toInt()}Rb" else String.format(Locale.US, "%.1fRb", k)
            }
            else -> value.toString()
        }
    }
}
