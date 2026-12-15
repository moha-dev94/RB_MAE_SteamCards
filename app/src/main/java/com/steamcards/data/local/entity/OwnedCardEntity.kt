package com.steamcards.data.local.entity

import androidx.room.Entity

@Entity(tableName = "owned_cards", primaryKeys = ["username", "appId"])
data class OwnedCardEntity(
    val username: String,
    val appId: Int,
    val quantity: Int,
    val obtainedAt: Long,
)
