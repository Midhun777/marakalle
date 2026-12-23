package com.marakalle.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ValidatorsTest {

    @Test
    fun validateReminder_rejectsBlankTitleAndEmptySchedules() {
        val validSched = listOf(ReminderSchedule(hour = 8, minute = 0))
        assertFalse(Validators.validateReminder("   ", validSched).isValid)
        assertFalse(Validators.validateReminder("Medicine", emptyList()).isValid)
    }

    @Test
    fun validateReminder_rejectsEndDateBeforeStartDate() {
        val today = LocalDate.of(2026, 12, 23)
        val bad = ReminderSchedule(
            startDateEpochDay = today.toEpochDay(),
            endDateEpochDay = today.minusDays(1).toEpochDay(),
        )
        assertFalse(Validators.validateReminder("Walk", listOf(bad)).isValid)
    }

    @Test
    fun validateReminder_rejectsWeeklyWithZeroDays() {
        val bad = ReminderSchedule(
            repeatType = RepeatType.WEEKLY,
            selectedDaysMask = 0,
        )
        assertFalse(Validators.validateReminder("Yoga", listOf(bad)).isValid)
    }

    @Test
    fun validateReminder_acceptsValidMultiSchedule() {
        val schedules = listOf(
            ReminderSchedule(label = "Morning", hour = 8, minute = 0, repeatType = RepeatType.DAILY),
            ReminderSchedule(label = "Evening", hour = 18, minute = 0, repeatType = RepeatType.DAILY),
            ReminderSchedule(label = "Night", hour = 21, minute = 0, repeatType = RepeatType.DAILY),
        )
        assertTrue(Validators.validateReminder("Daily Medicine", schedules).isValid)
    }

    @Test
    fun validateTask_rejectsBlankAndLongTitle() {
        assertFalse(Validators.validateTask("").isValid)
        assertFalse(Validators.validateTask("a".repeat(141)).isValid)
        assertTrue(Validators.validateTask("Buy milk").isValid)
    }

    @Test
    fun isSupportedAudioFile_acceptsAudioMimeOrExtensions() {
        assertTrue(Validators.isSupportedAudioFile("audio/mpeg", "bell.mp3"))
        assertTrue(Validators.isSupportedAudioFile(null, "chime.wav"))
        assertTrue(Validators.isSupportedAudioFile("application/octet-stream", "alert.ogg"))
        assertTrue(Validators.isSupportedAudioFile("application/octet-stream", "tone.m4a"))
        assertFalse(Validators.isSupportedAudioFile("image/png", "photo.png"))
        assertFalse(Validators.isSupportedAudioFile("application/pdf", "notes.pdf"))
    }
}
