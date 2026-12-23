package com.marakalle.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val sortOrder: Int,
    val isSystem: Boolean,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["enabled", "completed"]),
    ],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val categoryId: String,
    val priority: String,
    val enabled: Boolean,
    val completed: Boolean,
    val soundUri: String?,
    val soundLabel: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "reminder_schedules",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["reminderId"]),
        Index(value = ["enabled", "nextTriggerAt"]),
    ],
)
data class ReminderScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val reminderId: Long,
    val label: String,
    val hour: Int,
    val minute: Int,
    val repeatType: String,
    val selectedDaysMask: Int,
    val intervalDays: Int,
    val startDateEpochDay: Long,
    val endDateEpochDay: Long?,
    val enabled: Boolean,
    val lastTriggeredAt: Long?,
    val nextTriggerAt: Long?,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["completed", "dueDateEpochDay"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String,
    val categoryId: String,
    val priority: String,
    val dueDateEpochDay: Long?,
    val reminderHour: Int?,
    val reminderMinute: Int?,
    val completed: Boolean,
    val completedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "fired_occurrences")
data class FiredOccurrenceEntity(
    @PrimaryKey val occurrenceKey: String,
    val firedAt: Long,
)

@Entity(
    tableName = "reminder_logs",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["occurrenceKey"], unique = true),
        Index(value = ["reminderId", "scheduledAt"]),
        Index(value = ["status", "scheduledAt"]),
        Index(value = ["scheduledAt"]),
    ],
)
data class ReminderLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val reminderId: Long,
    val scheduleId: Long,
    val reminderTitle: String,
    val scheduleLabel: String,
    val categoryId: String,
    val scheduledAt: Long,
    val status: String,
    val actedAt: Long?,
    val occurrenceKey: String,
    val note: String,
)

@Entity(tableName = "expense_accounts")
data class ExpenseAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val initialBalancePaise: Long,
    val sortOrder: Int,
    val isSystem: Boolean,
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val iconKey: String,
    val colorHex: Long,
    val monthlyBudgetPaise: Long?,
    val sortOrder: Int,
    val isSystem: Boolean,
)

@Entity(
    tableName = "expense_transactions",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = ExpenseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["type", "dateEpochDay"]),
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
    ],
)
data class ExpenseTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val amountPaise: Long,
    val accountId: String,
    val toAccountId: String?,
    val categoryId: String?,
    val dateEpochDay: Long,
    val timeHour: Int,
    val timeMinute: Int,
    val note: String,
    val createdAt: Long,
    val updatedAt: Long,
)
