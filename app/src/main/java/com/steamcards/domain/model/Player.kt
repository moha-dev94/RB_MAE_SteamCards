package com.steamcards.domain.model

data class Player(
    val coins: Int,
    val nbFreePacksLeft: Int,
    val nextFreePacksAt: Long,
) {
    val isFreePackAvailable: Boolean
        get() = nbFreePacksLeft > 0
}
