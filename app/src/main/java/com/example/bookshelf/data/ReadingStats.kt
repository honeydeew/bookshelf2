package com.example.bookshelf.data

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.roundToLong

/** Скорость чтения по одному жанру. */
data class GenreSpeed(val genre: String, val pagesPerHour: Double)

/**
 * Расчёты на основе сессий чтения: скорость, прогноз, серия дней.
 * Чистые функции без Android — поэтому легко покрываются юнит-тестами.
 */
object ReadingStats {

    /** За сколько последних дней считается текущий темп для прогноза. */
    const val PACE_DAYS = 7

    /** Страниц в час. null — данных ещё нет. */
    fun pagesPerHour(sessions: List<ReadingSession>): Double? {
        val seconds = sessions.sumOf { it.durationSec }
        val pages = sessions.sumOf { it.pagesRead }
        return if (seconds <= 0 || pages <= 0) null else pages * 3600.0 / seconds
    }

    /** Скорость отдельно по жанрам, от самого быстрого к самому медленному. */
    fun speedByGenre(sessions: List<ReadingSession>, books: List<Book>): List<GenreSpeed> {
        val genreByBook = books.associate { it.id to it.genre }
        return sessions
            .groupBy { genreByBook[it.bookId] ?: "Без жанра" }
            .mapNotNull { (genre, list) -> pagesPerHour(list)?.let { GenreSpeed(genre, it) } }
            .sortedByDescending { it.pagesPerHour }
    }

    /**
     * Сколько секунд чтения осталось до конца книги.
     * Берётся скорость по этой книге, а если по ней сессий нет — общая скорость.
     */
    fun secondsLeft(book: Book, bookSessions: List<ReadingSession>, allSessions: List<ReadingSession>): Long? {
        val remaining = book.pages - book.currentPage
        if (remaining <= 0) return null
        val speed = pagesPerHour(bookSessions) ?: pagesPerHour(allSessions) ?: return null
        return (remaining / speed * 3600).roundToLong()
    }

    /**
     * Через сколько дней дочитаешь при текущем темпе:
     * средние страницы в день по этой книге за последние [PACE_DAYS] дней.
     */
    fun daysLeft(
        book: Book,
        bookSessions: List<ReadingSession>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int? {
        val remaining = book.pages - book.currentPage
        if (remaining <= 0) return null
        val from = today.minusDays(PACE_DAYS - 1L)
        val pages = bookSessions.filter { !it.date(zone).isBefore(from) }.sumOf { it.pagesRead }
        if (pages <= 0) return null
        val perDay = pages.toDouble() / PACE_DAYS
        return ceil(remaining / perDay).toInt()
    }

    /**
     * Серия: сколько дней подряд ты читаешь.
     * Если сегодня ещё не читал, серия считается до вчера (её ещё можно спасти).
     * Пропущенный день обнуляет серию.
     */
    fun streak(sessions: List<ReadingSession>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Int {
        val days = sessions.map { it.date(zone) }.toSet()
        var day = if (today in days) today else today.minusDays(1)
        var count = 0
        while (day in days) {
            count++
            day = day.minusDays(1)
        }
        return count
    }

    fun readToday(sessions: List<ReadingSession>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()) =
        sessions.any { it.date(zone) == today }

    /** Серия под угрозой: она есть, а сегодня ещё не читал. Только тогда нужно напоминание. */
    fun streakAtRisk(sessions: List<ReadingSession>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()) =
        !readToday(sessions, today, zone) && streak(sessions, today, zone) > 0
}
