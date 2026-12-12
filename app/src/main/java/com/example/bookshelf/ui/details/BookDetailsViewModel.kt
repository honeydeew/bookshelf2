package com.example.bookshelf.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.Book
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.BookValidator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BookDetailsViewModel(
    bookId: Long,
    private val repository: BookRepository,
) : ViewModel() {

    val book: StateFlow<Book?> = repository.getBook(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleFavorite() {
        val current = book.value ?: return
        viewModelScope.launch { repository.updateBook(current.copy(isFavorite = !current.isFavorite)) }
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
        viewModelScope.launch {
            repository.deleteBook(current)
            onDeleted()
        }
    }
}
