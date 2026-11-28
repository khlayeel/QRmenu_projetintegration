package com.example.qrmenuwaiter.data

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import retrofit2.Response
import java.io.IOException

// Résultat d'un appel à l'API : soit les données, soit un message d'erreur prêt à afficher.
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(
        val message: String,
        val code: Int? = null,
        val sessionExpired: Boolean = false   // le jeton est refusé : retour à la connexion
    ) : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Failure -> this
}

inline fun <T> ApiResult<T>.onSuccess(action: (T) -> Unit): ApiResult<T> {
    if (this is ApiResult.Success) action(data)
    return this
}

// Socle commun des Repositories : gère toutes les erreurs au même endroit.
abstract class BaseRepository(protected val store: SessionStore) {

    protected val api get() = com.example.qrmenuwaiter.data.api.ApiClient.service(store)

    // Appel qui renvoie des données (GET, login, register).
    protected suspend fun <T> safeCall(login: Boolean = false, block: suspend () -> Response<T>): ApiResult<T> =
        when (val r = execute(login, block)) {
            is ApiResult.Failure -> r
            is ApiResult.Success -> {
                val body = r.data.body()
                if (body != null) ApiResult.Success(body) else ApiResult.Failure("Réponse vide du serveur.", r.data.code())
            }
        }

    // Appel sans données en retour (POST/PUT/PATCH/DELETE) : un "204 No Content" est un succès.
    protected suspend fun safeUnit(block: suspend () -> Response<Unit>): ApiResult<Unit> =
        execute(false, block).map { }

    // try/catch pour les erreurs réseau + response.isSuccessful pour les erreurs HTTP 4xx/5xx.
    // login = true : un 401 veut dire "mauvais mot de passe" et non "session expirée".
    private suspend fun <T> execute(login: Boolean, block: suspend () -> Response<T>): ApiResult<Response<T>> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                ApiResult.Success(response)
            } else {
                httpFailure(response.code(), response.errorBody()?.string(), login)
            }
        } catch (e: IOException) {
            // Le message affiche aussi la cause technique et l'adresse utilisée : c'est ce qui permet de savoir
            // si c'est le pare-feu, l'adresse, ou le HTTP bloqué par Android.
            ApiResult.Failure(
                "Serveur injoignable. Vérifiez l'adresse du serveur et la connexion Wi-Fi.\n" +
                    "Cause : ${e.javaClass.simpleName} ${e.message.orEmpty()}\n" +
                    "Adresse utilisée : ${store.baseUrl}"
            )
        } catch (e: JsonParseException) {
            ApiResult.Failure("Réponse inattendue du serveur.")
        }
    }

    private fun httpFailure(code: Int, raw: String?, login: Boolean): ApiResult.Failure {
        val detail = detailOf(raw)
        return when {
            code == 401 && login -> ApiResult.Failure("Email ou mot de passe incorrect.", code)
            code == 401 -> ApiResult.Failure("Session expirée, reconnectez-vous.", code, sessionExpired = true)
            code == 403 -> ApiResult.Failure(detail ?: "Action non autorisée pour votre rôle.", code)
            code == 404 -> ApiResult.Failure(detail ?: "Élément introuvable (il a peut-être été supprimé).", code)
            code == 409 -> ApiResult.Failure(detail ?: "Action impossible : conflit avec l'état actuel.", code)
            code == 422 -> ApiResult.Failure(detail ?: "Données refusées par le serveur.", code)
            code >= 500 -> ApiResult.Failure("Le serveur a rencontré une erreur ($code). Réessayez dans un instant.", code)
            else -> ApiResult.Failure(detail ?: "Le serveur a répondu avec une erreur ($code).", code)
        }
    }

    // FastAPI renvoie {"detail": "texte"} ou, pour une validation, {"detail": [{"msg": "..."}]}.
    private fun detailOf(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val detail = JsonParser.parseString(raw).asJsonObject.get("detail") ?: return null
            when {
                detail.isJsonPrimitive -> detail.asString
                detail.isJsonArray -> detail.asJsonArray.firstOrNull()?.asJsonObject?.get("msg")?.asString
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}
