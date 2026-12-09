package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.DuelResultDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.DuelResultEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelRecord
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class PlayerRepositoryImpl @Inject constructor(
    private val playerDao: PlayerDao,
    private val duelResultDao: DuelResultDao,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
) : PlayerRepository {

    override fun observePlayer(): Flow<Player> {
        // filterNotNull : la ligne existe toujours (créée avec la base), on écarte juste le type nullable.
        // map : à chaque changement de la table `player`, on convertit la ligne en Player.
        return playerDao.observePlayer().filterNotNull().map { playerEntity -> playerFrom(playerEntity) }
    }

    private fun playerFrom(playerEntity: PlayerEntity): Player {
        val today = LocalDate.now(clock).toString() // format "yyyy-MM-dd", comme en base
        return Player(
            coins = playerEntity.coins,
            isFreePackAvailable = playerEntity.lastFreePackDay != today,
        )
    }

    override fun observeDuelRecord(): Flow<DuelRecord> {
        return duelResultDao.observeDuelRecord()
    }

    override suspend fun saveDuelResult(finalState: DuelState, outcome: DuelOutcome, coinsEarned: Int) {
        // Transaction : impossible d'avoir les pièces sans la ligne d'historique (ou l'inverse).
        transactionRunner.runInTransaction {
            playerDao.addCoins(coinsEarned)
            duelResultDao.insertResult(
                DuelResultEntity(
                    playerScore = finalState.playerScore,
                    computerScore = finalState.computerScore,
                    outcome = outcome.name,
                    coinsEarned = coinsEarned,
                    playedAt = clock.millis(),
                ),
            )
        }
    }
}
