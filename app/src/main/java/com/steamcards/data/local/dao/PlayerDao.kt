package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.steamcards.data.local.entity.PlayerEntity
import kotlinx.coroutines.flow.Flow

/**
 * Accès à la table `player`, qui n'a qu'une ligne (id = 1, voir PlayerEntity.SINGLE_PLAYER_ID),
 * créée à la création de la base (SteamCardsDatabase.createPlayerOnFirstLaunch).
 * Les règles « pas assez de pièces » et « 5 paquets gratuits toutes les 10 minutes » sont vérifiées
 * directement dans le SQL : impossible de débiter deux fois, même en cliquant très vite.
 */
@Dao
interface PlayerDao {

    @Query("SELECT * FROM player WHERE id = 1")
    fun observePlayer(): Flow<PlayerEntity?>

    @Query("SELECT * FROM player WHERE id = 1")
    suspend fun getPlayer(): PlayerEntity?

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
     * Prend un paquet gratuit pendant la période `period` (voir CardRules.freePackPeriodAt).
     * - nouvelle période : le compteur repart à 1 ;
     * - même période : le compteur augmente de 1, seulement s'il reste des paquets (moins de maxPacks pris).
     * Renvoie 1 si le paquet a été pris, 0 s'il n'en restait plus.
     * (Dans le SET, SQLite utilise les anciennes valeurs de la ligne : l'ordre des deux lignes n'a pas d'importance.)
     */
    @Query(
        "UPDATE player SET " +
            "nbFreePacksTaken = CASE WHEN freePackPeriod = :period THEN nbFreePacksTaken + 1 ELSE 1 END, " +
            "freePackPeriod = :period " +
            "WHERE id = 1 AND (freePackPeriod != :period OR nbFreePacksTaken < :maxPacks)",
    )
    suspend fun takeFreePack(period: Long, maxPacks: Int): Int

    @Query("UPDATE player SET lastCatalogSync = :timestamp WHERE id = 1")
    suspend fun setLastCatalogSync(timestamp: Long)
}
