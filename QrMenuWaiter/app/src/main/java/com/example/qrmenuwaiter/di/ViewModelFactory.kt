package com.example.qrmenuwaiter.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.qrmenuwaiter.OrdersViewModel
import com.example.qrmenuwaiter.admin.AdminHomeViewModel
import com.example.qrmenuwaiter.admin.CategoriesViewModel
import com.example.qrmenuwaiter.admin.ProductsViewModel
import com.example.qrmenuwaiter.admin.StaffViewModel
import com.example.qrmenuwaiter.admin.TablesViewModel
import com.example.qrmenuwaiter.auth.AuthViewModel

// Fabrique les ViewModels en leur donnant leurs Repositories (ils ne les créent jamais eux-mêmes).
class ViewModelFactory(private val c: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(c.authRepository, c.sessionStore)
        OrdersViewModel::class.java -> OrdersViewModel(c.orderRepository)
        CategoriesViewModel::class.java -> CategoriesViewModel(c.categoryRepository)
        ProductsViewModel::class.java -> ProductsViewModel(c.productRepository, c.categoryRepository)
        AdminHomeViewModel::class.java -> AdminHomeViewModel(c.cafeRepository)
        StaffViewModel::class.java -> StaffViewModel(c.staffRepository)
        TablesViewModel::class.java -> TablesViewModel(c.tableRepository, c.staffRepository)
        else -> throw IllegalArgumentException("ViewModel inconnu : ${modelClass.name}")
    } as T
}
