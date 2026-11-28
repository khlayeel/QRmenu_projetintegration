package com.example.qrmenuwaiter.admin

import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.StaffRepository
import com.example.qrmenuwaiter.data.Waiter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class StaffUiState(
    val items: List<Waiter> = emptyList(),
    val total: Int = 0,
    val active: Int = 0,
    val onlyInactive: Boolean = false
)

class StaffViewModel(private val repo: StaffRepository) : AdminViewModel() {

    private val query = MutableStateFlow("")
    private val onlyInactive = MutableStateFlow(false)

    val state: StateFlow<StaffUiState> = combine(repo.items, query, onlyInactive) { all, q, inactive ->
        val shown = all.filter {
            (q.isBlank() || it.email.contains(q.trim(), ignoreCase = true)) && (!inactive || !it.isActive)
        }
        StaffUiState(shown, all.size, all.count { it.isActive }, inactive)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StaffUiState())

    init { refresh() }

    override suspend fun load() = repo.refresh()

    fun setQuery(text: String) { query.value = text }
    fun setOnlyInactive(value: Boolean) { onlyInactive.value = value }

    fun create(email: String, password: String) = submit("Serveur ajouté") { repo.create(email, password) }

    fun update(waiter: Waiter, email: String, password: String, isActive: Boolean) =
        submit("Serveur modifié") { repo.update(waiter.id, email, password, isActive) }

    fun delete(waiter: Waiter) = submit("Serveur supprimé") { repo.delete(waiter.id) }
}
