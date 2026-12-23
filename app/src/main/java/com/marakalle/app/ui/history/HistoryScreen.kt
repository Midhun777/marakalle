package com.marakalle.app.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.EmptyStateBlock
import com.marakalle.app.core.designsystem.IconContainer
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoBadge
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoIconButton
import com.marakalle.app.core.designsystem.SectionHeader
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.core.designsystem.readableInkOn
import com.marakalle.app.domain.AdherenceCalculator
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.OccurrenceStatus

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit,
    onEditReminder: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeoIconButton(
                icon = MarakalleIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onNavigateBack,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "History & Streaks",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                )
                Text(
                    text = "Track medicine, habits & adherence",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            if (state.filteredLogs.isNotEmpty() || state.summary.decidedCount > 0) {
                NeoIconButton(
                    icon = MarakalleIcons.Delete,
                    contentDescription = "Clear history",
                    onClick = { showClearDialog = true },
                    containerColor = colors.surfacePeach,
                    iconTint = colors.berry,
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Range selector
            item("range") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryRange.entries.forEach { range ->
                        NeoFilterPill(
                            label = range.label,
                            selected = state.range == range,
                            selectedColor = colors.marigold,
                            onClick = { viewModel.setRange(range) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Summary Hero Card
            item("summary") {
                val summary = state.summary
                val progress = summary.adherencePercent / 100f
                NeoCard(
                    backgroundColor = colors.surfaceButter,
                    borderColor = colors.borderStrong,
                    borderWidth = 1.8.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "ADHERENCE RATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                            )
                            Text(
                                text = if (summary.decidedCount == 0) "—" else "${summary.adherencePercent}%",
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.ink,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StreakBadge("STREAK", "${summary.currentStreakDays}d", colors.vermilion)
                            StreakBadge("BEST", "${summary.bestStreakDays}d", colors.teal)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.5.dp, Color(0xFF18171B), CircleShape),
                    ) {
                        if (progress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                                    .height(12.dp)
                                    .clip(CircleShape)
                                    .background(colors.teal),
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusMiniStat("Done", summary.takenCount, colors.teal, Modifier.weight(1f))
                        StatusMiniStat("Skipped", summary.skippedCount, colors.marigold, Modifier.weight(1f))
                        StatusMiniStat("Missed", summary.missedCount, colors.berry, Modifier.weight(1f))
                    }
                }
            }

            // Today's checklist
            if (state.todayDue.isNotEmpty()) {
                item("today_header") {
                    SectionHeader(title = "Today's Checklist")
                }
                items(
                    items = state.todayDue,
                    key = { "due_${it.item.reminder.id}_${it.schedule.id}" },
                ) { due ->
                    val cat = categoriesById[due.item.reminder.categoryId] ?: CategoryDefaults.byId(due.item.reminder.categoryId)
                    val catColor = categoryColor(cat.colorHex)
                    NeoCard(
                        backgroundColor = when (due.status) {
                            OccurrenceStatus.TAKEN -> colors.surfaceMint
                            OccurrenceStatus.SKIPPED -> colors.surfaceMuted
                            else -> colors.surface
                        },
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onEditReminder(due.item.reminder.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconContainer(
                                icon = MarakalleIcons.forCategory(cat.iconKey),
                                backgroundColor = catColor,
                                size = 38.dp,
                                iconSize = 18.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = due.item.reminder.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val timeText = DateTimeFormatters.formatTime(due.schedule.time, state.settings.use24HourClock)
                                val sub = if (due.schedule.label.isNotBlank()) "${due.schedule.label} · $timeText" else timeText
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                )
                            }
                            if (due.status == OccurrenceStatus.TAKEN) {
                                NeoBadge("DONE", colors.teal, colors.onTeal, icon = MarakalleIcons.Check)
                            } else if (due.status == OccurrenceStatus.SKIPPED) {
                                NeoBadge("SKIPPED", colors.marigold, colors.onMarigold)
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmallActionPill(
                                        icon = MarakalleIcons.Check,
                                        bg = colors.teal,
                                        contentDescription = "Mark done",
                                        onClick = { viewModel.markTodayItem(due, OccurrenceStatus.TAKEN) },
                                    )
                                    SmallActionPill(
                                        icon = MarakalleIcons.Skip,
                                        bg = colors.surfaceMuted,
                                        contentDescription = "Skip",
                                        onClick = { viewModel.markTodayItem(due, OccurrenceStatus.SKIPPED) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Per-reminder breakdown
            if (state.perReminder.isNotEmpty()) {
                item("breakdown_header") {
                    SectionHeader(title = "By Reminder")
                }
                items(
                    items = state.perReminder,
                    key = { "br_${it.reminderId}" },
                ) { row ->
                    val cat = categoriesById[row.categoryId] ?: CategoryDefaults.byId(row.categoryId)
                    val barColor = categoryColor(cat.colorHex)
                    NeoCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${row.percent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.ink,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceMuted)
                                .border(1.dp, colors.border, CircleShape),
                        ) {
                            if (row.percent > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((row.percent / 100f).coerceIn(0.04f, 1f))
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(barColor),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${row.taken} done · ${row.skipped} skipped · ${row.missed} missed",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                        )
                    }
                }
            }

            // Status filter row + Activity Log
            item("log_header") {
                SectionHeader(title = "Activity Log")
            }
            item("status_filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            OccurrenceStatus.TAKEN,
                            OccurrenceStatus.SKIPPED,
                            OccurrenceStatus.MISSED,
                            OccurrenceStatus.SNOOZED,
                        ),
                        key = { it.name },
                    ) { st ->
                        NeoFilterPill(
                            label = st.label,
                            selected = state.statusFilter == st,
                            selectedColor = statusColor(st, colors),
                            onClick = { viewModel.toggleStatusFilter(st) },
                        )
                    }
                }
            }

            if (state.filteredLogs.isEmpty()) {
                item("log_empty") {
                    NeoCard(contentPadding = PaddingValues(0.dp)) {
                        EmptyStateBlock(
                            illustration = R.drawable.ill_empty_reminders,
                            title = "No history logged yet",
                            subtitle = "As reminders fire or you check off Today's Checklist, your adherence log and streaks appear here.",
                        )
                    }
                }
            } else {
                items(
                    items = state.filteredLogs,
                    key = { "log_${it.id}" },
                ) { log ->
                    val effective = AdherenceCalculator.effectiveStatus(log)
                    val badgeColor = statusColor(effective, colors)
                    NeoCard(
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onEditReminder(log.reminderId) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.reminderTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val ts = DateTimeFormatters.formatTriggerTimestamp(log.scheduledAt, state.settings.use24HourClock)
                                val line = if (log.scheduleLabel.isNotBlank()) "$ts · ${log.scheduleLabel}" else ts
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                )
                            }
                            if (effective != OccurrenceStatus.TAKEN && effective != OccurrenceStatus.SKIPPED) {
                                SmallActionPill(
                                    icon = MarakalleIcons.Check,
                                    bg = colors.teal,
                                    contentDescription = "Mark done",
                                    onClick = { viewModel.updateLogStatus(log.id, OccurrenceStatus.TAKEN) },
                                )
                            }
                            NeoBadge(
                                text = effective.label.uppercase(),
                                backgroundColor = badgeColor,
                                contentColor = readableInkOn(badgeColor),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.surface,
            title = { Text("Clear history?", color = colors.ink) },
            text = { Text("This deletes all logged reminder history and resets your streaks. Your reminders remain untouched.", color = colors.inkMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearAllLogs()
                        showClearDialog = false
                    },
                ) {
                    Text("Clear", color = colors.berry)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = colors.inkMuted)
                }
            },
        )
    }
}

@Composable
private fun StreakBadge(label: String, value: String, bg: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.5.dp, Color(0xFF18171B)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = readableInkOn(bg),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = readableInkOn(bg),
            )
        }
    }
}

@Composable
private fun StatusMiniStat(label: String, count: Int, dotColor: Color, modifier: Modifier = Modifier) {
    val colors = MarakalleTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.3.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, Color(0xFF18171B), CircleShape),
            )
            Column {
                Text(text = count.toString(), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
            }
        }
    }
}

@Composable
private fun SmallActionPill(
    icon: Int,
    bg: Color,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.4.dp, Color(0xFF18171B)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = readableInkOn(bg),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun statusColor(
    status: OccurrenceStatus,
    colors: com.marakalle.app.core.designsystem.MarakalleColors,
): Color = when (status) {
    OccurrenceStatus.TAKEN -> colors.teal
    OccurrenceStatus.SKIPPED -> colors.marigold
    OccurrenceStatus.MISSED -> colors.berry
    OccurrenceStatus.SNOOZED -> colors.cobalt
    OccurrenceStatus.FIRED -> colors.surfaceMuted
}
