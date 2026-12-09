package com.steamcards.data.remote

import com.steamcards.data.remote.dto.SteamSpyGameDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API SteamSpy (https://steamspy.com/api.php). Retrofit génère l'implémentation.
 * Limite : 1 appel par minute pour `request=all` ; l'application attend donc 61 s entre deux pages.
 */
interface SteamSpyApi {

    /**
     * Une page de 1 000 jeux, triés du plus possédé au moins possédé.
     * page = 0 : les jeux 1 à 1 000 ; page = 1 : les jeux 1 001 à 2 000 ; etc.
     * Le JSON est un objet dont les clés sont les appid ("730": {...}) : on le lit comme une Map.
     * kotlinx.serialization crée une LinkedHashMap, qui garde l'ordre du JSON, donc le classement.
     */
    @GET("api.php?request=all")
    suspend fun getTopGames(@Query("page") page: Int): Map<String, SteamSpyGameDto>
}
