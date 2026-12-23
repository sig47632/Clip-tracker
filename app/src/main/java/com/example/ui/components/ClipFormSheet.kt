package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClipCategory
import com.example.data.ClipEntity
import com.example.data.ClipPlatform
import com.example.data.ClipStatus
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.ViralGold
import com.example.util.ClipUtils
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipFormSheet(
    editingClip: ClipEntity?,
    initialScheduledDate: String? = null,
    prefilledYoutubeUrl: String? = null,
    prefilledVodTitle: String? = null,
    captionTemplates: Map<ClipPlatform, String> = ClipPlatform.entries.associateWith { it.defaultCaptionTemplate },
    onDismiss: () -> Unit,
    onSave: (ClipEntity, Boolean) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingClip != null

    var vodTitle by remember(editingClip, prefilledVodTitle) {
        mutableStateOf(editingClip?.vodTitle ?: prefilledVodTitle.orEmpty())
    }
    var hook by remember(editingClip) { mutableStateOf(editingClip?.hook.orEmpty()) }
    var timestamp by remember(editingClip) { mutableStateOf(editingClip?.timestamp ?: "00:00:00") }
    var duration by remember(editingClip) { mutableStateOf(editingClip?.duration.orEmpty()) }
    var youtubeUrl by remember(editingClip, prefilledYoutubeUrl) {
        mutableStateOf(editingClip?.youtubeUrl ?: prefilledYoutubeUrl.orEmpty())
    }
    var category by remember(editingClip) { mutableStateOf(editingClip?.categoryEnum ?: ClipCategory.LUCU) }
    var platform by remember(editingClip) { mutableStateOf(editingClip?.platformEnum ?: ClipPlatform.TIKTOK) }
    var status by remember(editingClip) { mutableStateOf(editingClip?.statusEnum ?: ClipStatus.DRAFT) }
    var scheduledAt by remember(editingClip, initialScheduledDate) {
        mutableStateOf(
            editingClip?.scheduledAt
                ?: initialScheduledDate?.let { "$it 19:00" }
                ?: ""
        )
    }
    var isViral by remember(editingClip) { mutableStateOf(editingClip?.isViral ?: false) }

    var editNotes by remember(editingClip) { mutableStateOf(editingClip?.editNotes.orEmpty()) }
    var checkCut by remember(editingClip) { mutableStateOf(editingClip?.checkCut ?: false) }
    var checkSubtitle by remember(editingClip) { mutableStateOf(editingClip?.checkSubtitle ?: false) }
    var checkSfx by remember(editingClip) { mutableStateOf(editingClip?.checkSfx ?: false) }
    var checkColor by remember(editingClip) { mutableStateOf(editingClip?.checkColor ?: false) }
    var viewsText by remember(editingClip) { mutableStateOf(editingClip?.viewsCount?.toString().orEmpty()) }
    var likesText by remember(editingClip) { mutableStateOf(editingClip?.likesCount?.toString().orEmpty()) }

    var vodError by remember { mutableStateOf<String?>(null) }
    var hookError by remember { mutableStateOf<String?>(null) }
    var timestampError by remember { mutableStateOf<String?>(null) }
    var youtubeError by remember { mutableStateOf<String?>(null) }

    val errVodRequired = stringResource(R.string.err_vod_required)
    val errHookRequired = stringResource(R.string.err_hook_required)
    val errTimestampFormat = stringResource(R.string.err_timestamp_format)
    val errYoutubeFormat = stringResource(R.string.err_youtube_format)

    val parsedYtPreview = remember(youtubeUrl, timestamp) {
        if (youtubeUrl.isNotBlank() && ClipUtils.isValidYouTubeUrl(youtubeUrl) && ClipUtils.isValidTimestamp(timestamp)) {
            ClipUtils.buildYouTubeTimestampUrl(youtubeUrl, timestamp)
        } else {
            null
        }
    }

    val openDateTimePicker = {
        val cal = Calendar.getInstance()
        if (scheduledAt.length >= 16) {
            runCatching {
                val parts = scheduledAt.split(" ")
                val d = parts[0].split("-")
                val t = parts[1].split(":")
                cal.set(d[0].toInt(), d[1].toInt() - 1, d[2].toInt(), t[0].toInt(), t[1].toInt())
            }
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val pickedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        val pickedTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                        scheduledAt = "$pickedDate $pickedTime"
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(if (isEditing) R.string.form_edit_title else R.string.form_add_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("form_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Scrollable form body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Judul VOD / Live
                OutlinedTextField(
                    value = vodTitle,
                    onValueChange = {
                        vodTitle = it
                        if (vodError != null) vodError = null
                    },
                    label = { Text(stringResource(R.string.label_vod_title)) },
                    placeholder = { Text(stringResource(R.string.hint_vod)) },
                    isError = vodError != null,
                    supportingText = vodError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = formTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_vod_title")
                )

                // Hook / Ide Judul Clip
                OutlinedTextField(
                    value = hook,
                    onValueChange = {
                        hook = it
                        if (hookError != null) hookError = null
                    },
                    label = { Text(stringResource(R.string.label_hook)) },
                    placeholder = { Text(stringResource(R.string.hint_hook)) },
                    isError = hookError != null,
                    supportingText = hookError?.let { { Text(it) } },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = formTextFieldColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_hook")
                )

                // Timestamp + Durasi row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = timestamp,
                        onValueChange = {
                            timestamp = it
                            if (timestampError != null) timestampError = null
                        },
                        label = { Text(stringResource(R.string.label_timestamp)) },
                        placeholder = { Text("00:00:00") },
                        textStyle = MonoBadgeStyle.copy(
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        isError = timestampError != null,
                        supportingText = timestampError?.let { { Text(it) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = formTextFieldColors(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("input_timestamp")
                    )

                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it },
                        label = { Text(stringResource(R.string.label_duration)) },
                        placeholder = { Text("45s") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = formTextFieldColors(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("input_duration")
                    )
                }

                // YouTube URL with 1-tap clipboard paste
                OutlinedTextField(
                    value = youtubeUrl,
                    onValueChange = {
                        youtubeUrl = it
                        if (youtubeError != null) youtubeError = null
                    },
                    label = { Text(stringResource(R.string.label_youtube_url)) },
                    placeholder = { Text(stringResource(R.string.hint_youtube)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = AccentCyan
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                if (!pasted.isNullOrEmpty()) {
                                    youtubeUrl = pasted
                                    youtubeError = null
                                }
                            },
                            modifier = Modifier.testTag("paste_youtube_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.cd_paste_url),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    isError = youtubeError != null,
                    supportingText = youtubeError?.let { { Text(it) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = formTextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_youtube_url")
                )

                if (parsedYtPreview != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AccentCyan.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = AccentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = parsedYtPreview,
                            style = MonoBadgeStyle,
                            color = AccentCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Category selector
                SheetSectionLabel(stringResource(R.string.label_category))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClipCategory.entries.forEach { cat ->
                        val selected = category == cat
                        val palette = cat.colors()
                        FilterChip(
                            selected = selected,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            leadingIcon = {
                                Icon(
                                    imageVector = cat.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.container,
                                selectedLabelColor = palette.content,
                                selectedLeadingIconColor = palette.content,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = palette.content
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Platform selector
                SheetSectionLabel(stringResource(R.string.label_platform))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClipPlatform.entries.forEach { pf ->
                        val selected = platform == pf
                        FilterChip(
                            selected = selected,
                            onClick = { platform = pf },
                            label = { Text(pf.label, maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    imageVector = pf.icon(),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                iconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        )
                    }
                }

                // Status selector
                SheetSectionLabel(stringResource(R.string.label_status))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClipStatus.entries.forEach { st ->
                        val selected = status == st
                        val palette = st.colors()
                        FilterChip(
                            selected = selected,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.container,
                                selectedLabelColor = palette.content,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = palette.content
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Schedule picker
                SheetSectionLabel(stringResource(R.string.label_schedule))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = openDateTimePicker,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("pick_schedule_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (scheduledAt.isBlank()) Icons.Rounded.CalendarMonth else Icons.Rounded.Schedule,
                                contentDescription = stringResource(R.string.cd_pick_date),
                                tint = if (scheduledAt.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else AccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (scheduledAt.isBlank()) {
                                    "Pilih tanggal & jam upload"
                                } else {
                                    ClipUtils.formatScheduledDisplay(scheduledAt)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (scheduledAt.isBlank()) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                }
                            )
                        }
                    }

                    if (scheduledAt.isNotBlank()) {
                        Surface(
                            onClick = { scheduledAt = "" },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_schedule),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // Viral Potential Toggle
                Surface(
                    onClick = { isViral = !isViral },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isViral) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (isViral) ViralGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("viral_switch_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isViral) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (isViral) ViralGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_viral),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isViral) ViralGold else MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = stringResource(R.string.viral_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isViral,
                            onCheckedChange = { isViral = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.background,
                                checkedTrackColor = ViralGold
                            )
                        )
                    }
                }

                // Editing Checklist & Notes
                SheetSectionLabel(stringResource(R.string.label_edit_checklist))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val checks = listOf(
                        Triple(stringResource(R.string.check_cut), checkCut) { v: Boolean -> checkCut = v },
                        Triple(stringResource(R.string.check_subtitle), checkSubtitle) { v: Boolean -> checkSubtitle = v },
                        Triple(stringResource(R.string.check_sfx), checkSfx) { v: Boolean -> checkSfx = v },
                        Triple(stringResource(R.string.check_color), checkColor) { v: Boolean -> checkColor = v }
                    )
                    checks.forEach { (label, checked, onToggle) ->
                        FilterChip(
                            selected = checked,
                            onClick = { onToggle(!checked) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StatusReadyBg,
                                selectedLabelColor = StatusReady,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = checked,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = StatusReady
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = editNotes,
                    onValueChange = { editNotes = it },
                    label = { Text(stringResource(R.string.label_edit_notes)) },
                    placeholder = { Text(stringResource(R.string.hint_edit_notes)) },
                    minLines = 1,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = formTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_notes")
                )

                // Optional Performance Metrics (Views / Likes)
                SheetSectionLabel(stringResource(R.string.label_performance_optional))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = viewsText,
                        onValueChange = { input -> viewsText = input.filter { it.isDigit() } },
                        label = { Text(stringResource(R.string.label_views)) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = formTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_views")
                    )
                    OutlinedTextField(
                        value = likesText,
                        onValueChange = { input -> likesText = input.filter { it.isDigit() } },
                        label = { Text(stringResource(R.string.label_likes)) },
                        placeholder = { Text("0") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = formTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_likes")
                    )
                }

                // Caption Preview (uses active platform template)
                if (hook.isNotBlank() || vodTitle.isNotBlank()) {
                    val activeTemplate = captionTemplates[platform] ?: platform.defaultCaptionTemplate
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Preview Caption (${platform.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = ClipUtils.buildCaptionFromTemplate(
                                hook = hook.ifBlank { "[Hook]" },
                                vodTitle = vodTitle.ifBlank { "[Judul VOD]" },
                                category = category.label,
                                platform = platform.label,
                                template = activeTemplate
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // Sticky bottom Save button
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        val trimmedVod = vodTitle.trim()
                        val trimmedHook = hook.trim()
                        val trimmedTs = timestamp.trim()
                        val trimmedUrl = youtubeUrl.trim()

                        var valid = true
                        if (trimmedVod.isEmpty()) {
                            vodError = errVodRequired
                            valid = false
                        }
                        if (trimmedHook.isEmpty()) {
                            hookError = errHookRequired
                            valid = false
                        }
                        if (!ClipUtils.isValidTimestamp(trimmedTs)) {
                            timestampError = errTimestampFormat
                            valid = false
                        }
                        if (!ClipUtils.isValidYouTubeUrl(trimmedUrl)) {
                            youtubeError = errYoutubeFormat
                            valid = false
                        }
                        if (!valid) return@Button

                        val now = System.currentTimeMillis()
                        val normalizedTs = ClipUtils.normalizeTimestamp(trimmedTs)
                        val entity = ClipEntity(
                            id = editingClip?.id ?: UUID.randomUUID().toString(),
                            vodTitle = trimmedVod,
                            timestamp = normalizedTs,
                            youtubeUrl = trimmedUrl,
                            category = category.label,
                            hook = trimmedHook,
                            platform = platform.label,
                            duration = duration.trim(),
                            scheduledAt = scheduledAt.trim(),
                            status = status.label,
                            isViral = isViral,
                            createdAt = editingClip?.createdAt ?: now,
                            updatedAt = now,
                            editNotes = editNotes.trim(),
                            checkCut = checkCut,
                            checkSubtitle = checkSubtitle,
                            checkSfx = checkSfx,
                            checkColor = checkColor,
                            viewsCount = viewsText.toLongOrNull(),
                            likesCount = likesText.toLongOrNull(),
                            postedAt = editingClip?.postedAt
                        )
                        onSave(entity, isEditing)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_clip_button")
                ) {
                    Text(
                        text = stringResource(if (isEditing) R.string.update else R.string.save),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun formTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedTextColor = MaterialTheme.colorScheme.onBackground,
    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
