package com.steamcards.data.repository

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import kotlinx.coroutines.flow.Flow

interface CatalogRepository {
    suspend fun syncCatalogIfNeeded(): Result<Unit>

    suspend fun downloadMissingPages()

    fun observeNbGames(): Flow<Int>

    fun observeNbGamesByRarity(): Flow<Map<Rarity, Int>>

    fun observeGame(appId: Int): Flow<GameCard?>

    suspend fun getCatalog(): List<GameCard>
}
