package com.example.bookshelf

import android.app.Application
import com.example.bookshelf.data.ActiveSessionStore
import com.example.bookshelf.data.AppDatabase
import com.example.bookshelf.data.AuthRepository
import com.example.bookshelf.data.BookRepository
import com.example.bookshelf.data.PrefsActiveSessionStore
import com.example.bookshelf.data.RoomAuthRepository
import com.example.bookshelf.data.RoomBookRepository
import com.example.bookshelf.reminder.ReminderScheduler
import com.example.bookshelf.reminder.ReminderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BookShelfApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: BookRepository
        private set

    lateinit var authRepository: AuthRepository
        private set

    /** Запущенный таймер чтения. */
    lateinit var activeSessionStore: ActiveSessionStore
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val repo = RoomBookRepository(db.bookDao(), db.readingSessionDao())
        val auth = RoomAuthRepository(db.userDao())
        repository = repo
        authRepository = auth
        activeSessionStore = PrefsActiveSessionStore(this)
        if (ReminderSettings(this).enabled) ReminderScheduler.schedule(this)
        appScope.launch {
            repo.seedIfEmpty()
            auth.seedDefaultUser()
        }
    }
}
