package com.example.bookshelf.ui.form

import android.os.Bundle
import android.widget.EditText
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.databinding.ActivityFormBinding
import com.example.bookshelf.ui.ViewModelFactory
import kotlinx.coroutines.launch

/** Добавление новой книги или редактирование существующей (если передан id). */
class BookFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFormBinding
    private val viewModel: BookFormViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        // Ввод пользователя передаём во ViewModel.
        with(binding) {
            titleInput.doAfterTextChanged { viewModel.onTitleChange(it.toString()) }
            authorInput.doAfterTextChanged { viewModel.onAuthorChange(it.toString()) }
            genreInput.doAfterTextChanged { viewModel.onGenreChange(it.toString()) }
            yearInput.doAfterTextChanged { viewModel.onYearChange(it.toString()) }
            pagesInput.doAfterTextChanged { viewModel.onPagesChange(it.toString()) }
            descriptionInput.doAfterTextChanged { viewModel.onDescriptionChange(it.toString()) }
            urlInput.doAfterTextChanged { viewModel.onUrlChange(it.toString()) }
            saveButton.setOnClickListener { viewModel.save() }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { s ->
                    with(binding) {
                        toolbar.setTitle(if (s.isEditMode) R.string.editing else R.string.new_book)
                        saveButton.setText(if (s.isEditMode) R.string.button_save else R.string.button_add)

                        // Заполняем поля, когда данные книги загрузились (режим редактирования).
                        titleInput.setIfDifferent(s.title)
                        authorInput.setIfDifferent(s.author)
                        genreInput.setIfDifferent(s.genre)
                        yearInput.setIfDifferent(s.year)
                        pagesInput.setIfDifferent(s.pages)
                        descriptionInput.setIfDifferent(s.description)
                        urlInput.setIfDifferent(s.onlineUrl)
                        urlLayout.error = s.urlError

                        // Ошибки проверки показываются под полями.
                        titleLayout.error = s.errors.title
                        authorLayout.error = s.errors.author
                        yearLayout.error = s.errors.year
                        pagesLayout.error = s.errors.pages
                    }
                    if (s.isSaved) finish()
                }
            }
        }
    }

    private fun EditText.setIfDifferent(value: String) {
        if (text.toString() != value) {
            setText(value)
            setSelection(value.length)
        }
    }
}
