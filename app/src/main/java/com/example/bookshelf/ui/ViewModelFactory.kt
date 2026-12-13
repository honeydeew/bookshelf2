package com.example.bookshelf.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bookshelf.BookShelfApp
import com.example.bookshelf.data.AuthRepository
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.ui.auth.LoginViewModel
import com.example.bookshelf.ui.auth.RegisterViewModel
import com.example.bookshelf.ui.details.BookDetailsViewModel
import com.example.bookshelf.ui.favorites.FavoritesViewModel
import com.example.bookshelf.ui.form.BookFormViewModel
import com.example.bookshelf.ui.list.BookListViewModel
import com.example.bookshelf.ui.stats.StatsViewModel

/** Ключ, под которым id книги передаётся в Intent между экранами. */
const val EXTRA_BOOK_ID = "id"

/** Создаёт все ViewModel и передаёт им репозиторий. */
object ViewModelFactory {
    val Factory = viewModelFactory {
        initializer { LoginViewModel(authRepository()) }
        initializer { RegisterViewModel(authRepository()) }
        initializer { BookListViewModel(repository()) }
        initializer { FavoritesViewModel(repository()) }
        initializer { StatsViewModel(repository()) }
        initializer {
            BookDetailsViewModel(
                createSavedStateHandle().get<Long>(EXTRA_BOOK_ID) ?: 0L,
                repository(),
                (this[APPLICATION_KEY] as BookShelfApp).activeSessionStore,
            )
        }
        initializer {
            val id = createSavedStateHandle().get<Long>(EXTRA_BOOK_ID)?.takeIf { it > 0 }
            BookFormViewModel(id, repository())
        }
    }
}

private fun CreationExtras.repository(): BookRepository =
    (this[APPLICATION_KEY] as BookShelfApp).repository

private fun CreationExtras.authRepository(): AuthRepository =
    (this[APPLICATION_KEY] as BookShelfApp).authRepository
