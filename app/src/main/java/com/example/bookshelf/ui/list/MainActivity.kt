package com.example.bookshelf.ui.list

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.databinding.ActivityMainBinding
import com.example.bookshelf.ui.BookAdapter
import com.example.bookshelf.ui.EXTRA_BOOK_ID
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.details.BookDetailsActivity
import com.example.bookshelf.ui.favorites.FavoritesActivity
import com.example.bookshelf.ui.form.BookFormActivity
import kotlinx.coroutines.launch

/** Главный экран: список книг и поиск по названию. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: BookListViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val adapter = BookAdapter { book ->
            startActivity(Intent(this, BookDetailsActivity::class.java).putExtra(EXTRA_BOOK_ID, book.id))
        }
        binding.recyclerView.adapter = adapter

        binding.searchInput.doAfterTextChanged { viewModel.onQueryChange(it?.toString().orEmpty()) }

        binding.addButton.setOnClickListener {
            startActivity(Intent(this, BookFormActivity::class.java))
        }

        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_favorites) {
                startActivity(Intent(this, FavoritesActivity::class.java))
                true
            } else {
                false
            }
        }

        // Подписка на состояние экрана из ViewModel.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    adapter.submitList(state.books)
                    binding.countText.text = getString(R.string.found_count, state.books.size, state.totalCount)
                    binding.emptyText.visibility = if (state.books.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }
}
