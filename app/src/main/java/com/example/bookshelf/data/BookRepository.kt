package com.example.bookshelf.data

import kotlinx.coroutines.flow.Flow

/** ViewModel работает только с этим интерфейсом — в тестах его заменяет фейк. */
interface BookRepository {
    fun getBooks(): Flow<List<Book>>
    fun getFavorites(): Flow<List<Book>>
    fun getBook(id: Long): Flow<Book?>
    suspend fun addBook(book: Book): Long
    suspend fun updateBook(book: Book)
    suspend fun deleteBook(book: Book)

    // Сессии чтения
    fun getSessions(): Flow<List<ReadingSession>>
    fun getSessionsForBook(bookId: Long): Flow<List<ReadingSession>>
    suspend fun getSessionsOnce(): List<ReadingSession>
    suspend fun addSession(session: ReadingSession): Long
}

class RoomBookRepository(
    private val dao: BookDao,
    private val sessionDao: ReadingSessionDao,
) : BookRepository {
    override fun getBooks() = dao.getAll()
    override fun getFavorites() = dao.getFavorites()
    override fun getBook(id: Long) = dao.getById(id)
    override suspend fun addBook(book: Book) = dao.insert(book)
    override suspend fun updateBook(book: Book) = dao.update(book)
    override suspend fun deleteBook(book: Book) = dao.delete(book)

    override fun getSessions() = sessionDao.getAll()
    override fun getSessionsForBook(bookId: Long) = sessionDao.getForBook(bookId)
    override suspend fun getSessionsOnce() = sessionDao.getAllOnce()
    override suspend fun addSession(session: ReadingSession) = sessionDao.insert(session)

    /** При первом запуске заполняет пустую базу стартовым набором из 50 книг. */
    suspend fun seedIfEmpty() {
        if (dao.count() == 0) dao.insertAll(SeedBooks.list)
    }
}
