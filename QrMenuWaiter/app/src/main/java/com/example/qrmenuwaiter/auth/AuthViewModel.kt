package com.example.qrmenuwaiter.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import com.example.qrmenuwaiter.data.AuthRepository
import com.example.qrmenuwaiter.data.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// La personne connectée (null = personne). C'est elle qui décide quel écran afficher.
data class AuthUser(val role: String, val name: String) {
    val isAdmin: Boolean get() = role.equals("cafe_admin", ignoreCase = true)
}

data class AuthUiState(val loading: Boolean = false, val error: String? = null)

// Connexion et inscription. L'écran observe `authenticatedUser` et `state` ; il n'appelle jamais l'API lui-même.
class AuthViewModel(
    private val repo: AuthRepository,
    private val store: SessionStore
) : ViewModel() {

    private val _user = MutableStateFlow(currentUser())
    val authenticatedUser: StateFlow<AuthUser?> = _user.asStateFlow()

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String, baseUrl: String) = run(baseUrl) { repo.login(email, password) }

    fun register(cafeName: String, email: String, password: String, baseUrl: String) =
        run(baseUrl) { repo.register(cafeName, email, password) }

    fun clearError() = _state.update { it.copy(error = null) }

    private fun run(baseUrl: String, call: suspend () -> ApiResult<*>) {
        if (_state.value.loading) return          // double appui : on ignore
        store.baseUrl = baseUrl
        _state.value = AuthUiState(loading = true)
        viewModelScope.launch {
            when (val result = call()) {
                is ApiResult.Success -> {
                    _state.value = AuthUiState()
                    _user.value = currentUser()
                }
                is ApiResult.Failure -> _state.value = AuthUiState(error = result.message)
            }
        }
    }

    private fun currentUser(): AuthUser? =
        if (repo.isLoggedIn) AuthUser(store.role.orEmpty(), store.name.orEmpty()) else null
}
