package com.steamcards.ui.album

import com.steamcards.MainDispatcherRule
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.fake.FakeCollectionRepository
import com.steamcards.fake.FakePlayerRepository
import com.steamcards.fake.sampleCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class AlbumViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val collectionRepository = FakeCollectionRepository(FakePlayerRepository())

    private val legendaryCard = OwnedCard(sampleCard(appId = 730, rarity = Rarity.LEGENDARY), quantity = 2)
    private val commonCard = OwnedCard(sampleCard(appId = 10, rarity = Rarity.COMMON), quantity = 1)
    private val otherCommonCard = OwnedCard(sampleCard(appId = 20, rarity = Rarity.COMMON), quantity = 1)

    @Test
    fun loadingUntilFirstReadThenShowsAllCards() = runTest {
        collectionRepository.album.value = listOf(legendaryCard, commonCard)
        val viewModel = AlbumViewModel(collectionRepository)
        assertTrue(viewModel.uiState.value.isLoading)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(legendaryCard, commonCard), viewModel.uiState.value.visibleCards)
        assertEquals(2, viewModel.uiState.value.visibleCards.first().quantity) // le doublon garde sa quantité
    }

    @Test
    fun rarityFilter_showsOnlyThatRarity_andAllResetsIt() = runTest {
        collectionRepository.album.value = listOf(legendaryCard, commonCard, otherCommonCard)
        val viewModel = AlbumViewModel(collectionRepository)
        advanceUntilIdle()

        viewModel.onRarityFilterSelected(Rarity.COMMON)
        assertEquals(listOf(commonCard, otherCommonCard), viewModel.uiState.value.visibleCards)

        viewModel.onRarityFilterSelected(Rarity.EPIC)
        assertTrue(viewModel.uiState.value.visibleCards.isEmpty())

        viewModel.onRarityFilterSelected(null) // « Toutes »
        assertEquals(3, viewModel.uiState.value.visibleCards.size)
    }

    @Test
    fun newCards_appearWithoutReloading() = runTest {
        val viewModel = AlbumViewModel(collectionRepository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allCards.isEmpty())

        collectionRepository.album.value = listOf(commonCard) // un paquet vient d'être ouvert
        advanceUntilIdle()

        assertEquals(listOf(commonCard), viewModel.uiState.value.allCards)
    }
}
