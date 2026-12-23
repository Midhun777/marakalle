package com.marakalle.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)
}

@Dao
interface ReminderDao {
    @Transaction
    @Query("SELECT * FROM reminders ORDER BY updatedAt DESC")
    fun observeAllWithSchedules(): Flow<List<ReminderWithSchedulesEntity>>

    @Transaction
    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getByIdWithSchedules(id: Long): ReminderWithSchedulesEntity?

    @Transaction
    @Query("SELECT * FROM reminders WHERE enabled = 1 AND completed = 0")
    suspend fun getActiveWithSchedules(): List<ReminderWithSchedulesEntity>

    @Query("SELECT * FROM reminder_schedules WHERE id = :scheduleId LIMIT 1")
    suspend fun getScheduleById(scheduleId: Long): ReminderScheduleEntity?

    @Query("SELECT * FROM reminder_schedules WHERE reminderId = :reminderId ORDER BY hour ASC, minute ASC")
    suspend fun getSchedulesForReminder(reminderId: Long): List<ReminderScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("UPDATE reminders SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReminderEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE reminders SET completed = :completed, enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReminderCompleted(id: Long, completed: Boolean, enabled: Boolean, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<ReminderScheduleEntity>): List<Long>

    @Query("DELETE FROM reminder_schedules WHERE reminderId = :reminderId")
    suspend fun deleteSchedulesForReminder(reminderId: Long)

    @Query("UPDATE reminder_schedules SET lastTriggeredAt = :lastTriggeredAt, nextTriggerAt = :nextTriggerAt WHERE id = :scheduleId")
    suspend fun updateScheduleTriggers(scheduleId: Long, lastTriggeredAt: Long?, nextTriggerAt: Long?)

    @Query("UPDATE reminder_schedules SET nextTriggerAt = :nextTriggerAt WHERE id = :scheduleId")
    suspend fun updateScheduleNextTrigger(scheduleId: Long, nextTriggerAt: Long?)

    @Query("UPDATE reminder_schedules SET enabled = :enabled WHERE id = :scheduleId")
    suspend fun setScheduleEnabled(scheduleId: Long, enabled: Boolean)

    @Query("UPDATE reminders SET soundUri = NULL, soundLabel = NULL WHERE soundUri = :soundUri")
    suspend fun clearBrokenSoundUri(soundUri: String)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY completed ASC, dueDateEpochDay IS NULL ASC, dueDateEpochDay ASC, updatedAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE completed = 0 AND reminderHour IS NOT NULL AND reminderMinute IS NOT NULL")
    suspend fun getActiveTasksWithReminders(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE tasks SET completed = :completed, completedAt = :completedAt, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?, updatedAt: Long)
}

@Dao
interface FiredOccurrenceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun tryRecord(occurrence: FiredOccurrenceEntity): Long

    @Query("DELETE FROM fired_occurrences WHERE firedAt < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)
}
