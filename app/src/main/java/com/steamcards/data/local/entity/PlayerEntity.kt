package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val username: String,
    val coins: Int,
    val freePackPeriod: Long,
    val nbFreePacksTaken: Int,
    val lastCatalogSync: Long,
)
