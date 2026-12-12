package com.example.bookshelf.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.Book
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.BookValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BookListUiState(
    val query: String = "",
    val books: List<Book> = emptyList(),
    val totalCount: Int = 0,
)

class BookListViewModel(repository: BookRepository) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<BookListUiState> =
        combine(repository.getBooks(), query) { books, q ->
            BookListUiState(query = q, books = BookValidator.filterByTitle(books, q), totalCount = books.size)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookListUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }
}
