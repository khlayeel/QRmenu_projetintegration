package com.example.qrmenuwaiter.admin

import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import com.example.qrmenuwaiter.data.Category
import com.example.qrmenuwaiter.data.CategoryRepository
import com.example.qrmenuwaiter.data.Product
import com.example.qrmenuwaiter.data.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProductsUiState(
    val items: List<Product> = emptyList(),        // après filtres
    val categories: List<Category> = emptyList(),
    val categoryNames: Map<Int, String> = emptyMap(),
    val total: Int = 0,
    val unavailable: Int = 0,
    val averagePrice: Double? = null,              // calcul métier : prix moyen des produits affichés
    val selectedCategory: Int? = null,
    val onlyUnavailable: Boolean = false
)

class ProductsViewModel(
    private val products: ProductRepository,
    private val categories: CategoryRepository
) : AdminViewModel() {

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<Int?>(null)
    private val onlyUnavailable = MutableStateFlow(false)

    private data class Filters(val query: String, val category: Int?, val onlyUnavailable: Boolean)

    // Filtres dynamiques : texte + catégorie + « indisponibles seulement ».
    val state: StateFlow<ProductsUiState> = combine(
        products.items,
        categories.items,
        combine(query, categoryFilter, onlyUnavailable) { q, c, u -> Filters(q, c, u) }
    ) { all, cats, f ->
        val shown = all.filter { p ->
            (f.query.isBlank() || p.label.contains(f.query.trim(), ignoreCase = true)) &&
                (f.category == null || p.categoryId == f.category) &&
                (!f.onlyUnavailable || !p.available)
        }
        ProductsUiState(
            items = shown,
            categories = cats,
            categoryNames = cats.associate { it.id to it.label },
            total = all.size,
            unavailable = all.count { !it.available },
            averagePrice = if (shown.isEmpty()) null else shown.sumOf { it.price } / shown.size,
            selectedCategory = f.category,
            onlyUnavailable = f.onlyUnavailable
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductsUiState())

    init { refresh() }

    // Les produits ont besoin des catégories (pour les noms et le formulaire) : on charge les deux.
    override suspend fun load(): ApiResult<Unit> {
        val cats = categories.refresh()
        val prods = products.refresh()
        return if (prods is ApiResult.Failure) prods else cats
    }

    fun setQuery(text: String) { query.value = text }
    fun setCategory(id: Int?) { categoryFilter.value = id }
    fun setOnlyUnavailable(value: Boolean) { onlyUnavailable.value = value }

    fun create(categoryId: Int, names: Map<String, String>, descriptions: Map<String, String>, price: Double, image: String?, available: Boolean) =
        submit("Produit ajouté") { products.create(categoryId, names, descriptions, price, image, available) }

    fun create(categoryId: Int, name: String, description: String, price: Double, available: Boolean) =
        submit("Produit ajouté") { products.create(categoryId, name, description, price, available) }

    fun update(old: Product, categoryId: Int, names: Map<String, String>, descriptions: Map<String, String>, price: Double, image: String?, available: Boolean) =
        submit("Produit modifié") { products.update(old, categoryId, names, descriptions, price, image, available) }

    fun update(old: Product, categoryId: Int, name: String, description: String, price: Double, available: Boolean) =
        submit("Produit modifié") { products.update(old, categoryId, name, description, price, available) }

    fun delete(product: Product) = submit("Produit supprimé") { products.delete(product.id) }

    // Interrupteur « disponible » directement dans la liste (sans ouvrir le formulaire).
    fun toggleAvailable(product: Product, available: Boolean) {
        viewModelScope.launch {
            when (val result = products.setAvailable(product, available)) {
                is ApiResult.Success -> Unit
                is ApiResult.Failure -> {
                    products.refresh()   // l'interrupteur revient à l'état réel
                    if (result.sessionExpired) emitSession() else emitError(result.message)
                }
            }
        }
    }
}
