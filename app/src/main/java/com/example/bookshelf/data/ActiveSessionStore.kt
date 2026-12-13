package com.example.bookshelf.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Идущее сейчас чтение (таймер запущен, но сессия ещё не сохранена). */
data class ActiveSession(
    val bookId: Long,
    val bookTitle: String,
    val startedAt: Long,
    val fromPage: Int,
)

/** Хранит запущенный таймер. Одновременно можно читать только одну книгу. */
interface ActiveSessionStore {
    val active: StateFlow<ActiveSession?>
    fun start(session: ActiveSession)
    fun clear()
}

/** Для тестов: хранит в памяти. */
class InMemoryActiveSessionStore : ActiveSessionStore {
    private val state = MutableStateFlow<ActiveSession?>(null)
    override val active: StateFlow<ActiveSession?> = state.asStateFlow()
    override fun start(session: ActiveSession) { state.value = session }
    override fun clear() { state.value = null }
}

/** В приложении: сохраняет в SharedPreferences, чтобы таймер пережил закрытие приложения. */
class PrefsActiveSessionStore(context: Context) : ActiveSessionStore {
    private val prefs = context.getSharedPreferences("active_reading", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    override val active: StateFlow<ActiveSession?> = state.asStateFlow()

    private fun read(): ActiveSession? {
        val id = prefs.getLong(KEY_BOOK, -1)
        if (id < 0) return null
        return ActiveSession(
            bookId = id,
            bookTitle = prefs.getString(KEY_TITLE, "").orEmpty(),
            startedAt = prefs.getLong(KEY_STARTED, 0),
            fromPage = prefs.getInt(KEY_FROM, 0),
        )
    }

    override fun start(session: ActiveSession) {
        prefs.edit()
            .putLong(KEY_BOOK, session.bookId)
            .putString(KEY_TITLE, session.bookTitle)
            .putLong(KEY_STARTED, session.startedAt)
            .putInt(KEY_FROM, session.fromPage)
            .apply()
        state.value = session
    }

    override fun clear() {
        prefs.edit().clear().apply()
        state.value = null
    }

    private companion object {
        const val KEY_BOOK = "bookId"
        const val KEY_TITLE = "title"
        const val KEY_STARTED = "startedAt"
        const val KEY_FROM = "fromPage"
    }
}
