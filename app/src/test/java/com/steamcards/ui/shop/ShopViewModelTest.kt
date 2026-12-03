package com.steamcards.ui.shop

import com.steamcards.MainDispatcherRule
import com.steamcards.R
import com.steamcards.domain.model.PackPayment
import com.steamcards.fake.FakeCollectionRepository
import com.steamcards.fake.FakePlayerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class ShopViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val playerRepository = FakePlayerRepository()
    private val collectionRepository = FakeCollectionRepository(playerRepository)

    private fun createViewModel() = ShopViewModel(collectionRepository, playerRepository)

    @Test
    fun freePack_canBeOpenedOnlyOncePerDay() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.packState is PackState.Opened)
        assertFalse(viewModel.uiState.value.isFreePackAvailable)

        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertEquals(PackState.Error(R.string.shop_free_pack_taken, canRetry = false), viewModel.uiState.value.packState)
        assertEquals(listOf(PackPayment.FREE), collectionRepository.payments) // le 2e clic n'a rien demandé
    }

    @Test
    fun buyingPack_debitsCoins() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 250)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()

        assertEquals(150, viewModel.uiState.value.coins)
        assertTrue(viewModel.uiState.value.packState is PackState.Opened)
    }

    @Test
    fun notEnoughCoins_showsMessageWithoutCallingRepository() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 40)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()

        assertEquals(PackState.Error(R.string.shop_not_enough_coins, canRetry = false), viewModel.uiState.value.packState)
        assertTrue(collectionRepository.payments.isEmpty())
    }

    @Test
    fun networkError_showsErrorThenRetryWorks() = runTest {
        collectionRepository.isNetworkAvailable = false
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertEquals(PackState.Error(R.string.shop_network_error, canRetry = true), viewModel.uiState.value.packState)
        assertTrue(viewModel.uiState.value.isFreePackAvailable) // rien n'a été consommé

        collectionRepository.isNetworkAvailable = true
        viewModel.onRetry()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.packState is PackState.Opened)
        assertEquals(listOf(PackPayment.FREE, PackPayment.FREE), collectionRepository.payments) // même paiement réessayé
    }

    @Test
    fun eachOpenedPack_hasANewNumber() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 500)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()
        val firstPack = viewModel.uiState.value.packState as PackState.Opened
        viewModel.onBuyPack()
        advanceUntilIdle()
        val secondPack = viewModel.uiState.value.packState as PackState.Opened

        assertEquals(firstPack.packNumber + 1, secondPack.packNumber)
    }
}
