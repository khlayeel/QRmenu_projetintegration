package com.example.qrmenuwaiter.admin

import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.Category
import com.example.qrmenuwaiter.data.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CategoriesUiState(
    val items: List<Category> = emptyList(),   // après recherche
    val total: Int = 0,
    val productTotal: Int = 0,
    val maxProducts: Int = 0                   // sert à dessiner les barres de répartition
)

class CategoriesViewModel(private val repo: CategoryRepository) : AdminViewModel() {

    private val query = MutableStateFlow("")

    // Recherche dynamique : la liste affichée se recalcule à chaque lettre tapée.
    val state: StateFlow<CategoriesUiState> = combine(repo.items, query) { items, q ->
        val shown = if (q.isBlank()) items else items.filter { it.label.contains(q.trim(), ignoreCase = true) }
        CategoriesUiState(shown, items.size, items.sumOf { it.productCount }, items.maxOfOrNull { it.productCount } ?: 0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    init { refresh() }

    override suspend fun load() = repo.refresh()

    fun setQuery(text: String) { query.value = text }

    fun create(names: Map<String, String>, subtitles: Map<String, String>) = submit("Catégorie ajoutée") { repo.create(names, subtitles) }
    fun create(name: String, subtitle: String) = submit("Catégorie ajoutée") { repo.create(name, subtitle) }
    fun update(old: Category, names: Map<String, String>, subtitles: Map<String, String>) = submit("Catégorie modifiée") { repo.update(old, names, subtitles) }
    fun update(old: Category, name: String, subtitle: String) = submit("Catégorie modifiée") { repo.update(old, name, subtitle) }
    fun delete(category: Category) = submit("Catégorie supprimée") { repo.delete(category.id) }
}
