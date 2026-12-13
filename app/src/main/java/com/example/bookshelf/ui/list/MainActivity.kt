package com.example.bookshelf.ui.list

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import com.example.bookshelf.ui.auth.LoginActivity
import com.example.bookshelf.ui.stats.StatsActivity
import com.example.bookshelf.ui.details.BookDetailsActivity
import com.example.bookshelf.ui.favorites.FavoritesActivity
import com.example.bookshelf.ui.form.BookFormActivity
import kotlinx.coroutines.launch

/** Главный экран: список книг и поиск по названию. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: BookListViewModel by viewModels { ViewModelFactory.Factory }

    /** Запрос разрешения на уведомления (нужно для напоминаний на Android 13+). */
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        askNotificationPermission()

        val adapter = BookAdapter { book ->
            startActivity(Intent(this, BookDetailsActivity::class.java).putExtra(EXTRA_BOOK_ID, book.id))
        }
        binding.recyclerView.adapter = adapter

        binding.searchInput.doAfterTextChanged { viewModel.onQueryChange(it?.toString().orEmpty()) }

        binding.addButton.setOnClickListener {
            startActivity(Intent(this, BookFormActivity::class.java))
        }

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java))
                    true
                }
                R.id.action_favorites -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    true
                }
                R.id.action_logout -> {
                    // Выход из аккаунта: возвращаемся на экран входа.
                    startActivity(
                        Intent(this, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    true
                }
                else -> false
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

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
