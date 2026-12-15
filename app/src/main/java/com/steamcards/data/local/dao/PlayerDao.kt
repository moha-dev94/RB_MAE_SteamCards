package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.steamcards.data.local.entity.PlayerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlayerIfAbsent(player: PlayerEntity)

    @Query("SELECT * FROM player WHERE username = :username")
    fun observePlayer(username: String): Flow<PlayerEntity?>

    @Query("SELECT * FROM player WHERE username = :username")
    suspend fun getPlayer(username: String): PlayerEntity?

    @Query("UPDATE player SET coins = coins - :amount WHERE username = :username AND coins >= :amount")
    suspend fun spendCoins(username: String, amount: Int): Int

    @Query("UPDATE player SET coins = coins + :amount WHERE username = :username")
    suspend fun addCoins(username: String, amount: Int)

    @Query(
        "UPDATE player SET " +
            "nbFreePacksTaken = CASE WHEN freePackPeriod = :period THEN nbFreePacksTaken + 1 ELSE 1 END, " +
            "freePackPeriod = :period " +
            "WHERE username = :username AND (freePackPeriod != :period OR nbFreePacksTaken < :maxPacks)",
    )
    suspend fun takeFreePack(username: String, period: Long, maxPacks: Int): Int

    @Query("SELECT MAX(lastCatalogSync) FROM player")
    suspend fun getLastCatalogSync(): Long?

    @Query("UPDATE player SET lastCatalogSync = :timestamp")
    suspend fun setLastCatalogSync(timestamp: Long)
}
