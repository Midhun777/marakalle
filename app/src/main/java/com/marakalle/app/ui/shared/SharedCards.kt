package com.marakalle.app.ui.shared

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marakalle.app.core.designsystem.ClockNumeralStyle
import com.marakalle.app.core.designsystem.CompactClockNumeralStyle
import com.marakalle.app.core.designsystem.IconContainer
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoBadge
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.NeoCheckbox
import com.marakalle.app.core.designsystem.NeoSwitch
import com.marakalle.app.core.designsystem.PriorityPill
import com.marakalle.app.core.designsystem.WeekdayStrip
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.core.designsystem.readableInkOn
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.ScheduleCalculator
import com.marakalle.app.domain.Task
import java.time.LocalDate

/**
 * Signature retro reminder card inspired by the reference's bold clock + weekday strip + ringed switch.
 */
@Composable
fun ReminderCard(
    item: ReminderWithSchedules,
    use24Hour: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onCompleteToggle: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    val reminder = item.reminder
    val category = item.category ?: CategoryDefaults.byId(reminder.categoryId)
    val catColor = categoryColor(category.colorHex)
    val primarySchedule = item.nextSchedule ?: item.schedules.firstOrNull()
    val isActive = reminder.enabled && !reminder.completed

    val cardBg = when {
        reminder.completed -> colors.surfaceMint.copy(alpha = if (colors.isDark) 0.7f else 0.55f)
        !reminder.enabled -> colors.surfaceMuted
        else -> colors.surface
    }
    var menuExpanded by remember { mutableStateOf(false) }

    NeoCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = cardBg,
        borderColor = if (isActive) colors.borderStrong else colors.border,
        borderWidth = if (isActive) 1.6.dp else 1.2.dp,
        shadowOffset = if (isActive && !compact) 2.dp else 0.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (primarySchedule != null) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = DateTimeFormatters.formatTimeNumber(primarySchedule.time, use24Hour),
                        style = if (compact) CompactClockNumeralStyle else ClockNumeralStyle,
                        color = if (isActive) colors.ink else colors.inkMuted,
                    )
                    if (!use24Hour) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = DateTimeFormatters.formatTimePeriod(primarySchedule.time, false),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive) colors.inkMuted else colors.inkSubtle,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    if (item.schedules.size > 1) {
                        Spacer(Modifier.width(8.dp))
                        NeoBadge(
                            text = "${item.schedules.size}×",
                            backgroundColor = colors.marigold,
                            contentColor = colors.onMarigold,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = "No time set",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkMuted,
                    modifier = Modifier.weight(1f),
                )
            }

            if (!reminder.completed) {
                NeoSwitch(
                    checked = reminder.enabled,
                    onCheckedChange = onToggleEnabled,
                    activeTrackColor = colors.marigold,
                    contentDescription = "Toggle ${reminder.title}",
                )
            } else {
                NeoBadge(
                    text = "DONE",
                    backgroundColor = colors.teal,
                    contentColor = colors.onTeal,
                    icon = MarakalleIcons.Check,
                )
            }

            if (onCompleteToggle != null || onDelete != null) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(MarakalleIcons.MoreVert),
                            contentDescription = "More options",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.surface,
                        border = BorderStroke(1.5.dp, colors.borderStrong),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit", color = colors.ink) },
                            leadingIcon = {
                                Icon(painterResource(MarakalleIcons.Edit), null, tint = colors.ink, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                menuExpanded = false
                                onClick()
                            },
                        )
                        if (onCompleteToggle != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (reminder.completed) "Reopen" else "Mark done", color = colors.ink)
                                },
                                leadingIcon = {
                                    Icon(painterResource(MarakalleIcons.CheckCircle), null, tint = colors.teal, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuExpanded = false
                                    onCompleteToggle()
                                },
                            )
                        }
                        if (onDelete != null) {
                            DropdownMenuItem(
                                text = { Text("Delete", color = colors.berry) },
                                leadingIcon = {
                                    Icon(painterResource(MarakalleIcons.Delete), null, tint = colors.berry, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconContainer(
                icon = MarakalleIcons.forCategory(category.iconKey),
                backgroundColor = if (isActive) catColor else colors.surfaceMuted,
                iconTint = if (isActive) readableInkOn(catColor) else colors.inkSubtle,
                size = 38.dp,
                iconSize = 18.dp,
                cornerRadius = 11.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (reminder.completed) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (isActive) colors.ink else colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (reminder.description.isNotBlank() && !compact) {
                    Text(
                        text = reminder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val countdown = item.nextTriggerAt?.let { ScheduleCalculator.formatRelativeCountdown(it) }
                val repeatText = primarySchedule?.let { ScheduleCalculator.formatRepeatSummary(it) } ?: ""
                val metaLine = when {
                    reminder.completed -> "Completed · $repeatText"
                    !reminder.enabled -> "Paused · $repeatText"
                    countdown != null -> "$countdown · $repeatText"
                    else -> repeatText
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isActive && countdown != null) colors.vermilionDeep else colors.inkSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!compact && primarySchedule != null) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (primarySchedule.repeatType == RepeatType.DAILY ||
                    primarySchedule.repeatType == RepeatType.WEEKLY ||
                    primarySchedule.repeatType == RepeatType.CUSTOM_DAYS
                ) {
                    WeekdayStrip(
                        selectedMask = primarySchedule.selectedDaysMask,
                        accentColor = if (isActive) catColor else colors.divider,
                    )
                } else {
                    NeoBadge(
                        text = category.name,
                        backgroundColor = colors.surfaceMuted,
                        contentColor = colors.ink,
                        borderColor = colors.divider,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!reminder.soundUri.isNullOrBlank()) {
                        Icon(
                            painter = painterResource(MarakalleIcons.Music),
                            contentDescription = "Custom sound",
                            tint = colors.inkMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    PriorityPill(reminder.priority)
                }
            }
        }
    }
}

@Composable
fun TaskCard(
    task: Task,
    category: Category?,
    use24Hour: Boolean,
    onToggleComplete: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    val cat = category ?: CategoryDefaults.byId(task.categoryId)
    val catColor = categoryColor(cat.colorHex)
    val today = LocalDate.now()
    val isOverdue = !task.completed && task.dueDate != null && task.dueDate!!.isBefore(today)

    NeoCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = if (task.completed) colors.surfaceMuted.copy(alpha = 0.7f) else colors.surface,
        borderColor = if (isOverdue) colors.berry else colors.border,
        borderWidth = if (isOverdue) 1.6.dp else 1.3.dp,
        contentPadding = PaddingValues(start = 6.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeoCheckbox(
                checked = task.completed,
                onCheckedChange = onToggleComplete,
                checkedColor = colors.teal,
                contentDescription = if (task.completed) "Reopen ${task.title}" else "Complete ${task.title}",
            )
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (task.completed) colors.inkMuted else colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(catColor)
                            .border(1.dp, Color(0xFF18171B), CircleShape),
                    )
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted,
                    )
                    if (task.dueDate != null) {
                        val dueLabel = DateTimeFormatters.formatDueDate(task.dueDate!!, today)
                        NeoBadge(
                            text = if (isOverdue) "Overdue · $dueLabel" else dueLabel,
                            backgroundColor = if (isOverdue) colors.berry else colors.surfaceMuted,
                            contentColor = if (isOverdue) readableInkOn(colors.berry) else colors.ink,
                            borderColor = if (isOverdue) colors.borderStrong else colors.divider,
                            icon = MarakalleIcons.Calendar,
                        )
                    }
                    if (task.reminderTime != null) {
                        NeoBadge(
                            text = DateTimeFormatters.formatTime(task.reminderTime!!, use24Hour),
                            backgroundColor = colors.surfaceButter,
                            contentColor = colors.ink,
                            borderColor = colors.border,
                            icon = MarakalleIcons.Bell,
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PriorityPill(task.priority)
                if (onDelete != null) {
                    Surface(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDelete),
                        shape = CircleShape,
                        color = Color.Transparent,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(MarakalleIcons.Delete),
                                contentDescription = "Delete task",
                                tint = colors.inkSubtle,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
