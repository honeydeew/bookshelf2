package com.example.bookshelf.ui.favorites

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.databinding.ActivityFavoritesBinding
import com.example.bookshelf.ui.BookAdapter
import com.example.bookshelf.ui.EXTRA_BOOK_ID
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.details.BookDetailsActivity
import kotlinx.coroutines.launch

/** Экран избранных книг. */
class FavoritesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFavoritesBinding
    private val viewModel: FavoritesViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val adapter = BookAdapter { book ->
            startActivity(Intent(this, BookDetailsActivity::class.java).putExtra(EXTRA_BOOK_ID, book.id))
        }
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.books.collect { books ->
                    adapter.submitList(books)
                    binding.emptyText.visibility = if (books.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }
}
