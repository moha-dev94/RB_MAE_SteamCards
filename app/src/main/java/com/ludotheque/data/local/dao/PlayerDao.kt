package com.ludotheque.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ludotheque.data.local.entity.PlayerEntity
import kotlinx.coroutines.flow.Flow

/**
 * Accès à la table `player`, qui n'a qu'une ligne (id = 1, voir PlayerEntity.SINGLE_PLAYER_ID).
 * Les règles « pas assez de pièces » et « un paquet gratuit par jour » sont vérifiées
 * directement dans le SQL : impossible de débiter deux fois, même en cliquant très vite.
 */
@Dao
interface PlayerDao {

    @Query("SELECT * FROM player WHERE id = 1")
    fun observePlayer(): Flow<PlayerEntity?>

    @Query("SELECT * FROM player WHERE id = 1")
    suspend fun getPlayer(): PlayerEntity?

    /** Crée le joueur au premier lancement ; ne fait rien s'il existe déjà (on ne remet pas ses pièces à zéro). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(player: PlayerEntity)

    /**
     * Débite `amount` pièces seulement si le solde est suffisant.
     * Renvoie le nombre de lignes modifiées : 1 = débité, 0 = pas assez de pièces.
     */
    @Query("UPDATE player SET coins = coins - :amount WHERE id = 1 AND coins >= :amount")
    suspend fun spendCoins(amount: Int): Int

    /** Crédite des pièces (gains d'un duel). */
    @Query("UPDATE player SET coins = coins + :amount WHERE id = 1")
    suspend fun addCoins(amount: Int)

    /**
     * Marque le paquet gratuit du jour `today` ("yyyy-MM-dd") comme pris.
     * Renvoie 1 si c'est fait, 0 s'il avait déjà été pris aujourd'hui.
     */
    @Query(
        "UPDATE player SET lastFreePackDay = :today " +
            "WHERE id = 1 AND (lastFreePackDay IS NULL OR lastFreePackDay != :today)",
    )
    suspend fun takeFreePack(today: String): Int

    @Query("UPDATE player SET lastCatalogSync = :timestamp WHERE id = 1")
    suspend fun setLastCatalogSync(timestamp: Long)
}
