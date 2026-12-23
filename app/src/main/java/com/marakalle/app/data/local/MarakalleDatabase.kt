package com.marakalle.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.ExpenseDefaults
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        CategoryEntity::class,
        ReminderEntity::class,
        ReminderScheduleEntity::class,
        TaskEntity::class,
        FiredOccurrenceEntity::class,
        ReminderLogEntity::class,
        ExpenseAccountEntity::class,
        ExpenseCategoryEntity::class,
        ExpenseTransactionEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class MarakalleDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun taskDao(): TaskDao
    abstract fun firedOccurrenceDao(): FiredOccurrenceDao
    abstract fun reminderLogDao(): ReminderLogDao
    abstract fun expenseDao(): ExpenseDao

    suspend fun ensureSeeded() {
        val catDao = categoryDao()
        if (catDao.getAll().isEmpty()) {
            catDao.insertAll(CategoryDefaults.list.map { it.toEntity() })
        }
        val expDao = expenseDao()
        if (expDao.getAccounts().isEmpty()) {
            expDao.insertAccountsIgnore(ExpenseDefaults.accounts.map { it.toEntity() })
        }
        if (expDao.getCategories().isEmpty()) {
            expDao.insertCategoriesIgnore(ExpenseDefaults.categories.map { it.toEntity() })
        }
    }

    companion object {
        private const val DB_NAME = "marakalle.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `reminderId` INTEGER NOT NULL,
                        `scheduleId` INTEGER NOT NULL,
                        `reminderTitle` TEXT NOT NULL,
                        `scheduleLabel` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `scheduledAt` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `actedAt` INTEGER,
                        `occurrenceKey` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        FOREIGN KEY(`reminderId`) REFERENCES `reminders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_reminder_logs_occurrenceKey` ON `reminder_logs` (`occurrenceKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_logs_reminderId_scheduledAt` ON `reminder_logs` (`reminderId`, `scheduledAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_logs_status_scheduledAt` ON `reminder_logs` (`status`, `scheduledAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_logs_scheduledAt` ON `reminder_logs` (`scheduledAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expense_accounts` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `initialBalancePaise` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isSystem` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expense_categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `iconKey` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `monthlyBudgetPaise` INTEGER,
                        `sortOrder` INTEGER NOT NULL,
                        `isSystem` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expense_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `toAccountId` TEXT,
                        `categoryId` TEXT,
                        `dateEpochDay` INTEGER NOT NULL,
                        `timeHour` INTEGER NOT NULL,
                        `timeMinute` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `expense_accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                        FOREIGN KEY(`categoryId`) REFERENCES `expense_categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_transactions_dateEpochDay` ON `expense_transactions` (`dateEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_transactions_type_dateEpochDay` ON `expense_transactions` (`type`, `dateEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_transactions_accountId` ON `expense_transactions` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expense_transactions_categoryId` ON `expense_transactions` (`categoryId`)")
            }
        }

        @Volatile
        private var instance: MarakalleDatabase? = null

        fun getInstance(context: Context): MarakalleDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(appContext: Context): MarakalleDatabase {
            lateinit var databaseRef: MarakalleDatabase
            databaseRef = Room.databaseBuilder(appContext, MarakalleDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            databaseRef.ensureSeeded()
                        }
                    }
                })
                .build()
            return databaseRef
        }
    }
}
