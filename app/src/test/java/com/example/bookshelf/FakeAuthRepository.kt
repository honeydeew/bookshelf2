package com.example.bookshelf

import com.example.bookshelf.data.AuthRepository
import com.example.bookshelf.data.RegisterResult

/** Хранит аккаунты в памяти вместо базы. */
class FakeAuthRepository(vararg initial: Pair<String, String>) : AuthRepository {
    val users = mutableMapOf(*initial)

    override suspend fun login(login: String, password: String) = users[login.trim()] == password

    override suspend fun register(login: String, password: String): RegisterResult {
        if (users.containsKey(login.trim())) return RegisterResult.LOGIN_TAKEN
        users[login.trim()] = password
        return RegisterResult.SUCCESS
    }
}
