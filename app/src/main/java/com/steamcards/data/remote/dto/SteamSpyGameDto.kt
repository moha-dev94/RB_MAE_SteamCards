package com.steamcards.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SteamSpyGameDto(
    val appid: Int,
    val name: String,
    val developer: String = "",
    val owners: String = "",
    val positive: Int = 0,
    val negative: Int = 0,
)
