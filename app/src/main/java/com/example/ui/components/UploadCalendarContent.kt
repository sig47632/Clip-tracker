package com.example.ui.components

import android.app.TimePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClipEntity
import com.example.data.ClipStatus
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StatusReady
import com.example.util.ClipUtils
import java.util.Calendar
import java.util.Locale

private val DAY_LABELS_ID = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@Composable
fun UploadCalendarContent(
    allClips: List<ClipEntity>,
    displayYear: Int,
    displayMonthZeroBased: Int,
    selectedDateKey: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenBackupMenu: () -> Unit,
    onScheduleNewClip: (String) -> Unit,
    onQuickScheduleClip: (ClipEntity, String) -> Unit,
    onCycleStatus: (ClipEntity) -> Unit,
    onToggleViral: (ClipEntity) -> Unit,
    onCopyCaption: (ClipEntity) -> Unit,
    onOpenYouTube: (ClipEntity) -> Unit,
    onEditClip: (ClipEntity) -> Unit,
    onRequestDelete: (ClipEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayKey = remember { ClipUtils.todayDateKey() }
    val todayCal = remember { Calendar.getInstance() }
    val isCurrentMonth = displayYear == todayCal.get(Calendar.YEAR) &&
        displayMonthZeroBased == todayCal.get(Calendar.MONTH)

    val clipsByDate = remember(allClips) {
        allClips
            .mapNotNull { clip ->
                ClipUtils.extractDateKey(clip.scheduledAt)?.let { key -> key to clip }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, list) -> list.sortedBy { ClipUtils.extractTimePart(it.scheduledAt) } }
    }

    val monthPrefix = remember(displayYear, displayMonthZeroBased) {
        String.format(Locale.US, "%04d-%02d-", displayYear, displayMonthZeroBased + 1)
    }
    val monthScheduledCount = remember(clipsByDate, monthPrefix) {
        clipsByDate.filterKeys { it.startsWith(monthPrefix) }.values.sumOf { it.size }
    }

    val selectedClips = clipsByDate[selectedDateKey].orEmpty()
    val unscheduledClips = remember(allClips) {
        allClips
            .filter { it.scheduledAt.isBlank() && it.statusEnum != ClipStatus.POSTED }
            .sortedWith(compareByDescending<ClipEntity> { it.isViral }.thenByDescending { it.createdAt })
    }

    val gridCells = remember(displayYear, displayMonthZeroBased) {
        ClipUtils.buildMonthGridCells(displayYear, displayMonthZeroBased)
    }
    val monthTitle = remember(displayYear, displayMonthZeroBased) {
        ClipUtils.formatMonthYear(displayYear, displayMonthZeroBased)
    }
    val selectedDateLabel = remember(selectedDateKey) {
        ClipUtils.formatFullDateFromKey(selectedDateKey)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cal_header") {
            CalendarHeader(
                monthScheduledCount = monthScheduledCount,
                onOpenBackupMenu = onOpenBackupMenu
            )
        }

        item(key = "cal_grid_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onPrevMonth,
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_month),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isCurrentMonth || selectedDateKey != todayKey) {
                            TextButton(
                                onClick = onJumpToday,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("calendar_today_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.calendar_today),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AccentCyan
                                )
                            }
                        }

                        IconButton(
                            onClick = onNextMonth,
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_month),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    // Day-of-week header
                    Row(modifier = Modifier.fillMaxWidth()) {
                        DAY_LABELS_ID.forEachIndexed { idx, label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx >= 5) AccentCoral.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Week rows (every tappable day cell >= 48dp height!)
                    val weeks = remember(gridCells) { gridCells.chunked(7) }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        weeks.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                week.forEach { day ->
                                    if (day == null) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        )
                                    } else {
                                        val dateKey = ClipUtils.formatDateKey(
                                            displayYear,
                                            displayMonthZeroBased,
                                            day
                                        )
                                        val dayClips = clipsByDate[dateKey].orEmpty()
                                        CalendarDayCell(
                                            day = day,
                                            dateKey = dateKey,
                                            isToday = dateKey == todayKey,
                                            isSelected = dateKey == selectedDateKey,
                                            statusDots = dayClips.map { it.statusEnum },
                                            onClick = { onSelectDate(dateKey) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact status dot legend
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClipStatus.entries.forEach { status ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(status.colors().content)
                                )
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected date header row
        item(key = "selected_date_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDateLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedClips.isEmpty()) "Tidak ada upload dijadwalkan"
                        else "${selectedClips.size} jadwal upload",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedClips.any { it.isReadyWithSchedule }) StatusReady
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = { onScheduleNewClip(selectedDateKey) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("calendar_add_for_date")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Tambah",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (selectedClips.isEmpty()) {
            item(key = "cal_empty_day") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = stringResource(R.string.calendar_no_uploads_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.calendar_no_uploads_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { onScheduleNewClip(selectedDateKey) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.calendar_schedule_clip))
                        }
                    }
                }
            }
        } else {
            items(
                items = selectedClips,
                key = { "cal_${it.id}" }
            ) { clip ->
                ClipCard(
                    clip = clip,
                    onCycleStatus = { onCycleStatus(clip) },
                    onToggleViral = { onToggleViral(clip) },
                    onCopyCaption = { onCopyCaption(clip) },
                    onOpenYouTube = { onOpenYouTube(clip) },
                    onEdit = { onEditClip(clip) },
                    onRequestDelete = { onRequestDelete(clip) },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateItem()
                )
            }
        }

        // Unscheduled clips quick-assign tray
        if (unscheduledClips.isNotEmpty()) {
            item(key = "unscheduled_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.calendar_unscheduled_title)} (${unscheduledClips.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(
                items = unscheduledClips.take(6),
                key = { "unsched_${it.id}" }
            ) { clip ->
                UnscheduledClipRow(
                    clip = clip,
                    onQuickSchedule = {
                        TimePickerDialog(
                            context,
                            { _, hourOfDay, minute ->
                                val timeStr = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                                onQuickScheduleClip(clip, "$selectedDateKey $timeStr")
                            },
                            19,
                            0,
                            true
                        ).show()
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .animateItem()
                )
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    monthScheduledCount: Int,
    onOpenBackupMenu: () -> Unit
) {
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val secondaryGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.16f, 0f),
                        radius = size.width * 0.6f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.25f),
                        radius = size.width * 0.45f
                    )
                )
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(AccentCyan, AccentCyan.copy(alpha = 0.72f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.calendar_month_summary, monthScheduledCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onOpenBackupMenu,
            modifier = Modifier.testTag("calendar_backup_menu_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.cd_menu_backup),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    dateKey: String,
    isToday: Boolean,
    isSelected: Boolean,
    statusDots: List<ClipStatus>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bgColor by animateColorAsState(
        targetValue = when {
            isSelected -> AccentCoral
            isToday -> AccentCyan.copy(alpha = 0.14f)
            statusDots.isNotEmpty() -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            else -> Color.Transparent
        },
        label = "day_bg"
    )
    val borderColor = when {
        isSelected -> AccentCoral
        isToday -> AccentCyan.copy(alpha = 0.65f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("calendar_day_$dateKey"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(12.dp),
            border = if (borderColor != Color.Transparent) BorderStroke(1.2.dp, borderColor) else null,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = day.toString(),
                    style = MonoBadgeStyle,
                    color = when {
                        isSelected -> Color.White
                        isToday -> AccentCyan
                        statusDots.isNotEmpty() -> MaterialTheme.colorScheme.onBackground
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isSelected || isToday || statusDots.isNotEmpty()) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Medium
                    }
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(6.dp)
                ) {
                    statusDots.take(3).forEach { status ->
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) Color.White else status.colors().content
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnscheduledClipRow(
    clip: ClipEntity,
    onQuickSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusPalette = clip.statusEnum.colors()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusPalette.content)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clip.hook,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${clip.statusEnum.label} • ${clip.platformEnum.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Surface(
                onClick = onQuickSchedule,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.4f)),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("quick_schedule_${clip.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.calendar_quick_schedule),
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentCyan
                    )
                }
            }
        }
    }
}
