package com.example.bookshelf

import com.example.bookshelf.data.BookValidator
import com.example.bookshelf.data.SeedBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BookValidatorTest {

    @Test
    fun `правильные данные проходят проверку`() {
        val errors = BookValidator.validate("Дюна", "Фрэнк Герберт", "1965", "704", currentYear = 2026)
        assertFalse(errors.hasErrors)
    }

    @Test
    fun `пустые название и автор — ошибка`() {
        val errors = BookValidator.validate(" ", "", "2000", "100", currentYear = 2026)
        assertEquals("Введите название", errors.title)
        assertEquals("Введите автора", errors.author)
        assertTrue(errors.hasErrors)
    }

    @Test
    fun `год должен быть числом и не из будущего`() {
        assertNotNull(BookValidator.validate("A", "B", "", "100", 2026).year)
        assertNotNull(BookValidator.validate("A", "B", "abc", "100", 2026).year)
        assertNotNull(BookValidator.validate("A", "B", "2030", "100", 2026).year)
        assertNull(BookValidator.validate("A", "B", "2026", "100", 2026).year)
    }

    @Test
    fun `количество страниц от 1 до 10000`() {
        assertNotNull(BookValidator.validate("A", "B", "2000", "0", 2026).pages)
        assertNotNull(BookValidator.validate("A", "B", "2000", "10001", 2026).pages)
        assertNull(BookValidator.validate("A", "B", "2000", "1", 2026).pages)
    }

    @Test
    fun `страница закладки от 0 до числа страниц`() {
        assertNull(BookValidator.validateCurrentPage("0", 300))
        assertNull(BookValidator.validateCurrentPage("150", 300))
        assertNull(BookValidator.validateCurrentPage("300", 300))
        assertNotNull(BookValidator.validateCurrentPage("301", 300))
        assertNotNull(BookValidator.validateCurrentPage("", 300))
        assertNotNull(BookValidator.validateCurrentPage("abc", 300))
    }

    @Test
    fun `прогресс чтения в процентах`() {
        val book = testBook(1).copy(pages = 200)
        assertEquals(0, book.progressPercent)
        assertEquals(50, book.copy(currentPage = 100).progressPercent)
        assertEquals(100, book.copy(currentPage = 200).progressPercent)
    }

    @Test
    fun `поиск по названию без учёта регистра`() {
        val books = listOf(testBook(1, "Мастер и Маргарита"), testBook(2, "Собачье сердце"), testBook(3, "Идиот"))
        assertEquals(listOf(1L), BookValidator.filterByTitle(books, "мастер").map { it.id })
        assertEquals(listOf(2L), BookValidator.filterByTitle(books, "СЕРДЦЕ").map { it.id })
    }

    @Test
    fun `пустой запрос возвращает все книги`() {
        val books = listOf(testBook(1), testBook(2))
        assertEquals(2, BookValidator.filterByTitle(books, "   ").size)
    }

    @Test
    fun `стартовый набор содержит 50 корректных книг`() {
        assertEquals(50, SeedBooks.list.size)
        SeedBooks.list.forEach { book ->
            val errors = BookValidator.validate(book.title, book.author, book.year.toString(), book.pages.toString(), 2026)
            assertFalse("Ошибка в книге ${book.title}", errors.hasErrors)
            assertTrue(book.description.isNotBlank())
        }
    }
}
