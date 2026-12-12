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
}

class RoomBookRepository(private val dao: BookDao) : BookRepository {
    override fun getBooks() = dao.getAll()
    override fun getFavorites() = dao.getFavorites()
    override fun getBook(id: Long) = dao.getById(id)
    override suspend fun addBook(book: Book) = dao.insert(book)
    override suspend fun updateBook(book: Book) = dao.update(book)
    override suspend fun deleteBook(book: Book) = dao.delete(book)

    /** При первом запуске заполняет пустую базу стартовым набором из 50 книг. */
    suspend fun seedIfEmpty() {
        if (dao.count() == 0) dao.insertAll(SeedBooks.list)
    }
}
