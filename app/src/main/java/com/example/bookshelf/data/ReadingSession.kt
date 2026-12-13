package com.example.bookshelf.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Сессия чтения — таблица reading_sessions.
 * При удалении книги её сессии удаляются автоматически (CASCADE).
 */
@Entity(
    tableName = "reading_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Book::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bookId")],
)
data class ReadingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    /** Когда начал читать (миллисекунды с 1970 года). */
    val startedAt: Long,
    /** Сколько длилась сессия, в секундах. */
    val durationSec: Long,
    /** С какой страницы начал. */
    val fromPage: Int,
    /** На какой странице закончил. */
    val toPage: Int,
) {
    val pagesRead: Int get() = (toPage - fromPage).coerceAtLeast(0)

    fun date(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(startedAt).atZone(zone).toLocalDate()
}
