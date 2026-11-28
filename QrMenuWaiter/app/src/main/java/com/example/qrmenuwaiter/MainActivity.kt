package com.example.qrmenuwaiter

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qrmenuwaiter.admin.AdminActivity
import com.example.qrmenuwaiter.data.Order
import com.example.qrmenuwaiter.data.SessionStore
import com.example.qrmenuwaiter.data.Status
import com.example.qrmenuwaiter.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: OrderAdapter
    private lateinit var store: SessionStore
    private val app get() = application as QrMenuApp
    private val vm: OrdersViewModel by viewModels { app.viewModelFactory }

    override fun onCreate(savedInstanceState: Bundle?) {
        setupEdgeToEdge()
        super.onCreate(savedInstanceState)
        store = app.container.sessionStore

        // Pas connecté (ou déconnecté) : retour à l'écran de connexion.
        if (!store.isLoggedIn) {
            goToLogin()
            return
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.header.applyStatusBarPadding()
        binding.rvOrders.applyNavigationBarPadding()

        binding.tvGreeting.text = getString(R.string.greeting_format, store.name ?: store.roleLabel)
        binding.tvRole.text = store.roleLabel

        adapter = OrderAdapter(
            onAdvance = { order -> order.status.next()?.let { vm.changeStatus(order, it) } },
            onRefuse = { order -> confirmRefuse(order) }
        )
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = adapter

        binding.swipe.setColorSchemeResources(R.color.pine)
        binding.swipe.setOnRefreshListener { vm.refresh() }
        binding.tvError.setOnClickListener { vm.refresh() }

        binding.chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            val filter = when (checkedIds.firstOrNull()) {
                R.id.chipNew -> OrderFilter.NEW
                R.id.chipProgress -> OrderFilter.IN_PROGRESS
                R.id.chipClosed -> OrderFilter.CLOSED
                else -> OrderFilter.ALL
            }
            vm.setFilter(filter)
        }

        binding.btnLogout.setOnClickListener { logout() }

        // Le gérant peut revenir à son espace de gestion (carte, serveurs, tables).
        binding.btnAdmin.isVisible = app.container.authRepository.isAdmin
        binding.btnAdmin.setOnClickListener {
            startActivity(
                Intent(this, AdminActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
            finish()
        }

        // Tant que l'écran est visible : on affiche l'état, on écoute les événements
        // et on interroge l'API toutes les 5 secondes (arrêt automatique en arrière-plan).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.events.collect { handle(it) } }
                launch {
                    while (isActive) {
                        vm.poll()
                        delay(POLL_INTERVAL_MS)
                    }
                }
            }
        }
    }

    private fun render(state: OrdersUiState) {
        binding.tvSummary.text = getString(R.string.summary_format, state.activeCount, state.all.size)

        // Ligne "En direct" + pastille verte (ou rouge si le serveur est injoignable).
        val online = state.error == null
        binding.tvSync.text = when {
            !online -> getString(R.string.sync_offline)
            state.lastSync == null -> getString(R.string.sync_connecting)
            else -> getString(R.string.sync_live, state.lastSync)
        }
        binding.liveDot.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, if (online) R.color.status_ready_light else R.color.status_new)
        )

        // Puces de filtre avec leur compteur.
        binding.chipAll.text = getString(R.string.filter_all, state.count(OrderFilter.ALL))
        binding.chipNew.text = getString(R.string.filter_new, state.count(OrderFilter.NEW))
        binding.chipProgress.text = getString(R.string.filter_progress, state.count(OrderFilter.IN_PROGRESS))
        binding.chipClosed.text = getString(R.string.filter_closed, state.count(OrderFilter.CLOSED))

        binding.swipe.isRefreshing = state.loading

        binding.tvError.visibility = if (state.error != null) View.VISIBLE else View.GONE
        binding.tvError.text = state.error

        adapter.submitList(state.visible)

        val empty = state.loaded && state.visible.isEmpty() && state.error == null
        binding.tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        binding.tvEmpty.setText(
            if (state.filter == OrderFilter.ALL) R.string.empty_all else R.string.empty_filtered
        )
    }

    private fun handle(event: OrdersEvent) {
        when (event) {
            is OrdersEvent.NewOrders -> {
                val text = if (event.tables.size == 1) {
                    getString(R.string.new_order_one, event.tables.first())
                } else {
                    getString(R.string.new_orders_many, event.tables.size)
                }
                Snackbar.make(binding.root, text, Snackbar.LENGTH_LONG).show()
                NotificationHelper.showNewOrderNotification(this, event.tables)
            }
            is OrdersEvent.Message ->
                Snackbar.make(binding.root, event.text, Snackbar.LENGTH_SHORT).show()
            OrdersEvent.SessionExpired -> {
                app.container.logout()
                Toast.makeText(this, R.string.session_expired, Toast.LENGTH_LONG).show()
                goToLogin()
            }
        }
    }

    private fun confirmRefuse(order: Order) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.refuse_title)
            .setMessage(getString(R.string.refuse_message, order.id, order.table))
            .setPositiveButton(R.string.refuse_confirm) { _, _ -> vm.changeStatus(order, Status.CANCELLED) }
            .setNegativeButton(R.string.back, null)
            .show()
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

    private companion object {
        const val POLL_INTERVAL_MS = 5_000L
    }
}
