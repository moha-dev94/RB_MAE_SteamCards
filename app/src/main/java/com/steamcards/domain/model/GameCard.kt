package com.steamcards.domain.model

/**
 * Une carte du jeu, telle que l'interface et les règles la manipulent.
 * Indépendante de Room et du JSON : si la base ou l'API changent, ce modèle ne bouge pas.
 */
data class GameCard(
    val appId: Int,
    val name: String,
    val developer: String,
    val owners: String,
    val popularityRank: Int,
    val rarity: Rarity,
    val power: Int,
    /** null tant que la carte n'a pas été obtenue (description pas encore demandée au Store). */
    val shortDescription: String?,
    val headerImageUrl: String?,
)
