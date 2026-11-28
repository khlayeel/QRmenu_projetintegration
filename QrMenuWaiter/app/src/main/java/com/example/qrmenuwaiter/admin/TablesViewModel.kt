package com.example.qrmenuwaiter.admin

import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import com.example.qrmenuwaiter.data.StaffRepository
import com.example.qrmenuwaiter.data.TableItem
import com.example.qrmenuwaiter.data.TableRepository
import com.example.qrmenuwaiter.data.Waiter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TablesUiState(
    val items: List<TableItem> = emptyList(),
    val waiters: List<Waiter> = emptyList(),    // pour choisir le serveur d'une table
    val total: Int = 0,
    val withoutWaiter: Int = 0,
    val onlyWithoutWaiter: Boolean = false
)

class TablesViewModel(
    private val tables: TableRepository,
    private val staff: StaffRepository
) : AdminViewModel() {

    private val query = MutableStateFlow("")
    private val onlyWithoutWaiter = MutableStateFlow(false)

    val state: StateFlow<TablesUiState> = combine(tables.items, staff.items, query, onlyWithoutWaiter) { all, waiters, q, unassigned ->
        val shown = all.filter {
            (q.isBlank() || it.number.contains(q.trim(), ignoreCase = true)) && (!unassigned || it.waiterId == null)
        }
        TablesUiState(shown, waiters, all.size, all.count { it.waiterId == null }, unassigned)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TablesUiState())

    init { refresh() }

    override suspend fun load(): ApiResult<Unit> {
        staff.refresh()          // la liste des serveurs sert au formulaire ; une erreur ici n'empêche pas d'afficher les tables
        return tables.refresh()
    }

    fun setQuery(text: String) { query.value = text }
    fun setOnlyWithoutWaiter(value: Boolean) { onlyWithoutWaiter.value = value }

    fun create(number: String, waiterId: Int?) = submit("Table ajoutée") { tables.create(number, waiterId) }

    fun update(table: TableItem, number: String, waiterId: Int?) =
        submit("Table modifiée") { tables.update(table.id, number, waiterId) }

    // Glisser-déposer : la table `tableId` est confiée au serveur `waiterId` (null = retirée de son serveur).
    fun assign(tableId: Int, waiterId: Int?) {
        val table = tables.items.value.firstOrNull { it.id == tableId } ?: return
        if (table.waiterId == waiterId) return                    // déposée là où elle est déjà
        val waiter = staff.items.value.firstOrNull { it.id == waiterId }
        val message = if (waiter != null) "Table ${table.number} → ${waiter.displayName}" else "Table ${table.number} retirée de son serveur"
        submit(message) { tables.update(table.id, table.number, waiterId) }
    }

    fun delete(table: TableItem) = submit("Table supprimée") { tables.delete(table.id) }
}
