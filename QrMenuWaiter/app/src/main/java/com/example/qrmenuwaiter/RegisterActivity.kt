package com.example.qrmenuwaiter

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.qrmenuwaiter.admin.AdminActivity
import com.example.qrmenuwaiter.auth.AuthViewModel
import com.example.qrmenuwaiter.auth.Validators
import com.example.qrmenuwaiter.data.normalizeBaseUrl
import com.example.qrmenuwaiter.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

// Inscription d'un gérant : crée son café et son compte, puis l'ouvre directement sur son espace de gestion.
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val app get() = application as QrMenuApp
    private val vm: AuthViewModel by viewModels { app.viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.hero.applyStatusBarPadding()
        binding.scroll.applyNavigationBarPadding()

        binding.etServer.setText(app.container.sessionStore.baseUrl)
        binding.btnServerToggle.setOnClickListener {
            val show = binding.tilServer.visibility != View.VISIBLE
            binding.tilServer.visibility = if (show) View.VISIBLE else View.GONE
        }
        binding.btnBackToLogin.setOnClickListener { finish() }
        binding.btnRegister.setOnClickListener { submit() }
        binding.etConfirm.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.authenticatedUser.collect { user ->
                        if (user != null) {
                            val target = if (user.isAdmin) AdminActivity::class.java else MainActivity::class.java
                            startActivity(Intent(this@RegisterActivity, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            finish()
                        }
                    }
                }
                launch {
                    vm.state.collect { state ->
                        binding.btnRegister.isEnabled = !state.loading
                        binding.btnRegister.setText(if (state.loading) R.string.btn_registering else R.string.btn_register)
                        binding.tvRegisterError.text = state.error
                        binding.tvRegisterError.visibility = if (state.error != null) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun submit() {
        val cafe = binding.etCafe.text?.toString().orEmpty().trim()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirm = binding.etConfirm.text?.toString().orEmpty()

        vm.clearError()
        val cafeError = if (cafe.length < 2) R.string.err_cafe_required else null
        val emailError = Validators.email(email)
        val passwordError = Validators.password(password)
        val confirmError = if (confirm != password) R.string.err_passwords_mismatch else null
        binding.tilCafe.error = cafeError?.let { getString(it) }
        binding.tilEmail.error = emailError?.let { getString(it) }
        binding.tilPassword.error = passwordError?.let { getString(it) }
        binding.tilConfirm.error = confirmError?.let { getString(it) }
        if (cafeError != null || emailError != null || passwordError != null || confirmError != null) return

        val url = normalizeBaseUrl(binding.etServer.text?.toString().orEmpty())
        if (url == null) {
            binding.tilServer.visibility = View.VISIBLE
            binding.tilServer.error = getString(R.string.err_server_invalid)
            return
        }
        vm.register(cafe, email, password, url)
    }
}
