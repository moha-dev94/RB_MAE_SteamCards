package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val appId: Int,
    val name: String,
    val developer: String,
    val owners: String,
    val popularityRank: Int,
    val rarity: String,
    val power: Int,
    val shortDescription: String?,
    val headerImageUrl: String?,
)
