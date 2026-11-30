package com.ludotheque.domain.model

/** Comment le joueur paie un paquet. */
enum class PackPayment {
    /** Le paquet gratuit du jour. */
    FREE,

    /** Un paquet acheté avec des pièces (CardRules.PACK_PRICE). */
    COINS,
}
