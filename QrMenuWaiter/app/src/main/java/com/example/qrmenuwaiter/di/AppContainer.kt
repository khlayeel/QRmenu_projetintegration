package com.example.qrmenuwaiter.di

import android.content.Context
import com.example.qrmenuwaiter.data.AuthRepository
import com.example.qrmenuwaiter.data.CafeRepository
import com.example.qrmenuwaiter.data.CategoryRepository
import com.example.qrmenuwaiter.data.OrderRepository
import com.example.qrmenuwaiter.data.ProductRepository
import com.example.qrmenuwaiter.data.SessionStore
import com.example.qrmenuwaiter.data.StaffRepository
import com.example.qrmenuwaiter.data.TableRepository

// Injection de dépendances « à la main » : un seul endroit crée la session et les Repositories,
// puis les donne aux ViewModels (via ViewModelFactory). Une seule instance de chaque pour toute l'application,
// donc tous les écrans partagent les mêmes données (ex. les catégories servent aux produits).
class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)

    val authRepository = AuthRepository(sessionStore)
    val orderRepository = OrderRepository(sessionStore)
    val cafeRepository = CafeRepository(sessionStore)
    val categoryRepository = CategoryRepository(sessionStore)
    val productRepository = ProductRepository(sessionStore)
    val staffRepository = StaffRepository(sessionStore)
    val tableRepository = TableRepository(sessionStore)

    // À la déconnexion : session effacée et données du café oubliées (le prochain compte ne voit rien de l'ancien).
    fun logout() {
        authRepository.logout()
        categoryRepository.clear()
        productRepository.clear()
        staffRepository.clear()
        tableRepository.clear()
    }
}
