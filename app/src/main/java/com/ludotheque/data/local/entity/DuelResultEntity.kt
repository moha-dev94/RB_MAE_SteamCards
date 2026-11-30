package com.ludotheque.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Un duel terminé, dans la table `duel_results` : sert au bilan victoires / défaites de l'accueil. */
@Entity(tableName = "duel_results")
data class DuelResultEntity(
    /** 0 = « pas encore d'id » : Room en génère un automatiquement à l'insertion. */
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerScore: Int,
    val computerScore: Int,
    /** "WIN", "LOSS" ou "DRAW" (nom de l'enum DuelOutcome du domaine). */
    val outcome: String,
    val coinsEarned: Int,
    /** Date du duel en millisecondes. */
    val playedAt: Long,
)
