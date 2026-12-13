package com.example.bookshelf.ui.details

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.data.Book
import com.example.bookshelf.data.RuFormat
import com.example.bookshelf.databinding.ActivityDetailsBinding
import com.example.bookshelf.databinding.DialogCurrentPageBinding
import com.example.bookshelf.ui.EXTRA_BOOK_ID
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.form.BookFormActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Карточка книги: описание, чтение с таймером, прогноз, избранное, редактирование, удаление. */
class BookDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailsBinding
    private val viewModel: BookDetailsViewModel by viewModels { ViewModelFactory.Factory }
    private val dateFormat = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.setPageButton.setOnClickListener { viewModel.book.value?.let { askCurrentPage(it) } }
        binding.readButton.setOnClickListener { onReadButton() }
        binding.onlineButton.setOnClickListener { viewModel.book.value?.let { openOnline(it) } }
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
                launch { viewModel.book.collect { book -> if (book != null) show(book) } }
                launch { viewModel.reading.collect { showReading(it) } }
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

    private fun showReading(state: ReadingUiState) {
        with(binding) {
            // Скорость и прогноз
            val lines = buildList {
                state.pagesPerHour?.let { add("Скорость: ${RuFormat.speed(it)}") }
                state.secondsLeft?.let { add("Осталось примерно ${RuFormat.duration(it)}") }
                state.daysLeft?.let { add("Дочитаешь через ${RuFormat.days(it)} при текущем темпе") }
            }
            forecastText.text = lines.joinToString("\n").ifEmpty { getString(R.string.forecast_empty) }

            // Таймер
            val active = state.active
            if (active != null) {
                timerRow.visibility = View.VISIBLE
                chronometer.base = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - active.startedAt)
                chronometer.start()
                readButton.setText(R.string.reading_finish)
                readButton.setIconResource(R.drawable.ic_stop)
            } else {
                timerRow.visibility = View.GONE
                chronometer.stop()
                readButton.setText(R.string.reading_start)
                readButton.setIconResource(R.drawable.ic_play)
            }
            readButton.isEnabled = state.otherActive == null
            otherActiveText.visibility = if (state.otherActive != null) View.VISIBLE else View.GONE
            state.otherActive?.let { otherActiveText.text = getString(R.string.reading_other_active, it.bookTitle) }

            // Последние сессии
            sessionsText.text = if (state.sessions.isEmpty()) {
                getString(R.string.sessions_empty)
            } else {
                state.sessions.take(5).joinToString("\n") {
                    "${dateFormat.format(Date(it.startedAt))} · ${RuFormat.duration(it.durationSec)} · стр. ${it.fromPage} → ${it.toPage}"
                }
            }
        }
    }

    private fun onReadButton() {
        if (viewModel.reading.value.active == null) {
            viewModel.startReading()?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
        } else {
            askFinishPage()
        }
    }

    /** «Закончить»: спрашивает страницу. Ошибка показывается под полем, диалог не закрывается. */
    private fun askFinishPage() {
        val book = viewModel.book.value ?: return
        val active = viewModel.reading.value.active ?: return
        val dialogBinding = DialogCurrentPageBinding.inflate(layoutInflater)
        dialogBinding.pageInput.setText(active.fromPage.toString())
        dialogBinding.pageInput.selectAll()
        dialogBinding.pageLayout.helperText = getString(R.string.finish_helper, active.fromPage, book.pages)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.finish_title)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save, null)
            .setNeutralButton(R.string.finish_discard) { _, _ -> viewModel.cancelReading() }
            .setNegativeButton(R.string.cancel, null)
            .show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            when (val result = viewModel.finishReading(dialogBinding.pageInput.text.toString())) {
                is FinishResult.Error -> dialogBinding.pageLayout.error = result.message
                FinishResult.TooShort -> {
                    Toast.makeText(this, R.string.session_too_short, Toast.LENGTH_LONG).show()
                    dialog.dismiss()
                }
                FinishResult.Saved -> {
                    Toast.makeText(this, R.string.session_saved, Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }
    }

    /** Ручная правка закладки. */
    private fun askCurrentPage(book: Book) {
        val dialogBinding = DialogCurrentPageBinding.inflate(layoutInflater)
        if (book.currentPage > 0) dialogBinding.pageInput.setText(book.currentPage.toString())
        dialogBinding.pageLayout.helperText = getString(R.string.reading_progress, book.currentPage, book.pages, book.progressPercent)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.reading_set_page)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save, null)
            .setNegativeButton(R.string.cancel, null)
            .show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val error = viewModel.saveCurrentPage(dialogBinding.pageInput.text.toString())
            if (error == null) dialog.dismiss() else dialogBinding.pageLayout.error = error
        }
    }

    private fun openOnline(book: Book) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(book.readOnlineUrl)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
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
