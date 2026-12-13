package com.example.bookshelf.data

import kotlin.math.roundToInt

/** Форматирование чисел и времени по-русски: «1 день», «3 дня», «5 дней». */
object RuFormat {

    fun plural(n: Int, one: String, few: String, many: String): String {
        val mod100 = n % 100
        val mod10 = n % 10
        return when {
            mod100 in 11..14 -> many
            mod10 == 1 -> one
            mod10 in 2..4 -> few
            else -> many
        }
    }

    fun days(n: Int) = "$n ${plural(n, "день", "дня", "дней")}"

    /** 12000 сек → «3 ч 20 мин», 900 → «15 мин», 20 → «меньше минуты». */
    fun duration(seconds: Long): String {
        val totalMin = (seconds / 60).toInt()
        val h = totalMin / 60
        val m = totalMin % 60
        return when {
            totalMin == 0 -> "меньше минуты"
            h == 0 -> "$m мин"
            m == 0 -> "$h ч"
            else -> "$h ч $m мин"
        }
    }

    fun speed(pagesPerHour: Double) = "${pagesPerHour.roundToInt()} стр/ч"

    /** «Читаешь 7 дней подряд 🔥». */
    fun streak(n: Int) = "Читаешь ${days(n)} подряд 🔥"
}
