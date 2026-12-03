package com.steamcards.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Un jeu tel que SteamSpy le renvoie en JSON. On ne garde que les champs utiles :
 * les autres (price, ccu…) sont ignorés grâce à `ignoreUnknownKeys`.
 * Les valeurs par défaut évitent un plantage si SteamSpy omet un champ secondaire.
 */
@Serializable
data class SteamSpyGameDto(
    val appid: Int,
    val name: String,
    val developer: String = "",
    /** Fourchette estimée, ex. "50,000,000 .. 100,000,000". */
    val owners: String = "",
    val positive: Int = 0,
    val negative: Int = 0,
)
