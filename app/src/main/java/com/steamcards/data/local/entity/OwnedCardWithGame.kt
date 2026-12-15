package com.steamcards.data.local.entity

import androidx.room.Embedded

data class OwnedCardWithGame(
    @Embedded val game: GameEntity,
    val quantity: Int,
)
