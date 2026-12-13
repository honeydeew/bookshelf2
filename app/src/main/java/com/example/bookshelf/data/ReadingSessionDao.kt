package com.example.bookshelf.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingSessionDao {
    @Query("SELECT * FROM reading_sessions ORDER BY startedAt DESC")
    fun getAll(): Flow<List<ReadingSession>>

    @Query("SELECT * FROM reading_sessions ORDER BY startedAt DESC")
    suspend fun getAllOnce(): List<ReadingSession>

    @Query("SELECT * FROM reading_sessions WHERE bookId = :bookId ORDER BY startedAt DESC")
    fun getForBook(bookId: Long): Flow<List<ReadingSession>>

    @Insert
    suspend fun insert(session: ReadingSession): Long
}
