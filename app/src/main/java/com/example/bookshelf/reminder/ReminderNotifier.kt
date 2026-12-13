package com.example.bookshelf.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.bookshelf.BookShelfApp
import com.example.bookshelf.R
import com.example.bookshelf.data.ReminderDecision
import com.example.bookshelf.data.ReminderPolicy
import com.example.bookshelf.data.RuFormat
import com.example.bookshelf.ui.auth.LoginActivity
import java.time.LocalDate

/** Что получилось при проверке напоминания. */
sealed interface ReminderCheck {
    data class Sent(val streak: Int) : ReminderCheck
    data class NotNeeded(val reason: String) : ReminderCheck
    data object NoPermission : ReminderCheck
}

object ReminderNotifier {
    private const val CHANNEL_ID = "streak"
    private const val NOTIFICATION_ID = 1

    /** Смотрит сессии в базе и, если серия под угрозой, показывает уведомление. */
    suspend fun checkAndNotify(context: Context): ReminderCheck {
        val repository = (context.applicationContext as BookShelfApp).repository
        return when (val decision = ReminderPolicy.decide(repository.getSessionsOnce(), LocalDate.now())) {
            is ReminderDecision.Skip -> ReminderCheck.NotNeeded(decision.reason)
            is ReminderDecision.Notify ->
                if (show(context, decision.streak)) ReminderCheck.Sent(decision.streak) else ReminderCheck.NoPermission
        }
    }

    private fun show(context: Context, streak: Int): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(context.getString(R.string.reminder_title, RuFormat.days(streak)))
            .setContentText(context.getString(R.string.reminder_text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }
}
