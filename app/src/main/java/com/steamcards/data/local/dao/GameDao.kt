package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.RarityCountRow
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT COUNT(*) FROM games")
    suspend fun countGames(): Int

    @Query("SELECT COUNT(*) FROM games")
    fun observeNbGames(): Flow<Int>

    @Query("SELECT rarity, COUNT(*) AS nbGames FROM games GROUP BY rarity")
    fun observeNbGamesByRarity(): Flow<List<RarityCountRow>>

    @Query("SELECT COUNT(*) FROM games WHERE popularityRank > :minRank AND popularityRank <= :maxRank")
    suspend fun countGamesBetweenRanks(minRank: Int, maxRank: Int): Int

    @Query("SELECT * FROM games ORDER BY popularityRank")
    suspend fun getAllGames(): List<GameEntity>

    @Query("SELECT * FROM games WHERE appId = :appId")
    fun observeGame(appId: Int): Flow<GameEntity?>

    @Upsert
    suspend fun upsertGames(games: List<GameEntity>)

    @Query(
        "UPDATE games SET shortDescription = :shortDescription, headerImageUrl = :headerImageUrl " +
            "WHERE appId = :appId",
    )
    suspend fun updateStoreDetails(appId: Int, shortDescription: String, headerImageUrl: String)
}
