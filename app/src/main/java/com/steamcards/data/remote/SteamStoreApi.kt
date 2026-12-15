package com.steamcards.data.remote

import com.steamcards.data.remote.dto.StoreAppDetailsDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API du Store Steam (non documentée officiellement, nombre d'appels limité).
 * On ne l'appelle que pour les cartes d'un paquet ouvert (5 ou 10), jamais pour tout le catalogue.
 */
interface SteamStoreApi {

    /** Description en français et image d'un jeu. La réponse est une Map dont la seule clé est l'appid. */
    @GET("api/appdetails?l=french&cc=fr")
    suspend fun getAppDetails(@Query("appids") appId: Int): Map<String, StoreAppDetailsDto>
}
