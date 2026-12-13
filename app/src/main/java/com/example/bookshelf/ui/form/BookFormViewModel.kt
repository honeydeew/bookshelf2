package com.example.bookshelf.ui.form

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.Book
import com.example.bookshelf.data.BookFormErrors
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.BookValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BookFormUiState(
    val title: String = "",
    val author: String = "",
    val year: String = "",
    val genre: String = "",
    val pages: String = "",
    val description: String = "",
    val onlineUrl: String = "",
    /** Ошибка в поле ссылки. */
    val urlError: String? = null,
    val errors: BookFormErrors = BookFormErrors(),
    val isEditMode: Boolean = false,
    val isSaved: Boolean = false,
)

/** Один экран для двух режимов: bookId == null — добавление, иначе — редактирование. */
class BookFormViewModel(
    private val bookId: Long?,
    private val repository: BookRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookFormUiState(isEditMode = bookId != null))
    val uiState: StateFlow<BookFormUiState> = _uiState.asStateFlow()

    private var original: Book? = null

    init {
        if (bookId != null) {
            viewModelScope.launch {
                val book = repository.getBook(bookId).first() ?: return@launch
                original = book
                _uiState.update {
                    it.copy(
                        title = book.title,
                        author = book.author,
                        year = book.year.toString(),
                        genre = book.genre,
                        pages = book.pages.toString(),
                        description = book.description,
                        onlineUrl = book.onlineUrl,
                    )
                }
            }
        }
    }

    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v, errors = it.errors.copy(title = null)) }
    fun onAuthorChange(v: String) = _uiState.update { it.copy(author = v, errors = it.errors.copy(author = null)) }
    fun onYearChange(v: String) = _uiState.update { it.copy(year = v.filter(Char::isDigit), errors = it.errors.copy(year = null)) }
    fun onPagesChange(v: String) = _uiState.update { it.copy(pages = v.filter(Char::isDigit), errors = it.errors.copy(pages = null)) }
    fun onGenreChange(v: String) = _uiState.update { it.copy(genre = v) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v) }
    fun onUrlChange(v: String) = _uiState.update { it.copy(onlineUrl = v, urlError = null) }

    fun save() {
        val s = _uiState.value
        val errors = BookValidator.validate(s.title, s.author, s.year, s.pages)
        val urlError = BookValidator.validateUrl(s.onlineUrl)
        if (errors.hasErrors || urlError != null) {
            _uiState.update { it.copy(errors = errors, urlError = urlError) }
            return
        }
        val book = Book(
            id = original?.id ?: 0,
            title = s.title.trim(),
            author = s.author.trim(),
            year = s.year.trim().toInt(),
            genre = s.genre.trim().ifEmpty { "Без жанра" },
            pages = s.pages.trim().toInt(),
            description = s.description.trim(),
            onlineUrl = s.onlineUrl.trim(),
            isFavorite = original?.isFavorite ?: false,
            // Закладка сохраняется при редактировании, но не больше нового числа страниц.
            currentPage = (original?.currentPage ?: 0).coerceAtMost(s.pages.trim().toInt()),
        )
        viewModelScope.launch {
            if (original == null) repository.addBook(book) else repository.updateBook(book)
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
