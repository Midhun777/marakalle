package com.marakalle.app.ui.home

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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.EmptyStateBlock
import com.marakalle.app.core.designsystem.MarakalleBrandLockup
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.SectionHeader
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.MoneyFormatter
import com.marakalle.app.domain.TaskFilter
import com.marakalle.app.notifications.NotificationHelper
import com.marakalle.app.ui.shared.ReminderCard
import com.marakalle.app.ui.shared.TaskCard
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onCreateReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onOpenReminders: () -> Unit,
    onOpenTasks: (TaskFilter) -> Unit,
    onQuickAddTask: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMoney: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasNotifPerm = remember(state, resumeTick) { NotificationHelper.hasNotificationPermission(context) }

    val nowTime = remember(resumeTick) { LocalTime.now() }
    val today = remember(resumeTick) { LocalDate.now() }
    val greeting = remember(nowTime.hour) { DateTimeFormatters.greetingForHour(nowTime.hour) }
    val dateLabel = remember(today) { DateTimeFormatters.formatMediumDate(today) }
    val categoriesById = remember(state.categories) { state.categories.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Brand Header
        item("header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MarakalleBrandLockup(compact = true)
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceButter,
                    border = BorderStroke(1.3.dp, colors.borderStrong),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onOpenCalendar),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(
                                if (nowTime.hour in 6..18) MarakalleIcons.Sun else MarakalleIcons.Moon,
                            ),
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.ink,
                        )
                    }
                }
            }
        }

        // Greeting headline
        item("greeting") {
            Column {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Never forget what matters today.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted,
                )
            }
        }

        // Notification permission alert banner (only if missing)
        if (!hasNotifPerm) {
            item("perm_warning") {
                NeoCard(
                    backgroundColor = colors.surfacePeach,
                    borderColor = colors.berry,
                    borderWidth = 1.6.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenSettings,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(MarakalleIcons.ShieldAlert),
                            contentDescription = null,
                            tint = colors.berry,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notifications are off",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                            )
                            Text(
                                text = "Tap to enable alerts so reminders can reach you.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                        }
                        Icon(
                            painter = painterResource(MarakalleIcons.ChevronRight),
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // Hero Summary Card — bold Vermilion editorial card inspired by reference
        item("hero") {
            val totalToday = state.totalTodayTaskCount
            val doneToday = state.todayCompletedTaskCount
            val progress = if (totalToday > 0) doneToday.toFloat() / totalToday.toFloat() else 0f

            NeoCard(
                backgroundColor = colors.vermilion,
                borderColor = Color(0xFF18171B),
                borderWidth = 1.8.dp,
                shadowOffset = 3.dp,
                shadowColor = colors.shadow,
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TODAY'S FOCUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF18171B),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${state.todayReminderCount} reminder${if (state.todayReminderCount == 1) "" else "s"} · ${state.pendingTaskCount} pending",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFF18171B),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.marigold,
                        border = BorderStroke(1.5.dp, Color(0xFF18171B)),
                    ) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF18171B),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Crisp Neo-Brutalist flat progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFBF5F1))
                        .border(1.5.dp, Color(0xFF18171B), CircleShape),
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(colors.teal),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoButton(
                        text = "Reminder",
                        onClick = onCreateReminder,
                        containerColor = Color(0xFF18171B),
                        contentColor = Color.White,
                        borderColor = Color(0xFF18171B),
                        leadingIcon = MarakalleIcons.Bell,
                        minHeight = 44.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.weight(1f),
                    )
                    NeoButton(
                        text = "Task",
                        onClick = onQuickAddTask,
                        containerColor = Color(0xFFFBF5F1),
                        contentColor = Color(0xFF18171B),
                        borderColor = Color(0xFF18171B),
                        leadingIcon = MarakalleIcons.Add,
                        minHeight = 44.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Stat Duo (Pending vs Completed Tasks)
        item("stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NeoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = colors.surfaceButter,
                    borderColor = colors.borderStrong,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onOpenTasks(TaskFilter.ALL) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "PENDING",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.marigold)
                                .border(1.2.dp, Color(0xFF18171B), CircleShape),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.pendingTaskCount.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.ink,
                    )
                    Text(
                        text = "tasks to do",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
                NeoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = colors.surfaceMint,
                    borderColor = colors.borderStrong,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onOpenTasks(TaskFilter.COMPLETED) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "COMPLETED",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(colors.teal)
                                .border(1.2.dp, Color(0xFF18171B), CircleShape),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.completedTaskCount.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.ink,
                    )
                    Text(
                        text = "tasks wrapped",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                }
            }
        }

        // Quick access strip: Agenda, History/Streaks & Money Snapshot
        item("quick_strip") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = colors.surface,
                    borderColor = colors.borderStrong,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(12.dp),
                    onClick = onOpenHistory,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(MarakalleIcons.History),
                            contentDescription = null,
                            tint = colors.vermilionDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "STREAKS",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                            )
                            Text(
                                text = if (state.currentStreakDays > 0) "${state.currentStreakDays}d · ${state.adherencePercent}%" else "History",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                            )
                        }
                    }
                }
                NeoCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = colors.surface,
                    borderColor = colors.borderStrong,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(12.dp),
                    onClick = onOpenCalendar,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(MarakalleIcons.Calendar),
                            contentDescription = null,
                            tint = colors.teal,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = "CALENDAR",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted,
                            )
                            Text(
                                text = "Agenda",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink,
                            )
                        }
                    }
                }
            }
        }

        // Compact Money Tracker snapshot
        item("money_snapshot") {
            val sym = state.settings.currencySymbol
            val dec = state.settings.showDecimals
            val monthBal = state.monthIncomePaise - state.monthSpentPaise
            NeoCard(
                backgroundColor = colors.surfaceButter,
                borderColor = colors.borderStrong,
                shadowOffset = 2.dp,
                contentPadding = PaddingValues(14.dp),
                onClick = onOpenMoney,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TODAY'S SPEND",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                        )
                        Text(
                            text = MoneyFormatter.format(state.todaySpentPaise, sym, dec),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.ink,
                        )
                        Text(
                            text = "Month net: ${MoneyFormatter.format(monthBal, sym, dec, signed = true)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (monthBal >= 0L) colors.teal else colors.berry,
                        )
                    }
                    NeoButton(
                        text = "Expense",
                        onClick = onQuickAddExpense,
                        containerColor = colors.ctaDark,
                        contentColor = colors.onCtaDark,
                        leadingIcon = MarakalleIcons.Add,
                        minHeight = 40.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier.width(122.dp),
                    )
                }
            }
        }

        // Upcoming Reminders Section
        item("upcoming_header") {
            SectionHeader(
                title = "Upcoming Reminders",
                actionText = if (state.upcomingReminders.isNotEmpty()) "See all" else null,
                onActionClick = onOpenReminders,
            )
        }

        if (state.upcomingReminders.isEmpty()) {
            item("upcoming_empty") {
                NeoCard(
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    EmptyStateBlock(
                        illustration = R.drawable.ill_empty_reminders,
                        title = "All quiet for now",
                        subtitle = "Create a reminder with one or multiple daily alerts so nothing slips past you.",
                        actionLabel = "Add Reminder",
                        onAction = onCreateReminder,
                    )
                }
            }
        } else {
            items(
                items = state.upcomingReminders,
                key = { "rem_${it.reminder.id}" },
            ) { item ->
                ReminderCard(
                    item = item,
                    use24Hour = state.settings.use24HourClock,
                    compact = true,
                    onToggleEnabled = { enabled -> viewModel.toggleReminder(item.reminder.id, enabled) },
                    onClick = { onEditReminder(item.reminder.id) },
                )
            }
        }

        // Today's Tasks Section
        item("tasks_header") {
            SectionHeader(
                title = "Today's Tasks",
                actionText = if (state.todayTasks.isNotEmpty()) "View tasks" else null,
                onActionClick = { onOpenTasks(TaskFilter.TODAY) },
            )
        }

        if (state.todayTasks.isEmpty()) {
            item("tasks_empty") {
                NeoCard(
                    backgroundColor = colors.surface,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    EmptyStateBlock(
                        illustration = R.drawable.ill_empty_tasks,
                        title = "Clear slate!",
                        subtitle = "Add quick tasks for today and check them off with a single tap.",
                        actionLabel = "Add Task",
                        onAction = onQuickAddTask,
                    )
                }
            }
        } else {
            items(
                items = state.todayTasks,
                key = { "task_${it.id}" },
            ) { task ->
                TaskCard(
                    task = task,
                    category = categoriesById[task.categoryId],
                    use24Hour = state.settings.use24HourClock,
                    onToggleComplete = { done -> viewModel.toggleTask(task, done) },
                    onClick = { onOpenTasks(TaskFilter.TODAY) },
                )
            }
        }
    }
}
