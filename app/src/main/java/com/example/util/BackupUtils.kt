package com.example.util

import com.example.data.ClipCategory
import com.example.data.ClipEntity
import com.example.data.ClipPlatform
import com.example.data.ClipStatus
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object BackupUtils {
    private const val UTF8_BOM = "\uFEFF"

    fun exportClipsToCsv(clips: List<ClipEntity>): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)
        sb.appendLine(
            listOf(
                "ID",
                "Judul VOD",
                "Timestamp",
                "Link YouTube",
                "Kategori",
                "Hook / Judul Clip",
                "Platform",
                "Durasi",
                "Rencana Upload",
                "Status",
                "Potensi Viral",
                "Catatan Edit",
                "Checklist Edit",
                "Views",
                "Likes",
                "Dibuat (Epoch)",
                "Diperbarui (Epoch)"
            ).joinToString(",") { escapeCsv(it) }
        )

        clips.forEach { clip ->
            val row = listOf(
                clip.id,
                clip.vodTitle,
                clip.timestamp,
                clip.youtubeUrl,
                clip.category,
                clip.hook,
                clip.platform,
                clip.duration,
                clip.scheduledAt,
                clip.status,
                if (clip.isViral) "Ya" else "Tidak",
                clip.editNotes,
                "${clip.editCompletedCount}/4",
                clip.viewsCount?.toString().orEmpty(),
                clip.likesCount?.toString().orEmpty(),
                clip.createdAt.toString(),
                clip.updatedAt.toString()
            )
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun exportClipsToJson(clips: List<ClipEntity>): String {
        val root = JSONObject()
        root.put("app", "Windah Clip Tracker")
        root.put("version", 2)
        root.put("exportedAt", System.currentTimeMillis())

        val array = JSONArray()
        clips.forEach { clip ->
            val obj = JSONObject()
            obj.put("id", clip.id)
            obj.put("vodTitle", clip.vodTitle)
            obj.put("timestamp", clip.timestamp)
            obj.put("youtubeUrl", clip.youtubeUrl)
            obj.put("category", clip.category)
            obj.put("hook", clip.hook)
            obj.put("platform", clip.platform)
            obj.put("duration", clip.duration)
            obj.put("scheduledAt", clip.scheduledAt)
            obj.put("status", clip.status)
            obj.put("isViral", clip.isViral)
            obj.put("createdAt", clip.createdAt)
            obj.put("updatedAt", clip.updatedAt)
            obj.put("editNotes", clip.editNotes)
            obj.put("checkCut", clip.checkCut)
            obj.put("checkSubtitle", clip.checkSubtitle)
            obj.put("checkSfx", clip.checkSfx)
            obj.put("checkColor", clip.checkColor)
            if (clip.viewsCount != null) obj.put("viewsCount", clip.viewsCount)
            if (clip.likesCount != null) obj.put("likesCount", clip.likesCount)
            if (clip.postedAt != null) obj.put("postedAt", clip.postedAt)
            array.put(obj)
        }
        root.put("clips", array)
        return root.toString(2)
    }

    fun parseClipsFromJson(rawJson: String): Result<List<ClipEntity>> {
        return runCatching {
            val trimmed = rawJson.trim().removePrefix(UTF8_BOM).trim()
            if (trimmed.isEmpty()) {
                throw IllegalArgumentException("File JSON kosong.")
            }

            val array: JSONArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (!obj.has("clips")) {
                        throw IllegalArgumentException("Struktur JSON tidak memiliki kunci 'clips'.")
                    }
                    obj.getJSONArray("clips")
                }
                else -> throw IllegalArgumentException("Format JSON tidak dikenali.")
            }

            val now = System.currentTimeMillis()
            val parsed = mutableListOf<ClipEntity>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i)
                    ?: throw IllegalArgumentException("Data pada indeks $i bukan objek yang valid.")
                val vodTitle = obj.optString("vodTitle", "").trim()
                val hook = obj.optString("hook", "").trim()
                if (vodTitle.isEmpty() || hook.isEmpty()) {
                    throw IllegalArgumentException("Item #${i + 1} tidak memiliki vodTitle atau hook.")
                }

                val id = obj.optString("id", "").trim().ifEmpty { UUID.randomUUID().toString() }
                val rawTimestamp = obj.optString("timestamp", "00:00:00").trim()
                val timestamp = if (ClipUtils.isValidTimestamp(rawTimestamp)) {
                    ClipUtils.normalizeTimestamp(rawTimestamp)
                } else {
                    "00:00:00"
                }
                val youtubeUrl = obj.optString("youtubeUrl", "").trim()
                val safeYoutubeUrl = if (ClipUtils.isValidYouTubeUrl(youtubeUrl)) youtubeUrl else ""
                val category = ClipCategory.fromLabel(obj.optString("category")).label
                val platform = ClipPlatform.fromLabel(obj.optString("platform")).label
                val status = ClipStatus.fromLabel(obj.optString("status")).label
                val duration = obj.optString("duration", "").trim()
                val scheduledAt = obj.optString("scheduledAt", "").trim()
                val isViral = obj.optBoolean("isViral", false)
                val createdAt = obj.optLong("createdAt", now).let { if (it > 0L) it else now }
                val updatedAt = obj.optLong("updatedAt", now).let { if (it > 0L) it else now }

                val editNotes = obj.optString("editNotes", "").trim()
                val checkCut = obj.optBoolean("checkCut", false)
                val checkSubtitle = obj.optBoolean("checkSubtitle", false)
                val checkSfx = obj.optBoolean("checkSfx", false)
                val checkColor = obj.optBoolean("checkColor", false)
                val viewsCount = if (obj.has("viewsCount") && !obj.isNull("viewsCount")) {
                    obj.optLong("viewsCount").takeIf { it >= 0L }
                } else null
                val likesCount = if (obj.has("likesCount") && !obj.isNull("likesCount")) {
                    obj.optLong("likesCount").takeIf { it >= 0L }
                } else null
                val postedAt = if (obj.has("postedAt") && !obj.isNull("postedAt")) {
                    obj.optLong("postedAt").takeIf { it > 0L }
                } else null

                parsed.add(
                    ClipEntity(
                        id = id,
                        vodTitle = vodTitle,
                        timestamp = timestamp,
                        youtubeUrl = safeYoutubeUrl,
                        category = category,
                        hook = hook,
                        platform = platform,
                        duration = duration,
                        scheduledAt = scheduledAt,
                        status = status,
                        isViral = isViral,
                        createdAt = createdAt,
                        updatedAt = updatedAt,
                        editNotes = editNotes,
                        checkCut = checkCut,
                        checkSubtitle = checkSubtitle,
                        checkSfx = checkSfx,
                        checkColor = checkColor,
                        viewsCount = viewsCount,
                        likesCount = likesCount,
                        postedAt = postedAt
                    )
                )
            }

            if (parsed.isEmpty()) {
                throw IllegalArgumentException("Tidak ada clip di dalam file JSON.")
            }
            parsed
        }
    }
}
