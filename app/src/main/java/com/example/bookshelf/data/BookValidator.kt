package com.example.bookshelf.data

import java.time.Year

/** Ошибки формы: null — поле заполнено правильно. */
data class BookFormErrors(
    val title: String? = null,
    val author: String? = null,
    val year: String? = null,
    val pages: String? = null,
) {
    val hasErrors: Boolean get() = listOf(title, author, year, pages).any { it != null }
}

object BookValidator {
    fun validate(
        title: String,
        author: String,
        year: String,
        pages: String,
        currentYear: Int = Year.now().value,
    ): BookFormErrors {
        val y = year.trim().toIntOrNull()
        val p = pages.trim().toIntOrNull()
        return BookFormErrors(
            title = if (title.isBlank()) "Введите название" else null,
            author = if (author.isBlank()) "Введите автора" else null,
            year = when {
                y == null -> "Введите год числом"
                y !in 1..currentYear -> "Год от 1 до $currentYear"
                else -> null
            },
            pages = when {
                p == null -> "Введите количество страниц"
                p !in 1..10_000 -> "От 1 до 10000"
                else -> null
            },
        )
    }

    /** Проверка страницы, на которой остановился: число от 0 до количества страниц в книге. */
    fun validateCurrentPage(input: String, totalPages: Int): String? {
        val page = input.trim().toIntOrNull() ?: return "Введите номер страницы"
        return if (page !in 0..totalPages) "Страница от 0 до $totalPages" else null
    }

    /** Поиск по названию без учёта регистра. */
    fun filterByTitle(books: List<Book>, query: String): List<Book> {
        val q = query.trim()
        return if (q.isEmpty()) books else books.filter { it.title.contains(q, ignoreCase = true) }
    }
}
