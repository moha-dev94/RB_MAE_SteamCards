package com.ludotheque.data.repository

import com.ludotheque.data.local.TransactionRunner
import com.ludotheque.data.local.dao.DuelResultDao
import com.ludotheque.data.local.dao.PlayerDao
import com.ludotheque.data.local.entity.DuelResultEntity
import com.ludotheque.data.local.entity.PlayerEntity
import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.DuelState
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
    private val repository = PlayerRepositoryImpl(playerDao, duelResultDao, transactionRunner, fixedClock)

    @Test
    fun freePack_isAvailableUnlessTakenToday() = runTest {
        whenever(playerDao.observePlayer()).thenReturn(
            flowOf(PlayerEntity(coins = 100, lastFreePackDay = "2026-11-29", lastCatalogSync = 0)),
        )
        assertEquals(true, repository.observePlayer().first().isFreePackAvailable)

        whenever(playerDao.observePlayer()).thenReturn(
            flowOf(PlayerEntity(coins = 100, lastFreePackDay = "2026-11-30", lastCatalogSync = 0)),
        )
        assertEquals(false, repository.observePlayer().first().isFreePackAvailable)
    }

    @Test
    fun duelResult_creditsCoinsAndSavesHistory() = runTest {
        repository.saveDuelResult(DuelState(playerScore = 280, computerScore = 150), DuelOutcome.WIN, coinsEarned = 100)

        verify(playerDao).addCoins(100)
        verify(duelResultDao).insertResult(
            DuelResultEntity(
                playerScore = 280,
                computerScore = 150,
                outcome = "WIN",
                coinsEarned = 100,
                playedAt = fixedClock.millis(),
            ),
        )
    }
}
