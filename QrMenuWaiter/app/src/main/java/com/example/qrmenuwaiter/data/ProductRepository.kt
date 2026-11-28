package com.example.qrmenuwaiter.data

import com.example.qrmenuwaiter.data.api.ProductRequest

class ProductRepository(store: SessionStore) : ListRepository<Product>(store) {

    override suspend fun fetch() = safeCall { api.products() }.map { list -> list.map { it.toModel() } }

    suspend fun create(categoryId: Int, names: Map<String, String>, descriptions: Map<String, String>, price: Double, image: String?, available: Boolean): ApiResult<Unit> = mutate {
        safeUnit {
            api.createProduct(
                ProductRequest(
                    categoryId = categoryId,
                    name = names,
                    description = descriptions,
                    price = price,
                    image = image,
                    available = available
                )
            )
        }
    }

    suspend fun create(categoryId: Int, name: String, description: String, price: Double, available: Boolean): ApiResult<Unit> =
        create(categoryId, emptyMap<String, String>().withFrench(name), emptyMap<String, String>().withFrench(description), price, null, available)

    // PUT remplace tout le produit : on renvoie donc aussi l'image et les autres langues déjà enregistrées.
    suspend fun update(old: Product, categoryId: Int, names: Map<String, String>, descriptions: Map<String, String>, price: Double, image: String?, available: Boolean): ApiResult<Unit> = mutate {
        safeUnit {
            api.updateProduct(
                old.id,
                ProductRequest(
                    categoryId = categoryId,
                    name = names,
                    description = descriptions,
                    price = price,
                    image = image,
                    available = available
                )
            )
        }
    }

    suspend fun update(old: Product, categoryId: Int, name: String, description: String, price: Double, available: Boolean): ApiResult<Unit> =
        update(old, categoryId, old.names.withFrench(name), old.descriptions.withFrench(description), price, old.image, available)

    // Changement rapide depuis la liste (interrupteur « disponible »).
    suspend fun setAvailable(product: Product, available: Boolean): ApiResult<Unit> =
        update(product, product.categoryId, product.label, product.description, product.price, available)

    suspend fun delete(id: Int): ApiResult<Unit> = mutate { safeUnit { api.deleteProduct(id) } }
}
