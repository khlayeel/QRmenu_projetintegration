package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.CategoryRequest

class CategoryRepository(store: SessionStore) : ListRepository<Category>(store) {

    override suspend fun fetch() = safeCall { api.categories() }.map { list -> list.map { it.toModel() } }

    suspend fun create(names: Map<String, String>, subtitles: Map<String, String>): ApiResult<Unit> = mutate {
        safeUnit { api.createCategory(CategoryRequest(names, subtitles)) }
    }

    suspend fun create(name: String, subtitle: String): ApiResult<Unit> =
        create(emptyMap<String, String>().withFrench(name), emptyMap<String, String>().withFrench(subtitle))

    suspend fun update(old: Category, names: Map<String, String>, subtitles: Map<String, String>): ApiResult<Unit> = mutate {
        safeUnit { api.updateCategory(old.id, CategoryRequest(names, subtitles)) }
    }

    suspend fun update(old: Category, name: String, subtitle: String): ApiResult<Unit> =
        update(old, old.names.withFrench(name), old.subtitles.withFrench(subtitle))

    // Supprimer une catégorie supprime aussi ses produits (côté API).
    suspend fun delete(id: Int): ApiResult<Unit> = mutate { safeUnit { api.deleteCategory(id) } }
}
