package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ClipEntity
import com.example.data.SortOption
import com.example.notifications.UploadReminderScheduler
import com.example.ui.components.BackupManageSheet
import com.example.ui.components.CaptionPresetsDialog
import com.example.ui.components.ClipCard
import com.example.ui.components.ClipFormSheet
import com.example.ui.components.PerformanceContent
import com.example.ui.components.SearchAndQuickControls
import com.example.ui.components.StatsRow
import com.example.ui.components.StudioHeader
import com.example.ui.components.UploadCalendarContent
import com.example.ui.theme.StatusReady
import com.example.util.BackupUtils
import com.example.util.ClipUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class TrackerTab {
    LIST,
    CALENDAR,
    STATS
}

@Composable
fun ClipTrackerScreen(
    viewModel: ClipTrackerViewModel,
    sharedYouTubePayload: ClipUtils.SharedYouTubePayload? = null,
    onConsumeSharedYouTube: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(TrackerTab.LIST) }
    var showFormSheet by remember { mutableStateOf(false) }
    var editingClip by remember { mutableStateOf<ClipEntity?>(null) }
    var initialScheduleDate by remember { mutableStateOf<String?>(null) }
    var prefilledYtUrl by remember { mutableStateOf<String?>(null) }
    var prefilledVodTitle by remember { mutableStateOf<String?>(null) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showCaptionPresetsDialog by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val initialCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDateKey by remember { mutableStateOf(ClipUtils.todayDateKey()) }

    var clipPendingDelete by remember { mutableStateOf<ClipEntity?>(null) }
    var showDeleteAllPostedDialog by remember { mutableStateOf(false) }
    var pendingImportedClips by remember { mutableStateOf<List<ClipEntity>?>(null) }

    BackHandler(enabled = currentTab != TrackerTab.LIST) {
        currentTab = TrackerTab.LIST
    }

    val showFeedback: (String) -> Unit = { message ->
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onSetReminderEnabled(true)
        } else {
            viewModel.onSetReminderEnabled(false)
            showFeedback(context.getString(R.string.reminder_permission_denied))
        }
    }

    // Automatically sync upload reminder alarms whenever clips or reminder settings change
    LaunchedEffect(uiState.allClips, uiState.reminderEnabled, uiState.reminderLeadMinutes) {
        UploadReminderScheduler.syncAll(
            context = context,
            clips = uiState.allClips,
            enabled = uiState.reminderEnabled,
            leadMinutes = uiState.reminderLeadMinutes
        )
    }

    // Handle Share directly from YouTube app
    LaunchedEffect(sharedYouTubePayload) {
        if (sharedYouTubePayload != null) {
            editingClip = null
            initialScheduleDate = null
            prefilledYtUrl = sharedYouTubePayload.url
            prefilledVodTitle = sharedYouTubePayload.suggestedTitle
            showFormSheet = true
            showFeedback(context.getString(R.string.shared_yt_received))
            onConsumeSharedYouTube()
        }
    }

    val copyCaptionAction: (ClipEntity) -> Unit = { clip ->
        val caption = viewModel.formatCaptionFor(clip)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Windah Clip Caption", caption))
        showFeedback(context.getString(R.string.caption_copied))
    }

    val openYouTubeAction: (ClipEntity) -> Unit = { clip ->
        val targetUrl = ClipUtils.buildYouTubeTimestampUrl(
            clip.youtubeUrl,
            clip.timestamp
        )
        if (targetUrl == null) {
            showFeedback(context.getString(R.string.invalid_youtube_url))
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                context.startActivity(intent)
            }.onFailure {
                showFeedback(context.getString(R.string.no_youtube_app))
            }
        }
    }

    val cycleStatusAction: (ClipEntity) -> Unit = { clip ->
        viewModel.cycleStatus(clip) { updated ->
            showFeedback(context.getString(R.string.status_updated, updated.statusEnum.label))
        }
    }

    // Export CSV launcher (UTF-8 BOM)
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val count = uiState.allClips.size
            val csvContent = viewModel.buildCsvExport()
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csvContent.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: error("Output stream null")
                    }.isSuccess
                }
                if (ok) {
                    showFeedback(context.getString(R.string.export_csv_success, count))
                } else {
                    showFeedback(context.getString(R.string.export_failed))
                }
            }
        }
    }

    // Export JSON launcher
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val count = uiState.allClips.size
            val jsonContent = viewModel.buildJsonExport()
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(jsonContent.toByteArray(Charsets.UTF_8))
                            out.flush()
                        } ?: error("Output stream null")
                    }.isSuccess
                }
                if (ok) {
                    showFeedback(context.getString(R.string.export_json_success, count))
                } else {
                    showFeedback(context.getString(R.string.export_failed))
                }
            }
        }
    }

    // Import JSON launcher
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: throw IllegalArgumentException("File tidak bisa dibaca.")
                    }
                }
                raw.onSuccess { text ->
                    BackupUtils.parseClipsFromJson(text)
                        .onSuccess { clips ->
                            pendingImportedClips = clips
                        }
                        .onFailure { err ->
                            showFeedback(
                                context.getString(
                                    R.string.import_failed,
                                    err.message ?: "format salah"
                                )
                            )
                        }
                }.onFailure { err ->
                    showFeedback(
                        context.getString(
                            R.string.import_failed,
                            err.message ?: "tidak dapat membuka file"
                        )
                    )
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == TrackerTab.LIST,
                        onClick = { currentTab = TrackerTab.LIST },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.ViewAgenda,
                                contentDescription = stringResource(R.string.nav_list)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_list)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_list")
                    )
                    NavigationBarItem(
                        selected = currentTab == TrackerTab.CALENDAR,
                        onClick = { currentTab = TrackerTab.CALENDAR },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (uiState.stats.readyScheduled > 0) {
                                        Badge(
                                            containerColor = StatusReady,
                                            contentColor = MaterialTheme.colorScheme.background
                                        ) {
                                            Text(uiState.stats.readyScheduled.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = stringResource(R.string.nav_calendar)
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.nav_calendar)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_calendar")
                    )
                    NavigationBarItem(
                        selected = currentTab == TrackerTab.STATS,
                        onClick = { currentTab = TrackerTab.STATS },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = stringResource(R.string.nav_stats)
                            )
                        },
                        label = { Text(stringResource(R.string.nav_stats)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_stats")
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingClip = null
                    prefilledYtUrl = null
                    prefilledVodTitle = null
                    initialScheduleDate = if (currentTab == TrackerTab.CALENDAR) selectedDateKey else null
                    showFormSheet = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_add_clip)
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.fab_add_clip),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .testTag("fab_add_clip")
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = currentTab,
                modifier = Modifier.fillMaxSize(),
                label = "tracker_tab_crossfade"
            ) { tab ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                when (tab) {
                    TrackerTab.LIST -> {
                        LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "header") {
                    StudioHeader(
                        readyScheduledCount = uiState.stats.readyScheduled,
                        onOpenBackupMenu = { showBackupSheet = true }
                    )
                }

                item(key = "stats") {
                    StatsRow(
                        stats = uiState.stats,
                        selectedStatus = uiState.selectedStatus,
                        onStatusClick = { status -> viewModel.onSelectStatus(status) }
                    )
                }

                item(key = "search_controls") {
                    Spacer(Modifier.height(2.dp))
                    SearchAndQuickControls(
                        searchQuery = uiState.searchQuery,
                        onSearchChange = viewModel::onSearchChange,
                        sortOption = uiState.sortOption,
                        onToggleSort = {
                            val next = if (uiState.sortOption == SortOption.NEWEST) {
                                SortOption.PRIORITY
                            } else {
                                SortOption.NEWEST
                            }
                            viewModel.onSelectSort(next)
                        },
                        hidePosted = uiState.hidePosted,
                        onToggleHidePosted = { viewModel.onToggleHidePosted(!uiState.hidePosted) },
                        filtersExpanded = filtersExpanded,
                        activeFilterCount = uiState.activeFilterCount,
                        onToggleFiltersExpanded = { filtersExpanded = !filtersExpanded },
                        selectedCategory = uiState.selectedCategory,
                        onSelectCategory = viewModel::onSelectCategory,
                        selectedStatus = uiState.selectedStatus,
                        onSelectStatus = viewModel::onSelectStatus,
                        selectedPlatform = uiState.selectedPlatform,
                        onSelectPlatform = viewModel::onSelectPlatform,
                        onResetFilters = {
                            viewModel.resetFilters()
                            filtersExpanded = false
                        }
                    )
                }

                // Subtle helper hint line showing count & tap-to-cycle tip
                item(key = "list_caption") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Menampilkan ${uiState.visibleClips.size} clip",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tap kartu = ganti status",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (uiState.visibleClips.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyClipsState(
                            hasFilter = uiState.hasActiveQueryOrFilter && uiState.allClips.isNotEmpty(),
                            onResetFilter = {
                                viewModel.resetFilters()
                                filtersExpanded = false
                            }
                        )
                    }
                } else {
                    items(
                        items = uiState.visibleClips,
                        key = { it.id }
                    ) { clip ->
                        ClipCard(
                            clip = clip,
                            onCycleStatus = { cycleStatusAction(clip) },
                            onToggleViral = { viewModel.toggleViral(clip) },
                            onCopyCaption = { copyCaptionAction(clip) },
                            onOpenYouTube = { openYouTubeAction(clip) },
                            onEdit = {
                                editingClip = clip
                                initialScheduleDate = null
                                showFormSheet = true
                            },
                            onRequestDelete = { clipPendingDelete = clip },
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .animateItem()
                        )
                    }
                }
            }
                    }

                    TrackerTab.CALENDAR -> {
                        UploadCalendarContent(
                            allClips = uiState.allClips,
                            displayYear = displayYear,
                            displayMonthZeroBased = displayMonth,
                            selectedDateKey = selectedDateKey,
                            onPrevMonth = {
                                if (displayMonth == 0) {
                                    displayMonth = 11
                                    displayYear -= 1
                                } else {
                                    displayMonth -= 1
                                }
                            },
                            onNextMonth = {
                                if (displayMonth == 11) {
                                    displayMonth = 0
                                    displayYear += 1
                                } else {
                                    displayMonth += 1
                                }
                            },
                            onJumpToday = {
                                val now = Calendar.getInstance()
                                displayYear = now.get(Calendar.YEAR)
                                displayMonth = now.get(Calendar.MONTH)
                                selectedDateKey = ClipUtils.todayDateKey()
                            },
                            onSelectDate = { dateKey -> selectedDateKey = dateKey },
                            onOpenBackupMenu = { showBackupSheet = true },
                            onScheduleNewClip = { dateKey ->
                                editingClip = null
                                prefilledYtUrl = null
                                prefilledVodTitle = null
                                initialScheduleDate = dateKey
                                showFormSheet = true
                            },
                            onQuickScheduleClip = { clip, scheduledAt ->
                                viewModel.scheduleClip(clip, scheduledAt) {
                                    showFeedback(
                                        context.getString(
                                            R.string.calendar_scheduled_success,
                                            ClipUtils.formatScheduledDisplay(scheduledAt)
                                        )
                                    )
                                }
                            },
                            onCycleStatus = cycleStatusAction,
                            onToggleViral = { viewModel.toggleViral(it) },
                            onCopyCaption = copyCaptionAction,
                            onOpenYouTube = openYouTubeAction,
                            onEditClip = { clip ->
                                editingClip = clip
                                initialScheduleDate = null
                                prefilledYtUrl = null
                                prefilledVodTitle = null
                                showFormSheet = true
                            },
                            onRequestDelete = { clipPendingDelete = it }
                        )
                    }

                    TrackerTab.STATS -> {
                        PerformanceContent(
                            performance = uiState.performance,
                            onChangeDailyTarget = viewModel::onSetDailyTarget,
                            onEditClip = { clip ->
                                editingClip = clip
                                initialScheduleDate = null
                                prefilledYtUrl = null
                                prefilledVodTitle = null
                                showFormSheet = true
                            },
                            onOpenBackupMenu = { showBackupSheet = true }
                        )
                    }
                }
                }
            }
        }
    }

    // Add / Edit Bottom Sheet
    if (showFormSheet) {
        ClipFormSheet(
            editingClip = editingClip,
            initialScheduledDate = initialScheduleDate,
            prefilledYoutubeUrl = prefilledYtUrl,
            prefilledVodTitle = prefilledVodTitle,
            captionTemplates = uiState.captionTemplates,
            onDismiss = {
                showFormSheet = false
                editingClip = null
                initialScheduleDate = null
                prefilledYtUrl = null
                prefilledVodTitle = null
            },
            onSave = { entity, isEditing ->
                viewModel.saveClip(entity)
                showFormSheet = false
                editingClip = null
                initialScheduleDate = null
                prefilledYtUrl = null
                prefilledVodTitle = null
                showFeedback(context.getString(if (isEditing) R.string.clip_updated else R.string.clip_saved))
            }
        )
    }

    // Backup & List Management Sheet
    if (showBackupSheet) {
        BackupManageSheet(
            totalCount = uiState.allClips.size,
            postedCount = uiState.stats.posted,
            hidePosted = uiState.hidePosted,
            reminderEnabled = uiState.reminderEnabled,
            reminderLeadMinutes = uiState.reminderLeadMinutes,
            onToggleHidePosted = viewModel::onToggleHidePosted,
            onToggleReminder = { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        viewModel.onSetReminderEnabled(true)
                    } else {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    viewModel.onSetReminderEnabled(enabled)
                }
            },
            onSelectReminderLead = viewModel::onSetReminderLeadMinutes,
            onOpenCaptionPresets = {
                showBackupSheet = false
                showCaptionPresetsDialog = true
            },
            onExportCsv = {
                showBackupSheet = false
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                exportCsvLauncher.launch("windah_clips_$stamp.csv")
            },
            onExportJson = {
                showBackupSheet = false
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                exportJsonLauncher.launch("windah_clips_$stamp.json")
            },
            onImportJson = {
                showBackupSheet = false
                importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onRequestDeleteAllPosted = {
                showBackupSheet = false
                if (uiState.stats.posted == 0) {
                    showFeedback(context.getString(R.string.no_posted_clips))
                } else {
                    showDeleteAllPostedDialog = true
                }
            },
            onDismiss = { showBackupSheet = false }
        )
    }

    // Caption Presets Dialog
    if (showCaptionPresetsDialog) {
        CaptionPresetsDialog(
            templates = uiState.captionTemplates,
            onSave = { map ->
                map.forEach { (platform, template) ->
                    viewModel.onSetCaptionTemplate(platform, template)
                }
                showCaptionPresetsDialog = false
                showFeedback(context.getString(R.string.preset_caption_saved))
            },
            onResetDefault = {
                viewModel.onResetCaptionTemplates()
            },
            onDismiss = { showCaptionPresetsDialog = false }
        )
    }

    // Single Delete Confirmation Dialog
    clipPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { clipPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = {
                Text(
                    text = "\"${target.hook}\"\n\n${stringResource(R.string.confirm_delete_message)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        UploadReminderScheduler.cancelReminder(context, target.id)
                        viewModel.deleteClip(target.id) {
                            showFeedback(context.getString(R.string.clip_deleted))
                        }
                        clipPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { clipPendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Delete All Posted Confirmation Dialog
    if (showDeleteAllPostedDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllPostedDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.confirm_delete_posted_title)) },
            text = {
                Text(
                    text = "${uiState.stats.posted} clip Posted akan dihapus. ${stringResource(R.string.confirm_delete_posted_message)}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteAllPosted { deleted ->
                            showFeedback(context.getString(R.string.posted_deleted, deleted))
                        }
                        showDeleteAllPostedDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllPostedDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Import JSON Merge / Replace Dialog
    pendingImportedClips?.let { imported ->
        AlertDialog(
            onDismissRequest = { pendingImportedClips = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.import_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.import_dialog_message, imported.size),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            viewModel.mergeClips(imported) { count ->
                                showFeedback(context.getString(R.string.import_merge_success, count))
                            }
                            pendingImportedClips = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.import_merge))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.replaceAllClips(imported) { count ->
                                showFeedback(context.getString(R.string.import_replace_success, count))
                            }
                            pendingImportedClips = null
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.import_replace),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { pendingImportedClips = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun EmptyClipsState(
    hasFilter: Boolean,
    onResetFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (hasFilter) Icons.Rounded.SearchOff else Icons.Rounded.ContentCut,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(56.dp)
        )
        Text(
            text = stringResource(if (hasFilter) R.string.empty_filtered_title else R.string.empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(if (hasFilter) R.string.empty_filtered_subtitle else R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (hasFilter) {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onResetFilter,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.reset_filter))
            }
        }
    }
}
