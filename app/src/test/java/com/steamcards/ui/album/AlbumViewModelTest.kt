package com.steamcards.ui.album

import com.steamcards.MainDispatcherRule
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.fake.FakeCatalogRepository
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
    private val catalogRepository = FakeCatalogRepository()

    private fun createViewModel() = AlbumViewModel(collectionRepository, catalogRepository)

    private val legendaryCard = OwnedCard(sampleCard(appId = 730, rarity = Rarity.LEGENDARY), quantity = 2)
    private val commonCard = OwnedCard(sampleCard(appId = 10, rarity = Rarity.COMMON), quantity = 1)
    private val otherCommonCard = OwnedCard(sampleCard(appId = 20, rarity = Rarity.COMMON), quantity = 1)

    @Test
    fun loadingUntilFirstReadThenShowsAllCards() = runTest {
        collectionRepository.album.value = listOf(legendaryCard, commonCard)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isLoading)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(listOf(legendaryCard, commonCard), viewModel.uiState.value.visibleCards)
        assertEquals(2, viewModel.uiState.value.visibleCards.first().quantity) // le doublon garde sa quantité
    }

    @Test
    fun rarityFilter_showsOnlyThatRarity_andAllResetsIt() = runTest {
        collectionRepository.album.value = listOf(legendaryCard, commonCard, otherCommonCard)
        val viewModel = createViewModel()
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
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allCards.isEmpty())

        collectionRepository.album.value = listOf(commonCard) // un paquet vient d'être ouvert
        advanceUntilIdle()

        assertEquals(listOf(commonCard), viewModel.uiState.value.allCards)
    }

    @Test
    fun search_keepsOnlyMatchingNames_ignoringCase() = runTest {
        val hades = OwnedCard(sampleCard(appId = 1, name = "Hades"), quantity = 1)
        val hadesTwo = OwnedCard(sampleCard(appId = 2, name = "Hades II"), quantity = 1)
        val celeste = OwnedCard(sampleCard(appId = 3, name = "Celeste"), quantity = 1)
        collectionRepository.album.value = listOf(hades, hadesTwo, celeste)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("hAdEs")
        assertEquals(listOf(hades, hadesTwo), viewModel.uiState.value.visibleCards)

        viewModel.onSearchQueryChanged("") // croix « Effacer »
        assertEquals(3, viewModel.uiState.value.visibleCards.size)
    }

    @Test
    fun sortOrders() = runTest {
        val weakLegendary = OwnedCard(sampleCard(appId = 1, name = "Zelda", rarity = Rarity.LEGENDARY, power = 40), 1)
        val strongCommon = OwnedCard(sampleCard(appId = 2, name = "Celeste", rarity = Rarity.COMMON, power = 95), 1)
        val rare = OwnedCard(sampleCard(appId = 3, name = "Hades", rarity = Rarity.RARE, power = 70), 1)
        collectionRepository.album.value = listOf(weakLegendary, strongCommon, rare)
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onSortOrderSelected(AlbumSort.NAME)
        assertEquals(listOf(strongCommon, rare, weakLegendary), viewModel.uiState.value.visibleCards)

        viewModel.onSortOrderSelected(AlbumSort.POWER)
        assertEquals(listOf(strongCommon, rare, weakLegendary), viewModel.uiState.value.visibleCards)

        viewModel.onSortOrderSelected(AlbumSort.RARITY)
        assertEquals(listOf(weakLegendary, rare, strongCommon), viewModel.uiState.value.visibleCards)

        viewModel.onSortOrderSelected(AlbumSort.POPULARITY) // l'ordre de la base
        assertEquals(listOf(weakLegendary, strongCommon, rare), viewModel.uiState.value.visibleCards)
    }

    @Test
    fun progress_countsOwnedAndCatalogGamesByRarity() = runTest {
        collectionRepository.album.value = listOf(legendaryCard, commonCard, otherCommonCard)
        catalogRepository.nbGamesByRarity.value = mapOf(Rarity.LEGENDARY to 100, Rarity.COMMON to 3250)
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3350, state.nbGamesInCatalog)
        assertEquals(1, state.nbOwnedOfRarity(Rarity.LEGENDARY)) // le doublon compte une seule fois
        assertEquals(2, state.nbOwnedOfRarity(Rarity.COMMON))
        assertEquals(100, state.nbGamesOfRarity(Rarity.LEGENDARY))
        assertEquals(0, state.nbGamesOfRarity(Rarity.EPIC)) // aucune Épique encore téléchargée
    }
}
