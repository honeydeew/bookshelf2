package com.example.bookshelf.ui.stats

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.data.RuFormat
import com.example.bookshelf.databinding.ActivityStatsBinding
import com.example.bookshelf.reminder.ReminderCheck
import com.example.bookshelf.reminder.ReminderNotifier
import com.example.bookshelf.reminder.ReminderScheduler
import com.example.bookshelf.reminder.ReminderSettings
import com.example.bookshelf.ui.ViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Экран статистики чтения и настройки напоминаний. */
class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private val viewModel: StatsViewModel by viewModels { ViewModelFactory.Factory }
    private val dateFormat = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        val settings = ReminderSettings(this)
        binding.reminderSwitch.isChecked = settings.enabled
        binding.reminderSwitch.setOnCheckedChangeListener { _, checked ->
            settings.enabled = checked
            if (checked) ReminderScheduler.schedule(this) else ReminderScheduler.cancel(this)
        }

        binding.checkNowButton.setOnClickListener {
            lifecycleScope.launch {
                val message = when (val result = ReminderNotifier.checkAndNotify(this@StatsActivity)) {
                    is ReminderCheck.Sent -> getString(R.string.reminder_sent)
                    ReminderCheck.NoPermission -> getString(R.string.reminder_no_permission)
                    is ReminderCheck.NotNeeded -> getString(R.string.reminder_not_needed, result.reason)
                }
                Toast.makeText(this@StatsActivity, message, Toast.LENGTH_LONG).show()
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { s -> show(s) }
            }
        }
    }

    private fun show(s: StatsUiState) {
        with(binding) {
            streakText.text = if (s.streak > 0) RuFormat.streak(s.streak) else getString(R.string.stats_streak_none)
            todayText.text = getString(
                when {
                    s.readToday -> R.string.stats_today_done
                    s.streakAtRisk -> R.string.stats_today_risk
                    else -> R.string.stats_today_none
                }
            )
            totalText.text = listOf(
                "Время чтения: ${RuFormat.duration(s.totalSeconds)}",
                "Прочитано страниц: ${s.totalPages}",
                "Сессий: ${s.sessionCount}",
                "Средняя скорость: " + (s.overallSpeed?.let { RuFormat.speed(it) } ?: "—"),
            ).joinToString("\n")
            genreText.text = if (s.byGenre.isEmpty()) {
                getString(R.string.stats_speed_empty)
            } else {
                s.byGenre.joinToString("\n") { "${it.genre} — ${RuFormat.speed(it.pagesPerHour)}" }
            }
            recentText.text = if (s.recent.isEmpty()) {
                getString(R.string.sessions_empty)
            } else {
                s.recent.joinToString("\n") {
                    "${it.bookTitle} · ${dateFormat.format(Date(it.startedAt))} · ${RuFormat.duration(it.durationSec)} · ${it.pages} стр."
                }
            }
        }
    }
}
