package com.example.qrmenuwaiter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import com.example.qrmenuwaiter.data.Order
import com.example.qrmenuwaiter.data.OrderRepository
import com.example.qrmenuwaiter.data.Status
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Filtres de la liste (les puces dans l'en-tête).
enum class OrderFilter(val matches: (Status) -> Boolean) {
    ALL({ true }),
    NEW({ it == Status.NEW }),
    IN_PROGRESS({ it == Status.ACCEPTED || it == Status.PREPARING || it == Status.READY }),
    CLOSED({ it == Status.DONE || it == Status.CANCELLED })
}

// Tout ce que l'écran a besoin de savoir pour se dessiner.
data class OrdersUiState(
    val all: List<Order> = emptyList(),
    val filter: OrderFilter = OrderFilter.ALL,
    val loading: Boolean = false,    // vrai pendant un "tirer pour actualiser"
    val loaded: Boolean = false,     // vrai après le premier chargement (réussi ou non)
    val error: String? = null,
    val lastSync: String? = null
) {
    val visible: List<Order> get() = all.filter { filter.matches(it.status) }
    val activeCount: Int get() = all.count { it.status.isActive }
    fun count(f: OrderFilter): Int = all.count { f.matches(it.status) }
}

// Événements ponctuels (message, nouvelle commande, session expirée).
sealed interface OrdersEvent {
    data class NewOrders(val tables: List<String>) : OrdersEvent
    data class Message(val text: String) : OrdersEvent
    data object SessionExpired : OrdersEvent
}

class OrdersViewModel(private val repo: OrderRepository) : ViewModel() {

    private val loadMutex = Mutex()              // un seul chargement à la fois
    private var knownIds: Set<Int>? = null       // pour repérer les nouvelles commandes
    private val pending = mutableSetOf<Int>()    // commandes dont le statut est en cours de changement

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<OrdersEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<OrdersEvent> = _events.asSharedFlow()

    // "Tirer pour actualiser".
    fun refresh() {
        viewModelScope.launch { load(manual = true) }
    }

    // Appelée toutes les quelques secondes par l'écran tant qu'il est visible.
    suspend fun poll() = load(manual = false)

    fun setFilter(filter: OrderFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun changeStatus(order: Order, target: Status) {
        if (!pending.add(order.id)) return   // double appui : on ignore
        viewModelScope.launch {
            var sessionExpired = false
            when (val result = repo.updateStatus(order.id, target)) {
                is ApiResult.Success ->
                    _events.tryEmit(OrdersEvent.Message("Commande n°${order.id} · ${target.label.lowercase()}"))
                is ApiResult.Failure -> if (result.sessionExpired) {
                    sessionExpired = true
                    _events.tryEmit(OrdersEvent.SessionExpired)
                } else {
                    // 409 : la commande a déjà changé de statut (ex. le gérant l'a annulée) ; l'API explique pourquoi.
                    _events.tryEmit(OrdersEvent.Message(result.message))
                }
            }
            pending.remove(order.id)
            if (!sessionExpired) load(manual = false)   // on recharge pour voir l'état réel
        }
    }

    private suspend fun load(manual: Boolean) {
        loadMutex.withLock {
            if (manual) _state.update { it.copy(loading = true) }
            when (val result = repo.fetchOrders()) {
                is ApiResult.Success -> {
                    val list = result.data
                    // Nouvelles commandes depuis le dernier chargement (pas au tout premier).
                    val known = knownIds
                    if (known != null) {
                        val fresh = list.filter { it.id !in known && it.status == Status.NEW }
                        if (fresh.isNotEmpty()) _events.tryEmit(OrdersEvent.NewOrders(fresh.map { it.table }))
                    }
                    knownIds = list.map { it.id }.toSet()

                    _state.update {
                        it.copy(all = list, loading = false, loaded = true, error = null, lastSync = now())
                    }
                }
                is ApiResult.Failure -> if (result.sessionExpired) {
                    _state.update { it.copy(loading = false) }
                    _events.tryEmit(OrdersEvent.SessionExpired)
                } else {
                    _state.update { it.copy(loading = false, loaded = true, error = result.message) }
                }
            }
        }
    }

    private fun now(): String = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
}
