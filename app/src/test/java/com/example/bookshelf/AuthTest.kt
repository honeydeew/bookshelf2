package com.example.bookshelf

import com.example.bookshelf.data.AuthValidator
import com.example.bookshelf.data.PasswordHasher
import com.example.bookshelf.ui.auth.LoginViewModel
import com.example.bookshelf.ui.auth.RegisterViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    // --- проверка полей ---

    @Test
    fun `default account 123 passes registration rules`() {
        assertFalse(AuthValidator.validateRegister("123", "123", "123").hasErrors)
    }

    @Test
    fun `login rules - empty, short, long, wrong chars`() {
        assertEquals("Введите логин", AuthValidator.loginError("  "))
        assertEquals("Логин не короче 3 символов", AuthValidator.loginError("ab"))
        assertEquals("Логин не длиннее 20 символов", AuthValidator.loginError("a".repeat(21)))
        assertEquals("Только латинские буквы, цифры и _", AuthValidator.loginError("иван"))
        assertNull(AuthValidator.loginError("user_1"))
    }

    @Test
    fun `password rules - empty, short, spaces`() {
        assertEquals("Введите пароль", AuthValidator.passwordError(""))
        assertEquals("Пароль не короче 3 символов", AuthValidator.passwordError("12"))
        assertEquals("Пароль не должен содержать пробелы", AuthValidator.passwordError("12 34"))
        assertNull(AuthValidator.passwordError("secret"))
    }

    @Test
    fun `passwords must match`() {
        val e = AuthValidator.validateRegister("user", "12345", "12346")
        assertEquals("Пароли не совпадают", e.confirm)
    }

    @Test
    fun `hash is salted and verifiable`() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("123", salt)
        assertNotEquals("123", hash)
        assertTrue(PasswordHasher.verify("123", salt, hash))
        assertFalse(PasswordHasher.verify("124", salt, hash))
        assertNotEquals(hash, PasswordHasher.hash("123", PasswordHasher.newSalt()))
    }

    // --- экран входа ---

    @Test
    fun `login with correct data succeeds`() {
        val vm = LoginViewModel(FakeAuthRepository("123" to "123"))
        vm.onLoginChange("123"); vm.onPasswordChange("123"); vm.submit()
        assertTrue(vm.uiState.value.isLoggedIn)
    }

    @Test
    fun `login with wrong password shows message`() {
        val vm = LoginViewModel(FakeAuthRepository("123" to "123"))
        vm.onLoginChange("123"); vm.onPasswordChange("000"); vm.submit()
        assertFalse(vm.uiState.value.isLoggedIn)
        assertEquals("Неверный логин или пароль", vm.uiState.value.message)
    }

    @Test
    fun `login with empty fields shows field errors`() {
        val vm = LoginViewModel(FakeAuthRepository())
        vm.submit()
        assertEquals("Введите логин", vm.uiState.value.errors.login)
        assertEquals("Введите пароль", vm.uiState.value.errors.password)
    }

    // --- экран регистрации ---

    @Test
    fun `register creates account`() {
        val repo = FakeAuthRepository()
        val vm = RegisterViewModel(repo)
        vm.onLoginChange("matvey"); vm.onPasswordChange("qwerty"); vm.onConfirmChange("qwerty"); vm.submit()
        assertTrue(vm.uiState.value.isRegistered)
        assertEquals("qwerty", repo.users["matvey"])
    }

    @Test
    fun `register with taken login shows error`() {
        val vm = RegisterViewModel(FakeAuthRepository("123" to "123"))
        vm.onLoginChange("123"); vm.onPasswordChange("456"); vm.onConfirmChange("456"); vm.submit()
        assertFalse(vm.uiState.value.isRegistered)
        assertEquals("Такой логин уже занят", vm.uiState.value.errors.login)
    }
}
