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
