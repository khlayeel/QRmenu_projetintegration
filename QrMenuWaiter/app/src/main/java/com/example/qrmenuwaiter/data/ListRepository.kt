package com.example.qrmenuwaiter.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Repository = source unique de vérité : la liste ci-dessous est la copie locale de ce que dit l'API.
// Les écrans l'observent (StateFlow) ; après chaque ajout / modification / suppression réussi,
// la liste est rechargée depuis l'API pour rester synchronisée.
abstract class ListRepository<T>(store: SessionStore) : BaseRepository(store) {

    private val _items = MutableStateFlow<List<T>>(emptyList())
    val items: StateFlow<List<T>> = _items.asStateFlow()

    protected abstract suspend fun fetch(): ApiResult<List<T>>

    // GET : recharge la liste depuis l'API.
    suspend fun refresh(): ApiResult<Unit> = when (val r = fetch()) {
        is ApiResult.Success -> {
            _items.value = r.data
            ApiResult.Success(Unit)
        }
        is ApiResult.Failure -> r
    }

    // POST / PUT / DELETE : si l'API accepte, on resynchronise la liste.
    protected suspend fun mutate(call: suspend () -> ApiResult<Unit>): ApiResult<Unit> {
        val result = call()
        if (result is ApiResult.Success) refresh()
        return result
    }

    // À la déconnexion : on oublie les données du café.
    fun clear() {
        _items.value = emptyList()
    }
}
