package com.steamcards.domain.model

/**
 * Rareté d'une carte, de la plus courante à la plus rare.
 * Stockée dans Room sous forme de texte (son nom : "COMMON", "RARE"…).
 */
enum class Rarity {
    COMMON,
    RARE,
    EPIC,
    LEGENDARY,
}
