package com.marakalle.app.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.EmptyStateBlock
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoDatePickerDialog
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoIconButton
import com.marakalle.app.core.designsystem.NeoTextField
import com.marakalle.app.core.designsystem.NeoTimePickerDialog
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.Task
import com.marakalle.app.domain.TaskFilter
import com.marakalle.app.ui.shared.TaskCard
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun TasksScreen(
    viewModel: TasksViewModel,
    snackbarHostState: SnackbarHostState,
    openCreateSheetSignal: Int,
    onConsumedCreateSignal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val scope = rememberCoroutineScope()
    val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }

    var editingTask by remember { mutableStateOf<Task?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    LaunchedEffect(openCreateSheetSignal) {
        if (openCreateSheetSignal > 0) {
            editingTask = null
            showSheet = true
            onConsumedCreateSignal()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Tasks",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink,
                )
                Text(
                    text = "${state.tasks.size} in ${state.selectedFilter.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            NeoIconButton(
                icon = MarakalleIcons.Add,
                contentDescription = "New task",
                onClick = {
                    editingTask = null
                    showSheet = true
                },
                containerColor = colors.teal,
                iconTint = colors.onTeal,
                size = 46.dp,
            )
        }

        NeoTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            label = "",
            placeholder = "Search tasks...",
            leadingIcon = MarakalleIcons.Search,
            trailingContent = if (state.searchQuery.isNotEmpty()) {
                {
                    Icon(
                        painter = painterResource(MarakalleIcons.Close),
                        contentDescription = "Clear search",
                        tint = colors.inkMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.onSearchChange("") },
                    )
                }
            } else null,
            modifier = Modifier.padding(horizontal = 18.dp),
        )

        Spacer(Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(TaskFilter.entries, key = { it.name }) { filter ->
                NeoFilterPill(
                    label = filter.label,
                    selected = state.selectedFilter == filter,
                    selectedColor = colors.teal,
                    onClick = { viewModel.setFilter(filter) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.categories, key = { "tcat_${it.id}" }) { cat ->
                val active = state.selectedCategoryId == cat.id
                NeoFilterPill(
                    label = cat.name,
                    selected = active,
                    selectedColor = categoryColor(cat.colorHex),
                    dotColor = if (active) null else categoryColor(cat.colorHex),
                    onClick = { viewModel.toggleCategory(cat.id) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.tasks.isEmpty()) {
            val isFiltered = state.searchQuery.isNotBlank() || state.selectedCategoryId != null
            EmptyStateBlock(
                illustration = if (isFiltered) R.drawable.ill_empty_search else R.drawable.ill_empty_tasks,
                title = when {
                    isFiltered -> "No matching tasks"
                    state.selectedFilter == TaskFilter.COMPLETED -> "Nothing completed yet"
                    else -> "You're all caught up"
                },
                subtitle = "Keep tasks simple — capture what needs doing, optionally add a reminder time.",
                actionLabel = if (isFiltered || state.selectedFilter == TaskFilter.COMPLETED) null else "Add Task",
                onAction = {
                    editingTask = null
                    showSheet = true
                },
                modifier = Modifier.padding(top = 12.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 6.dp,
                    bottom = 112.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = state.tasks,
                    key = { "t_${it.id}" },
                ) { task ->
                    TaskCard(
                        task = task,
                        category = categoriesById[task.categoryId],
                        use24Hour = state.settings.use24HourClock,
                        onToggleComplete = { done -> viewModel.toggleCompleted(task, done) },
                        onClick = {
                            editingTask = task
                            showSheet = true
                        },
                        onDelete = {
                            viewModel.deleteTask(task)
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = "Deleted \"${task.title}\"",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short,
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    viewModel.undoDelete()
                                } else {
                                    viewModel.clearLastDeleted()
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    if (showSheet) {
        TaskEditorSheet(
            initialTask = editingTask,
            categories = state.categories,
            defaultCategoryId = state.settings.defaultCategoryId,
            defaultPriority = state.settings.defaultPriority,
            use24Hour = state.settings.use24HourClock,
            onDismiss = { showSheet = false },
            onSave = { task, onErr ->
                viewModel.saveTask(task) { err ->
                    if (err == null) showSheet = false else onErr(err)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorSheet(
    initialTask: Task?,
    categories: List<Category>,
    defaultCategoryId: String,
    defaultPriority: Priority,
    use24Hour: Boolean,
    onDismiss: () -> Unit,
    onSave: (Task, (String) -> Unit) -> Unit,
) {
    val colors = MarakalleTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(initialTask) { mutableStateOf(initialTask?.title ?: "") }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes ?: "") }
    var categoryId by remember(initialTask) { mutableStateOf(initialTask?.categoryId ?: defaultCategoryId) }
    var priority by remember(initialTask) { mutableStateOf(initialTask?.priority ?: defaultPriority) }
    var dueDate by remember(initialTask) { mutableStateOf(initialTask?.dueDate ?: LocalDate.now()) }
    var reminderHour by remember(initialTask) { mutableStateOf(initialTask?.reminderHour) }
    var reminderMinute by remember(initialTask) { mutableStateOf(initialTask?.reminderMinute) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.ink,
            )

            NeoTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = "Task Title *",
                placeholder = "What needs to get done?",
                isError = errorMsg != null,
                errorMessage = errorMsg,
            )

            NeoTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                placeholder = "Optional details or links",
                singleLine = false,
                minLines = 2,
                maxLines = 3,
            )

            Column {
                Text(
                    text = "DUE DATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                )
                Spacer(Modifier.height(6.dp))
                val today = LocalDate.now()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NeoFilterPill(
                        label = "Today",
                        selected = dueDate == today,
                        selectedColor = colors.marigold,
                        onClick = { dueDate = today },
                    )
                    NeoFilterPill(
                        label = "Tomorrow",
                        selected = dueDate == today.plusDays(1),
                        selectedColor = colors.marigold,
                        onClick = { dueDate = today.plusDays(1) },
                    )
                    NeoFilterPill(
                        label = dueDate?.let { DateTimeFormatters.formatShortDate(it) } ?: "Pick Date",
                        selected = dueDate != null && dueDate != today && dueDate != today.plusDays(1),
                        selectedColor = colors.surfaceButter,
                        leadingIcon = MarakalleIcons.Calendar,
                        onClick = { showDatePicker = true },
                    )
                    NeoFilterPill(
                        label = "No Date",
                        selected = dueDate == null,
                        selectedColor = colors.surfaceMuted,
                        onClick = { dueDate = null },
                    )
                }
            }

            // Optional reminder alarm time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val hasTime = reminderHour != null && reminderMinute != null
                NeoFilterPill(
                    label = if (hasTime) {
                        "Alert: ${DateTimeFormatters.formatTime(LocalTime.of(reminderHour!!, reminderMinute!!), use24Hour)}"
                    } else {
                        "Add Reminder Time"
                    },
                    selected = hasTime,
                    selectedColor = colors.surfaceButter,
                    leadingIcon = MarakalleIcons.Bell,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                )
                if (hasTime) {
                    TextButton(onClick = {
                        reminderHour = null
                        reminderMinute = null
                    }) {
                        Text("Clear", color = colors.inkMuted)
                    }
                }
            }

            Column {
                Text(
                    text = "PRIORITY",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { p ->
                        val chipColor = when (p) {
                            Priority.LOW -> colors.teal
                            Priority.MEDIUM -> colors.marigold
                            Priority.HIGH -> colors.berry
                        }
                        NeoFilterPill(
                            label = p.label,
                            selected = priority == p,
                            selectedColor = chipColor,
                            onClick = { priority = p },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { cat ->
                        NeoFilterPill(
                            label = cat.name,
                            selected = categoryId == cat.id,
                            selectedColor = categoryColor(cat.colorHex),
                            leadingIcon = MarakalleIcons.forCategory(cat.iconKey),
                            onClick = { categoryId = cat.id },
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            NeoButton(
                text = if (initialTask == null) "Save Task" else "Update Task",
                onClick = {
                    val model = (initialTask ?: Task(title = "")).copy(
                        title = title.trim(),
                        notes = notes.trim(),
                        categoryId = categoryId,
                        priority = priority,
                        dueDateEpochDay = dueDate?.toEpochDay(),
                        reminderHour = reminderHour,
                        reminderMinute = reminderMinute,
                    )
                    onSave(model) { err -> errorMsg = err }
                },
                containerColor = colors.ctaDark,
                contentColor = colors.onCtaDark,
                leadingIcon = MarakalleIcons.Check,
                minHeight = 50.dp,
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    if (showDatePicker) {
        NeoDatePickerDialog(
            initialDate = dueDate ?: LocalDate.now(),
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                dueDate = picked
                showDatePicker = false
            },
        )
    }

    if (showTimePicker) {
        NeoTimePickerDialog(
            initialHour = reminderHour ?: 9,
            initialMinute = reminderMinute ?: 0,
            is24Hour = use24Hour,
            title = "Task Alert Time",
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                reminderHour = h
                reminderMinute = m
                if (dueDate == null) dueDate = LocalDate.now()
                showTimePicker = false
            },
        )
    }
}
