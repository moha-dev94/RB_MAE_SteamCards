package com.steamcards.domain.model

/** Une carte de l'album : le jeu et le nombre d'exemplaires possédés (2 ou plus = doublons). */
data class OwnedCard(
    val card: GameCard,
    val quantity: Int,
)
