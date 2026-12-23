package com.marakalle.app.data.local

import com.marakalle.app.domain.Category
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.OccurrenceStatus
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.Reminder
import com.marakalle.app.domain.ReminderLog
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.ReminderWithSchedules
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.Task
import com.marakalle.app.domain.TransactionType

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

fun ReminderLogEntity.toDomain(): ReminderLog = ReminderLog(
    id = id,
    reminderId = reminderId,
    scheduleId = scheduleId,
    reminderTitle = reminderTitle,
    scheduleLabel = scheduleLabel,
    categoryId = categoryId,
    scheduledAt = scheduledAt,
    status = runCatching { OccurrenceStatus.valueOf(status) }.getOrDefault(OccurrenceStatus.FIRED),
    actedAt = actedAt,
    occurrenceKey = occurrenceKey,
    note = note,
)

fun ReminderLog.toEntity(): ReminderLogEntity = ReminderLogEntity(
    id = id,
    reminderId = reminderId,
    scheduleId = scheduleId,
    reminderTitle = reminderTitle.trim(),
    scheduleLabel = scheduleLabel.trim(),
    categoryId = categoryId,
    scheduledAt = scheduledAt,
    status = status.name,
    actedAt = actedAt,
    occurrenceKey = occurrenceKey,
    note = note.trim(),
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

fun ExpenseAccountEntity.toDomain(): ExpenseAccount = ExpenseAccount(
    id = id,
    name = name,
    iconKey = iconKey,
    colorHex = colorHex,
    initialBalancePaise = initialBalancePaise,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun ExpenseAccount.toEntity(): ExpenseAccountEntity = ExpenseAccountEntity(
    id = id,
    name = name.trim(),
    iconKey = iconKey,
    colorHex = colorHex,
    initialBalancePaise = initialBalancePaise,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun ExpenseCategoryEntity.toDomain(): ExpenseCategory = ExpenseCategory(
    id = id,
    name = name,
    type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
    iconKey = iconKey,
    colorHex = colorHex,
    monthlyBudgetPaise = monthlyBudgetPaise,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun ExpenseCategory.toEntity(): ExpenseCategoryEntity = ExpenseCategoryEntity(
    id = id,
    name = name.trim(),
    type = type.name,
    iconKey = iconKey,
    colorHex = colorHex,
    monthlyBudgetPaise = monthlyBudgetPaise,
    sortOrder = sortOrder,
    isSystem = isSystem,
)

fun ExpenseTransactionEntity.toDomain(): ExpenseTransaction = ExpenseTransaction(
    id = id,
    type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
    amountPaise = amountPaise,
    accountId = accountId,
    toAccountId = toAccountId,
    categoryId = categoryId,
    dateEpochDay = dateEpochDay,
    timeHour = timeHour,
    timeMinute = timeMinute,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ExpenseTransaction.toEntity(): ExpenseTransactionEntity = ExpenseTransactionEntity(
    id = id,
    type = type.name,
    amountPaise = amountPaise,
    accountId = accountId,
    toAccountId = toAccountId,
    categoryId = categoryId,
    dateEpochDay = dateEpochDay,
    timeHour = timeHour.coerceIn(0, 23),
    timeMinute = timeMinute.coerceIn(0, 59),
    note = note.trim(),
    createdAt = createdAt,
    updatedAt = updatedAt,
)
