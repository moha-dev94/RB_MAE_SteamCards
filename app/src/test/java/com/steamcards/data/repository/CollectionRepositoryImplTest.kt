package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.OwnedCardDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.remote.SteamStoreApi
import com.steamcards.data.remote.dto.StoreAppDataDto
import com.steamcards.data.remote.dto.StoreAppDetailsDto
import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import com.steamcards.fake.sampleCard
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random

class CollectionRepositoryImplTest {
    private val steamStoreApi = mock<SteamStoreApi>()
    private val gameDao = mock<GameDao>()
    private val ownedCardDao = mock<OwnedCardDao>()
    private val playerDao = mock<PlayerDao> {
        on { spendCoins(any(), any()) } doReturn 1
        on { takeFreePack(any(), any(), any()) } doReturn 1
    }

    private val transactionRunner = object : TransactionRunner {
        override suspend fun runInTransaction(block: suspend () -> Unit) = block()
    }

    private val currentAccount = CurrentAccount().apply { username = "rafael" }

    private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC)

    private fun repository() = CollectionRepositoryImpl(
        steamStoreApi, gameDao, ownedCardDao, playerDao, transactionRunner, currentAccount, fixedClock, Random(seed = 1),
    )

    @Test
    fun storeFailure_nothingIsPaidNorAdded() = runTest {
        givenCatalog(730, 570)
        whenever(steamStoreApi.getAppDetails(any())).thenAnswer { throw IOException("Pas de réseau") }

        val result = repository().openPack(PackPayment.COINS)

        assertTrue(result.isFailure)
        verify(playerDao, never()).spendCoins(any(), any())
        verify(ownedCardDao, never()).addCard(any(), any(), any())
    }

    @Test
    fun gameUnavailableOnStore_nothingIsPaid() = runTest {
        givenCatalog(730)
        whenever(steamStoreApi.getAppDetails(730)).thenReturn(mapOf("730" to StoreAppDetailsDto(success = false)))

        val result = repository().openPack(PackPayment.FREE)

        assertTrue(result.exceptionOrNull() is CardsUnavailableException)
        verify(playerDao, never()).takeFreePack(any(), any(), any())
    }

    @Test
    fun success_paysOnceAndAddsFiveCards() = runTest {
        givenCatalog(730, 570)
        givenStoreDetails(730, 570)

        val result = repository().openPack(PackPayment.COINS)

        assertEquals(5, result.getOrNull()?.size)
        verify(playerDao).spendCoins("rafael", 100)
        verify(ownedCardDao, times(5)).addCard(any(), any(), any())
    }

    @Test
    fun bigPack_paysItsPriceAndAddsTenCards() = runTest {
        givenCatalog(730, 570)
        givenStoreDetails(730, 570)

        val result = repository().openPack(PackPayment.BIG)

        assertEquals(10, result.getOrNull()?.size)
        verify(playerDao).spendCoins("rafael", CardRules.BIG_PACK_PRICE)
        verify(ownedCardDao, times(10)).addCard(any(), any(), any())
    }

    @Test
    fun duplicate_isAddedTwiceSoQuantityGrows() = runTest {
        givenCatalog(730)
        givenStoreDetails(730)

        repository().openPack(PackPayment.COINS)

        verify(ownedCardDao, times(5)).addCard("rafael", 730, fixedClock.millis())
        verify(steamStoreApi, times(1)).getAppDetails(730)
    }

    @Test
    fun freePack_usesCurrentTenMinutePeriod() = runTest {
        givenCatalog(730)
        givenStoreDetails(730)

        repository().openPack(PackPayment.FREE)

        verify(playerDao).takeFreePack("rafael", CardRules.freePackPeriodAt(fixedClock.millis()), CardRules.FREE_PACKS_PER_PERIOD)
        verify(playerDao, never()).spendCoins(any(), any())
    }

    @Test
    fun refusedPayment_addsNoCard() = runTest {
        givenCatalog(730)
        givenStoreDetails(730)
        whenever(playerDao.spendCoins(any(), any())).thenReturn(0)

        val result = repository().openPack(PackPayment.COINS)

        assertTrue(result.exceptionOrNull() is PaymentRefusedException)
        verify(ownedCardDao, never()).addCard(any(), any(), any())
        verify(gameDao, never()).updateStoreDetails(any(), any(), any())
    }

    @Test
    fun storeDescription_isHtmlDecodedBeforeSaving() = runTest {
        givenCatalog(730)
        whenever(steamStoreApi.getAppDetails(730)).thenReturn(
            mapOf("730" to StoreAppDetailsDto(true, StoreAppDataDto("Tom &amp; Jerry", "https://exemple/730.jpg"))),
        )

        val cards = repository().openPack(PackPayment.COINS).getOrNull()

        assertEquals("Tom & Jerry", cards?.first()?.shortDescription)
        verify(gameDao).updateStoreDetails(730, "Tom & Jerry", "https://exemple/730.jpg")
    }

    @Test
    fun sellDuplicate_removesOneCopyAndCreditsTheRarityPrice() = runTest {
        whenever(ownedCardDao.removeOneDuplicate("rafael", 730)).thenReturn(1)

        val isSold = repository().sellDuplicate(sampleCard(appId = 730, rarity = Rarity.EPIC))

        assertTrue(isSold)
        verify(playerDao).addCoins("rafael", CardRules.SELL_PRICE_EPIC)
    }

    @Test
    fun lastCopy_isNotSoldAndNoCoinIsCredited() = runTest {
        whenever(ownedCardDao.removeOneDuplicate("rafael", 730)).thenReturn(0)

        val isSold = repository().sellDuplicate(sampleCard(appId = 730, rarity = Rarity.EPIC))

        assertFalse(isSold)
        verify(playerDao, never()).addCoins(any(), any())
    }

    private suspend fun givenCatalog(vararg appIds: Int) {
        whenever(gameDao.getAllGames()).thenReturn(
            appIds.map { appId ->
                GameEntity(appId, "Jeu $appId", "Studio", "", 500, "COMMON", 50, null, null)
            },
        )
    }

    private suspend fun givenStoreDetails(vararg appIds: Int) {
        appIds.forEach { appId ->
            whenever(steamStoreApi.getAppDetails(appId)).thenReturn(
                mapOf(appId.toString() to StoreAppDetailsDto(true, StoreAppDataDto("Description $appId", "https://exemple/$appId.jpg"))),
            )
        }
    }
}
