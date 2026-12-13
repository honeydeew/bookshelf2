package com.example.bookshelf.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.ActiveSession
import com.example.bookshelf.data.ActiveSessionStore
import com.example.bookshelf.data.Book
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.BookValidator
import com.example.bookshelf.data.InMemoryActiveSessionStore
import com.example.bookshelf.data.ReadingSession
import com.example.bookshelf.data.ReadingStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/** Всё, что показывает блок чтения в карточке. */
data class ReadingUiState(
    val sessions: List<ReadingSession> = emptyList(),
    /** Скорость по этой книге, страниц в час. */
    val pagesPerHour: Double? = null,
    /** Сколько чтения осталось, в секундах. */
    val secondsLeft: Long? = null,
    /** Через сколько дней дочитаешь при текущем темпе. */
    val daysLeft: Int? = null,
    /** Таймер этой книги запущен. */
    val active: ActiveSession? = null,
    /** Таймер запущен у другой книги. */
    val otherActive: ActiveSession? = null,
)

/** Результат нажатия «Закончить». */
sealed interface FinishResult {
    data class Error(val message: String) : FinishResult
    data object TooShort : FinishResult
    data object Saved : FinishResult
}

class BookDetailsViewModel(
    private val bookId: Long,
    private val repository: BookRepository,
    private val activeStore: ActiveSessionStore = InMemoryActiveSessionStore(),
    private val now: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {

    val book: StateFlow<Book?> = repository.getBook(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val reading: StateFlow<ReadingUiState> = combine(
        repository.getBook(bookId),
        repository.getSessionsForBook(bookId),
        repository.getSessions(),
        activeStore.active,
    ) { book, bookSessions, allSessions, active ->
        val today = Instant.ofEpochMilli(now()).atZone(zone).toLocalDate()
        ReadingUiState(
            sessions = bookSessions,
            pagesPerHour = ReadingStats.pagesPerHour(bookSessions),
            secondsLeft = book?.let { ReadingStats.secondsLeft(it, bookSessions, allSessions) },
            daysLeft = book?.let { ReadingStats.daysLeft(it, bookSessions, today, zone) },
            active = active?.takeIf { it.bookId == bookId },
            otherActive = active?.takeIf { it.bookId != bookId },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingUiState())

    fun toggleFavorite() {
        val current = book.value ?: return
        viewModelScope.launch { repository.updateBook(current.copy(isFavorite = !current.isFavorite)) }
    }

    /** «Начать чтение»: запускает таймер. Возвращает ошибку, если уже читаешь другую книгу. */
    fun startReading(): String? {
        val current = book.value ?: return null
        activeStore.active.value?.let { if (it.bookId != bookId) return "Сначала закончи чтение «${it.bookTitle}»" }
        activeStore.start(ActiveSession(bookId, current.title, now(), current.currentPage))
        return null
    }

    /** «Закончить»: сохраняет сессию и новую страницу. */
    fun finishReading(pageInput: String): FinishResult {
        val current = book.value ?: return FinishResult.Error("Книга не найдена")
        val active = activeStore.active.value?.takeIf { it.bookId == bookId }
            ?: return FinishResult.Error("Чтение не запущено")
        val error = BookValidator.validateSessionEndPage(pageInput, active.fromPage, current.pages)
        if (error != null) return FinishResult.Error(error)

        val durationSec = (now() - active.startedAt) / 1000
        activeStore.clear()
        if (durationSec < MIN_SESSION_SEC) return FinishResult.TooShort

        val toPage = pageInput.trim().toInt()
        viewModelScope.launch {
            repository.addSession(
                ReadingSession(
                    bookId = bookId,
                    startedAt = active.startedAt,
                    durationSec = durationSec,
                    fromPage = active.fromPage,
                    toPage = toPage,
                )
            )
            repository.updateBook(current.copy(currentPage = toPage))
        }
        return FinishResult.Saved
    }

    /** Остановить таймер без сохранения. */
    fun cancelReading() {
        if (activeStore.active.value?.bookId == bookId) activeStore.clear()
    }

    /** Сохраняет страницу, на которой остановился. Возвращает текст ошибки или null, если всё сохранено. */
    fun saveCurrentPage(input: String): String? {
        val current = book.value ?: return null
        BookValidator.validateCurrentPage(input, current.pages)?.let { return it }
        viewModelScope.launch { repository.updateBook(current.copy(currentPage = input.trim().toInt())) }
        return null
    }

    fun delete(onDeleted: () -> Unit) {
        val current = book.value ?: return
        cancelReading()
        viewModelScope.launch {
            repository.deleteBook(current)
            onDeleted()
        }
    }

    companion object {
        /** Сессии короче минуты не сохраняются — они испортили бы расчёт скорости. */
        const val MIN_SESSION_SEC = 60L
    }
}
