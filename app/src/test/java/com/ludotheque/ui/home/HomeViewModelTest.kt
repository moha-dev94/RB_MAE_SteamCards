package com.ludotheque.ui.home

import com.ludotheque.MainDispatcherRule
import com.ludotheque.domain.model.DuelRecord
import com.ludotheque.fake.FakeCatalogRepository
import com.ludotheque.fake.FakeCollectionRepository
import com.ludotheque.fake.FakePlayerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalogRepository = FakeCatalogRepository()
    private val playerRepository = FakePlayerRepository()
    private val collectionRepository = FakeCollectionRepository(playerRepository)

    private fun createViewModel() = HomeViewModel(catalogRepository, playerRepository, collectionRepository)

    @Test
    fun startsLoadingThenReady() = runTest {
        val viewModel = createViewModel()
        // Avec StandardTestDispatcher, la synchronisation n'a pas encore tourné : on voit l'état d'attente.
        assertEquals(CatalogStatus.LOADING, viewModel.uiState.value.catalogStatus)

        advanceUntilIdle()

        assertEquals(CatalogStatus.READY, viewModel.uiState.value.catalogStatus)
    }

    @Test
    fun networkError_showsErrorThenRetrySucceeds() = runTest {
        catalogRepository.nextResult = Result.failure(IOException("Pas de réseau"))
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(CatalogStatus.ERROR, viewModel.uiState.value.catalogStatus)

        catalogRepository.nextResult = Result.success(Unit)
        viewModel.onRetry()
        advanceUntilIdle()

        assertEquals(CatalogStatus.READY, viewModel.uiState.value.catalogStatus)
        assertEquals(2, catalogRepository.syncCallCount)
    }

    @Test
    fun showsPlayerStatsAndFollowsChanges() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(100, viewModel.uiState.value.coins)

        playerRepository.player.value = playerRepository.player.value.copy(coins = 230, isFreePackAvailable = false)
        collectionRepository.cardCount.value = 12
        playerRepository.duelRecord.value = DuelRecord(wins = 3, losses = 1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(230, state.coins)
        assertEquals(false, state.isFreePackAvailable)
        assertEquals(12, state.cardCount)
        assertEquals(3, state.wins)
        assertEquals(1, state.losses)
    }
}
