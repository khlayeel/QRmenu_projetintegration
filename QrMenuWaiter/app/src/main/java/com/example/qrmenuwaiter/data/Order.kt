package com.example.qrmenuwaiter.data

import androidx.annotation.ColorRes
import com.example.qrmenuwaiter.R

// Les statuts d'une commande (RG11 du document). `code` = la valeur échangée avec l'API FastAPI.
enum class Status(
    val code: String,
    val label: String,            // texte du badge
    @ColorRes val colorRes: Int,  // couleur du liseré de la carte
    @ColorRes val bgColorRes: Int, // fond du badge
    @ColorRes val textColorRes: Int, // texte du badge
    val actionLabel: String?      // texte du bouton principal (null = plus d'action possible)
) {
    NEW("new", "Nouvelle", R.color.status_new, R.color.status_new_bg, R.color.status_new_text, "Accepter"),
    ACCEPTED("accepted", "Acceptée", R.color.status_accepted, R.color.status_accepted_bg, R.color.status_accepted_text, "Démarrer la préparation"),
    PREPARING("preparing", "En préparation", R.color.status_preparing, R.color.status_preparing_bg, R.color.status_preparing_text, "Marquer comme prête"),
    READY("ready", "Prête", R.color.status_ready, R.color.status_ready_bg, R.color.status_ready_text, "Marquer comme servie"),
    DONE("done", "Terminée", R.color.status_done, R.color.status_done_bg, R.color.status_done_text, null),
    CANCELLED("cancelled", "Annulée", R.color.status_cancelled, R.color.status_cancelled_bg, R.color.status_cancelled_text, null),
    UNKNOWN("?", "Inconnu", R.color.status_done, R.color.status_done_bg, R.color.status_done_text, null);

    // Le statut suivant dans le cycle normal ; null si la commande est terminée, annulée ou inconnue.
    fun next(): Status? = when (this) {
        NEW -> ACCEPTED
        ACCEPTED -> PREPARING
        PREPARING -> READY
        READY -> DONE
        else -> null
    }

    // Seule une commande "Nouvelle" peut être refusée (RG10).
    val canRefuse: Boolean get() = this == NEW

    // Commande encore à traiter ?
    val isActive: Boolean get() = this == NEW || this == ACCEPTED || this == PREPARING || this == READY

    companion object {
        fun fromCode(code: String?): Status =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: UNKNOWN
    }
}

data class OrderItem(val name: String, val quantity: Int)

data class Order(
    val id: Int,
    val table: String,
    val status: Status,
    val time: String,
    val note: String?,
    val items: List<OrderItem>,
    val total: Double
)
