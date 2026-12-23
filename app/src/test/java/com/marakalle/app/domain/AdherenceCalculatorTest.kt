package com.marakalle.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class AdherenceCalculatorTest {

    private val zone = ZoneId.of("UTC")

    private fun logAt(
        id: Long,
        reminderId: Long,
        date: LocalDate,
        hour: Int,
        status: OccurrenceStatus,
    ): ReminderLog {
        val ms = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return ReminderLog(
            id = id,
            reminderId = reminderId,
            scheduleId = reminderId * 10,
            reminderTitle = "Med $reminderId",
            scheduledAt = ms,
            status = status,
            actedAt = if (status != OccurrenceStatus.FIRED) ms + 60_000L else null,
            occurrenceKey = "rem:${reminderId * 10}:${ms / 60_000L}",
        )
    }

    @Test
    fun `default theme mode is light`() {
        assertEquals(ThemeMode.LIGHT, AppSettings().themeMode)
    }

    @Test
    fun `calculates adherence percentage and streak correctly`() {
        val today = LocalDate.of(2026, 12, 24)
        val nowMs = today.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()

        val logs = listOf(
            logAt(1, 1, today.minusDays(3), 8, OccurrenceStatus.TAKEN),
            logAt(2, 1, today.minusDays(2), 8, OccurrenceStatus.SKIPPED),
            logAt(3, 1, today.minusDays(1), 8, OccurrenceStatus.TAKEN),
            logAt(4, 1, today, 8, OccurrenceStatus.TAKEN),
            // 3 hours ago, unacted FIRED => effective MISSED
            logAt(5, 2, today, 17, OccurrenceStatus.FIRED),
        )

        val summary = AdherenceCalculator.summarize(logs, nowMillis = nowMs, zoneId = zone)
        assertEquals(3, summary.takenCount)
        assertEquals(1, summary.skippedCount)
        assertEquals(1, summary.missedCount)
        assertEquals(60, summary.adherencePercent)
        // Today has a missed item so streak counts ending yesterday (1 day)
        assertEquals(1, summary.currentStreakDays)
        assertEquals(1, summary.bestStreakDays)
    }

    @Test
    fun `streak grows across consecutive clean days`() {
        val today = LocalDate.of(2026, 12, 24)
        val nowMs = today.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        val logs = listOf(
            logAt(1, 1, today.minusDays(2), 8, OccurrenceStatus.TAKEN),
            logAt(2, 1, today.minusDays(1), 8, OccurrenceStatus.TAKEN),
            logAt(3, 1, today, 8, OccurrenceStatus.TAKEN),
        )
        val summary = AdherenceCalculator.summarize(logs, nowMillis = nowMs, zoneId = zone)
        assertEquals(3, summary.currentStreakDays)
        assertEquals(3, summary.bestStreakDays)
        assertEquals(100, summary.adherencePercent)
    }

    @Test
    fun `per reminder breakdown aggregates cleanly`() {
        val today = LocalDate.of(2026, 12, 24)
        val nowMs = today.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
        val logs = listOf(
            logAt(1, 1, today.minusDays(1), 8, OccurrenceStatus.TAKEN),
            logAt(2, 1, today, 8, OccurrenceStatus.SKIPPED),
            logAt(3, 2, today, 9, OccurrenceStatus.TAKEN),
        )
        val rows = AdherenceCalculator.breakdownByReminder(logs, nowMs)
        assertEquals(2, rows.size)
        val med1 = rows.first { it.reminderId == 1L }
        assertEquals(50, med1.percent)
        val med2 = rows.first { it.reminderId == 2L }
        assertEquals(100, med2.percent)
    }
}
