package com.example.bookshelf.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.GenreSpeed
import com.example.bookshelf.data.ReadingStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId

/** Строка «последние сессии» с названием книги. */
data class SessionRow(val bookTitle: String, val startedAt: Long, val durationSec: Long, val pages: Int)

data class StatsUiState(
    val streak: Int = 0,
    val readToday: Boolean = false,
    val streakAtRisk: Boolean = false,
    val totalSeconds: Long = 0,
    val totalPages: Int = 0,
    val sessionCount: Int = 0,
    val overallSpeed: Double? = null,
    val byGenre: List<GenreSpeed> = emptyList(),
    val recent: List<SessionRow> = emptyList(),
)

class StatsViewModel(
    repository: BookRepository,
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = combine(repository.getBooks(), repository.getSessions()) { books, sessions ->
        val today = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()
        val titles = books.associate { it.id to it.title }
        StatsUiState(
            streak = ReadingStats.streak(sessions, today, zone),
            readToday = ReadingStats.readToday(sessions, today, zone),
            streakAtRisk = ReadingStats.streakAtRisk(sessions, today, zone),
            totalSeconds = sessions.sumOf { it.durationSec },
            totalPages = sessions.sumOf { it.pagesRead },
            sessionCount = sessions.size,
            overallSpeed = ReadingStats.pagesPerHour(sessions),
            byGenre = ReadingStats.speedByGenre(sessions, books),
            recent = sessions.take(10).map {
                SessionRow(titles[it.bookId] ?: "Удалённая книга", it.startedAt, it.durationSec, it.pagesRead)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
