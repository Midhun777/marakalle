package com.marakalle.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleCalculatorTest {

    private val istZone = ZoneId.of("Asia/Kolkata")
    private val nyZone = ZoneId.of("America/New_York")

    @Test
    fun onceSchedule_returnsFutureTrigger_andNullOncePassed() {
        val date = LocalDate.of(2026, 12, 24)
        val schedule = ReminderSchedule(
            id = 1L,
            hour = 9,
            minute = 30,
            repeatType = RepeatType.ONCE,
            startDateEpochDay = date.toEpochDay(),
        )
        val before = ZonedDateTime.of(date, LocalTime.of(8, 0), istZone).toInstant().toEpochMilli()
        val after = ZonedDateTime.of(date, LocalTime.of(10, 0), istZone).toInstant().toEpochMilli()

        val next = ScheduleCalculator.computeNextTriggerMillis(schedule, before, istZone)
        val expected = ZonedDateTime.of(date, LocalTime.of(9, 30), istZone).toInstant().toEpochMilli()
        assertEquals(expected, next)

        assertNull(ScheduleCalculator.computeNextTriggerMillis(schedule, after, istZone))
    }

    @Test
    fun dailySchedule_movesToNextDayAfterTriggerPassed() {
        val start = LocalDate.of(2026, 12, 23)
        val schedule = ReminderSchedule(
            id = 2L,
            hour = 8,
            minute = 0,
            repeatType = RepeatType.DAILY,
            startDateEpochDay = start.toEpochDay(),
        )
        val nowAfter8 = ZonedDateTime.of(start, LocalTime.of(8, 1), istZone).toInstant().toEpochMilli()
        val next = ScheduleCalculator.computeNextTriggerMillis(schedule, nowAfter8, istZone)
        val expected = ZonedDateTime.of(start.plusDays(1), LocalTime.of(8, 0), istZone).toInstant().toEpochMilli()
        assertEquals(expected, next)
    }

    @Test
    fun multipleDailyMedicineSchedules_computeIndependently() {
        val start = LocalDate.of(2026, 12, 23)
        val morning = ReminderSchedule(id = 1, label = "Morning", hour = 8, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = start.toEpochDay())
        val evening = ReminderSchedule(id = 2, label = "Evening", hour = 18, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = start.toEpochDay())
        val night = ReminderSchedule(id = 3, label = "Night", hour = 21, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = start.toEpochDay())

        val now = ZonedDateTime.of(start, LocalTime.of(12, 0), istZone).toInstant().toEpochMilli()

        assertEquals(
            start.plusDays(1).atTime(8, 0).atZone(istZone).toInstant().toEpochMilli(),
            ScheduleCalculator.computeNextTriggerMillis(morning, now, istZone),
        )
        assertEquals(
            start.atTime(18, 0).atZone(istZone).toInstant().toEpochMilli(),
            ScheduleCalculator.computeNextTriggerMillis(evening, now, istZone),
        )
        assertEquals(
            start.atTime(21, 0).atZone(istZone).toInstant().toEpochMilli(),
            ScheduleCalculator.computeNextTriggerMillis(night, now, istZone),
        )
    }

    @Test
    fun weeklyWorkdays_skipsWeekend() {
        // 2026-12-25 is Friday
        val friday = LocalDate.of(2026, 12, 25)
        val schedule = ReminderSchedule(
            id = 4L,
            hour = 9,
            minute = 0,
            repeatType = RepeatType.WEEKLY,
            selectedDaysMask = ReminderSchedule.WEEKDAY_WORKDAYS,
            startDateEpochDay = friday.toEpochDay(),
        )
        val fridayAfternoon = ZonedDateTime.of(friday, LocalTime.of(14, 0), istZone).toInstant().toEpochMilli()
        val next = ScheduleCalculator.computeNextTriggerMillis(schedule, fridayAfternoon, istZone)
        val monday = LocalDate.of(2026, 12, 28)
        assertEquals(monday.atTime(9, 0).atZone(istZone).toInstant().toEpochMilli(), next)
    }

    @Test
    fun monthlySchedule_clampsJan31ToFeb28InNonLeapYear() {
        val jan31 = LocalDate.of(2027, 1, 31)
        val schedule = ReminderSchedule(
            id = 5L,
            hour = 10,
            minute = 0,
            repeatType = RepeatType.MONTHLY,
            startDateEpochDay = jan31.toEpochDay(),
        )
        val afterJan = ZonedDateTime.of(jan31, LocalTime.of(11, 0), istZone).toInstant().toEpochMilli()
        val next = ScheduleCalculator.computeNextTriggerMillis(schedule, afterJan, istZone)
        val feb28 = LocalDate.of(2027, 2, 28)
        assertEquals(feb28.atTime(10, 0).atZone(istZone).toInstant().toEpochMilli(), next)
    }

    @Test
    fun customInterval_respectsEndDateBound() {
        val start = LocalDate.of(2026, 12, 1)
        val end = LocalDate.of(2026, 12, 5)
        val schedule = ReminderSchedule(
            id = 6L,
            hour = 7,
            minute = 0,
            repeatType = RepeatType.CUSTOM_INTERVAL,
            intervalDays = 3,
            startDateEpochDay = start.toEpochDay(),
            endDateEpochDay = end.toEpochDay(),
        )
        val day1After = start.atTime(8, 0).atZone(istZone).toInstant().toEpochMilli()
        val day4After = LocalDate.of(2026, 12, 4).atTime(8, 0).atZone(istZone).toInstant().toEpochMilli()

        // Dec 1 + 3 = Dec 4 (within Dec 5 end date)
        val expected = LocalDate.of(2026, 12, 4).atTime(7, 0).atZone(istZone).toInstant().toEpochMilli()
        assertEquals(expected, ScheduleCalculator.computeNextTriggerMillis(schedule, day1After, istZone))

        // Dec 4 + 3 = Dec 7 (past Dec 5 end date -> null)
        assertNull(ScheduleCalculator.computeNextTriggerMillis(schedule, day4After, istZone))
    }

    @Test
    fun dstTransition_preservesWallClockHour() {
        // March 8, 2026 is US DST spring forward
        val mar7 = LocalDate.of(2026, 3, 7)
        val schedule = ReminderSchedule(
            id = 7L,
            hour = 8,
            minute = 0,
            repeatType = RepeatType.DAILY,
            startDateEpochDay = mar7.toEpochDay(),
        )
        val afterMar7 = mar7.atTime(9, 0).atZone(nyZone).toInstant().toEpochMilli()
        val nextMillis = ScheduleCalculator.computeNextTriggerMillis(schedule, afterMar7, nyZone)
        assertNotNull(nextMillis)
        val nextZdt = Instant.ofEpochMilli(nextMillis!!).atZone(nyZone)
        assertEquals(LocalDate.of(2026, 3, 8), nextZdt.toLocalDate())
        assertEquals(8, nextZdt.hour)
        assertEquals(0, nextZdt.minute)
    }

    @Test
    fun disabledSchedule_returnsNull() {
        val schedule = ReminderSchedule(id = 8L, enabled = false)
        assertNull(ScheduleCalculator.computeNextTriggerMillis(schedule, zoneId = istZone))
    }

    @Test
    fun occurrenceKey_preventsDuplicatesWithinSameMinuteAndSeparatesMinutes() {
        val base = 1_760_000_000_000L
        val k1 = ScheduleCalculator.occurrenceKey("rem", 10L, base)
        val k2 = ScheduleCalculator.occurrenceKey("rem", 10L, base + 15_000L)
        val k3 = ScheduleCalculator.occurrenceKey("rem", 10L, base + 65_000L)
        assertEquals(k1, k2)
        assertNotEquals(k1, k3)
    }

    @Test
    fun isDueOnDate_matchesWeeklyAndIntervalRules() {
        val monday = LocalDate.of(2026, 12, 21)
        val schedule = ReminderSchedule(
            id = 9L,
            repeatType = RepeatType.CUSTOM_INTERVAL,
            intervalDays = 2,
            startDateEpochDay = monday.toEpochDay(),
        )
        assertTrue(ScheduleCalculator.isDueOnDate(schedule, monday))
        assertFalse(ScheduleCalculator.isDueOnDate(schedule, monday.plusDays(1)))
        assertTrue(ScheduleCalculator.isDueOnDate(schedule, monday.plusDays(2)))
    }
}
