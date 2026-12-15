package com.steamcards.data.repository

import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelRecord
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.Player
import kotlinx.coroutines.flow.Flow

interface PlayerRepository {
    fun observePlayer(): Flow<Player>

    fun observeDuelRecord(): Flow<DuelRecord>

    suspend fun saveDuelResult(finalState: DuelState, outcome: DuelOutcome, coinsEarned: Int)
}
