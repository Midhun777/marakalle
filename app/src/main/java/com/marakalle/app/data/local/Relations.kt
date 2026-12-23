package com.marakalle.app.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class ReminderWithSchedulesEntity(
    @Embedded val reminder: ReminderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "reminderId",
    )
    val schedules: List<ReminderScheduleEntity>,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id",
    )
    val category: CategoryEntity?,
)
