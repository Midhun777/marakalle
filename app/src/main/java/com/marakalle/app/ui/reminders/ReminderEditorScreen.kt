package com.marakalle.app.ui.reminders

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.CompactClockNumeralStyle
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoBadge
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.NeoDatePickerDialog
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoIconButton
import com.marakalle.app.core.designsystem.NeoSwitch
import com.marakalle.app.core.designsystem.NeoTextField
import com.marakalle.app.core.designsystem.NeoTimePickerDialog
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.core.designsystem.readableInkOn
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.notifications.SoundHelper
import com.marakalle.app.notifications.SoundPreviewPlayer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private data class DatePickerTarget(val localKey: String, val isEndDate: Boolean, val current: LocalDate)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderEditorScreen(
    viewModel: ReminderEditorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val context = LocalContext.current

    var timePickerTargetKey by remember { mutableStateOf<String?>(null) }
    var datePickerTarget by remember { mutableStateOf<DatePickerTarget?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isPreviewing by remember { mutableStateOf(false) }

    val previewPlayer = remember(context) { SoundPreviewPlayer(context) }
    DisposableEffect(previewPlayer) {
        onDispose { previewPlayer.release() }
    }

    LaunchedEffect(state.savedSuccessfully, state.deletedSuccessfully) {
        if (state.savedSuccessfully || state.deletedSuccessfully) {
            previewPlayer.stop()
            onNavigateBack()
        }
    }

    val soundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            SoundHelper.takePersistentReadPermission(context, uri)
            val result = SoundHelper.validateAndDescribe(context, uri)
            result.onSuccess { picked ->
                viewModel.onSoundSelected(picked.uriString, picked.displayName)
            }.onFailure { err ->
                viewModel.setError(err.message ?: "Could not use this audio file.")
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .imePadding(),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeoIconButton(
                icon = MarakalleIcons.ArrowBack,
                contentDescription = "Back",
                onClick = {
                    previewPlayer.stop()
                    onNavigateBack()
                },
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isEditing) "Edit Reminder" else "New Reminder",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.ink,
                )
                Text(
                    text = "Set one or multiple independent daily times",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            if (state.isEditing) {
                NeoIconButton(
                    icon = MarakalleIcons.Delete,
                    contentDescription = "Delete reminder",
                    iconTint = colors.berry,
                    onClick = { showDeleteConfirm = true },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Quick multi-time preset for new reminders
            if (!state.isEditing) {
                item("preset") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceButter,
                        border = BorderStroke(1.3.dp, colors.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.applyMedicinePreset() },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                painter = painterResource(MarakalleIcons.Sparkle),
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Preset: Daily Medicine (3×)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                )
                                Text(
                                    text = "8:00 AM · 6:00 PM · 9:00 PM daily",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                )
                            }
                            NeoBadge(
                                text = "APPLY",
                                backgroundColor = colors.marigold,
                                contentColor = colors.onMarigold,
                            )
                        }
                    }
                }
            }

            // Validation Error Banner
            if (!state.errorMessage.isNullOrBlank()) {
                item("error") {
                    NeoCard(
                        backgroundColor = colors.surfacePeach,
                        borderColor = colors.berry,
                        borderWidth = 1.6.dp,
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = state.errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.berry,
                        )
                    }
                }
            }

            // Title & Description
            item("basics") {
                NeoCard(shadowOffset = 2.dp, borderColor = colors.borderStrong) {
                    NeoTextField(
                        value = state.title,
                        onValueChange = viewModel::onTitleChange,
                        label = "Title *",
                        placeholder = "e.g., Daily Medicine, Call Amma...",
                    )
                    Spacer(Modifier.height(14.dp))
                    NeoTextField(
                        value = state.description,
                        onValueChange = viewModel::onDescriptionChange,
                        label = "Description",
                        placeholder = "Short note shown in notification",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 3,
                    )
                }
            }

            // Category & Priority
            item("category_priority") {
                NeoCard {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.categories.forEach { cat ->
                            val selected = state.categoryId == cat.id
                            NeoFilterPill(
                                label = cat.name,
                                selected = selected,
                                selectedColor = categoryColor(cat.colorHex),
                                leadingIcon = MarakalleIcons.forCategory(cat.iconKey),
                                onClick = { viewModel.onCategorySelect(cat.id) },
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "PRIORITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Priority.entries.forEach { p ->
                            val chipColor = when (p) {
                                Priority.LOW -> colors.teal
                                Priority.MEDIUM -> colors.marigold
                                Priority.HIGH -> colors.berry
                            }
                            NeoFilterPill(
                                label = p.label,
                                selected = state.priority == p,
                                selectedColor = chipColor,
                                onClick = { viewModel.onPrioritySelect(p) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Schedules Section Header
            item("sched_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Reminder Times (${state.schedules.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink,
                    )
                    TextButton(onClick = viewModel::addSchedule) {
                        Icon(
                            painter = painterResource(MarakalleIcons.Add),
                            contentDescription = null,
                            tint = colors.vermilionDeep,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Add Time",
                            color = colors.vermilionDeep,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Individual Schedule Cards
            itemsIndexed(
                items = state.schedules,
                key = { _, item -> item.localKey },
            ) { index, sched ->
                ScheduleEditorCard(
                    index = index,
                    schedule = sched,
                    canRemove = state.schedules.size > 1,
                    use24Hour = state.settings.use24HourClock,
                    onTimeClick = { timePickerTargetKey = sched.localKey },
                    onLabelChange = { viewModel.updateScheduleLabel(sched.localKey, it) },
                    onEnabledChange = { viewModel.updateScheduleEnabled(sched.localKey, it) },
                    onRepeatChange = { viewModel.updateScheduleRepeat(sched.localKey, it) },
                    onToggleDay = { viewModel.toggleScheduleDay(sched.localKey, it) },
                    onIntervalChange = { viewModel.updateScheduleInterval(sched.localKey, it) },
                    onPickStartDate = {
                        datePickerTarget = DatePickerTarget(
                            localKey = sched.localKey,
                            isEndDate = false,
                            current = LocalDate.ofEpochDay(sched.startDateEpochDay),
                        )
                    },
                    onPickEndDate = {
                        datePickerTarget = DatePickerTarget(
                            localKey = sched.localKey,
                            isEndDate = true,
                            current = sched.endDateEpochDay?.let { LocalDate.ofEpochDay(it) }
                                ?: LocalDate.ofEpochDay(sched.startDateEpochDay).plusMonths(1),
                        )
                    },
                    onClearEndDate = { viewModel.updateScheduleEndDate(sched.localKey, null) },
                    onRemove = { viewModel.removeSchedule(sched.localKey) },
                )
            }

            // Notification Sound Override
            item("sound") {
                NeoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOTIFICATION SOUND",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = state.soundLabel ?: "App default (${state.settings.notificationSoundLabel})",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        NeoIconButton(
                            icon = if (isPreviewing) MarakalleIcons.Stop else MarakalleIcons.Play,
                            contentDescription = if (isPreviewing) "Stop preview" else "Preview sound",
                            containerColor = colors.surfaceButter,
                            size = 40.dp,
                            onClick = {
                                if (isPreviewing) {
                                    previewPlayer.stop()
                                    isPreviewing = false
                                } else {
                                    isPreviewing = true
                                    previewPlayer.play(
                                        uriString = state.soundUri ?: state.settings.notificationSoundUri,
                                        onCompleted = { isPreviewing = false },
                                        onError = { msg ->
                                            isPreviewing = false
                                            viewModel.setError(msg)
                                        },
                                    )
                                }
                            },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoButton(
                            text = "Pick Audio",
                            onClick = { soundPicker.launch(arrayOf("audio/*")) },
                            containerColor = colors.surface,
                            contentColor = colors.ink,
                            leadingIcon = MarakalleIcons.Music,
                            minHeight = 42.dp,
                            shadowOffset = 1.5.dp,
                            modifier = Modifier.weight(1f),
                        )
                        if (state.soundUri != null) {
                            NeoButton(
                                text = "Use Default",
                                onClick = {
                                    previewPlayer.stop()
                                    isPreviewing = false
                                    viewModel.onSoundSelected(null, null)
                                },
                                containerColor = colors.surfaceMuted,
                                contentColor = colors.ink,
                                minHeight = 42.dp,
                                shadowOffset = 0.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Live Notification Preview
            item("preview") {
                val firstSched = state.schedules.firstOrNull()
                val timePreview = firstSched?.let {
                    DateTimeFormatters.formatTime(LocalTime.of(it.hour, it.minute), state.settings.use24HourClock)
                } ?: "08:00 AM"
                Column {
                    Text(
                        text = "NOTIFICATION PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                    NeoCard(
                        backgroundColor = colors.surfaceMuted,
                        borderColor = colors.borderStrong,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_marakalle_emblem),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "Marakalle · മറക്കല്ലേ · $timePreview",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.title.ifBlank { "Your reminder title" },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                        )
                        Text(
                            text = state.description.ifBlank { "Never forget what matters." },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeoBadge(text = "Done", backgroundColor = colors.teal, contentColor = colors.onTeal)
                            NeoBadge(
                                text = "Snooze ${state.settings.defaultSnoozeMinutes}m",
                                backgroundColor = colors.marigold,
                                contentColor = colors.onMarigold,
                            )
                        }
                    }
                }
            }

            item("bottom_spacer") {
                Spacer(Modifier.height(12.dp))
            }
        }

        // Sticky Save Footer
        Surface(
            color = colors.canvas,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column {
                HorizontalDivider(color = colors.divider, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NeoButton(
                        text = when {
                            state.isSaving -> "Saving..."
                            state.isEditing -> "Save Changes"
                            else -> "Save Reminder"
                        },
                        onClick = viewModel::save,
                        enabled = !state.isSaving,
                        containerColor = colors.ctaDark,
                        contentColor = colors.onCtaDark,
                        leadingIcon = MarakalleIcons.Check,
                        minHeight = 52.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    // Time picker dialog
    timePickerTargetKey?.let { key ->
        val sched = state.schedules.firstOrNull { it.localKey == key }
        if (sched != null) {
            NeoTimePickerDialog(
                initialHour = sched.hour,
                initialMinute = sched.minute,
                is24Hour = state.settings.use24HourClock,
                title = "Reminder Time",
                onDismiss = { timePickerTargetKey = null },
                onConfirm = { h, m ->
                    viewModel.updateScheduleTime(key, h, m)
                    timePickerTargetKey = null
                },
            )
        }
    }

    // Date picker dialog
    datePickerTarget?.let { target ->
        NeoDatePickerDialog(
            initialDate = target.current,
            onDismiss = { datePickerTarget = null },
            onConfirm = { picked ->
                if (target.isEndDate) {
                    viewModel.updateScheduleEndDate(target.localKey, picked)
                } else {
                    viewModel.updateScheduleStartDate(target.localKey, picked)
                }
                datePickerTarget = null
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            title = { Text("Delete reminder?", color = colors.ink) },
            text = {
                Text(
                    "All ${state.schedules.size} scheduled time(s) for \"${state.title}\" will be cancelled.",
                    color = colors.inkMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.delete()
                }) {
                    Text("Delete", color = colors.berry, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = colors.inkMuted)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleEditorCard(
    index: Int,
    schedule: EditableSchedule,
    canRemove: Boolean,
    use24Hour: Boolean,
    onTimeClick: () -> Unit,
    onLabelChange: (String) -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onRepeatChange: (RepeatType) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onClearEndDate: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MarakalleTheme.colors
    val time = LocalTime.of(schedule.hour.coerceIn(0, 23), schedule.minute.coerceIn(0, 59))
    val orderedDays = listOf(
        DayOfWeek.MONDAY to "M",
        DayOfWeek.TUESDAY to "T",
        DayOfWeek.WEDNESDAY to "W",
        DayOfWeek.THURSDAY to "T",
        DayOfWeek.FRIDAY to "F",
        DayOfWeek.SATURDAY to "S",
        DayOfWeek.SUNDAY to "S",
    )

    NeoCard(
        backgroundColor = if (schedule.enabled) colors.surface else colors.surfaceMuted,
        borderColor = if (schedule.enabled) colors.borderStrong else colors.border,
        shadowOffset = if (schedule.enabled) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Bold clickable retro clock badge
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceButter,
                border = BorderStroke(1.5.dp, colors.borderStrong),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTimeClick),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = DateTimeFormatters.formatTimeNumber(time, use24Hour),
                        style = CompactClockNumeralStyle,
                        color = colors.ink,
                    )
                    if (!use24Hour) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = DateTimeFormatters.formatTimePeriod(time, false),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            NeoSwitch(
                checked = schedule.enabled,
                onCheckedChange = onEnabledChange,
                activeTrackColor = colors.teal,
                contentDescription = "Enable time slot ${index + 1}",
            )

            if (canRemove) {
                NeoIconButton(
                    icon = MarakalleIcons.Close,
                    contentDescription = "Remove time slot",
                    onClick = onRemove,
                    size = 36.dp,
                    borderWidth = 1.dp,
                    cornerRadius = 10.dp,
                    iconTint = colors.berry,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        NeoTextField(
            value = schedule.label,
            onValueChange = onLabelChange,
            label = "",
            placeholder = "Label (optional, e.g. Morning, Night)",
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = "REPEAT",
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkMuted,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RepeatType.entries.forEach { rt ->
                NeoFilterPill(
                    label = rt.label,
                    selected = schedule.repeatType == rt,
                    selectedColor = colors.marigold,
                    onClick = { onRepeatChange(rt) },
                )
            }
        }

        if (schedule.repeatType == RepeatType.WEEKLY || schedule.repeatType == RepeatType.CUSTOM_DAYS) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                orderedDays.forEach { (dow, letter) ->
                    val bit = 1 shl (dow.value - 1)
                    val active = (schedule.selectedDaysMask and bit) != 0
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (active) colors.vermilion else colors.surfaceMuted)
                            .border(1.4.dp, colors.borderStrong, CircleShape)
                            .clickable { onToggleDay(dow) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) readableInkOn(colors.vermilion) else colors.inkMuted,
                        )
                    }
                }
            }
        }

        if (schedule.repeatType == RepeatType.CUSTOM_INTERVAL) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Every", style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
                NeoIconButton(
                    icon = MarakalleIcons.Minus,
                    contentDescription = "Decrease days",
                    onClick = { onIntervalChange(schedule.intervalDays - 1) },
                    size = 36.dp,
                )
                Text(
                    text = "${schedule.intervalDays} day${if (schedule.intervalDays == 1) "" else "s"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                NeoIconButton(
                    icon = MarakalleIcons.Add,
                    contentDescription = "Increase days",
                    onClick = { onIntervalChange(schedule.intervalDays + 1) },
                    size = 36.dp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeoFilterPill(
                label = if (schedule.repeatType == RepeatType.ONCE) {
                    "Date: ${DateTimeFormatters.formatShortDate(LocalDate.ofEpochDay(schedule.startDateEpochDay))}"
                } else {
                    "From: ${DateTimeFormatters.formatShortDate(LocalDate.ofEpochDay(schedule.startDateEpochDay))}"
                },
                selected = false,
                leadingIcon = MarakalleIcons.Calendar,
                onClick = onPickStartDate,
                modifier = Modifier.weight(1f),
            )
            if (schedule.repeatType != RepeatType.ONCE) {
                val endLabel = schedule.endDateEpochDay?.let {
                    "Until: ${DateTimeFormatters.formatShortDate(LocalDate.ofEpochDay(it))}"
                } ?: "No end date"
                NeoFilterPill(
                    label = endLabel,
                    selected = schedule.endDateEpochDay != null,
                    selectedColor = colors.surfacePeach,
                    leadingIcon = MarakalleIcons.Calendar,
                    onClick = onPickEndDate,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (schedule.endDateEpochDay != null && schedule.repeatType != RepeatType.ONCE) {
            TextButton(onClick = onClearEndDate, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text("Clear end date", color = colors.inkMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
