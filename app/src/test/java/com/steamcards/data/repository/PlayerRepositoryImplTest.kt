package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.DuelResultDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.DuelResultEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class PlayerRepositoryImplTest {
    private val playerDao = mock<PlayerDao>()
    private val duelResultDao = mock<DuelResultDao>()
    private val transactionRunner = object : TransactionRunner {
        override suspend fun runInTransaction(block: suspend () -> Unit) = block()
    }
    private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC)
    private val currentAccount = CurrentAccount().apply { username = "rafael" }
    private val repository = PlayerRepositoryImpl(playerDao, duelResultDao, transactionRunner, currentAccount, fixedClock)

    @Test
    fun freePacks_areFullInANewPeriodAndCountedInTheCurrentOne() = runTest {
        val currentPeriod = CardRules.freePackPeriodAt(fixedClock.millis())

        whenever(playerDao.observePlayer("rafael")).thenReturn(
            flowOf(PlayerEntity(username = "rafael", coins = 100, freePackPeriod = currentPeriod - 1, nbFreePacksTaken = 5, lastCatalogSync = 0)),
        )
        assertEquals(5, repository.observePlayer().first().nbFreePacksLeft)

        whenever(playerDao.observePlayer("rafael")).thenReturn(
            flowOf(PlayerEntity(username = "rafael", coins = 100, freePackPeriod = currentPeriod, nbFreePacksTaken = 2, lastCatalogSync = 0)),
        )
        val player = repository.observePlayer().first()
        assertEquals(3, player.nbFreePacksLeft)
        assertEquals(Instant.parse("2026-11-30T12:10:00Z").toEpochMilli(), player.nextFreePacksAt)

        whenever(playerDao.observePlayer("rafael")).thenReturn(
            flowOf(PlayerEntity(username = "rafael", coins = 100, freePackPeriod = currentPeriod, nbFreePacksTaken = 5, lastCatalogSync = 0)),
        )
        assertEquals(false, repository.observePlayer().first().isFreePackAvailable)
    }

    @Test
    fun duelResult_creditsCoinsAndSavesHistory() = runTest {
        repository.saveDuelResult(DuelState(playerScore = 280, computerScore = 150), DuelOutcome.WIN, coinsEarned = 100)

        verify(playerDao).addCoins("rafael", 100)
        verify(duelResultDao).insertResult(
            DuelResultEntity(
                username = "rafael",
                playerScore = 280,
                computerScore = 150,
                outcome = "WIN",
                coinsEarned = 100,
                playedAt = fixedClock.millis(),
            ),
        )
    }
}
