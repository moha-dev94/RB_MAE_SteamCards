package com.steamcards.domain.model

/** Ce que l'interface doit savoir du joueur : son solde et ses paquets gratuits. */
data class Player(
    val coins: Int,
    /** Paquets gratuits encore disponibles dans la période de 10 minutes en cours (0 à 5). */
    val nbFreePacksLeft: Int,
    /** Moment où le stock de paquets gratuits repasse à 5 (millisecondes depuis 1970). */
    val nextFreePacksAt: Long,
) {
    val isFreePackAvailable: Boolean
        get() = nbFreePacksLeft > 0
}
