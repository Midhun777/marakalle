package com.marakalle.app.ui.reminders

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.EmptyStateBlock
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoIconButton
import com.marakalle.app.core.designsystem.NeoTextField
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.domain.ReminderFilter
import com.marakalle.app.ui.shared.ReminderCard
import kotlinx.coroutines.launch

@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    snackbarHostState: SnackbarHostState,
    onCreateReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Reminders",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink,
                )
                Text(
                    text = "${state.reminders.size} shown",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoIconButton(
                    icon = MarakalleIcons.History,
                    contentDescription = "History and streaks",
                    onClick = onOpenHistory,
                    size = 42.dp,
                )
                NeoIconButton(
                    icon = MarakalleIcons.Calendar,
                    contentDescription = "Calendar agenda",
                    onClick = onOpenCalendar,
                    size = 42.dp,
                )
                NeoIconButton(
                    icon = MarakalleIcons.Add,
                    contentDescription = "New reminder",
                    onClick = onCreateReminder,
                    containerColor = colors.vermilionDeep,
                    iconTint = androidx.compose.ui.graphics.Color.White,
                    size = 46.dp,
                )
            }
        }

        // Search
        NeoTextField(
            value = state.searchQuery,
            onValueChange = viewModel::onSearchChange,
            label = "",
            placeholder = "Search reminders...",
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

        // Status filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ReminderFilter.entries, key = { it.name }) { filter ->
                NeoFilterPill(
                    label = filter.label,
                    selected = state.selectedFilter == filter,
                    selectedColor = colors.marigold,
                    onClick = { viewModel.onFilterSelect(filter) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Category filters
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.categories, key = { "cat_${it.id}" }) { cat ->
                val active = state.selectedCategoryId == cat.id
                NeoFilterPill(
                    label = cat.name,
                    selected = active,
                    selectedColor = categoryColor(cat.colorHex),
                    dotColor = if (active) null else categoryColor(cat.colorHex),
                    onClick = { viewModel.onCategorySelect(cat.id) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.reminders.isEmpty()) {
            val isSearching = state.searchQuery.isNotBlank() ||
                state.selectedCategoryId != null ||
                state.selectedFilter != ReminderFilter.ALL
            EmptyStateBlock(
                illustration = if (isSearching) R.drawable.ill_empty_search else R.drawable.ill_empty_reminders,
                title = if (isSearching) "No matches found" else "No reminders yet",
                subtitle = if (isSearching) {
                    "Try a different filter or search phrase."
                } else {
                    "Build dependable daily, weekly, or multi-time reminders in seconds."
                },
                actionLabel = if (isSearching) null else "Create Reminder",
                onAction = if (isSearching) null else onCreateReminder,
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = state.reminders,
                    key = { "rem_list_${it.reminder.id}" },
                ) { item ->
                    ReminderCard(
                        item = item,
                        use24Hour = state.settings.use24HourClock,
                        onToggleEnabled = { enabled -> viewModel.toggleEnabled(item.reminder.id, enabled) },
                        onClick = { onEditReminder(item.reminder.id) },
                        onCompleteToggle = { viewModel.toggleCompleted(item) },
                        onDelete = {
                            viewModel.deleteReminder(item)
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = "Deleted \"${item.reminder.title}\"",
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
}
