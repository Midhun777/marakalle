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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface ReminderDao {
    @Transaction
    @Query("SELECT * FROM reminders ORDER BY updatedAt DESC")
    fun observeAllWithSchedules(): Flow<List<ReminderWithSchedulesEntity>>

    @Query("SELECT * FROM reminders ORDER BY id ASC")
    suspend fun getAllReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminder_schedules ORDER BY id ASC")
    suspend fun getAllSchedules(): List<ReminderScheduleEntity>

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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderEntity>)

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()

    @Query("UPDATE reminders SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReminderEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Query("UPDATE reminders SET completed = :completed, enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setReminderCompleted(id: Long, completed: Boolean, enabled: Boolean, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<ReminderScheduleEntity>): List<Long>

    @Query("DELETE FROM reminder_schedules WHERE reminderId = :reminderId")
    suspend fun deleteSchedulesForReminder(reminderId: Long)

    @Query("DELETE FROM reminder_schedules")
    suspend fun deleteAllSchedules()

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

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE completed = 0 AND reminderHour IS NOT NULL AND reminderMinute IS NOT NULL")
    suspend fun getActiveTasksWithReminders(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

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

@Dao
interface ReminderLogDao {
    @Query("SELECT * FROM reminder_logs ORDER BY scheduledAt DESC")
    fun observeAll(): Flow<List<ReminderLogEntity>>

    @Query("SELECT * FROM reminder_logs ORDER BY scheduledAt DESC")
    suspend fun getAll(): List<ReminderLogEntity>

    @Query("SELECT * FROM reminder_logs WHERE occurrenceKey = :key LIMIT 1")
    suspend fun getByKey(key: String): ReminderLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: ReminderLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ReminderLogEntity>)

    @Query("UPDATE reminder_logs SET status = :status, actedAt = :actedAt WHERE occurrenceKey = :key")
    suspend fun updateStatusByKey(key: String, status: String, actedAt: Long?)

    @Query("UPDATE reminder_logs SET status = :status, actedAt = :actedAt WHERE id = :id")
    suspend fun updateStatusById(id: Long, status: String, actedAt: Long?)

    @Query("UPDATE reminder_logs SET status = 'MISSED' WHERE status = 'FIRED' AND scheduledAt < :cutoffMillis")
    suspend fun markStaleFiredAsMissed(cutoffMillis: Long)

    @Query("DELETE FROM reminder_logs WHERE scheduledAt < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM reminder_logs")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense_accounts ORDER BY sortOrder ASC, name ASC")
    fun observeAccounts(): Flow<List<ExpenseAccountEntity>>

    @Query("SELECT * FROM expense_accounts ORDER BY sortOrder ASC, name ASC")
    suspend fun getAccounts(): List<ExpenseAccountEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAccountsIgnore(accounts: List<ExpenseAccountEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: ExpenseAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccounts(accounts: List<ExpenseAccountEntity>)

    @Query("DELETE FROM expense_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    @Query("DELETE FROM expense_accounts")
    suspend fun deleteAllAccounts()

    @Query("SELECT COUNT(*) FROM expense_transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: String): Int

    @Query("SELECT * FROM expense_categories ORDER BY type ASC, sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories ORDER BY type ASC, sortOrder ASC, name ASC")
    suspend fun getCategories(): List<ExpenseCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIgnore(categories: List<ExpenseCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: ExpenseCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<ExpenseCategoryEntity>)

    @Query("UPDATE expense_categories SET monthlyBudgetPaise = :budgetPaise WHERE id = :id")
    suspend fun setCategoryBudget(id: String, budgetPaise: Long?)

    @Query("DELETE FROM expense_categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("DELETE FROM expense_categories")
    suspend fun deleteAllCategories()

    @Query("SELECT * FROM expense_transactions ORDER BY dateEpochDay DESC, timeHour DESC, timeMinute DESC, id DESC")
    fun observeTransactions(): Flow<List<ExpenseTransactionEntity>>

    @Query("SELECT * FROM expense_transactions ORDER BY id ASC")
    suspend fun getAllTransactions(): List<ExpenseTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: ExpenseTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<ExpenseTransactionEntity>)

    @Update
    suspend fun updateTransaction(tx: ExpenseTransactionEntity)

    @Query("DELETE FROM expense_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("DELETE FROM expense_transactions")
    suspend fun deleteAllTransactions()
}
