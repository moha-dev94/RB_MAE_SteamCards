package com.steamcards.domain.model

/** Comment le joueur paie un paquet. */
enum class PackPayment {
    /** Le paquet gratuit du jour. */
    FREE,

    /** Un paquet Classique acheté avec des pièces (CardRules.PACK_PRICE, 5 cartes). */
    COINS,

    /** Un Grand paquet acheté avec des pièces (CardRules.BIG_PACK_PRICE, 10 cartes). */
    BIG,
}
