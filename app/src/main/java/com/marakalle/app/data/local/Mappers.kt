package com.marakalle.app.data.local

import com.marakalle.app.domain.Category
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.Reminder
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.Task

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorHex = colorHex,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun ReminderEntity.toDomain(): Reminder = Reminder(
    id = id,
    title = title,
    description = description,
    categoryId = categoryId,
    priority = runCatching { Priority.valueOf(priority) }.getOrDefault(Priority.MEDIUM),
    enabled = enabled,
    completed = completed,
    soundUri = soundUri,
    soundLabel = soundLabel,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    title = title.trim(),
    description = description.trim(),
    categoryId = categoryId,
    priority = priority.name,
    enabled = enabled,
    completed = completed,
    soundUri = soundUri,
    soundLabel = soundLabel,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReminderScheduleEntity.toDomain(): ReminderSchedule = ReminderSchedule(
    id = id,
    reminderId = reminderId,
    label = label,
    hour = hour,
    minute = minute,
    repeatType = runCatching { RepeatType.valueOf(repeatType) }.getOrDefault(RepeatType.DAILY),
    selectedDaysMask = selectedDaysMask,
    intervalDays = intervalDays,
    startDateEpochDay = startDateEpochDay,
    endDateEpochDay = endDateEpochDay,
    enabled = enabled,
    lastTriggeredAt = lastTriggeredAt,
    nextTriggerAt = nextTriggerAt,
)

fun ReminderSchedule.toEntity(reminderIdOverride: Long = reminderId): ReminderScheduleEntity = ReminderScheduleEntity(
    id = id,
    reminderId = reminderIdOverride,
    label = label.trim(),
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
    repeatType = repeatType.name,
    selectedDaysMask = selectedDaysMask,
    intervalDays = intervalDays.coerceAtLeast(1),
    startDateEpochDay = startDateEpochDay,
    endDateEpochDay = endDateEpochDay,
    enabled = enabled,
    lastTriggeredAt = lastTriggeredAt,
    nextTriggerAt = nextTriggerAt,
)

fun ReminderWithSchedulesEntity.toDomain(): ReminderWithSchedules = ReminderWithSchedules(
    reminder = reminder.toDomain(),
    schedules = schedules.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id })).map { it.toDomain() },
    category = category?.toDomain(),
)

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    title = title,
    notes = notes,
    categoryId = categoryId,
    priority = runCatching { Priority.valueOf(priority) }.getOrDefault(Priority.MEDIUM),
    dueDateEpochDay = dueDateEpochDay,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    completed = completed,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title.trim(),
    notes = notes.trim(),
    categoryId = categoryId,
    priority = priority.name,
    dueDateEpochDay = dueDateEpochDay,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    completed = completed,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
