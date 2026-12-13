package com.example.bookshelf.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Аккаунт пользователя. Пароль хранится не открытым текстом, а в виде хеша с солью. */
@Entity(tableName = "users", indices = [Index(value = ["login"], unique = true)])
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val login: String,
    val passwordHash: String,
    val salt: String,
)
