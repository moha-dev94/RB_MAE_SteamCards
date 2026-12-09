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
    private val clock: Clock,
) : PlayerRepository {

    override fun observePlayer(): Flow<Player> {
        // filterNotNull : la ligne existe toujours (créée avec la base), on écarte juste le type nullable.
        // combine : le Player est recalculé quand la ligne change, mais aussi quand une nouvelle période
        // de 10 minutes commence (les paquets gratuits reviennent sans que la base ne change).
        return combine(playerDao.observePlayer().filterNotNull(), newPeriodTicks()) { playerEntity, _ ->
            playerFrom(playerEntity)
        }
    }

    /** Émet une première fois tout de suite, puis au début de chaque nouvelle période de 10 minutes. */
    private fun newPeriodTicks(): Flow<Long> {
        return flow {
            while (true) {
                val now = clock.millis()
                emit(CardRules.freePackPeriodAt(now))
                delay(CardRules.nextFreePacksAt(now) - now) // attend la prochaine période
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
