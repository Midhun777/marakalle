package com.marakalle.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.marakalle.app.domain.CategoryDefaults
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
    ],
    version = 1,
    exportSchema = true,
)
abstract class MarakalleDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun reminderDao(): ReminderDao
    abstract fun taskDao(): TaskDao
    abstract fun firedOccurrenceDao(): FiredOccurrenceDao

    suspend fun ensureSeeded() {
        val dao = categoryDao()
        if (dao.getAll().isEmpty()) {
            dao.insertAll(CategoryDefaults.list.map { it.toEntity() })
        }
    }

    companion object {
        private const val DB_NAME = "marakalle.db"

        @Volatile
        private var instance: MarakalleDatabase? = null

        fun getInstance(context: Context): MarakalleDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(appContext: Context): MarakalleDatabase {
            lateinit var databaseRef: MarakalleDatabase
            databaseRef = Room.databaseBuilder(appContext, MarakalleDatabase::class.java, DB_NAME)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            databaseRef.categoryDao().insertAll(CategoryDefaults.list.map { it.toEntity() })
                        }
                    }
                })
                .build()
            return databaseRef
        }
    }
}
