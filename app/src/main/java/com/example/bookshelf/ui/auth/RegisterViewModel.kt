package com.example.bookshelf.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookshelf.data.AuthRepository
import com.example.bookshelf.data.AuthValidator
import com.example.bookshelf.data.RegisterErrors
import com.example.bookshelf.data.RegisterResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val login: String = "",
    val password: String = "",
    val confirm: String = "",
    val errors: RegisterErrors = RegisterErrors(),
    val isRegistered: Boolean = false,
)

class RegisterViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onLoginChange(value: String) =
        _uiState.update { it.copy(login = value, errors = it.errors.copy(login = null)) }

    fun onPasswordChange(value: String) =
        _uiState.update { it.copy(password = value, errors = it.errors.copy(password = null)) }

    fun onConfirmChange(value: String) =
        _uiState.update { it.copy(confirm = value, errors = it.errors.copy(confirm = null)) }

    fun submit() {
        val s = _uiState.value
        val errors = AuthValidator.validateRegister(s.login, s.password, s.confirm)
        if (errors.hasErrors) {
            _uiState.update { it.copy(errors = errors) }
            return
        }
        viewModelScope.launch {
            when (repository.register(s.login, s.password)) {
                RegisterResult.SUCCESS -> _uiState.update { it.copy(isRegistered = true) }
                RegisterResult.LOGIN_TAKEN ->
                    _uiState.update { it.copy(errors = it.errors.copy(login = "Такой логин уже занят")) }
            }
        }
    }
}
