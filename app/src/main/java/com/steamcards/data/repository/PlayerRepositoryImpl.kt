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
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import java.time.Clock
import javax.inject.Inject

class PlayerRepositoryImpl @Inject constructor(
    private val playerDao: PlayerDao,
    private val duelResultDao: DuelResultDao,
    private val transactionRunner: TransactionRunner,
    private val currentAccount: CurrentAccount,
    private val clock: Clock,
) : PlayerRepository {
    override fun observePlayer(): Flow<Player> {
        return combine(playerDao.observePlayer(currentAccount.username).filterNotNull(), newPeriodTicks()) { playerEntity, _ ->
            playerFrom(playerEntity)
        }
    }

    private fun newPeriodTicks(): Flow<Long> {
        return flow {
            while (true) {
                val now = clock.millis()
                emit(CardRules.freePackPeriodAt(now))
                delay(CardRules.nextFreePacksAt(now) - now)
            }
        }
    }

    private fun playerFrom(playerEntity: PlayerEntity): Player {
        val now = clock.millis()
        val nbFreePacksLeft = CardRules.nbFreePacksLeft(
            periodOfLastFreePack = playerEntity.freePackPeriod,
            nbFreePacksTaken = playerEntity.nbFreePacksTaken,
            currentPeriod = CardRules.freePackPeriodAt(now),
        )
        return Player(
            coins = playerEntity.coins,
            nbFreePacksLeft = nbFreePacksLeft,
            nextFreePacksAt = CardRules.nextFreePacksAt(now),
        )
    }

    override fun observeDuelRecord(): Flow<DuelRecord> {
        return duelResultDao.observeDuelRecord(currentAccount.username)
    }

    override suspend fun saveDuelResult(finalState: DuelState, outcome: DuelOutcome, coinsEarned: Int) {
        transactionRunner.runInTransaction {
            playerDao.addCoins(currentAccount.username, coinsEarned)
            duelResultDao.insertResult(
                DuelResultEntity(
                    username = currentAccount.username,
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
