package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ClipCategory
import com.example.data.ClipEntity
import com.example.data.ClipPlatform
import com.example.data.ClipRepository
import com.example.data.ClipStatus
import com.example.data.SortOption
import com.example.util.BackupUtils
import com.example.util.ClipUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ClipStats(
    val draft: Int = 0,
    val edit: Int = 0,
    val ready: Int = 0,
    val posted: Int = 0,
    val readyScheduled: Int = 0
) {
    val total: Int get() = draft + edit + ready + posted
}

data class CategoryBreakdown(
    val category: ClipCategory,
    val totalCount: Int,
    val postedCount: Int,
    val totalViews: Long
)

data class PlatformBreakdown(
    val platform: ClipPlatform,
    val totalCount: Int,
    val postedCount: Int,
    val totalViews: Long
)

data class PerformanceStats(
    val postedToday: Int = 0,
    val dailyTarget: Int = 2,
    val streakDays: Int = 0,
    val totalPosted: Int = 0,
    val totalViews: Long = 0L,
    val totalLikes: Long = 0L,
    val averageViews: Long = 0L,
    val categoryBreakdowns: List<CategoryBreakdown> = emptyList(),
    val platformBreakdowns: List<PlatformBreakdown> = emptyList(),
    val topClips: List<ClipEntity> = emptyList()
)

data class ClipTrackerUiState(
    val allClips: List<ClipEntity> = emptyList(),
    val visibleClips: List<ClipEntity> = emptyList(),
    val stats: ClipStats = ClipStats(),
    val performance: PerformanceStats = PerformanceStats(),
    val searchQuery: String = "",
    val selectedCategory: ClipCategory? = null,
    val selectedStatus: ClipStatus? = null,
    val selectedPlatform: ClipPlatform? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val hidePosted: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderLeadMinutes: Int = 15,
    val captionTemplates: Map<ClipPlatform, String> =
        ClipPlatform.entries.associateWith { it.defaultCaptionTemplate }
) {
    val activeFilterCount: Int
        get() = listOfNotNull(selectedCategory, selectedStatus, selectedPlatform).size

    val hasActiveQueryOrFilter: Boolean
        get() = searchQuery.isNotBlank() || activeFilterCount > 0 || hidePosted
}

private data class FilterState(
    val searchQuery: String = "",
    val category: ClipCategory? = null,
    val status: ClipStatus? = null,
    val platform: ClipPlatform? = null
)

private data class SettingsState(
    val sortOption: SortOption,
    val hidePosted: Boolean,
    val dailyTarget: Int,
    val reminderEnabled: Boolean,
    val reminderLeadMinutes: Int,
    val captionTemplates: Map<ClipPlatform, String>
)

