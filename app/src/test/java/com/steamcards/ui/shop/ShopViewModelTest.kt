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

    /** Vérifie que l'écran affiche l'erreur attendue. */
    private fun assertError(viewModel: ShopViewModel, messageRes: Int, canRetry: Boolean) {
        val state = viewModel.uiState.value
        assertEquals(PackStatus.ERROR, state.packStatus)
        assertEquals(messageRes, state.errorMessageRes)
        assertEquals(canRetry, state.canRetry)
    }

    @Test
    fun freePacks_fiveCanBeOpenedThenNoMore() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        for (i in 1..5) {
            viewModel.onOpenFreePack()
            advanceUntilIdle()
            assertEquals(PackStatus.OPENED, viewModel.uiState.value.packStatus)
        }
        assertEquals(0, viewModel.uiState.value.nbFreePacksLeft)
        assertFalse(viewModel.uiState.value.isFreePackAvailable)

        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertError(viewModel, R.string.shop_free_pack_taken, canRetry = false)
        assertEquals(5, collectionRepository.payments.size) // le 6e clic n'a rien demandé
    }

    @Test
    fun buyingPack_debitsCoins() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 250)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()

        assertEquals(150, viewModel.uiState.value.coins)
        assertEquals(PackStatus.OPENED, viewModel.uiState.value.packStatus)
    }

    @Test
    fun notEnoughCoins_showsMessageWithoutCallingRepository() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 40)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()

        assertError(viewModel, R.string.shop_not_enough_coins, canRetry = false)
        assertTrue(collectionRepository.payments.isEmpty())
    }

    @Test
    fun networkError_showsErrorThenRetryWorks() = runTest {
        collectionRepository.isNetworkAvailable = false
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertError(viewModel, R.string.shop_network_error, canRetry = true)
        assertTrue(viewModel.uiState.value.isFreePackAvailable) // rien n'a été consommé

        collectionRepository.isNetworkAvailable = true
        viewModel.onRetry()
        advanceUntilIdle()
        assertEquals(PackStatus.OPENED, viewModel.uiState.value.packStatus)
        assertEquals(listOf(PackPayment.FREE, PackPayment.FREE), collectionRepository.payments) // même paiement réessayé
    }

    @Test
    fun eachOpenedPack_hasANewNumber() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 500)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyPack()
        advanceUntilIdle()
        val firstPackNumber = viewModel.uiState.value.packNumber
        viewModel.onBuyPack()
        advanceUntilIdle()
        val secondPackNumber = viewModel.uiState.value.packNumber

        assertEquals(firstPackNumber + 1, secondPackNumber)
    }

    @Test
    fun bigPack_debits180CoinsAndGivesTenCards() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 200)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyBigPack()
        advanceUntilIdle()

        assertEquals(20, viewModel.uiState.value.coins)
        assertEquals(10, viewModel.uiState.value.packCards.size)
        assertEquals(listOf(PackPayment.BIG), collectionRepository.payments)
    }

    @Test
    fun bigPack_notEnoughCoins_showsMessageWithoutCallingRepository() = runTest {
        playerRepository.player.value = playerRepository.player.value.copy(coins = 150) // assez pour un Classique, pas pour un Grand
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onBuyBigPack()
        advanceUntilIdle()

        assertError(viewModel, R.string.shop_not_enough_coins, canRetry = false)
        assertTrue(collectionRepository.payments.isEmpty())
    }

    @Test
    fun backToShop_showsTheOffersAgain() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onOpenFreePack()
        advanceUntilIdle()
        assertEquals(PackStatus.OPENED, viewModel.uiState.value.packStatus)

        viewModel.onBackToShop()

        assertEquals(PackStatus.IDLE, viewModel.uiState.value.packStatus)
    }
}
