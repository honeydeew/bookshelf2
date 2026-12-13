package com.example.bookshelf.data

/** Результат регистрации. */
enum class RegisterResult { SUCCESS, LOGIN_TAKEN }

/** Работа с аккаунтами: вход и регистрация. */
interface AuthRepository {
    /** true — логин и пароль верные. */
    suspend fun login(login: String, password: String): Boolean
    suspend fun register(login: String, password: String): RegisterResult
}

class RoomAuthRepository(private val dao: UserDao) : AuthRepository {

    override suspend fun login(login: String, password: String): Boolean {
        val user = dao.findByLogin(login.trim()) ?: return false
        return PasswordHasher.verify(password, user.salt, user.passwordHash)
    }

    override suspend fun register(login: String, password: String): RegisterResult {
        val salt = PasswordHasher.newSalt()
        val id = dao.insert(User(login = login.trim(), passwordHash = PasswordHasher.hash(password, salt), salt = salt))
        return if (id == -1L) RegisterResult.LOGIN_TAKEN else RegisterResult.SUCCESS
    }

    /** Тестовый аккаунт 123 / 123 — создаётся при первом запуске. */
    suspend fun seedDefaultUser() {
        if (dao.findByLogin(DEFAULT_LOGIN) == null) register(DEFAULT_LOGIN, DEFAULT_PASSWORD)
    }

    companion object {
        const val DEFAULT_LOGIN = "123"
        const val DEFAULT_PASSWORD = "123"
    }
}
