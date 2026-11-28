package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.CafeDto
import com.example.qrmenuwaiter.data.api.CategoryDto
import com.example.qrmenuwaiter.data.api.ProductDto
import com.example.qrmenuwaiter.data.api.StaffDto
import com.example.qrmenuwaiter.data.api.TableDto

// Modèles utilisés par l'interface d'administration (ce que les écrans manipulent, indépendamment du JSON).

data class Cafe(val id: Int, val slug: String, val name: String, val clientUrl: String)

data class Category(
    val id: Int,
    val label: String,                         // nom affiché (français en priorité)
    val names: Map<String, String>,            // toutes les langues : fr, ar, en
    val subtitles: Map<String, String>,
    val productCount: Int
) {
    val subtitle: String get() = subtitles["fr"] ?: subtitles.values.firstOrNull().orEmpty()
    val cleanLabel: String get() = label.stripEmoji()
}

data class Product(
    val id: Int,
    val categoryId: Int,
    val label: String,
    val names: Map<String, String>,
    val descriptions: Map<String, String>,
    val price: Double,
    val image: String?,
    val available: Boolean
) {
    val description: String get() = descriptions["fr"] ?: descriptions.values.firstOrNull().orEmpty()
}

data class Waiter(val id: Int, val email: String, val isActive: Boolean, val tableCount: Int) {
    // "samir@bahri.local" -> "Samir"
    val displayName: String get() = email.substringBefore('@').replaceFirstChar { it.uppercase() }
}

data class TableItem(
    val id: Int,
    val number: String,
    val token: String,
    val waiterId: Int?,
    val waiterEmail: String?,
    val qrUrl: String
)

internal fun CafeDto.toModel() = Cafe(id, slug, name.orEmpty(), clientUrl.orEmpty())

internal fun CategoryDto.toModel() = Category(
    id = id,
    label = label?.takeIf { it.isNotBlank() } ?: "Sans nom",
    names = name.orEmpty(),
    subtitles = subtitle.orEmpty(),
    productCount = productCount
)

internal fun ProductDto.toModel() = Product(
    id = id,
    categoryId = categoryId,
    label = label?.takeIf { it.isNotBlank() } ?: "Sans nom",
    names = name.orEmpty(),
    descriptions = description.orEmpty(),
    price = price,
    image = image,
    available = available
)

internal fun StaffDto.toModel() = Waiter(id, email, isActive, tableCount)

internal fun TableDto.toModel() = TableItem(id, number, token, waiterId, waiterEmail, qrUrl)

// Retire les émojis et symboles au début du nom de la catégorie pour n'afficher que le texte propre.
fun String.stripEmoji(): String =
    this.replace(Regex("^[\\p{So}\\p{Sk}\\p{Sm}\\p{Sc}\\s]+"), "").trim().ifBlank { this }

// Met à jour le texte pour une langue donnée (fr, ar, en) ; un texte vide retire la langue.
fun Map<String, String>.withLang(lang: String, text: String): Map<String, String> =
    if (text.isBlank()) this - lang else this + (lang to text.trim())

// Met à jour le texte français sans effacer les autres langues ; un texte vide retire la langue.
fun Map<String, String>.withFrench(text: String): Map<String, String> = withLang("fr", text)
