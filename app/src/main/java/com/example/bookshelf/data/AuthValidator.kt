package com.example.bookshelf.data

/** Ошибки формы входа: null — поле заполнено правильно. */
data class LoginErrors(val login: String? = null, val password: String? = null) {
    val hasErrors: Boolean get() = login != null || password != null
}

/** Ошибки формы регистрации. */
data class RegisterErrors(
    val login: String? = null,
    val password: String? = null,
    val confirm: String? = null,
) {
    val hasErrors: Boolean get() = listOf(login, password, confirm).any { it != null }
}

/** Проверка логина и пароля. */
object AuthValidator {
    const val LOGIN_MIN = 3
    const val LOGIN_MAX = 20
    const val PASSWORD_MIN = 3
    const val PASSWORD_MAX = 30
    private val LOGIN_CHARS = Regex("^[A-Za-z0-9_]+$")

    fun loginError(login: String): String? {
        val l = login.trim()
        return when {
            l.isEmpty() -> "Введите логин"
            l.length < LOGIN_MIN -> "Логин не короче $LOGIN_MIN символов"
            l.length > LOGIN_MAX -> "Логин не длиннее $LOGIN_MAX символов"
            !LOGIN_CHARS.matches(l) -> "Только латинские буквы, цифры и _"
            else -> null
        }
    }

    fun passwordError(password: String): String? = when {
        password.isEmpty() -> "Введите пароль"
        password.contains(' ') -> "Пароль не должен содержать пробелы"
        password.length < PASSWORD_MIN -> "Пароль не короче $PASSWORD_MIN символов"
        password.length > PASSWORD_MAX -> "Пароль не длиннее $PASSWORD_MAX символов"
        else -> null
    }

    fun validateLogin(login: String, password: String) = LoginErrors(
        login = if (login.isBlank()) "Введите логин" else null,
        password = if (password.isEmpty()) "Введите пароль" else null,
    )

    fun validateRegister(login: String, password: String, confirm: String) = RegisterErrors(
        login = loginError(login),
        password = passwordError(password),
        confirm = when {
            confirm.isEmpty() -> "Повторите пароль"
            confirm != password -> "Пароли не совпадают"
            else -> null
        },
    )
}
