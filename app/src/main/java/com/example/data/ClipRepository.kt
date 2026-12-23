package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ClipRepository(
    private val clipDao: ClipDao,
    private val prefs: SharedPreferences
) {
    val clips: Flow<List<ClipEntity>> = clipDao.observeAllClips()

    private val _hidePosted = MutableStateFlow(prefs.getBoolean(KEY_HIDE_POSTED, false))
    val hidePosted: StateFlow<Boolean> = _hidePosted.asStateFlow()

    private val _sortOption = MutableStateFlow(
        SortOption.fromName(prefs.getString(KEY_SORT_OPTION, SortOption.NEWEST.name))
    )
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _dailyTarget = MutableStateFlow(prefs.getInt(KEY_DAILY_TARGET, 2).coerceIn(1, 20))
    val dailyTarget: StateFlow<Int> = _dailyTarget.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMINDER_ENABLED, true))
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    private val _reminderLeadMinutes = MutableStateFlow(prefs.getInt(KEY_REMINDER_LEAD_MIN, 15))
    val reminderLeadMinutes: StateFlow<Int> = _reminderLeadMinutes.asStateFlow()

    private val _captionTemplates = MutableStateFlow(loadCaptionTemplates())
    val captionTemplates: StateFlow<Map<ClipPlatform, String>> = _captionTemplates.asStateFlow()

    private fun loadCaptionTemplates(): Map<ClipPlatform, String> =
        ClipPlatform.entries.associateWith { platform ->
            prefs.getString(templateKey(platform), platform.defaultCaptionTemplate)
                ?.takeIf { it.isNotBlank() }
                ?: platform.defaultCaptionTemplate
        }

    private fun templateKey(platform: ClipPlatform): String = "caption_template_${platform.name}"

    suspend fun ensureDefaultDataSeeded() {
        val alreadySeeded = prefs.getBoolean(KEY_SEEDED, false)
        if (!alreadySeeded) {
            if (clipDao.countClips() == 0) {
                clipDao.upsertClips(buildDefaultClips())
            }
            prefs.edit().putBoolean(KEY_SEEDED, true).apply()
        }
    }

    fun setHidePosted(hide: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_POSTED, hide).apply()
        _hidePosted.value = hide
    }

    fun setSortOption(option: SortOption) {
        prefs.edit().putString(KEY_SORT_OPTION, option.name).apply()
        _sortOption.value = option
    }

    fun setDailyTarget(target: Int) {
        val clamped = target.coerceIn(1, 20)
        prefs.edit().putInt(KEY_DAILY_TARGET, clamped).apply()
        _dailyTarget.value = clamped
    }

    fun setReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
        _reminderEnabled.value = enabled
    }

    fun setReminderLeadMinutes(minutes: Int) {
        val valid = minutes.coerceIn(5, 180)
        prefs.edit().putInt(KEY_REMINDER_LEAD_MIN, valid).apply()
        _reminderLeadMinutes.value = valid
    }

    fun setCaptionTemplate(platform: ClipPlatform, template: String) {
        val clean = template.trim().ifEmpty { platform.defaultCaptionTemplate }
        prefs.edit().putString(templateKey(platform), clean).apply()
        _captionTemplates.value = _captionTemplates.value.toMutableMap().apply {
            put(platform, clean)
        }
    }

    fun resetCaptionTemplates() {
        val editor = prefs.edit()
        ClipPlatform.entries.forEach { editor.remove(templateKey(it)) }
        editor.apply()
        _captionTemplates.value = ClipPlatform.entries.associateWith { it.defaultCaptionTemplate }
    }

    suspend fun saveClip(clip: ClipEntity) {
        val now = System.currentTimeMillis()
        val postedAtValue = when {
            clip.statusEnum == ClipStatus.POSTED && clip.postedAt == null -> now
            clip.statusEnum != ClipStatus.POSTED -> null
            else -> clip.postedAt
        }
        clipDao.upsertClip(clip.copy(updatedAt = now, postedAt = postedAtValue))
    }

    suspend fun cycleStatus(clip: ClipEntity): ClipEntity {
        val next = clip.statusEnum.next()
        val now = System.currentTimeMillis()
        val updated = clip.copy(
            status = next.label,
            updatedAt = now,
            postedAt = if (next == ClipStatus.POSTED) now else null
        )
        clipDao.updateClip(updated)
        return updated
    }

    suspend fun toggleViral(clip: ClipEntity) {
        clipDao.updateClip(
            clip.copy(
                isViral = !clip.isViral,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteClip(id: String) {
        clipDao.deleteById(id)
    }

    suspend fun deleteAllPosted(): Int {
        return clipDao.deleteAllByStatus(ClipStatus.POSTED.label)
    }

    suspend fun mergeClips(imported: List<ClipEntity>) {
        clipDao.upsertClips(imported)
    }

    suspend fun replaceAllClips(imported: List<ClipEntity>) {
        clipDao.replaceAllClips(imported)
    }

    private fun buildDefaultClips(): List<ClipEntity> {
        val now = System.currentTimeMillis()
        val tomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
        }.time
        val scheduleStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(tomorrow)

        return listOf(
            ClipEntity(
                id = "seed-clip-1",
                vodTitle = "Night Shift Horor Minimarket Tengah Malam",
                timestamp = "01:14:28",
                youtubeUrl = "",
                category = ClipCategory.HOROR.label,
                hook = "Jumpscare pintu belakang bikin Bang Windah teriak sampai jatuh!",
                platform = ClipPlatform.TIKTOK.label,
                duration = "48s",
                scheduledAt = scheduleStr,
                status = ClipStatus.READY.label,
                isViral = true,
                createdAt = now - 3_600_000L * 2,
                updatedAt = now - 3_600_000L * 2,
                editNotes = "Zoom wajah di detik 04 + SFX vine boom",
                checkCut = true,
                checkSubtitle = true,
                checkSfx = true,
                checkColor = true
            ),
            ClipEntity(
                id = "seed-clip-2",
                vodTitle = "Getting Over It Speedrun Challenge",
                timestamp = "02:05:11",
                youtubeUrl = "",
                category = ClipCategory.RAGE.label,
                hook = "Ular sialan! Jatuh dari puncak langsung diam seribu bahasa",
                platform = ClipPlatform.SHORTS.label,
                duration = "52s",
                scheduledAt = "",
                status = ClipStatus.EDIT.label,
                isViral = true,
                createdAt = now - 3_600_000L * 5,
                updatedAt = now - 3_600_000L * 5,
                editNotes = "Tambahkan caption merah pas teriak",
                checkCut = true,
                checkSubtitle = false,
                checkSfx = true,
                checkColor = false
            ),
            ClipEntity(
                id = "seed-clip-3",
                vodTitle = "Mabar Simulator Warung Pecel Lele",
                timestamp = "00:38:45",
                youtubeUrl = "",
                category = ClipCategory.LUCU.label,
                hook = "Pembeli minta sambel 10 sendok tapi gak mau bayar",
                platform = ClipPlatform.REELS.label,
                duration = "36s",
                scheduledAt = "",
                status = ClipStatus.DRAFT.label,
                isViral = false,
                createdAt = now - 3_600_000L * 9,
                updatedAt = now - 3_600_000L * 9
            ),
            ClipEntity(
                id = "seed-clip-4",
                vodTitle = "Absen Bocil Kematian & Meme Review",
                timestamp = "00:19:03",
                youtubeUrl = "",
                category = ClipCategory.MEME.label,
                hook = "Sebutin nama absurd dari chat sampai gak kuat nahan tawa",
                platform = ClipPlatform.TIKTOK.label,
                duration = "41s",
                scheduledAt = "",
                status = ClipStatus.POSTED.label,
                isViral = false,
                createdAt = now - 3_600_000L * 24,
                updatedAt = now - 3_600_000L * 24,
                checkCut = true,
                checkSubtitle = true,
                checkSfx = true,
                checkColor = true,
                viewsCount = 48_200L,
                likesCount = 6_450L,
                postedAt = now - 3_600_000L * 2
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "windah_clip_prefs"
        private const val KEY_HIDE_POSTED = "hide_posted"
        private const val KEY_SORT_OPTION = "sort_option"
        private const val KEY_SEEDED = "has_seeded_default_clips"
        private const val KEY_DAILY_TARGET = "daily_target"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_LEAD_MIN = "reminder_lead_minutes"

        fun create(context: Context): ClipRepository {
            val db = AppDatabase.getInstance(context)
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return ClipRepository(db.clipDao(), prefs)
        }
    }
}
