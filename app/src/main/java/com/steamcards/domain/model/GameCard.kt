package com.steamcards.domain.model

data class GameCard(
    val appId: Int,
    val name: String,
    val developer: String,
    val owners: String,
    val popularityRank: Int,
    val rarity: Rarity,
    val power: Int,
    val shortDescription: String?,
    val headerImageUrl: String?,
)
