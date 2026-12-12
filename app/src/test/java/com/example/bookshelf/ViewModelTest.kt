package com.example.bookshelf

import com.example.bookshelf.ui.details.BookDetailsViewModel
import com.example.bookshelf.ui.favorites.FavoritesViewModel
import com.example.bookshelf.ui.form.BookFormViewModel
import com.example.bookshelf.ui.list.BookListViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val repo = FakeBookRepository(
        listOf(testBook(1, "Дюна"), testBook(2, "Идиот", isFavorite = true), testBook(3, "Бесы")),
    )

    // ---------- Список ----------

    @Test
    fun `список показывает все книги`() = runTest {
        val vm = BookListViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        assertEquals(3, vm.uiState.value.books.size)
        assertEquals(3, vm.uiState.value.totalCount)
    }

    @Test
    fun `поиск фильтрует список по названию`() = runTest {
        val vm = BookListViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        vm.onQueryChange("дю")
        assertEquals(listOf("Дюна"), vm.uiState.value.books.map { it.title })
        assertEquals(3, vm.uiState.value.totalCount)
    }

    // ---------- Избранное ----------

    @Test
    fun `в избранном только отмеченные книги`() = runTest {
        val vm = FavoritesViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.books.collect() }
        assertEquals(listOf(2L), vm.books.value.map { it.id })
    }

    // ---------- Карточка ----------

    @Test
    fun `карточка загружает книгу и переключает избранное`() = runTest {
        val vm = BookDetailsViewModel(1, repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.book.collect() }
        assertEquals("Дюна", vm.book.value?.title)
        vm.toggleFavorite()
        assertTrue(vm.book.value!!.isFavorite)
        vm.toggleFavorite()
        assertFalse(vm.book.value!!.isFavorite)
    }

    @Test
    fun `карточка сохраняет страницу, на которой остановился`() = runTest {
        val vm = BookDetailsViewModel(1, repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.book.collect() }
        assertEquals(null, vm.saveCurrentPage("42"))
        assertEquals(42, vm.book.value!!.currentPage)
        assertEquals(42, vm.book.value!!.progressPercent) // в тестовой книге 100 страниц
    }

    @Test
    fun `неверная страница не сохраняется`() = runTest {
        val vm = BookDetailsViewModel(1, repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.book.collect() }
        assertNotNull(vm.saveCurrentPage("500"))
        assertEquals(0, vm.book.value!!.currentPage)
    }

    @Test
    fun `удаление книги`() = runTest {
        val vm = BookDetailsViewModel(3, repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.book.collect() }
        var deleted = false
        vm.delete { deleted = true }
        assertTrue(deleted)
        assertEquals(listOf(1L, 2L), repo.books.value.map { it.id })
    }

    // ---------- Форма ----------

    @Test
    fun `пустая форма не сохраняется`() = runTest {
        val vm = BookFormViewModel(null, repo)
        vm.save()
        assertFalse(vm.uiState.value.isSaved)
        assertNotNull(vm.uiState.value.errors.title)
        assertEquals(3, repo.books.value.size)
    }

    @Test
    fun `добавление новой книги`() = runTest {
        val vm = BookFormViewModel(null, repo)
        vm.onTitleChange("  Солярис ")
        vm.onAuthorChange("Станислав Лем")
        vm.onYearChange("1961")
        vm.onPagesChange("288")
        vm.save()
        assertTrue(vm.uiState.value.isSaved)
        val added = repo.books.value.last()
        assertEquals("Солярис", added.title)
        assertEquals("Без жанра", added.genre)
    }

    @Test
    fun `в поля года и страниц вводятся только цифры`() = runTest {
        val vm = BookFormViewModel(null, repo)
        vm.onYearChange("19a6-1")
        assertEquals("1961", vm.uiState.value.year)
    }

    @Test
    fun `редактирование меняет книгу и сохраняет избранное`() = runTest {
        val vm = BookFormViewModel(2, repo)
        assertTrue(vm.uiState.value.isEditMode)
        assertEquals("Идиот", vm.uiState.value.title)
        vm.onTitleChange("Идиот (новое издание)")
        vm.save()
        val edited = repo.books.value.first { it.id == 2L }
        assertEquals("Идиот (новое издание)", edited.title)
        assertTrue(edited.isFavorite)
        assertEquals(3, repo.books.value.size)
    }
}
