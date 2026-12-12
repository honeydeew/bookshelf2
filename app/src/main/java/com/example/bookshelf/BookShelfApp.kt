package com.example.bookshelf

import android.app.Application
import com.example.bookshelf.data.AppDatabase
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.RoomBookRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BookShelfApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: BookRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val repo = RoomBookRepository(AppDatabase.getInstance(this).bookDao())
        repository = repo
        appScope.launch { repo.seedIfEmpty() }
    }
}
