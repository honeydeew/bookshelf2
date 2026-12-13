package com.example.bookshelf.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.AuthRepository
import com.example.bookshelf.data.AuthValidator
import com.example.bookshelf.data.LoginErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val login: String = "",
    val password: String = "",
    val errors: LoginErrors = LoginErrors(),
    /** Общая ошибка под формой (неверный логин или пароль). */
    val message: String? = null,
    val isLoggedIn: Boolean = false,
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onLoginChange(value: String) =
        _uiState.update { it.copy(login = value, errors = it.errors.copy(login = null), message = null) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, errors = it.errors.copy(password = null), message = null) }

    fun submit() {
        val s = _uiState.value
        val errors = AuthValidator.validateLogin(s.login, s.password)
        if (errors.hasErrors) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            if (repository.login(s.login, s.password)) {
                _uiState.update { it.copy(isLoggedIn = true) }
            } else {
                _uiState.update { it.copy(message = "Неверный логин или пароль") }
            }
        }
    }
}
