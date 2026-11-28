package com.example.qrmenuwaiter.auth

import androidx.annotation.StringRes
import com.example.qrmenuwaiter.R

// Règles de saisie (vérifiées sur le téléphone avant d'appeler l'API ; l'API les revérifie de son côté).
// Chaque fonction renvoie le message d'erreur à afficher, ou null si la valeur est correcte.
object Validators {
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    @StringRes
    fun email(value: String): Int? = when {
        value.isBlank() -> R.string.err_email_required
        !EMAIL.matches(value.trim()) -> R.string.err_email_invalid
        else -> null
    }

    @StringRes
    fun password(value: String): Int? = when {
        value.isEmpty() -> R.string.err_password_required
        value.length < 8 -> R.string.err_password_short
        else -> null
    }

    @StringRes
    fun required(value: String): Int? = if (value.isBlank()) R.string.err_field_required else null

    // Prix : nombre positif ou nul, virgule ou point acceptés ("12,5" ou "12.5").
    @StringRes
    fun price(value: String): Int? {
        val number = parsePrice(value)
        return when {
            value.isBlank() -> R.string.err_price_required
            number == null || number < 0 -> R.string.err_price_invalid
            number > 10_000 -> R.string.err_price_too_high
            else -> null
        }
    }

    fun parsePrice(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()
}
