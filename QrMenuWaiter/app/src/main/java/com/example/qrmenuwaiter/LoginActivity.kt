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
import com.example.qrmenuwaiter.auth.AuthUser
import com.example.qrmenuwaiter.auth.AuthViewModel
import com.example.qrmenuwaiter.auth.Validators
import com.example.qrmenuwaiter.data.normalizeBaseUrl
import com.example.qrmenuwaiter.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

// Écran d'accueil : le serveur ou le gérant se connecte avec son email et son mot de passe.
// L'écran n'appelle jamais l'API : il envoie la saisie à AuthViewModel et observe `authenticatedUser`.
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val app get() = application as QrMenuApp
    private val vm: AuthViewModel by viewModels { app.viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Déjà connecté : on va directement à l'écran qui correspond à son rôle.
        val existing = vm.authenticatedUser.value
        if (existing != null) {
            routeTo(existing)
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.hero.applyStatusBarPadding()
        binding.scroll.applyNavigationBarPadding()

        binding.etServer.setText(app.container.sessionStore.baseUrl)
        binding.btnServerToggle.setOnClickListener {
            val show = binding.tilServer.visibility != View.VISIBLE
            binding.tilServer.visibility = if (show) View.VISIBLE else View.GONE
        }
        binding.btnLogin.setOnClickListener { submit() }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit()
                true
            } else {
                false
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.authenticatedUser.collect { user -> if (user != null) routeTo(user) } }
                launch {
                    vm.state.collect { state ->
                        binding.btnLogin.isEnabled = !state.loading
                        binding.btnLogin.setText(if (state.loading) R.string.btn_logging_in else R.string.btn_login)
                        binding.tvLoginError.text = state.error
                        binding.tvLoginError.visibility = if (state.error != null) View.VISIBLE else View.GONE
                    }
                }
            }
        }
    }

    private fun submit() {
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilServer.error = null
        vm.clearError()

        val emailError = Validators.email(email)
        if (emailError != null) {
            binding.tilEmail.error = getString(emailError)
            return
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.err_password_required)
            return
        }
        val url = normalizeBaseUrl(binding.etServer.text?.toString().orEmpty())
        if (url == null) {
            binding.tilServer.visibility = View.VISIBLE
            binding.tilServer.error = getString(R.string.err_server_invalid)
            return
        }
        vm.login(email, password, url)
    }

    // Le gérant arrive dans son espace de gestion ; le serveur, sur ses commandes.
    private fun routeTo(user: AuthUser) {
        val target = if (user.isAdmin) AdminActivity::class.java else MainActivity::class.java
        startActivity(Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
