package com.example.bookshelf.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** Книга — таблица books в локальной базе данных Room. */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val year: Int,
    val genre: String,
    val pages: Int,
    val description: String,
    val isFavorite: Boolean = false,
    /** Страница, на которой остановился читатель (0, если ещё не начинал). */
    @ColumnInfo(defaultValue = "0") val currentPage: Int = 0,
) {
    /** Прогресс чтения в процентах (0..100). */
    val progressPercent: Int
        get() = if (pages <= 0) 0 else (currentPage.coerceIn(0, pages) * 100 / pages)
}
