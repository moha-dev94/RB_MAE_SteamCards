package com.steamcards.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.steamcards.MainDispatcherRule
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import com.steamcards.fake.FakeCatalogRepository
import com.steamcards.fake.FakeCollectionRepository
import com.steamcards.fake.FakePlayerRepository
import com.steamcards.fake.sampleCard
import com.steamcards.ui.navigation.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalogRepository = FakeCatalogRepository()
    private val playerRepository = FakePlayerRepository()
    private val collectionRepository = FakeCollectionRepository(playerRepository)

    /** Simule ce que fait Navigation : l'argument de la route "detail/{appId}" est rangé dans le SavedStateHandle. */
    private fun createViewModel(appId: Int?) = DetailViewModel(
        savedStateHandle = SavedStateHandle(if (appId == null) emptyMap() else mapOf(Routes.ARG_APP_ID to appId)),
        catalogRepository = catalogRepository,
        collectionRepository = collectionRepository,
    )

    @Test
    fun knownGame_isShown() = runTest {
        val card = sampleCard(appId = 730, name = "Counter-Strike 2")
        catalogRepository.games.value = mapOf(730 to card)

        val viewModel = createViewModel(appId = 730)
        assertEquals(DetailUiState(isLoading = true, card = null), viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(DetailUiState(isLoading = false, card = card), viewModel.uiState.value)
    }

    @Test
    fun unknownGame_isNotFound() = runTest {
        val viewModel = createViewModel(appId = 999)
        advanceUntilIdle()

        assertEquals(DetailUiState(isLoading = false, card = null), viewModel.uiState.value)
    }

    @Test
    fun missingArgument_isNotFound() = runTest {
        val viewModel = createViewModel(appId = null)

        assertEquals(DetailUiState(isLoading = false, card = null), viewModel.uiState.value)
    }

    @Test
    fun sellDuplicate_removesOneCopyAndCreditsCoins() = runTest {
        val card = sampleCard(appId = 730, rarity = Rarity.RARE)
        catalogRepository.games.value = mapOf(730 to card)
        collectionRepository.album.value = listOf(OwnedCard(card, quantity = 3))
        val viewModel = createViewModel(appId = 730)
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.quantity)

        viewModel.onSellDuplicate()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.quantity)
        assertEquals(CardRules.STARTING_COINS + CardRules.SELL_PRICE_RARE, playerRepository.player.value.coins)
    }

    @Test
    fun lastCopy_cannotBeSold() = runTest {
        val card = sampleCard(appId = 730, rarity = Rarity.RARE)
        catalogRepository.games.value = mapOf(730 to card)
        collectionRepository.album.value = listOf(OwnedCard(card, quantity = 1))
        val viewModel = createViewModel(appId = 730)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.canSellDuplicate)

        viewModel.onSellDuplicate()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.quantity)
        assertEquals(CardRules.STARTING_COINS, playerRepository.player.value.coins)
    }
}
