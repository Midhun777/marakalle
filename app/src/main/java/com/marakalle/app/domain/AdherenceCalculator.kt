package com.marakalle.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AdherenceSummary(
    val takenCount: Int = 0,
    val skippedCount: Int = 0,
    val missedCount: Int = 0,
    val snoozedCount: Int = 0,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
) {
    val decidedCount: Int get() = takenCount + skippedCount + missedCount
    val adherencePercent: Int
        get() = if (decidedCount == 0) 0 else ((takenCount * 100f) / decidedCount).toInt().coerceIn(0, 100)
}

data class ReminderAdherence(
    val reminderId: Long,
    val title: String,
    val categoryId: String,
    val taken: Int,
    val skipped: Int,
    val missed: Int,
    val percent: Int,
)

object AdherenceCalculator {
    const val STALE_FIRED_MS = 2L * 60L * 60L * 1_000L // 2 hours unacted => missed

    fun effectiveStatus(log: ReminderLog, nowMillis: Long = System.currentTimeMillis()): OccurrenceStatus =
        when (log.status) {
            OccurrenceStatus.FIRED ->
                if (nowMillis - log.scheduledAt > STALE_FIRED_MS) OccurrenceStatus.MISSED else OccurrenceStatus.FIRED
            OccurrenceStatus.SNOOZED ->
                if (nowMillis - (log.actedAt ?: log.scheduledAt) > STALE_FIRED_MS * 2) OccurrenceStatus.MISSED else OccurrenceStatus.SNOOZED
            else -> log.status
        }

    fun summarize(
        logs: List<ReminderLog>,
        nowMillis: Long = System.currentTimeMillis(),
        sinceMillis: Long? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): AdherenceSummary {
        val filtered = if (sinceMillis != null) logs.filter { it.scheduledAt >= sinceMillis } else logs
        var taken = 0
        var skipped = 0
        var missed = 0
        var snoozed = 0

        val dayHasTaken = mutableSetOf<LocalDate>()
        val dayHasMissed = mutableSetOf<LocalDate>()

        for (log in filtered) {
            val status = effectiveStatus(log, nowMillis)
            val date = Instant.ofEpochMilli(log.scheduledAt).atZone(zoneId).toLocalDate()
            when (status) {
                OccurrenceStatus.TAKEN -> {
                    taken++
                    dayHasTaken.add(date)
                }
                OccurrenceStatus.SKIPPED -> skipped++
                OccurrenceStatus.MISSED -> {
                    missed++
                    dayHasMissed.add(date)
                }
                OccurrenceStatus.SNOOZED -> snoozed++
                OccurrenceStatus.FIRED -> Unit
            }
        }

        // Compute streaks on all logs (not just filtered window) so streak stays honest
        val allTakenDays = mutableSetOf<LocalDate>()
        val allMissedDays = mutableSetOf<LocalDate>()
        for (log in logs) {
            val st = effectiveStatus(log, nowMillis)
            val d = Instant.ofEpochMilli(log.scheduledAt).atZone(zoneId).toLocalDate()
            if (st == OccurrenceStatus.TAKEN) allTakenDays.add(d)
            if (st == OccurrenceStatus.MISSED) allMissedDays.add(d)
        }

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        var currentStreak = 0
        var cursor = if (today in allTakenDays && today !in allMissedDays) today else today.minusDays(1)
        while (cursor in allTakenDays && cursor !in allMissedDays) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        val goodDays = (allTakenDays - allMissedDays).sorted()
        var bestStreak = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in goodDays) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > bestStreak) bestStreak = run
            prev = d
        }

        return AdherenceSummary(
            takenCount = taken,
            skippedCount = skipped,
            missedCount = missed,
            snoozedCount = snoozed,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
        )
    }

    fun breakdownByReminder(
        logs: List<ReminderLog>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ReminderAdherence> {
        return logs.groupBy { it.reminderId }
            .map { (reminderId, group) ->
                var taken = 0
                var skipped = 0
                var missed = 0
                for (log in group) {
                    when (effectiveStatus(log, nowMillis)) {
                        OccurrenceStatus.TAKEN -> taken++
                        OccurrenceStatus.SKIPPED -> skipped++
                        OccurrenceStatus.MISSED -> missed++
                        else -> Unit
                    }
                }
                val decided = taken + skipped + missed
                val latest = group.maxByOrNull { it.scheduledAt }!!
                ReminderAdherence(
                    reminderId = reminderId,
                    title = latest.reminderTitle,
                    categoryId = latest.categoryId,
                    taken = taken,
                    skipped = skipped,
                    missed = missed,
                    percent = if (decided == 0) 0 else ((taken * 100f) / decided).toInt().coerceIn(0, 100),
                )
            }
            .sortedByDescending { it.taken + it.skipped + it.missed }
    }
}
