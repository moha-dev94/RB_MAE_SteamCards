package com.steamcards.data.remote

import com.steamcards.data.remote.dto.StoreAppDetailsDto
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamStoreApi {
    @GET("api/appdetails?l=french&cc=fr")
    suspend fun getAppDetails(@Query("appids") appId: Int): Map<String, StoreAppDetailsDto>
}
