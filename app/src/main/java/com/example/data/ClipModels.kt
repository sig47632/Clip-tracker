package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class ClipCategory(val label: String) {
    LUCU("Lucu"),
    HOROR("Horor"),
    RAGE("Rage"),
    MEME("Meme");

    companion object {
        fun fromLabel(value: String?): ClipCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: LUCU
    }
}

enum class ClipPlatform(val label: String, val defaultCaptionTemplate: String) {
    TIKTOK("TikTok", "{hook} - {vod} #windahbasudara #clips #tiktok #fyp"),
    REELS("Reels", "{hook} - {vod} #windahbasudara #clips #reels #gamingindonesia"),
    SHORTS("Shorts", "{hook} - {vod} #windahbasudara #clips #shorts #youtube");

    companion object {
        fun fromLabel(value: String?): ClipPlatform =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: TIKTOK
    }
}

enum class ClipStatus(val label: String) {
    DRAFT("Draft"),
    EDIT("Edit"),
    READY("Ready"),
    POSTED("Posted");

    fun next(): ClipStatus = when (this) {
        DRAFT -> EDIT
        EDIT -> READY
        READY -> POSTED
        POSTED -> DRAFT
    }

    companion object {
        fun fromLabel(value: String?): ClipStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true) }
                ?: DRAFT
    }
}

enum class SortOption(val label: String) {
    NEWEST("Terbaru"),
    PRIORITY("Prioritas ⭐");

    companion object {
        fun fromName(value: String?): SortOption =
            entries.firstOrNull { it.name == value } ?: NEWEST
    }
}

@Entity(tableName = "clips")
data class ClipEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val vodTitle: String,
    val timestamp: String = "00:00:00",
    val youtubeUrl: String = "",
    val category: String = ClipCategory.LUCU.label,
    val hook: String,
    val platform: String = ClipPlatform.TIKTOK.label,
    val duration: String = "",
    val scheduledAt: String = "", // Format: yyyy-MM-dd HH:mm (optional)
    val status: String = ClipStatus.DRAFT.label,
    val isViral: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Editing checklist & notes (v2)
    val editNotes: String = "",
    val checkCut: Boolean = false,
    val checkSubtitle: Boolean = false,
    val checkSfx: Boolean = false,
    val checkColor: Boolean = false,
    // Performance metrics & posted timestamp (v2)
    val viewsCount: Long? = null,
    val likesCount: Long? = null,
    val postedAt: Long? = null
) {
    val categoryEnum: ClipCategory get() = ClipCategory.fromLabel(category)
    val platformEnum: ClipPlatform get() = ClipPlatform.fromLabel(platform)
    val statusEnum: ClipStatus get() = ClipStatus.fromLabel(status)

    val isReadyWithSchedule: Boolean
        get() = statusEnum == ClipStatus.READY && scheduledAt.isNotBlank()

    val editCompletedCount: Int
        get() = listOf(checkCut, checkSubtitle, checkSfx, checkColor).count { it }

    val hasEditProgress: Boolean
        get() = editCompletedCount > 0 || editNotes.isNotBlank()
}
