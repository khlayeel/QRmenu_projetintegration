package com.example.qrmenuwaiter.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Toutes les routes de l'API FastAPI utilisées par l'application (GET, POST, PUT, DELETE).
// Chaque fonction renvoie un Response<T> : le Repository vérifie response.isSuccessful (erreurs HTTP 4xx/5xx).
// Le jeton JWT est ajouté automatiquement à chaque appel (voir ApiClient).
interface ApiService {

    // ---------- Authentification (AuthRepository)
    // Connexion : l'API utilise le formulaire standard OAuth2 (champs "username" et "password",
    // envoyés en application/x-www-form-urlencoded, et non en JSON). "username" = l'email.
    @FormUrlEncoded
    @POST("auth/login")
    suspend fun login(
        @Field("username") email: String,
        @Field("password") password: String
    ): Response<LoginResponse>

    // Inscription d'un gérant : crée son café et son compte, et renvoie directement un jeton.
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<LoginResponse>

    // ---------- Commandes (OrderRepository)
    // Un serveur reçoit uniquement les commandes de SES tables ; le gérant reçoit toutes celles du café.
    @GET("orders")
    suspend fun orders(): Response<List<OrderDto>>

    // L'API refuse (409) un passage qui saute une étape.
    @PATCH("orders/{id}/status")
    suspend fun updateStatus(@Path("id") id: Int, @Body body: StatusUpdateRequest): Response<Unit>

    // ---------- Café (CafeRepository)
    @GET("admin/cafe")
    suspend fun cafe(): Response<CafeDto>

    // ---------- Catégories (CategoryRepository)
    @GET("admin/categories")
    suspend fun categories(): Response<List<CategoryDto>>

    @POST("admin/categories")
    suspend fun createCategory(@Body body: CategoryRequest): Response<Unit>

    @PUT("admin/categories/{id}")
    suspend fun updateCategory(@Path("id") id: Int, @Body body: CategoryRequest): Response<Unit>

    @DELETE("admin/categories/{id}")
    suspend fun deleteCategory(@Path("id") id: Int): Response<Unit>

    // ---------- Produits (ProductRepository)
    @GET("admin/products")
    suspend fun products(@Query("category_id") categoryId: Int? = null): Response<List<ProductDto>>

    @POST("admin/products")
    suspend fun createProduct(@Body body: ProductRequest): Response<Unit>

    @PUT("admin/products/{id}")
    suspend fun updateProduct(@Path("id") id: Int, @Body body: ProductRequest): Response<Unit>

    @DELETE("admin/products/{id}")
    suspend fun deleteProduct(@Path("id") id: Int): Response<Unit>

    // ---------- Serveurs (StaffRepository)
    @GET("admin/staff")
    suspend fun staff(): Response<List<StaffDto>>

    @POST("admin/staff")
    suspend fun createStaff(@Body body: StaffCreateRequest): Response<Unit>

    @PUT("admin/staff/{id}")
    suspend fun updateStaff(@Path("id") id: Int, @Body body: StaffUpdateRequest): Response<Unit>

    @DELETE("admin/staff/{id}")
    suspend fun deleteStaff(@Path("id") id: Int): Response<Unit>

    // ---------- Tables et QR codes (TableRepository)
    @GET("admin/tables")
    suspend fun tables(): Response<List<TableDto>>

    @POST("admin/tables")
    suspend fun createTable(@Body body: TableRequest): Response<Unit>

    @PUT("admin/tables/{id}")
    suspend fun updateTable(@Path("id") id: Int, @Body body: TableRequest): Response<Unit>

    @DELETE("admin/tables/{id}")
    suspend fun deleteTable(@Path("id") id: Int): Response<Unit>
}
