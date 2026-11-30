package com.ludotheque.data.local.entity

import androidx.room.Embedded

/**
 * Résultat de la jointure `owned_cards` + `games` (ce n'est pas une table).
 * @Embedded dit à Room de remplir `game` avec les colonnes de `games` présentes dans le SELECT.
 */
data class OwnedCardWithGame(
    @Embedded val game: GameEntity,
    val quantity: Int,
)
