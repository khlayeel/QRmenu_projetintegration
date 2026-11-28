package com.example.qrmenuwaiter.data.api

import com.example.qrmenuwaiter.BuildConfig
import com.example.qrmenuwaiter.data.SessionStore
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

// Construit le client Retrofit à partir de l'adresse enregistrée dans SessionStore.
object ApiClient {

    @Volatile
    private var cached: Pair<String, ApiService>? = null

    fun service(store: SessionStore): ApiService {
        val url = store.baseUrl
        cached?.takeIf { it.first == url }?.let { return it.second }

        return synchronized(this) {
            cached?.takeIf { it.first == url }?.second ?: build(url, store).also { cached = url to it }
        }
    }

    private fun build(baseUrl: String, store: SessionStore): ApiService {
        // Ajoute le jeton JWT (lu à chaque appel, donc toujours à jour après une reconnexion).
        val auth = Interceptor { chain ->
            val request = chain.request().newBuilder().header("Accept", "application/json")
            store.token?.let { request.header("Authorization", "Bearer $it") }
            chain.proceed(request.build())
        }

        // Journal réseau visible dans Logcat (filtre "OkHttp"). Niveau BASIC : jamais le jeton ni les mots de passe.
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val client = OkHttpClient.Builder()
             .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(auth)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
