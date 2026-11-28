package com.example.qrmenuwaiter.admin

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.qrmenuwaiter.LoginActivity
import com.example.qrmenuwaiter.MainActivity
import com.example.qrmenuwaiter.QrMenuApp
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.applyStatusBarPadding
import com.example.qrmenuwaiter.databinding.ActivityAdminBinding
import com.example.qrmenuwaiter.setupEdgeToEdge
import kotlinx.coroutines.launch

// Espace du gérant : 4 sections (catégories, produits, serveurs, tables) dans une barre de navigation en bas.
// Les commandes restent sur leur écran habituel (bouton « Commandes » en haut).
class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding
    private val app get() = application as QrMenuApp
    private val home: AdminHomeViewModel by viewModels { app.viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Cet espace est réservé au gérant connecté.
        val auth = app.container.authRepository
        if (!auth.isLoggedIn) {
            goToLogin()
            return
        }
        if (!auth.isAdmin) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.applyStatusBarPadding()

        binding.btnOrders.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            finish()
        }
        binding.btnLogout.setOnClickListener { logout() }

        if (savedInstanceState == null) show(CategoriesFragment())
        binding.bottomNav.setOnItemSelectedListener { item ->
            show(
                when (item.itemId) {
                    R.id.nav_products -> ProductsFragment()
                    R.id.nav_staff -> StaffFragment()
                    R.id.nav_tables -> TablesFragment()
                    R.id.nav_assign -> AssignFragment()
                    else -> CategoriesFragment()
                }
            )
            true
        }

        // Le nom du café s'affiche dans l'en-tête dès que l'API l'a donné.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                home.cafe.collect { cafe -> if (cafe != null && cafe.name.isNotBlank()) binding.tvCafe.text = cafe.name }
            }
        }
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.content, fragment)
        }
    }

    // Appelée par un écran quand l'API refuse le jeton (expiré).
    fun onSessionExpired() {
        app.container.logout()
        Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
        goToLogin()
    }

    private fun logout() {
        app.container.logout()
        goToLogin()
    }

    private fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }
}
