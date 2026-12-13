package com.example.bookshelf.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Фоновая задача WorkManager: раз в день проверяет, не под угрозой ли серия. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (ReminderSettings(applicationContext).enabled) ReminderNotifier.checkAndNotify(applicationContext)
        return Result.success()
    }
}
