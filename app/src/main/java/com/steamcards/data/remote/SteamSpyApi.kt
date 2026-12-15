package com.steamcards.data.remote

import com.steamcards.data.remote.dto.SteamSpyGameDto
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamSpyApi {
    @GET("api.php?request=all")
    suspend fun getTopGames(@Query("page") page: Int): Map<String, SteamSpyGameDto>
}