class ClipTrackerViewModel(
    private val repository: ClipRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(FilterState())

    private val settingsFlow = combine(
        repository.sortOption,
        repository.hidePosted,
        repository.dailyTarget,
        repository.reminderEnabled,
        combine(repository.reminderLeadMinutes, repository.captionTemplates) { lead, templates ->
            lead to templates
        }
    ) { sort, hidePosted, dailyTarget, reminderEnabled, leadAndTemplates ->
        SettingsState(
            sortOption = sort,
            hidePosted = hidePosted,
            dailyTarget = dailyTarget,
            reminderEnabled = reminderEnabled,
            reminderLeadMinutes = leadAndTemplates.first,
            captionTemplates = leadAndTemplates.second
        )
    }

    val uiState: StateFlow<ClipTrackerUiState> = combine(
        repository.clips,
        filterState,
        settingsFlow
    ) { allClips, filter, settings ->
        val stats = ClipStats(
            draft = allClips.count { it.statusEnum == ClipStatus.DRAFT },
            edit = allClips.count { it.statusEnum == ClipStatus.EDIT },
            ready = allClips.count { it.statusEnum == ClipStatus.READY },
            posted = allClips.count { it.statusEnum == ClipStatus.POSTED },
            readyScheduled = allClips.count { it.isReadyWithSchedule }
        )

        val query = filter.searchQuery.trim()
        val filtered = allClips.filter { clip ->
            val matchesHidePosted = if (settings.hidePosted && filter.status != ClipStatus.POSTED) {
                clip.statusEnum != ClipStatus.POSTED
            } else {
                true
            }
            val matchesCategory = filter.category == null || clip.categoryEnum == filter.category
            val matchesStatus = filter.status == null || clip.statusEnum == filter.status
            val matchesPlatform = filter.platform == null || clip.platformEnum == filter.platform
            val matchesQuery = query.isEmpty() ||
                clip.vodTitle.contains(query, ignoreCase = true) ||
                clip.hook.contains(query, ignoreCase = true) ||
                clip.timestamp.contains(query, ignoreCase = true) ||
                clip.editNotes.contains(query, ignoreCase = true)
            matchesHidePosted && matchesCategory && matchesStatus && matchesPlatform && matchesQuery
        }

        val sorted = when (settings.sortOption) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.createdAt }
            SortOption.PRIORITY -> filtered.sortedWith(
                compareByDescending<ClipEntity> { it.isViral }
                    .thenByDescending { it.isReadyWithSchedule }
                    .thenByDescending { it.createdAt }
            )
        }

        ClipTrackerUiState(
            allClips = allClips,
            visibleClips = sorted,
            stats = stats,
            performance = computePerformance(allClips, settings.dailyTarget),
            searchQuery = filter.searchQuery,
            selectedCategory = filter.category,
            selectedStatus = filter.status,
            selectedPlatform = filter.platform,
            sortOption = settings.sortOption,
            hidePosted = settings.hidePosted,
            reminderEnabled = settings.reminderEnabled,
            reminderLeadMinutes = settings.reminderLeadMinutes,
            captionTemplates = settings.captionTemplates
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClipTrackerUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultDataSeeded()
        }
    }

    private fun computePerformance(clips: List<ClipEntity>, dailyTarget: Int): PerformanceStats {
        val postedClips = clips.filter { it.statusEnum == ClipStatus.POSTED }
        val todayKey = ClipUtils.todayDateKey()
        val postedDateKeys = postedClips.map { clip ->
            ClipUtils.epochToDateKey(clip.postedAt ?: clip.updatedAt)
        }
        val postedToday = postedDateKeys.count { it == todayKey }
        val distinctPostedDays = postedDateKeys.toSet()

        // Streak counts consecutive days ending today (or yesterday if nothing posted yet today).
        val cal = Calendar.getInstance()
        var streak = 0
        if (!distinctPostedDays.contains(todayKey)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (distinctPostedDays.contains(ClipUtils.epochToDateKey(cal.timeInMillis))) {
            streak += 1
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val clipsWithViews = clips.filter { (it.viewsCount ?: 0L) > 0L }
        val totalViews = clips.sumOf { it.viewsCount ?: 0L }
        val totalLikes = clips.sumOf { it.likesCount ?: 0L }
        val avgViews = if (clipsWithViews.isNotEmpty()) totalViews / clipsWithViews.size else 0L

        val catBreakdowns = ClipCategory.entries.map { cat ->
            val group = clips.filter { it.categoryEnum == cat }
            CategoryBreakdown(
                category = cat,
                totalCount = group.size,
                postedCount = group.count { it.statusEnum == ClipStatus.POSTED },
                totalViews = group.sumOf { it.viewsCount ?: 0L }
            )
        }.sortedByDescending { it.totalViews }

        val pfBreakdowns = ClipPlatform.entries.map { pf ->
            val group = clips.filter { it.platformEnum == pf }
            PlatformBreakdown(
                platform = pf,
                totalCount = group.size,
                postedCount = group.count { it.statusEnum == ClipStatus.POSTED },
                totalViews = group.sumOf { it.viewsCount ?: 0L }
            )
        }.sortedByDescending { it.totalViews }

        val topClips = clipsWithViews
            .sortedByDescending { it.viewsCount ?: 0L }
            .take(5)

        return PerformanceStats(
            postedToday = postedToday,
            dailyTarget = dailyTarget,
            streakDays = streak,
            totalPosted = postedClips.size,
            totalViews = totalViews,
            totalLikes = totalLikes,
            averageViews = avgViews,
            categoryBreakdowns = catBreakdowns,
            platformBreakdowns = pfBreakdowns,
            topClips = topClips
        )
    }

    fun formatCaptionFor(clip: ClipEntity): String {
        val template = uiState.value.captionTemplates[clip.platformEnum]
            ?: clip.platformEnum.defaultCaptionTemplate
        return ClipUtils.buildCaptionFromTemplate(
            hook = clip.hook,
            vodTitle = clip.vodTitle,
            category = clip.categoryEnum.label,
            platform = clip.platformEnum.label,
            template = template
        )
    }

    fun onSearchChange(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun onSelectCategory(category: ClipCategory?) {
        val current = filterState.value.category
        filterState.value = filterState.value.copy(
            category = if (current == category) null else category
        )
    }

    fun onSelectStatus(status: ClipStatus?) {
        val current = filterState.value.status
        filterState.value = filterState.value.copy(
            status = if (current == status) null else status
        )
    }

    fun onSelectPlatform(platform: ClipPlatform?) {
        val current = filterState.value.platform
        filterState.value = filterState.value.copy(
            platform = if (current == platform) null else platform
        )
    }

    fun onSelectSort(option: SortOption) {
        repository.setSortOption(option)
    }

    fun onToggleHidePosted(hide: Boolean) {
        repository.setHidePosted(hide)
        if (hide && filterState.value.status == ClipStatus.POSTED) {
            filterState.value = filterState.value.copy(status = null)
        }
    }

    fun onSetDailyTarget(target: Int) {
        repository.setDailyTarget(target)
    }

    fun onSetReminderEnabled(enabled: Boolean) {
        repository.setReminderEnabled(enabled)
    }

    fun onSetReminderLeadMinutes(minutes: Int) {
        repository.setReminderLeadMinutes(minutes)
    }

    fun onSetCaptionTemplate(platform: ClipPlatform, template: String) {
        repository.setCaptionTemplate(platform, template)
    }

    fun onResetCaptionTemplates() {
        repository.resetCaptionTemplates()
    }

    fun resetFilters() {
        filterState.value = FilterState()
        repository.setHidePosted(false)
    }

    fun saveClip(clip: ClipEntity) {
        viewModelScope.launch {
            repository.saveClip(clip)
        }
    }

    fun cycleStatus(clip: ClipEntity, onUpdated: (ClipEntity) -> Unit) {
        viewModelScope.launch {
            val updated = repository.cycleStatus(clip)
            onUpdated(updated)
        }
    }

    fun toggleViral(clip: ClipEntity) {
        viewModelScope.launch {
            repository.toggleViral(clip)
        }
    }

    fun scheduleClip(clip: ClipEntity, scheduledAt: String, onDone: (ClipEntity) -> Unit) {
        val updated = clip.copy(scheduledAt = scheduledAt)
        viewModelScope.launch {
            repository.saveClip(updated)
            onDone(updated)
        }
    }

    fun deleteClip(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.deleteClip(id)
            onDone()
        }
    }

    fun deleteAllPosted(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.deleteAllPosted()
            onDone(count)
        }
    }

    fun mergeClips(clips: List<ClipEntity>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            repository.mergeClips(clips)
            onDone(clips.size)
        }
    }

    fun replaceAllClips(clips: List<ClipEntity>, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            repository.replaceAllClips(clips)
            onDone(clips.size)
        }
    }

    fun buildCsvExport(): String = BackupUtils.exportClipsToCsv(uiState.value.allClips)

    fun buildJsonExport(): String = BackupUtils.exportClipsToJson(uiState.value.allClips)

    class Factory(private val repository: ClipRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClipTrackerViewModel(repository) as T
        }
    }
}
