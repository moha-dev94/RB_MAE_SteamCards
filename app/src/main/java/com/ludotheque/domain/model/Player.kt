package com.ludotheque.domain.model

/** Ce que l'interface doit savoir du joueur : son solde et s'il peut prendre le paquet gratuit du jour. */
data class Player(
    val coins: Int,
    val isFreePackAvailable: Boolean,
)
