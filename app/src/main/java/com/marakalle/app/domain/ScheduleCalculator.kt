package com.marakalle.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Pure, DST-safe reminder & task schedule calculator.
 * Always computes wall-clock triggers in the supplied [zoneId] so recurring
 * schedules stay anchored to e.g. 08:00 AM across Daylight Saving changes.
 */
object ScheduleCalculator {

    private val orderedDays = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
    )

    fun computeNextTriggerMillis(
        schedule: ReminderSchedule,
        afterMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (!schedule.enabled) return null

        val afterZdt = Instant.ofEpochMilli(afterMillis).atZone(zoneId)
        val afterDate = afterZdt.toLocalDate()
        val startDate = schedule.startDate
        val endDate = schedule.endDate
        val targetTime = schedule.time

        if (endDate != null && afterDate.isAfter(endDate)) return null

        val baseDate = if (afterDate.isBefore(startDate)) startDate else afterDate

        val candidateDate: LocalDate? = when (schedule.repeatType) {
            RepeatType.ONCE -> {
                val zdt = startDate.atTime(targetTime).atZone(zoneId)
                return if (zdt.toInstant().toEpochMilli() > afterMillis) {
                    zdt.toInstant().toEpochMilli()
                } else null
            }

            RepeatType.DAILY -> {
                val todayZdt = baseDate.atTime(targetTime).atZone(zoneId)
                if (todayZdt.toInstant().toEpochMilli() > afterMillis) {
                    baseDate
                } else {
                    baseDate.plusDays(1)
                }
            }

            RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> {
                val mask = if (schedule.selectedDaysMask == 0) {
                    1 shl (startDate.dayOfWeek.value - 1)
                } else {
                    schedule.selectedDaysMask
                }
                findNextMatchingDay(baseDate, targetTime, mask, afterMillis, zoneId)
            }

            RepeatType.MONTHLY -> {
                val targetDayOfMonth = startDate.dayOfMonth
                findNextMonthlyDate(baseDate, targetDayOfMonth, targetTime, afterMillis, zoneId)
            }

            RepeatType.CUSTOM_INTERVAL -> {
                val step = schedule.intervalDays.coerceAtLeast(1).toLong()
                val daysSinceStart = ChronoUnit.DAYS.between(startDate, baseDate).coerceAtLeast(0)
                val remainder = daysSinceStart % step
                var candidate = if (remainder == 0L) baseDate else baseDate.plusDays(step - remainder)
                val candidateMillis = candidate.atTime(targetTime).atZone(zoneId).toInstant().toEpochMilli()
                if (candidateMillis <= afterMillis) {
                    candidate = candidate.plusDays(step)
                }
                candidate
            }
        }

        if (candidateDate == null) return null
        if (endDate != null && candidateDate.isAfter(endDate)) return null

        val finalZdt = candidateDate.atTime(targetTime).atZone(zoneId)
        return finalZdt.toInstant().toEpochMilli()
    }

    fun computeTaskTriggerMillis(
        task: Task,
        afterMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        if (task.completed) return null
        val time = task.reminderTime ?: return null
        val date = task.dueDate ?: Instant.ofEpochMilli(afterMillis).atZone(zoneId).toLocalDate()
        val zdt = date.atTime(time).atZone(zoneId)
        val millis = zdt.toInstant().toEpochMilli()
        return if (millis > afterMillis) millis else null
    }

    fun isDueOnDate(
        schedule: ReminderSchedule,
        date: LocalDate,
    ): Boolean {
        if (!schedule.enabled) return false
        if (date.isBefore(schedule.startDate)) return false
        val end = schedule.endDate
        if (end != null && date.isAfter(end)) return false

        return when (schedule.repeatType) {
            RepeatType.ONCE -> date == schedule.startDate
            RepeatType.DAILY -> true
            RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> {
                val mask = if (schedule.selectedDaysMask == 0) {
                    1 shl (schedule.startDate.dayOfWeek.value - 1)
                } else schedule.selectedDaysMask
                val bit = 1 shl (date.dayOfWeek.value - 1)
                (mask and bit) != 0
            }
            RepeatType.MONTHLY -> {
                val clamped = schedule.startDate.dayOfMonth.coerceAtMost(YearMonth.from(date).lengthOfMonth())
                date.dayOfMonth == clamped
            }
            RepeatType.CUSTOM_INTERVAL -> {
                val step = schedule.intervalDays.coerceAtLeast(1).toLong()
                val diff = ChronoUnit.DAYS.between(schedule.startDate, date)
                diff >= 0 && diff % step == 0L
            }
        }
    }

    private fun findNextMatchingDay(
        baseDate: LocalDate,
        targetTime: LocalTime,
        mask: Int,
        afterMillis: Long,
        zoneId: ZoneId,
    ): LocalDate? {
        for (offset in 0L..7L) {
            val d = baseDate.plusDays(offset)
            val bit = 1 shl (d.dayOfWeek.value - 1)
            if ((mask and bit) != 0) {
                val millis = d.atTime(targetTime).atZone(zoneId).toInstant().toEpochMilli()
                if (millis > afterMillis) return d
            }
        }
        return null
    }

    private fun findNextMonthlyDate(
        baseDate: LocalDate,
        targetDayOfMonth: Int,
        targetTime: LocalTime,
        afterMillis: Long,
        zoneId: ZoneId,
    ): LocalDate {
        var ym = YearMonth.from(baseDate)
        repeat(24) {
            val clampedDay = targetDayOfMonth.coerceAtMost(ym.lengthOfMonth())
            val candidate = ym.atDay(clampedDay)
            if (!candidate.isBefore(baseDate)) {
                val millis = candidate.atTime(targetTime).atZone(zoneId).toInstant().toEpochMilli()
                if (millis > afterMillis) return candidate
            }
            ym = ym.plusMonths(1)
        }
        return ym.atDay(targetDayOfMonth.coerceAtMost(ym.lengthOfMonth()))
    }

    fun formatRepeatSummary(schedule: ReminderSchedule): String = when (schedule.repeatType) {
        RepeatType.ONCE -> "Once · ${DateTimeFormatters.formatShortDate(schedule.startDate)}"
        RepeatType.DAILY -> "Every day"
        RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> {
            when (schedule.selectedDaysMask) {
                ReminderSchedule.WEEKDAY_ALL_MASK -> "Every day"
                ReminderSchedule.WEEKDAY_WORKDAYS -> "Mon–Fri"
                ReminderSchedule.WEEKDAY_SAT or ReminderSchedule.WEEKDAY_SUN -> "Weekends"
                else -> {
                    val labels = orderedDays.filter { schedule.isDaySelected(it) }
                        .map { dayShortLabel(it) }
                    if (labels.isEmpty()) "Weekly" else labels.joinToString(", ")
                }
            }
        }
        RepeatType.MONTHLY -> "Monthly · Day ${schedule.startDate.dayOfMonth}"
        RepeatType.CUSTOM_INTERVAL -> {
            val n = schedule.intervalDays.coerceAtLeast(1)
            if (n == 1) "Every day" else "Every $n days"
        }
    }

    fun formatRelativeCountdown(triggerMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = ((triggerMillis - nowMillis) / 60_000L)
        if (diffMin < 0L) return "Overdue"
        if (diffMin == 0L) return "Now"
        if (diffMin < 60L) return "In ${diffMin}m"
        val hours = diffMin / 60L
        val mins = diffMin % 60L
        if (hours < 24L) {
            return if (mins == 0L) "In ${hours}h" else "In ${hours}h ${mins}m"
        }
        val days = hours / 24L
        return if (days == 1L) "Tomorrow" else "In ${days} days"
    }

    private fun dayShortLabel(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Mon"
        DayOfWeek.TUESDAY -> "Tue"
        DayOfWeek.WEDNESDAY -> "Wed"
        DayOfWeek.THURSDAY -> "Thu"
        DayOfWeek.FRIDAY -> "Fri"
        DayOfWeek.SATURDAY -> "Sat"
        DayOfWeek.SUNDAY -> "Sun"
    }

    fun occurrenceKey(kind: String, id: Long, scheduledMillis: Long): String {
        val epochMinute = scheduledMillis / 60_000L
        return "$kind:$id:$epochMinute"
    }
}
