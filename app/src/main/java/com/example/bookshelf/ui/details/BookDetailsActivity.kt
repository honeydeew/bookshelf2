package com.example.bookshelf.ui.details

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.data.Book
import com.example.bookshelf.databinding.ActivityDetailsBinding
import com.example.bookshelf.databinding.DialogCurrentPageBinding
import com.example.bookshelf.ui.EXTRA_BOOK_ID
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.form.BookFormActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Карточка книги: описание, избранное, редактирование, удаление. */
class BookDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailsBinding
    private val viewModel: BookDetailsViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.setPageButton.setOnClickListener { viewModel.book.value?.let { askCurrentPage(it) } }
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_favorite -> viewModel.toggleFavorite()
                R.id.action_edit -> viewModel.book.value?.let { openEdit(it) }
                R.id.action_delete -> viewModel.book.value?.let { confirmDelete(it) }
            }
            true
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.book.collect { book -> if (book != null) show(book) }
            }
        }
    }

    private fun show(book: Book) {
        with(binding) {
            titleText.text = book.title
            authorText.text = book.author
            genreText.text = book.genre
            yearText.text = book.year.toString()
            pagesText.text = book.pages.toString()
            progressText.text = when {
                book.currentPage <= 0 -> getString(R.string.reading_not_started)
                book.currentPage >= book.pages -> getString(R.string.reading_finished)
                else -> getString(R.string.reading_progress, book.currentPage, book.pages, book.progressPercent)
            }
            progressBar.progress = book.progressPercent
            descriptionText.text = book.description.ifBlank { getString(R.string.no_description) }
            toolbar.menu.findItem(R.id.action_favorite)
                .setIcon(if (book.isFavorite) R.drawable.ic_favorite else R.drawable.ic_favorite_border)
        }
    }

    /** Диалог: на какой странице остановился. Ошибка ввода показывается под полем, диалог не закрывается. */
    private fun askCurrentPage(book: Book) {
        val dialogBinding = DialogCurrentPageBinding.inflate(layoutInflater)
        if (book.currentPage > 0) dialogBinding.pageInput.setText(book.currentPage.toString())
        dialogBinding.pageLayout.helperText = getString(R.string.reading_progress, book.currentPage, book.pages, book.progressPercent)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reading_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val error = viewModel.saveCurrentPage(dialogBinding.pageInput.text.toString())
            if (error == null) dialog.dismiss() else dialogBinding.pageLayout.error = error
        }
    }

    private fun openEdit(book: Book) {
        startActivity(Intent(this, BookFormActivity::class.java).putExtra(EXTRA_BOOK_ID, book.id))
    }

    private fun confirmDelete(book: Book) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, book.title))
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.delete(onDeleted = { finish() }) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
