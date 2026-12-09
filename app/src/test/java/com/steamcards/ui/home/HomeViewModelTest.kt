package com.steamcards.ui.home

import com.steamcards.MainDispatcherRule
import com.steamcards.domain.model.DuelRecord
import com.steamcards.domain.rules.CardRules
import com.steamcards.fake.FakeCatalogRepository
import com.steamcards.fake.FakeCollectionRepository
import com.steamcards.fake.FakePlayerRepository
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
    fun morePages_areDownloadedOnlyOnceTheCatalogIsReady() = runTest {
        catalogRepository.nextResult = Result.failure(IOException("Pas de réseau"))
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(0, catalogRepository.downloadMissingPagesCallCount) // pas de première page : on n'essaie pas la suite

        catalogRepository.nextResult = Result.success(Unit)
        viewModel.onRetry()
        advanceUntilIdle()
        viewModel.onRetry() // un 2e « Réessayer » ne relance pas un 2e téléchargement
        advanceUntilIdle()

        assertEquals(1, catalogRepository.downloadMissingPagesCallCount)
    }

    @Test
    fun catalogSize_followsDownloadedPages() = runTest {
        catalogRepository.nbGames.value = 1000
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(1000, viewModel.uiState.value.nbGames)

        catalogRepository.nbGames.value = 2000 // une nouvelle page vient d'arriver
        advanceUntilIdle()

        assertEquals(2000, viewModel.uiState.value.nbGames)
    }

    @Test
    fun showsPlayerStatsAndFollowsChanges() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(CardRules.STARTING_COINS, viewModel.uiState.value.coins)

        playerRepository.player.value = playerRepository.player.value.copy(coins = 230, nbFreePacksLeft = 0)
        collectionRepository.nbCards.value = 12
        playerRepository.duelRecord.value = DuelRecord(wins = 3, losses = 1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(230, state.coins)
        assertEquals(false, state.isFreePackAvailable)
        assertEquals(12, state.nbCards)
        assertEquals(3, state.wins)
        assertEquals(1, state.losses)
    }
}
