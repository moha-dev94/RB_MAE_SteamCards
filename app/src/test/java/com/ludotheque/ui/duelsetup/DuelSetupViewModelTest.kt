package com.ludotheque.ui.duelsetup

import com.ludotheque.MainDispatcherRule
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.fake.FakeCollectionRepository
import com.ludotheque.fake.FakePlayerRepository
import com.ludotheque.fake.sampleCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class DuelSetupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val collectionRepository = FakeCollectionRepository(FakePlayerRepository())

    private fun givenAlbum(vararg powers: Int) {
        collectionRepository.album.value = powers.mapIndexed { index, power ->
            OwnedCard(sampleCard(appId = index + 1, power = power), quantity = 1)
        }
    }

    @Test
    fun selectingThreeCards_enablesDuel_andSumsPower() = runTest {
        givenAlbum(10, 20, 30, 40)
        val viewModel = DuelSetupViewModel(collectionRepository)
        advanceUntilIdle()

        listOf(1, 2, 3).forEach(viewModel::onCardToggled)

        assertTrue(viewModel.uiState.value.canStartDuel)
        assertEquals(60, viewModel.uiState.value.teamPower)
    }

    @Test
    fun fourthCard_isIgnored_andTouchingAgainDeselects() = runTest {
        givenAlbum(10, 20, 30, 40)
        val viewModel = DuelSetupViewModel(collectionRepository)
        advanceUntilIdle()

        listOf(1, 2, 3, 4).forEach(viewModel::onCardToggled)
        assertEquals(listOf(1, 2, 3), viewModel.uiState.value.selectedAppIds)

        viewModel.onCardToggled(2)
        assertEquals(listOf(1, 3), viewModel.uiState.value.selectedAppIds)
        assertFalse(viewModel.uiState.value.canStartDuel)
    }

    @Test
    fun albumWithLessThanThreeCards_cannotDuel() = runTest {
        givenAlbum(10, 20)
        val viewModel = DuelSetupViewModel(collectionRepository)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasEnoughCards)
    }
}
