package com.example.qrmenuwaiter.data.api

import com.google.gson.annotations.SerializedName

// Les formes JSON échangées avec l'API FastAPI (backend/app/routers/auth.py et admin.py).
// Si un nom de champ change côté API, c'est ici (et dans ApiService.kt) qu'on l'adapte, nulle part ailleurs.

// ---------- Authentification
data class LoginResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String? = null,
    val role: String? = null,    // "waiter" (serveur), "cafe_admin" (gérant du café) ou "super_admin"
    val email: String? = null
)

data class RegisterRequest(
    @SerializedName("cafe_name") val cafeName: String,
    val email: String,
    val password: String
)

// ---------- Commandes
data class OrderLineDto(
    val name: String? = null,    // déjà en texte (français en priorité) : l'API choisit la langue
    val quantity: Int = 0,
    val unitPrice: Double = 0.0
)

data class OrderDto(
    val id: Int,
    val table: String? = null,       // numéro de la table, ex. "5"
    val status: String? = null,      // new, accepted, preparing, ready, done, cancelled
    val createdAt: String? = null,   // ISO 8601 avec fuseau : 2026-11-18T10:04:00+00:00
    val note: String? = null,
    val total: Double = 0.0,
    val items: List<OrderLineDto>? = null
)

data class StatusUpdateRequest(val status: String)

// ---------- Administration du café (GET /admin/...)
data class CafeDto(
    val id: Int,
    val slug: String = "",
    val name: String? = null,
    val clientUrl: String? = null
)

// Les noms sont des textes multilingues : {"fr": "Salades", "en": "Salads", "ar": "..."}.
data class CategoryDto(
    val id: Int,
    val name: Map<String, String>? = null,
    val subtitle: Map<String, String>? = null,
    val label: String? = null,
    val position: Int = 0,
    val productCount: Int = 0
)

data class CategoryRequest(
    val name: Map<String, String>,
    val subtitle: Map<String, String>? = null
)

data class ProductDto(
    val id: Int,
    val categoryId: Int = 0,
    val name: Map<String, String>? = null,
    val label: String? = null,
    val description: Map<String, String>? = null,
    val price: Double = 0.0,
    val image: String? = null,
    val available: Boolean = true
)

data class ProductRequest(
    @SerializedName("category_id") val categoryId: Int,
    val name: Map<String, String>,
    val description: Map<String, String>? = null,
    val price: Double,
    val image: String? = null,
    val available: Boolean = true
)

data class StaffDto(
    val id: Int,
    val email: String = "",
    val isActive: Boolean = true,
    val tableCount: Int = 0
)

data class StaffCreateRequest(val email: String, val password: String)

data class StaffUpdateRequest(
    val email: String,
    val password: String? = null,    // absent = mot de passe inchangé
    @SerializedName("is_active") val isActive: Boolean = true
)

data class TableDto(
    val id: Int,
    val number: String = "",
    val token: String = "",
    val waiterId: Int? = null,
    val waiterEmail: String? = null,
    val qrUrl: String = ""           // adresse écrite dans le QR code
)

data class TableRequest(
    val number: String,
    @SerializedName("waiter_id") val waiterId: Int? = null
)
