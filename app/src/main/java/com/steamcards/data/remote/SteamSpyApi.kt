package com.steamcards.data.remote

import com.steamcards.data.remote.dto.SteamSpyGameDto
import retrofit2.http.GET

/**
 * API SteamSpy (https://steamspy.com/api.php). Retrofit génère l'implémentation.
 * Limite : 1 appel par minute pour `request=all` ; l'application ne l'appelle qu'une fois par jour.
 */
interface SteamSpyApi {

    /**
     * Les 1 000 jeux les plus possédés, déjà triés du plus possédé au moins possédé.
     * Le JSON est un objet dont les clés sont les appid ("730": {...}) : on le lit comme une Map.
     * kotlinx.serialization crée une LinkedHashMap, qui garde l'ordre du JSON, donc le classement.
     */
    @GET("api.php?request=all&page=0")
    suspend fun getTopGames(): Map<String, SteamSpyGameDto>
}
