package com.example.bookshelf.data

import java.time.LocalDate
import java.time.ZoneId

/** Решение: нужно ли сегодня напоминание. */
sealed interface ReminderDecision {
    data class Notify(val streak: Int) : ReminderDecision
    data class Skip(val reason: String) : ReminderDecision
}

/**
 * Умное напоминание: не «пора почитать» каждый день,
 * а только если сегодня ещё не читал и есть серия, которую можно потерять.
 */
object ReminderPolicy {
    fun decide(sessions: List<ReadingSession>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): ReminderDecision {
        if (ReadingStats.readToday(sessions, today, zone)) return ReminderDecision.Skip("сегодня ты уже читал")
        val streak = ReadingStats.streak(sessions, today, zone)
        if (streak == 0) return ReminderDecision.Skip("серии пока нет, терять нечего")
        return ReminderDecision.Notify(streak)
    }
}
