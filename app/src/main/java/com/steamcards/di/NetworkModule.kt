package com.steamcards.di

import com.steamcards.data.remote.SteamSpyApi
import com.steamcards.data.remote.SteamStoreApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

/**
 * Explique à Hilt comment fabriquer les deux API Retrofit.
 * Un seul OkHttpClient est partagé : il réutilise les mêmes connexions et le même intercepteur.
 * Pas de cache HTTP : c'est Room qui sert de cache (le jeu marche hors ligne grâce à la base).
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Sans accent : OkHttp refuse les caractères non ASCII dans un en-tête HTTP.
    private const val USER_AGENT = "SteamCards/1.0 (projet etudiant)"
    private const val STEAM_SPY_BASE_URL = "https://steamspy.com/"
    private const val STEAM_STORE_BASE_URL = "https://store.steampowered.com/"

    /**
     * Lecteur JSON tolérant : ignore les champs qu'on ne déclare pas, accepte un JSON un peu libre,
     * et remplace un null inattendu par la valeur par défaut du champ.
     */
    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            // Intercepteur : ajoute notre User-Agent à chaque requête, pour que les API sachent qui les appelle.
            .addInterceptor { chain ->
                val requestWithUserAgent = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .build()
                chain.proceed(requestWithUserAgent)
            }
            .build()

    @Provides
    @Singleton
    fun provideSteamSpyApi(okHttpClient: OkHttpClient, json: Json): SteamSpyApi =
        buildRetrofit(STEAM_SPY_BASE_URL, okHttpClient, json).create(SteamSpyApi::class.java)

    @Provides
    @Singleton
    fun provideSteamStoreApi(okHttpClient: OkHttpClient, json: Json): SteamStoreApi =
        buildRetrofit(STEAM_STORE_BASE_URL, okHttpClient, json).create(SteamStoreApi::class.java)

    /** Les deux API ne diffèrent que par leur adresse de base. */
    private fun buildRetrofit(baseUrl: String, okHttpClient: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
