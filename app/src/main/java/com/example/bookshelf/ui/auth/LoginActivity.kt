package com.example.bookshelf.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.bookshelf.databinding.ActivityLoginBinding
import com.example.bookshelf.ui.ViewModelFactory
import com.example.bookshelf.ui.list.MainActivity
import kotlinx.coroutines.launch

/** Экран входа (первый экран приложения). */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels { ViewModelFactory.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        with(binding) {
            loginInput.doAfterTextChanged { viewModel.onLoginChange(it.toString()) }
            passwordInput.doAfterTextChanged { viewModel.onPasswordChange(it.toString()) }
            loginButton.setOnClickListener { viewModel.submit() }
            registerButton.setOnClickListener {
                startActivity(Intent(this@LoginActivity, RegisterActivity::class.java))
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { s ->
                    binding.loginLayout.error = s.errors.login
                    binding.passwordLayout.error = s.errors.password
                    binding.messageText.text = s.message
                    binding.messageText.visibility = if (s.message != null) View.VISIBLE else View.GONE
                    if (s.isLoggedIn) openBooks()
                }
            }
        }
    }

    private fun openBooks() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
