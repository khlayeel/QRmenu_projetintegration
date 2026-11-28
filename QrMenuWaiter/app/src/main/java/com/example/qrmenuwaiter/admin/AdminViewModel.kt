package com.example.qrmenuwaiter.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Événements ponctuels envoyés à l'écran (affichés une seule fois).
sealed interface UiEvent {
    data class Done(val message: String) : UiEvent     // action réussie : on ferme le formulaire et on confirme
    data class Error(val message: String) : UiEvent    // action refusée : on explique et on garde le formulaire ouvert
    data object SessionExpired : UiEvent               // jeton refusé : retour à la connexion
}

// État du chargement d'une liste.
data class LoadStatus(val loading: Boolean = false, val loaded: Boolean = false, val error: String? = null)

// Socle des ViewModels d'administration : chargement de la liste, envoi d'actions, gestion des erreurs.
abstract class AdminViewModel : ViewModel() {

    private val _status = MutableStateFlow(LoadStatus())
    val status: StateFlow<LoadStatus> = _status.asStateFlow()

    private val _busy = MutableStateFlow(false)        // vrai pendant l'envoi d'un formulaire
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    // Chaque écran dit comment recharger ses données (GET).
    protected abstract suspend fun load(): ApiResult<Unit>

    fun refresh() {
        if (_status.value.loading) return
        viewModelScope.launch {
            _status.update { it.copy(loading = true) }
            when (val result = load()) {
                is ApiResult.Success -> _status.value = LoadStatus(loaded = true)
                is ApiResult.Failure -> {
                    if (result.sessionExpired) _events.tryEmit(UiEvent.SessionExpired)
                    _status.update { it.copy(loading = false, loaded = true, error = result.message) }
                }
            }
        }
    }

    protected fun emitError(message: String) { _events.tryEmit(UiEvent.Error(message)) }
    protected fun emitSession() { _events.tryEmit(UiEvent.SessionExpired) }

    // Envoie une action (POST / PUT / DELETE) et traduit le résultat en événement pour l'écran.
    protected fun submit(successMessage: String, call: suspend () -> ApiResult<Unit>) {
        if (_busy.value) return                          // double appui : on ignore
        _busy.value = true
        viewModelScope.launch {
            when (val result = call()) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.Done(successMessage))
                is ApiResult.Failure ->
                    _events.tryEmit(if (result.sessionExpired) UiEvent.SessionExpired else UiEvent.Error(result.message))
            }
            _busy.value = false
        }
    }
}
