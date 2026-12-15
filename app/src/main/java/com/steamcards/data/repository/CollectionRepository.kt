package com.steamcards.data.repository

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.PackPayment
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun observeAlbum(): Flow<List<OwnedCard>>

    fun observeNbCards(): Flow<Int>

    suspend fun openPack(payment: PackPayment): Result<List<GameCard>>

    fun observeQuantity(appId: Int): Flow<Int>

    suspend fun sellDuplicate(card: GameCard): Boolean
}
