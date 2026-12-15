package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "duel_results")
data class DuelResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val playerScore: Int,
    val computerScore: Int,
    val outcome: String,
    val coinsEarned: Int,
    val playedAt: Long,
)
