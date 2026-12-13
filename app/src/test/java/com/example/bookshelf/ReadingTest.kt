package com.example.bookshelf

import com.example.bookshelf.data.BookValidator
import com.example.bookshelf.data.InMemoryActiveSessionStore
import com.example.bookshelf.data.ReadingSession
import com.example.bookshelf.data.ReadingStats
import com.example.bookshelf.data.ReminderDecision
import com.example.bookshelf.data.ReminderPolicy
import com.example.bookshelf.data.RuFormat
import com.example.bookshelf.reminder.ReminderScheduler
import com.example.bookshelf.ui.details.BookDetailsViewModel
import com.example.bookshelf.ui.details.FinishResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 12)

    /** Сессия в день «сегодня минус daysAgo», в 20:00. */
    private fun session(daysAgo: Long, minutes: Long, from: Int, to: Int, bookId: Long = 1) = ReadingSession(
        bookId = bookId,
        startedAt = today.minusDays(daysAgo).atTime(20, 0).toInstant(zone).toEpochMilli(),
        durationSec = minutes * 60,
        fromPage = from,
        toPage = to,
    )

    // --- скорость ---

    @Test
    fun `speed is pages per hour`() {
        // 30 стр. за 30 мин + 30 стр. за 90 мин = 60 стр. за 2 ч
        val s = listOf(session(0, 30, 0, 30), session(1, 90, 30, 60))
        assertEquals(30.0, ReadingStats.pagesPerHour(s)!!, 0.001)
        assertNull(ReadingStats.pagesPerHour(emptyList()))
    }

    @Test
    fun `speed by genre is sorted fastest first`() {
        val books = listOf(testBook(1).copy(genre = "Роман"), testBook(2).copy(genre = "Фантастика"))
        val s = listOf(session(0, 60, 0, 20, bookId = 1), session(0, 60, 0, 50, bookId = 2))
        val result = ReadingStats.speedByGenre(s, books)
        assertEquals(listOf("Фантастика", "Роман"), result.map { it.genre })
        assertEquals(50.0, result[0].pagesPerHour, 0.001)
    }

    // --- прогноз ---

    @Test
    fun `time left uses book speed`() {
        val book = testBook(1).copy(pages = 100, currentPage = 40) // осталось 60 стр.
        val s = listOf(session(0, 60, 0, 40)) // 40 стр/ч
        assertEquals(5400L, ReadingStats.secondsLeft(book, s, s)) // 1,5 ч
    }

    @Test
    fun `days left from pace of last 7 days`() {
        val book = testBook(1).copy(pages = 100, currentPage = 30) // осталось 70
        val s = listOf(session(0, 30, 0, 14), session(3, 30, 14, 30), session(10, 30, 0, 50)) // 30 стр. за неделю
        // 30 / 7 ≈ 4,29 стр. в день → 70 / 4,29 = 16,3 → 17 дней
        assertEquals(17, ReadingStats.daysLeft(book, s, today, zone))
    }

    @Test
    fun `no forecast for finished book or without sessions`() {
        val finished = testBook(1).copy(pages = 100, currentPage = 100)
        assertNull(ReadingStats.secondsLeft(finished, listOf(session(0, 10, 0, 5)), emptyList()))
        assertNull(ReadingStats.daysLeft(testBook(1), emptyList(), today, zone))
    }

    // --- серия ---

    @Test
    fun `streak counts consecutive days including today`() {
        val s = listOf(session(0, 10, 0, 5), session(1, 10, 5, 10), session(2, 10, 10, 15), session(4, 10, 15, 20))
        assertEquals(3, ReadingStats.streak(s, today, zone)) // день 3 пропущен
    }

    @Test
    fun `streak survives until end of today, resets after missed day`() {
        val untilYesterday = listOf(session(1, 10, 0, 5), session(2, 10, 5, 10))
        assertEquals(2, ReadingStats.streak(untilYesterday, today, zone))
        assertTrue(ReadingStats.streakAtRisk(untilYesterday, today, zone))

        val missedYesterday = listOf(session(2, 10, 0, 5), session(3, 10, 5, 10))
        assertEquals(0, ReadingStats.streak(missedYesterday, today, zone))
    }

    // --- напоминания ---

    @Test
    fun `reminder only when streak is at risk`() {
        val atRisk = listOf(session(1, 10, 0, 5), session(2, 10, 5, 10))
        assertEquals(ReminderDecision.Notify(2), ReminderPolicy.decide(atRisk, today, zone))

        val readToday = atRisk + session(0, 10, 10, 15)
        assertTrue(ReminderPolicy.decide(readToday, today, zone) is ReminderDecision.Skip)

        assertTrue(ReminderPolicy.decide(emptyList(), today, zone) is ReminderDecision.Skip)
    }

    @Test
    fun `reminder scheduled for next 20-00`() {
        assertEquals(Duration.ofHours(2), ReminderScheduler.delayUntilNext(LocalDateTime.of(2026, 12, 12, 18, 0)))
        assertEquals(Duration.ofHours(23), ReminderScheduler.delayUntilNext(LocalDateTime.of(2026, 12, 12, 21, 0)))
    }

    // --- форматирование и проверки ---

    @Test
    fun `russian plurals and durations`() {
        assertEquals("1 день", RuFormat.days(1))
        assertEquals("4 дня", RuFormat.days(4))
        assertEquals("12 дней", RuFormat.days(12))
        assertEquals("21 день", RuFormat.days(21))
        assertEquals("3 ч 20 мин", RuFormat.duration(12_000))
        assertEquals("45 мин", RuFormat.duration(2_700))
        assertEquals("Читаешь 7 дней подряд 🔥", RuFormat.streak(7))
    }

    @Test
    fun `session end page and url validation`() {
        assertEquals("Страница от 40 до 100", BookValidator.validateSessionEndPage("30", 40, 100))
        assertNull(BookValidator.validateSessionEndPage("62", 40, 100))
        assertNull(BookValidator.validateUrl(""))
        assertNull(BookValidator.validateUrl("https://ilibrary.ru/text/1199"))
        assertNotNull(BookValidator.validateUrl("ilibrary"))
    }

    @Test
    fun `online link falls back to search`() {
        assertTrue(testBook(1, title = "1984").readOnlineUrl.startsWith("https://www.litres.ru/search/?q=1984"))
        assertEquals("https://site.ru/b", testBook(1).copy(onlineUrl = "https://site.ru/b").readOnlineUrl)
    }

    // --- таймер в карточке ---

    @Test
    fun `start and finish reading saves session and page`() = runTest {
        val repo = FakeBookRepository(listOf(testBook(1).copy(currentPage = 10)))
        var clock = 1_000_000L
        val vm = BookDetailsViewModel(1, repo, InMemoryActiveSessionStore(), now = { clock }, zone = zone)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.book.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.reading.collect {} }

        assertNull(vm.startReading())
        assertNotNull(vm.reading.value.active)

        clock += 25 * 60_000 // прошло 25 минут
        assertEquals(FinishResult.Saved, vm.finishReading("35"))

        val saved = repo.sessions.value.single()
        assertEquals(1500L, saved.durationSec)
        assertEquals(10, saved.fromPage)
        assertEquals(35, saved.toPage)
        assertEquals(35, repo.books.value.single().currentPage)
        assertNull(vm.reading.value.active)
    }

    @Test
    fun `too short session is not saved, cannot read two books at once`() = runTest {
        val repo = FakeBookRepository(listOf(testBook(1), testBook(2)))
        val store = InMemoryActiveSessionStore()
        var clock = 0L
        val vm1 = BookDetailsViewModel(1, repo, store, now = { clock }, zone = zone)
        val vm2 = BookDetailsViewModel(2, repo, store, now = { clock }, zone = zone)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm1.book.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm2.book.collect {} }

        vm1.startReading()
        assertEquals("Сначала закончи чтение «Книга 1»", vm2.startReading())

        clock += 30_000 // 30 секунд
        assertEquals(FinishResult.TooShort, vm1.finishReading("5"))
        assertTrue(repo.sessions.value.isEmpty())
        assertFalse(store.active.value != null)
    }
}
