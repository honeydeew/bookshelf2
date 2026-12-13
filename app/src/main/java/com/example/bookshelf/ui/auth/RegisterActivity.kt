package com.example.bookshelf.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.R
import com.example.bookshelf.databinding.ActivityRegisterBinding
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.list.MainActivity
import kotlinx.coroutines.launch

/** Регистрация: логин, пароль и повтор пароля. После успеха сразу открывается список книг. */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: RegisterViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        with(binding) {
            toolbar.setNavigationOnClickListener { finish() }
            loginInput.doAfterTextChanged { viewModel.onLoginChange(it.toString()) }
            passwordInput.doAfterTextChanged { viewModel.onPasswordChange(it.toString()) }
            confirmInput.doAfterTextChanged { viewModel.onConfirmChange(it.toString()) }
            registerButton.setOnClickListener { viewModel.submit() }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { s ->
                    binding.loginLayout.error = s.errors.login
                    binding.passwordLayout.error = s.errors.password
                    binding.confirmLayout.error = s.errors.confirm
                    if (s.isRegistered) openBooks()
                }
            }
        }
    }

    private fun openBooks() {
        Toast.makeText(this, R.string.register_success, Toast.LENGTH_SHORT).show()
        // Очищаем стек экранов, чтобы «Назад» не возвращал на вход/регистрацию.
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
