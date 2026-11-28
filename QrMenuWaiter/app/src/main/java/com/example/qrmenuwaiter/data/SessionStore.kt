package com.example.qrmenuwaiter.data

import android.content.Context
import com.example.qrmenuwaiter.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

// Garde sur le téléphone : l'adresse de l'API, le jeton JWT et l'identité de la personne connectée.
class SessionStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("session", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString(KEY_URL, null) ?: BuildConfig.DEFAULT_BASE_URL
        set(value) = prefs.edit().putString(KEY_URL, value).apply()

    val token: String? get() = prefs.getString(KEY_TOKEN, null)
    val role: String? get() = prefs.getString(KEY_ROLE, null)
    val name: String? get() = prefs.getString(KEY_NAME, null)

    val isLoggedIn: Boolean get() = !token.isNullOrBlank()

    // "Gérant" pour le gérant du café (cafe_admin), "Serveur" pour les autres.
    val roleLabel: String
        get() = if (role.equals("cafe_admin", ignoreCase = true)) "Gérant" else "Serveur"

    fun saveSession(token: String, role: String?, name: String?) {
        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_ROLE, role)
            .putString(KEY_NAME, name)
            .apply()
    }

    // Déconnexion : on oublie le jeton mais on garde l'adresse du serveur.
    fun clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_ROLE).remove(KEY_NAME).apply()
    }

    private companion object {
        const val KEY_URL = "base_url"
        const val KEY_TOKEN = "token"
        const val KEY_ROLE = "role"
        const val KEY_NAME = "name"
    }
}

// "192.168.1.20:8000" -> "http://192.168.1.20:8000/" ; renvoie null si l'adresse est invalide.
fun normalizeBaseUrl(raw: String): String? {
    var s = raw.trim()
    if (s.isEmpty()) return null
    if (!s.startsWith("http://", ignoreCase = true) && !s.startsWith("https://", ignoreCase = true)) {
        s = "http://$s"
    }
    if (!s.endsWith("/")) s += "/"
    return s.toHttpUrlOrNull()?.toString()
}
