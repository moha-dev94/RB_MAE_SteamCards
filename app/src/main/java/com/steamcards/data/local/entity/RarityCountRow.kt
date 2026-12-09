package com.steamcards.data.local.entity

/**
 * Une ligne du résultat « nombre de jeux par rareté » (ce n'est pas une table).
 * Room remplit cette classe : ses champs portent le nom des colonnes de la requête.
 */
data class RarityCountRow(
    /** "COMMON", "RARE", "EPIC" ou "LEGENDARY". */
    val rarity: String,
    val nbGames: Int,
)
