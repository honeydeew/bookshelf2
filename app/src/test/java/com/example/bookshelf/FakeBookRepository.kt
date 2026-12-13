package com.example.bookshelf

import com.example.bookshelf.data.Book
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.ReadingSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Репозиторий в памяти вместо Room — для юнит-тестов ViewModel. */
class FakeBookRepository(initial: List<Book> = emptyList()) : BookRepository {
    val books = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override fun getBooks(): Flow<List<Book>> = books
    override fun getFavorites(): Flow<List<Book>> = books.map { list -> list.filter { it.isFavorite } }
    override fun getBook(id: Long): Flow<Book?> = books.map { list -> list.find { it.id == id } }

    override suspend fun addBook(book: Book): Long {
        val id = nextId++
        books.update { it + book.copy(id = id) }
        return id
    }

    override suspend fun updateBook(book: Book) =
        books.update { list -> list.map { if (it.id == book.id) book else it } }

    override suspend fun deleteBook(book: Book) {
        books.update { list -> list.filterNot { it.id == book.id } }
        sessions.update { list -> list.filterNot { it.bookId == book.id } }
    }

    // --- сессии чтения ---
    val sessions = MutableStateFlow<List<ReadingSession>>(emptyList())
    private var nextSessionId = 1L

    override fun getSessions(): Flow<List<ReadingSession>> = sessions.map { it.sortedByDescending { s -> s.startedAt } }
    override fun getSessionsForBook(bookId: Long): Flow<List<ReadingSession>> =
        getSessions().map { list -> list.filter { it.bookId == bookId } }
    override suspend fun getSessionsOnce() = sessions.value
    override suspend fun addSession(session: ReadingSession): Long {
        val id = nextSessionId++
        sessions.update { it + session.copy(id = id) }
        return id
    }
}

fun testBook(id: Long, title: String = "Книга $id", isFavorite: Boolean = false) = Book(
    id = id,
    title = title,
    author = "Автор",
    year = 2000,
    genre = "Роман",
    pages = 100,
    description = "Описание",
    isFavorite = isFavorite,
)
