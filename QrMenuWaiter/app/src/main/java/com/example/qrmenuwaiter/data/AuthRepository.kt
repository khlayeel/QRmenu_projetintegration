package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.LoginResponse
import com.example.qrmenuwaiter.data.api.RegisterRequest

// Tout ce qui touche à l'identité : connexion, inscription, session, déconnexion.
// Séparé des Repositories métier (commandes, catégories, produits, serveurs, tables).
class AuthRepository(store: SessionStore) : BaseRepository(store) {

    suspend fun login(email: String, password: String): ApiResult<LoginResponse> =
        keep(safeCall(login = true) { api.login(email.trim(), password) }, email)

    // Inscription d'un gérant : l'API crée son café et le connecte directement.
    suspend fun register(cafeName: String, email: String, password: String): ApiResult<LoginResponse> =
        keep(safeCall(login = true) { api.register(RegisterRequest(cafeName.trim(), email.trim(), password)) }, email)

    // Session : le jeton est gardé dans SharedPreferences (SessionStore) jusqu'à la déconnexion.
    val isLoggedIn: Boolean get() = store.isLoggedIn
    val role: String? get() = store.role
    val isAdmin: Boolean get() = store.role.equals("cafe_admin", ignoreCase = true)

    fun logout() = store.clear()

    private fun keep(result: ApiResult<LoginResponse>, typedEmail: String): ApiResult<LoginResponse> {
        if (result !is ApiResult.Success) return result
        val response = result.data
        // Le compte "super_admin" gère la plateforme (création des cafés), pas un café : refusé dans l'application.
        if (response.role.equals("super_admin", ignoreCase = true)) {
            return ApiResult.Failure("Ce compte gère la plateforme, pas un café. Connectez-vous avec un compte serveur ou gérant.")
        }
        // Le nom affiché : la partie de l'email avant le @ ("serveur@bahri.local" -> "Serveur").
        val display = (response.email ?: typedEmail).trim().substringBefore('@').replaceFirstChar { it.uppercase() }
        store.saveSession(response.accessToken, response.role, display)
        return result
    }
}
