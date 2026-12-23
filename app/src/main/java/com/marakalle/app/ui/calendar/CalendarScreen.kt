package com.marakalle.app.ui.calendar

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.MoneyFormatter
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.TransactionType
import com.marakalle.app.ui.shared.TaskCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onOpenMoney: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val today = remember { LocalDate.now() }
    val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }
    val expCatsById = remember(state.expenseCategories) { state.expenseCategories.associateBy { it.id } }
    val accountsById = remember(state.expenseAccounts) { state.expenseAccounts.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        // Top header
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
                    text = "Agenda",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                )
                Text(
                    text = "Reminders, tasks & daily spending",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            NeoFilterPill(
                label = "Today",
                selected = state.selectedDate == today,
                selectedColor = colors.marigold,
                onClick = viewModel::jumpToToday,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Calendar Card
            item("calendar_card") {
                NeoCard(
                    backgroundColor = colors.surface,
                    borderColor = colors.borderStrong,
                    borderWidth = 1.7.dp,
                    shadowOffset = 3.dp,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    // Month navigation + Week/Month switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        NeoIconButton(
                            icon = MarakalleIcons.ChevronLeft,
                            contentDescription = "Previous",
                            onClick = viewModel::previousPeriod,
                            size = 36.dp,
                            cornerRadius = 10.dp,
                        )
                        Text(
                            text = state.displayedMonth.format(monthYearFormatter),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink,
                        )
                        NeoIconButton(
                            icon = MarakalleIcons.ChevronRight,
                            contentDescription = "Next",
                            onClick = viewModel::nextPeriod,
                            size = 36.dp,
                            cornerRadius = 10.dp,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoFilterPill(
                            label = "Month",
                            selected = !state.weekMode,
                            selectedColor = colors.marigold,
                            onClick = { viewModel.setWeekMode(false) },
                            modifier = Modifier.weight(1f),
                        )
                        NeoFilterPill(
                            label = "Week",
                            selected = state.weekMode,
                            selectedColor = colors.teal,
                            onClick = { viewModel.setWeekMode(true) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))

                    if (state.weekMode) {
                        val monday = state.selectedDate.with(DayOfWeek.MONDAY)
                        val weekDays = (0L..6L).map { monday.plusDays(it) }
                        CalendarRow(
                            days = weekDays,
                            selectedDate = state.selectedDate,
                            today = today,
                            indicators = state.indicators,
                            onSelect = viewModel::selectDate,
                        )
                    } else {
                        val firstOfMonth = state.displayedMonth.atDay(1)
                        val leadingBlanks = firstOfMonth.dayOfWeek.value - 1
                        val daysInMonth = state.displayedMonth.lengthOfMonth()
                        val cells = buildList<LocalDate?> {
                            repeat(leadingBlanks) { add(null) }
                            for (day in 1..daysInMonth) add(state.displayedMonth.atDay(day))
                            while (size % 7 != 0) add(null)
                        }
                        cells.chunked(7).forEach { week ->
                            CalendarRow(
                                days = week,
                                selectedDate = state.selectedDate,
                                today = today,
                                indicators = state.indicators,
                                onSelect = viewModel::selectDate,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    // Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LegendDot("Reminders", colors.vermilion)
                        Spacer(Modifier.width(12.dp))
                        LegendDot("Tasks", colors.teal)
                        Spacer(Modifier.width(12.dp))
                        LegendDot("Money", colors.marigold)
                    }
                }
            }

            // Selected Day Summary Banner
            item("day_summary") {
                NeoCard(
                    backgroundColor = colors.surfaceButter,
                    borderColor = colors.borderStrong,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = DateTimeFormatters.formatDueDate(state.selectedDate, today).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                            )
                            Text(
                                text = DateTimeFormatters.formatFullDate(state.selectedDate),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.ink,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${state.agendaReminders.size} alerts · ${state.agendaTasks.size} tasks",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                            )
                            if (state.selectedDaySpentPaise > 0L) {
                                Text(
                                    text = "Spent ${MoneyFormatter.format(state.selectedDaySpentPaise, state.settings.currencySymbol, state.settings.showDecimals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.berry,
                                )
                            }
                        }
                    }
                }
            }

            // Reminders on date
            item("rem_hdr") { SectionHeader(title = "Reminders") }
            if (state.agendaReminders.isEmpty()) {
                item("rem_empty") {
                    Text(
                        text = "No reminders scheduled for this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            } else {
                items(state.agendaReminders, key = { "ag_r_${it.item.reminder.id}_${it.schedule.id}" }) { entry ->
                    val cat = categoriesById[entry.item.reminder.categoryId] ?: CategoryDefaults.byId(entry.item.reminder.categoryId)
                    val catColor = categoryColor(cat.colorHex)
                    NeoCard(
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onEditReminder(entry.item.reminder.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconContainer(
                                icon = MarakalleIcons.forCategory(cat.iconKey),
                                backgroundColor = catColor,
                                size = 36.dp,
                                iconSize = 18.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.item.reminder.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val t = DateTimeFormatters.formatTime(entry.schedule.time, state.settings.use24HourClock)
                                val sub = if (entry.schedule.label.isNotBlank()) "$t · ${entry.schedule.label}" else t
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                            }
                            if (entry.status != null) {
                                val bg = when (entry.status) {
                                    OccurrenceStatus.TAKEN -> colors.teal
                                    OccurrenceStatus.SKIPPED -> colors.marigold
                                    OccurrenceStatus.MISSED -> colors.berry
                                    else -> colors.surfaceMuted
                                }
                                NeoBadge(entry.status.label.uppercase(), bg, readableInkOn(bg))
                            } else if (!state.selectedDate.isAfter(today)) {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { viewModel.markReminderStatus(entry, OccurrenceStatus.TAKEN) },
                                    shape = CircleShape,
                                    color = colors.teal,
                                    border = BorderStroke(1.2.dp, Color(0xFF18171B)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(painterResource(MarakalleIcons.Check), null, tint = colors.onTeal, modifier = Modifier.size(13.dp))
                                        Text("Done", style = MaterialTheme.typography.labelSmall, color = colors.onTeal)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tasks on date
            item("task_hdr") { SectionHeader(title = "Tasks Due") }
            if (state.agendaTasks.isEmpty()) {
                item("task_empty") {
                    Text(
                        text = "No tasks due on this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            } else {
                items(state.agendaTasks, key = { "ag_t_${it.id}" }) { task ->
                    TaskCard(
                        task = task,
                        category = categoriesById[task.categoryId],
                        use24Hour = state.settings.use24HourClock,
                        onToggleComplete = { done -> viewModel.toggleTask(task, done) },
                        onClick = {},
                    )
                }
            }

            // Money records on date
            item("exp_hdr") {
                SectionHeader(
                    title = "Money Records",
                    actionText = "Open Money",
                    onActionClick = onOpenMoney,
                )
            }
            if (state.agendaTransactions.isEmpty()) {
                item("exp_empty") {
                    Text(
                        text = "No expenses or income logged on this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            } else {
                items(state.agendaTransactions, key = { "ag_tx_${it.id}" }) { tx ->
                    val cat = tx.categoryId?.let { expCatsById[it] }
                    val acc = accountsById[tx.accountId]?.name ?: "Account"
                    val amountText = when (tx.type) {
                        TransactionType.EXPENSE -> "-" + MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                        TransactionType.INCOME -> "+" + MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                        TransactionType.TRANSFER -> MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                    }
                    val amountColor = when (tx.type) {
                        TransactionType.EXPENSE -> colors.berry
                        TransactionType.INCOME -> colors.teal
                        TransactionType.TRANSFER -> colors.cobalt
                    }
                    NeoCard(contentPadding = PaddingValues(14.dp), onClick = onOpenMoney) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconContainer(
                                icon = if (tx.type == TransactionType.TRANSFER) MarakalleIcons.Transfer else MarakalleIcons.forCategory(cat?.iconKey),
                                backgroundColor = if (tx.type == TransactionType.TRANSFER) colors.cobalt else categoryColor(cat?.colorHex ?: 0xFF7A7385),
                                size = 34.dp,
                                iconSize = 16.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tx.type == TransactionType.TRANSFER) "Transfer" else (cat?.name ?: "Other"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                )
                                Text(
                                    text = if (tx.note.isNotBlank()) "$acc · ${tx.note}" else acc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(text = amountText, style = MaterialTheme.typography.titleSmall, color = amountColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarRow(
    days: List<LocalDate?>,
    selectedDate: LocalDate,
    today: LocalDate,
    indicators: Map<LocalDate, DayIndicators>,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = MarakalleTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        days.forEach { day ->
            if (day == null) {
                Box(modifier = Modifier.weight(1f).aspectRatio(0.95f))
            } else {
                val isSelected = day == selectedDate
                val isToday = day == today
                val ind = indicators[day]
                val bg = when {
                    isSelected -> colors.marigold
                    isToday -> colors.surfaceButter
                    else -> Color.Transparent
                }
                val borderColor = when {
                    isSelected -> Color(0xFF18171B)
                    isToday -> colors.vermilionDeep
                    else -> Color.Transparent
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(0.95f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(if (isSelected || isToday) 1.5.dp else 0.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable { onSelect(day) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) Color(0xFF18171B) else colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (ind?.hasReminders == true) Dot(colors.vermilion)
                        if (ind?.hasTasks == true) Dot(colors.teal)
                        if (ind?.hasExpenses == true) Dot(colors.cobalt)
                    }
                }
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(4.5.dp)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = MarakalleTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
                .border(0.8.dp, Color(0xFF18171B), CircleShape),
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
    }
}
