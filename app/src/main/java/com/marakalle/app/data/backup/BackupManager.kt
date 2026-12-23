package com.marakalle.app.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.marakalle.app.data.local.CategoryEntity
import com.marakalle.app.data.local.ExpenseAccountEntity
import com.marakalle.app.data.local.ExpenseCategoryEntity
import com.marakalle.app.data.local.ExpenseTransactionEntity
import com.marakalle.app.data.local.MarakalleDatabase
import com.marakalle.app.data.local.ReminderEntity
import com.marakalle.app.data.local.ReminderLogEntity
import com.marakalle.app.data.local.ReminderScheduleEntity
import com.marakalle.app.data.local.TaskEntity
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.ExpenseDefaults
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.ThemeMode
import com.marakalle.app.notifications.AlarmScheduler
import com.marakalle.app.widget.MarakalleWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class BackupSummary(
    val reminderCount: Int,
    val taskCount: Int,
    val logCount: Int,
    val transactionCount: Int,
) {
    fun toMessage(prefix: String): String =
        "$prefix $reminderCount reminder${if (reminderCount == 1) "" else "s"}, " +
            "$taskCount task${if (taskCount == 1) "" else "s"}, " +
            "$transactionCount record${if (transactionCount == 1) "" else "s"}."
}

class BackupManager(
    context: Context,
    private val database: MarakalleDatabase,
    private val settingsRepository: SettingsRepository,
) {
    private val appContext = context.applicationContext

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            database.ensureSeeded()
            val (json, summary) = buildBackupJson()
            appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Could not open destination file for writing.")
            summary
        }
    }

    suspend fun importFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                stream.readBytes().toString(Charsets.UTF_8)
            } ?: error("Could not read selected backup file.")
            restoreFromJson(raw)
        }
    }

    suspend fun buildBackupJson(): Pair<String, BackupSummary> {
        val settings = settingsRepository.getCurrent()
        val categories = database.categoryDao().getAll()
        val reminders = database.reminderDao().getAllReminders()
        val schedules = database.reminderDao().getAllSchedules()
        val logs = database.reminderLogDao().getAll()
        val tasks = database.taskDao().getAll()
        val accounts = database.expenseDao().getAccounts()
        val expCategories = database.expenseDao().getCategories()
        val transactions = database.expenseDao().getAllTransactions()

        val root = linkedMapOf<String, Any?>(
            "app" to "marakalle",
            "formatVersion" to FORMAT_VERSION,
            "exportedAt" to System.currentTimeMillis(),
            "settings" to linkedMapOf(
                "themeMode" to settings.themeMode.name,
                "vibrationEnabled" to settings.vibrationEnabled,
                "defaultSnoozeMinutes" to settings.defaultSnoozeMinutes,
                "defaultPriority" to settings.defaultPriority.name,
                "defaultCategoryId" to settings.defaultCategoryId,
                "defaultRepeatType" to settings.defaultRepeatType.name,
                "use24HourClock" to settings.use24HourClock,
                "currencySymbol" to settings.currencySymbol,
                "showDecimals" to settings.showDecimals,
                "monthlyBudgetPaise" to settings.monthlyBudgetPaise,
            ),
            "categories" to categories.map { c ->
                linkedMapOf(
                    "id" to c.id,
                    "name" to c.name,
                    "iconKey" to c.iconKey,
                    "colorHex" to c.colorHex,
                    "sortOrder" to c.sortOrder,
                    "isSystem" to c.isSystem,
                )
            },
            "reminders" to reminders.map { r ->
                linkedMapOf(
                    "id" to r.id,
                    "title" to r.title,
                    "description" to r.description,
                    "categoryId" to r.categoryId,
                    "priority" to r.priority,
                    "enabled" to r.enabled,
                    "completed" to r.completed,
                    "createdAt" to r.createdAt,
                    "updatedAt" to r.updatedAt,
                )
            },
            "reminderSchedules" to schedules.map { s ->
                linkedMapOf(
                    "id" to s.id,
                    "reminderId" to s.reminderId,
                    "label" to s.label,
                    "hour" to s.hour,
                    "minute" to s.minute,
                    "repeatType" to s.repeatType,
                    "selectedDaysMask" to s.selectedDaysMask,
                    "intervalDays" to s.intervalDays,
                    "startDateEpochDay" to s.startDateEpochDay,
                    "endDateEpochDay" to s.endDateEpochDay,
                    "enabled" to s.enabled,
                    "lastTriggeredAt" to s.lastTriggeredAt,
                    "nextTriggerAt" to s.nextTriggerAt,
                )
            },
            "reminderLogs" to logs.map { l ->
                linkedMapOf(
                    "id" to l.id,
                    "reminderId" to l.reminderId,
                    "scheduleId" to l.scheduleId,
                    "reminderTitle" to l.reminderTitle,
                    "scheduleLabel" to l.scheduleLabel,
                    "categoryId" to l.categoryId,
                    "scheduledAt" to l.scheduledAt,
                    "status" to l.status,
                    "actedAt" to l.actedAt,
                    "occurrenceKey" to l.occurrenceKey,
                    "note" to l.note,
                )
            },
            "tasks" to tasks.map { t ->
                linkedMapOf(
                    "id" to t.id,
                    "title" to t.title,
                    "notes" to t.notes,
                    "categoryId" to t.categoryId,
                    "priority" to t.priority,
                    "dueDateEpochDay" to t.dueDateEpochDay,
                    "reminderHour" to t.reminderHour,
                    "reminderMinute" to t.reminderMinute,
                    "completed" to t.completed,
                    "completedAt" to t.completedAt,
                    "createdAt" to t.createdAt,
                    "updatedAt" to t.updatedAt,
                )
            },
            "expenseAccounts" to accounts.map { a ->
                linkedMapOf(
                    "id" to a.id,
                    "name" to a.name,
                    "iconKey" to a.iconKey,
                    "colorHex" to a.colorHex,
                    "initialBalancePaise" to a.initialBalancePaise,
                    "sortOrder" to a.sortOrder,
                    "isSystem" to a.isSystem,
                )
            },
            "expenseCategories" to expCategories.map { c ->
                linkedMapOf(
                    "id" to c.id,
                    "name" to c.name,
                    "type" to c.type,
                    "iconKey" to c.iconKey,
                    "colorHex" to c.colorHex,
                    "monthlyBudgetPaise" to c.monthlyBudgetPaise,
                    "sortOrder" to c.sortOrder,
                    "isSystem" to c.isSystem,
                )
            },
            "expenseTransactions" to transactions.map { tx ->
                linkedMapOf(
                    "id" to tx.id,
                    "type" to tx.type,
                    "amountPaise" to tx.amountPaise,
                    "accountId" to tx.accountId,
                    "toAccountId" to tx.toAccountId,
                    "categoryId" to tx.categoryId,
                    "dateEpochDay" to tx.dateEpochDay,
                    "timeHour" to tx.timeHour,
                    "timeMinute" to tx.timeMinute,
                    "note" to tx.note,
                    "createdAt" to tx.createdAt,
                    "updatedAt" to tx.updatedAt,
                )
            },
        )

        val summary = BackupSummary(
            reminderCount = reminders.size,
            taskCount = tasks.size,
            logCount = logs.size,
            transactionCount = transactions.size,
        )
        return JsonCodec.stringify(root, pretty = true) to summary
    }

    suspend fun restoreFromJson(rawJson: String): BackupSummary {
        val parsed = JsonCodec.parse(rawJson) as? Map<*, *>
            ?: error("Backup file is not a valid JSON object.")
        val appTag = parsed["app"] as? String
        if (appTag != "marakalle") {
            error("This file does not look like a Marakalle backup.")
        }
        val version = (parsed["formatVersion"] as? Number)?.toInt() ?: 0
        if (version !in 1..FORMAT_VERSION) {
            error("Unsupported backup format version: $version.")
        }

        // Cancel existing alarms before replacing DB contents
        database.reminderDao().getAllSchedules().forEach {
            AlarmScheduler.cancelReminderSchedule(appContext, it.id)
        }
        database.taskDao().getAll().forEach {
            AlarmScheduler.cancelTaskReminder(appContext, it.id)
        }

        val categories = parseCategories(parsed["categories"])
        val reminders = parseReminders(parsed["reminders"])
        val schedules = parseSchedules(parsed["reminderSchedules"])
        val logs = parseLogs(parsed["reminderLogs"])
        val tasks = parseTasks(parsed["tasks"])
        val accounts = parseAccounts(parsed["expenseAccounts"])
        val expCategories = parseExpenseCategories(parsed["expenseCategories"])
        val transactions = parseTransactions(parsed["expenseTransactions"])

        val validCatIds = categories.map { it.id }.toSet()
        val validReminderIds = reminders.map { it.id }.toSet()
        val validAccIds = accounts.map { it.id }.toSet()
        val validExpCatIds = expCategories.map { it.id }.toSet()

        val safeReminders = reminders.map {
            if (it.categoryId in validCatIds) it else it.copy(categoryId = CategoryDefaults.OTHER_ID)
        }
        val safeSchedules = schedules.filter { it.reminderId in validReminderIds }
        val safeLogs = logs.filter { it.reminderId in validReminderIds }
        val safeTasks = tasks.map {
            if (it.categoryId in validCatIds) it else it.copy(categoryId = CategoryDefaults.OTHER_ID)
        }
        val safeTransactions = transactions.filter { it.accountId in validAccIds }.map { tx ->
            tx.copy(
                toAccountId = tx.toAccountId?.takeIf { it in validAccIds },
                categoryId = tx.categoryId?.takeIf { it in validExpCatIds },
            )
        }

        database.withTransaction {
            database.reminderLogDao().deleteAll()
            database.reminderDao().deleteAllSchedules()
            database.reminderDao().deleteAllReminders()
            database.taskDao().deleteAll()
            database.expenseDao().deleteAllTransactions()
            database.expenseDao().deleteAllCategories()
            database.expenseDao().deleteAllAccounts()
            database.categoryDao().deleteAll()

            database.categoryDao().upsertAll(categories)
            database.reminderDao().insertReminders(safeReminders)
            database.reminderDao().insertSchedules(safeSchedules)
            database.reminderLogDao().insertAll(safeLogs)
            database.taskDao().insertAll(safeTasks)
            database.expenseDao().upsertAccounts(accounts)
            database.expenseDao().upsertCategories(expCategories)
            database.expenseDao().insertTransactions(safeTransactions)
        }

        val settingsMap = parsed["settings"] as? Map<*, *>
        if (settingsMap != null) {
            val restored = AppSettings(
                themeMode = enumOrDefault(settingsMap.str("themeMode"), ThemeMode.LIGHT),
                vibrationEnabled = settingsMap.bool("vibrationEnabled") ?: true,
                defaultSnoozeMinutes = settingsMap.int("defaultSnoozeMinutes") ?: 10,
                defaultPriority = enumOrDefault(settingsMap.str("defaultPriority"), Priority.MEDIUM),
                defaultCategoryId = settingsMap.str("defaultCategoryId")?.takeIf { it in validCatIds }
                    ?: CategoryDefaults.PERSONAL_ID,
                defaultRepeatType = enumOrDefault(settingsMap.str("defaultRepeatType"), RepeatType.DAILY),
                use24HourClock = settingsMap.bool("use24HourClock") ?: false,
                currencySymbol = settingsMap.str("currencySymbol") ?: AppSettings.DEFAULT_CURRENCY_SYMBOL,
                showDecimals = settingsMap.bool("showDecimals") ?: true,
                monthlyBudgetPaise = settingsMap.long("monthlyBudgetPaise") ?: 0L,
            )
            settingsRepository.restoreFromBackup(restored)
        }

        AlarmScheduler.rescheduleAllActive(appContext)
        MarakalleWidgetUpdater.refreshAll(appContext)

        return BackupSummary(
            reminderCount = safeReminders.size,
            taskCount = safeTasks.size,
            logCount = safeLogs.size,
            transactionCount = safeTransactions.size,
        )
    }

    private fun parseCategories(raw: Any?): List<CategoryEntity> {
        val list = raw as? List<*> ?: return CategoryDefaults.list.map {
            CategoryEntity(it.id, it.name, it.iconKey, it.colorHex, it.sortOrder, it.isSystem)
        }
        val parsed = list.mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.str("id") ?: return@mapNotNull null
            CategoryEntity(
                id = id,
                name = m.str("name") ?: id,
                iconKey = m.str("iconKey") ?: "tag",
                colorHex = m.long("colorHex") ?: 0xFF7A7385,
                sortOrder = m.int("sortOrder") ?: 0,
                isSystem = m.bool("isSystem") ?: false,
            )
        }
        return parsed.ifEmpty {
            CategoryDefaults.list.map { CategoryEntity(it.id, it.name, it.iconKey, it.colorHex, it.sortOrder, it.isSystem) }
        }
    }

    private fun parseReminders(raw: Any?): List<ReminderEntity> =
        (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.long("id") ?: return@mapNotNull null
            ReminderEntity(
                id = id,
                title = m.str("title") ?: return@mapNotNull null,
                description = m.str("description") ?: "",
                categoryId = m.str("categoryId") ?: CategoryDefaults.PERSONAL_ID,
                priority = m.str("priority") ?: Priority.MEDIUM.name,
                enabled = m.bool("enabled") ?: true,
                completed = m.bool("completed") ?: false,
                soundUri = null, // Local SAF URIs do not port safely across devices
                soundLabel = null,
                createdAt = m.long("createdAt") ?: System.currentTimeMillis(),
                updatedAt = m.long("updatedAt") ?: System.currentTimeMillis(),
            )
        }

    private fun parseSchedules(raw: Any?): List<ReminderScheduleEntity> =
        (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.long("id") ?: return@mapNotNull null
            val remId = m.long("reminderId") ?: return@mapNotNull null
            ReminderScheduleEntity(
                id = id,
                reminderId = remId,
                label = m.str("label") ?: "",
                hour = (m.int("hour") ?: 8).coerceIn(0, 23),
                minute = (m.int("minute") ?: 0).coerceIn(0, 59),
                repeatType = m.str("repeatType") ?: RepeatType.DAILY.name,
                selectedDaysMask = m.int("selectedDaysMask") ?: 127,
                intervalDays = (m.int("intervalDays") ?: 1).coerceAtLeast(1),
                startDateEpochDay = m.long("startDateEpochDay") ?: LocalDate.now().toEpochDay(),
                endDateEpochDay = m.long("endDateEpochDay"),
                enabled = m.bool("enabled") ?: true,
                lastTriggeredAt = m.long("lastTriggeredAt"),
                nextTriggerAt = m.long("nextTriggerAt"),
            )
        }

    private fun parseLogs(raw: Any?): List<ReminderLogEntity> =
        (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val remId = m.long("reminderId") ?: return@mapNotNull null
            val key = m.str("occurrenceKey") ?: return@mapNotNull null
            ReminderLogEntity(
                id = m.long("id") ?: 0L,
                reminderId = remId,
                scheduleId = m.long("scheduleId") ?: 0L,
                reminderTitle = m.str("reminderTitle") ?: "",
                scheduleLabel = m.str("scheduleLabel") ?: "",
                categoryId = m.str("categoryId") ?: CategoryDefaults.PERSONAL_ID,
                scheduledAt = m.long("scheduledAt") ?: System.currentTimeMillis(),
                status = m.str("status") ?: "MISSED",
                actedAt = m.long("actedAt"),
                occurrenceKey = key,
                note = m.str("note") ?: "",
            )
        }

    private fun parseTasks(raw: Any?): List<TaskEntity> =
        (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.long("id") ?: return@mapNotNull null
            TaskEntity(
                id = id,
                title = m.str("title") ?: return@mapNotNull null,
                notes = m.str("notes") ?: "",
                categoryId = m.str("categoryId") ?: CategoryDefaults.PERSONAL_ID,
                priority = m.str("priority") ?: Priority.MEDIUM.name,
                dueDateEpochDay = m.long("dueDateEpochDay"),
                reminderHour = m.int("reminderHour"),
                reminderMinute = m.int("reminderMinute"),
                completed = m.bool("completed") ?: false,
                completedAt = m.long("completedAt"),
                createdAt = m.long("createdAt") ?: System.currentTimeMillis(),
                updatedAt = m.long("updatedAt") ?: System.currentTimeMillis(),
            )
        }

    private fun parseAccounts(raw: Any?): List<ExpenseAccountEntity> {
        val parsed = (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.str("id") ?: return@mapNotNull null
            ExpenseAccountEntity(
                id = id,
                name = m.str("name") ?: id,
                iconKey = m.str("iconKey") ?: "cash",
                colorHex = m.long("colorHex") ?: 0xFFF6C324,
                initialBalancePaise = m.long("initialBalancePaise") ?: 0L,
                sortOrder = m.int("sortOrder") ?: 0,
                isSystem = m.bool("isSystem") ?: false,
            )
        }
        return parsed.ifEmpty {
            ExpenseDefaults.accounts.map {
                ExpenseAccountEntity(it.id, it.name, it.iconKey, it.colorHex, it.initialBalancePaise, it.sortOrder, it.isSystem)
            }
        }
    }

    private fun parseExpenseCategories(raw: Any?): List<ExpenseCategoryEntity> {
        val parsed = (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.str("id") ?: return@mapNotNull null
            ExpenseCategoryEntity(
                id = id,
                name = m.str("name") ?: id,
                type = m.str("type") ?: "EXPENSE",
                iconKey = m.str("iconKey") ?: "tag",
                colorHex = m.long("colorHex") ?: 0xFF7A7385,
                monthlyBudgetPaise = m.long("monthlyBudgetPaise"),
                sortOrder = m.int("sortOrder") ?: 0,
                isSystem = m.bool("isSystem") ?: false,
            )
        }
        return parsed.ifEmpty {
            ExpenseDefaults.categories.map {
                ExpenseCategoryEntity(it.id, it.name, it.type.name, it.iconKey, it.colorHex, it.monthlyBudgetPaise, it.sortOrder, it.isSystem)
            }
        }
    }

    private fun parseTransactions(raw: Any?): List<ExpenseTransactionEntity> =
        (raw as? List<*>).orEmpty().mapNotNull { it as? Map<*, *> }.mapNotNull { m ->
            val id = m.long("id") ?: return@mapNotNull null
            val accountId = m.str("accountId") ?: return@mapNotNull null
            ExpenseTransactionEntity(
                id = id,
                type = m.str("type") ?: "EXPENSE",
                amountPaise = m.long("amountPaise") ?: return@mapNotNull null,
                accountId = accountId,
                toAccountId = m.str("toAccountId"),
                categoryId = m.str("categoryId"),
                dateEpochDay = m.long("dateEpochDay") ?: LocalDate.now().toEpochDay(),
                timeHour = (m.int("timeHour") ?: 12).coerceIn(0, 23),
                timeMinute = (m.int("timeMinute") ?: 0).coerceIn(0, 59),
                note = m.str("note") ?: "",
                createdAt = m.long("createdAt") ?: System.currentTimeMillis(),
                updatedAt = m.long("updatedAt") ?: System.currentTimeMillis(),
            )
        }

    companion object {
        const val FORMAT_VERSION = 1

        fun defaultFileName(): String = "marakalle_backup_${LocalDate.now()}.json"
    }
}

private fun Map<*, *>.str(key: String): String? = this[key] as? String
private fun Map<*, *>.bool(key: String): Boolean? = this[key] as? Boolean
private fun Map<*, *>.int(key: String): Int? = (this[key] as? Number)?.toInt()
private fun Map<*, *>.long(key: String): Long? = (this[key] as? Number)?.toLong()
private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, fallback: E): E =
    runCatching { enumValueOf<E>(name ?: "") }.getOrDefault(fallback)
