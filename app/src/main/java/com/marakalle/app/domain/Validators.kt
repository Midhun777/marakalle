package com.marakalle.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeFormatters {
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val mediumDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val time12Formatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
    private val time12PartsHourMin = DateTimeFormatter.ofPattern("hh:mm", Locale.ENGLISH)
    private val time12PartsAmPm = DateTimeFormatter.ofPattern("a", Locale.ENGLISH)
    private val time24Formatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)
    fun formatMediumDate(date: LocalDate): String = date.format(mediumDateFormatter)
    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatDueDate(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> formatShortDate(date)
    }

    fun formatTime(time: LocalTime, use24Hour: Boolean = false): String =
        if (use24Hour) time.format(time24Formatter) else time.format(time12Formatter).uppercase(Locale.ENGLISH)

    fun formatTimeNumber(time: LocalTime, use24Hour: Boolean = false): String =
        if (use24Hour) time.format(time24Formatter) else time.format(time12PartsHourMin)

    fun formatTimePeriod(time: LocalTime, use24Hour: Boolean = false): String =
        if (use24Hour) "" else time.format(time12PartsAmPm).uppercase(Locale.ENGLISH)

    fun formatTriggerTimestamp(millis: Long, use24Hour: Boolean = false, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val zdt = Instant.ofEpochMilli(millis).atZone(zoneId)
        val today = LocalDate.now(zoneId)
        val dateLabel = formatDueDate(zdt.toLocalDate(), today)
        return "$dateLabel · ${formatTime(zdt.toLocalTime(), use24Hour)}"
    }

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..20 -> "Good evening"
        else -> "Good night"
    }
}

object Validators {
    private val supportedExtensions = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus")

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
    )

    fun validateReminder(title: String, schedules: List<ReminderSchedule>): ValidationResult {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Please enter a reminder title.")
        }
        if (trimmed.length > 120) {
            return ValidationResult(false, "Title must be 120 characters or fewer.")
        }
        if (schedules.isEmpty()) {
            return ValidationResult(false, "Add at least one reminder time.")
        }
        for (schedule in schedules) {
            val end = schedule.endDate
            if (end != null && end.isBefore(schedule.startDate)) {
                return ValidationResult(false, "End date cannot be earlier than start date.")
            }
            if ((schedule.repeatType == RepeatType.WEEKLY || schedule.repeatType == RepeatType.CUSTOM_DAYS)
                && schedule.selectedDaysMask == 0
            ) {
                return ValidationResult(false, "Pick at least one weekday for recurring schedules.")
            }
            if (schedule.repeatType == RepeatType.CUSTOM_INTERVAL && schedule.intervalDays < 1) {
                return ValidationResult(false, "Custom interval must be at least 1 day.")
            }
        }
        return ValidationResult(true)
    }

    fun validateTask(title: String): ValidationResult {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Please enter a task title.")
        }
        if (trimmed.length > 140) {
            return ValidationResult(false, "Task title must be 140 characters or fewer.")
        }
        return ValidationResult(true)
    }

    fun isSupportedAudioFile(mimeType: String?, displayName: String?): Boolean {
        if (mimeType != null && mimeType.startsWith("audio/")) return true
        val ext = displayName?.substringAfterLast('.', "")?.lowercase(Locale.ROOT)
        return ext != null && ext in supportedExtensions
    }
}
