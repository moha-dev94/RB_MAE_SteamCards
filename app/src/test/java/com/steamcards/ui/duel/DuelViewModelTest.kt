package com.steamcards.ui.duel

import androidx.lifecycle.SavedStateHandle
import com.steamcards.MainDispatcherRule
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.rules.CardRules
import com.steamcards.domain.rules.DuelEngine
import com.steamcards.fake.FakeCatalogRepository
import com.steamcards.fake.FakeCollectionRepository
import com.steamcards.fake.FakePlayerRepository
import com.steamcards.fake.sampleCard
import com.steamcards.ui.navigation.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class DuelViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val playerRepository = FakePlayerRepository()
    private val collectionRepository = FakeCollectionRepository(playerRepository)
    private val catalogRepository = FakeCatalogRepository()

    private val team = listOf(
        sampleCard(1, "Hades", power = 95),
        sampleCard(2, "Celeste", power = 90),
        sampleCard(3, "Terraria", power = 85),
    )

    private fun createViewModel(teamAppIds: String = "1,2,3"): DuelViewModel {
        collectionRepository.album.value = (team + sampleCard(4, "Portal 2")).map { OwnedCard(it, quantity = 1) }
        catalogRepository.games.value = List(20) { sampleCard(100 + it, power = 50) }.associateBy { it.appId }
        return DuelViewModel(
            savedStateHandle = SavedStateHandle(mapOf(Routes.ARG_APP_IDS to teamAppIds)),
            collectionRepository = collectionRepository,
            catalogRepository = catalogRepository,
            playerRepository = playerRepository,
            random = Random(seed = 2026),
        )
    }

    private fun TestScope.answer(viewModel: DuelViewModel, correctly: Boolean): Int {
        val question = checkNotNull(viewModel.uiState.value.question)
        val answer = if (correctly) question.correctAnswer else question.choices.first { it != question.correctAnswer }
        viewModel.onAnswer(answer)
        assertEquals(answer, viewModel.uiState.value.chosenAnswer)
        advanceUntilIdle()
        return if (correctly) question.card.power else 0
    }

    @Test
    fun fullDuel_allCorrect_scoresEveryCardPower_andSavesResult() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        var expectedPlayerScore = 0
        repeat(DuelEngine.NB_QUESTIONS) { index ->
            assertEquals(index + 1, viewModel.uiState.value.questionNumber)
            expectedPlayerScore += answer(viewModel, correctly = true)
        }

        val state = viewModel.uiState.value
        assertEquals(expectedPlayerScore, state.playerScore)
        val result = checkNotNull(state.finalResult)
        assertEquals(DuelEngine.coinsFor(result.outcome), result.coinsEarned)
        assertEquals(1, playerRepository.savedDuels.size)
        assertEquals(CardRules.STARTING_COINS + result.coinsEarned, playerRepository.player.value.coins)
    }

    @Test
    fun fullDuel_allWrong_isLostAndGivesConsolationCoins() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        repeat(DuelEngine.NB_QUESTIONS) { answer(viewModel, correctly = false) }

        val state = viewModel.uiState.value
        assertEquals(0, state.playerScore)
        val expectedOutcome = if (state.computerScore > 0) DuelOutcome.LOSS else DuelOutcome.DRAW
        assertEquals(DuelFinalResult(expectedOutcome, coinsEarned = DuelEngine.DRAW_OR_LOSS_REWARD), state.finalResult)
    }

    @Test
    fun questions_coverTheWholeTeam_andOtherCardsOfTheAlbum() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val askedNames = HashSet<String>()
        repeat(DuelEngine.NB_QUESTIONS) {
            askedNames.add(checkNotNull(viewModel.uiState.value.question).card.name)
            answer(viewModel, correctly = true)
        }

        assertTrue(askedNames.containsAll(team.map { it.name }))
        assertTrue("Portal 2" in askedNames)
    }

    @Test
    fun secondAnswerToSameQuestion_isIgnored() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val question = checkNotNull(viewModel.uiState.value.question)

        viewModel.onAnswer(question.correctAnswer)
        val scoreAfterFirstAnswer = viewModel.uiState.value.playerScore
        viewModel.onAnswer(question.correctAnswer)

        assertEquals(scoreAfterFirstAnswer, viewModel.uiState.value.playerScore)
    }

    @Test
    fun replay_startsANewDuelFromZero() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repeat(DuelEngine.NB_QUESTIONS) { answer(viewModel, correctly = true) }

        viewModel.onReplay()

        val state = viewModel.uiState.value
        assertNull(state.finalResult)
        assertEquals(0, state.playerScore)
        assertEquals(1, state.questionNumber)
    }

    @Test
    fun teamNotInAlbum_isInvalid() = runTest {
        val viewModel = createViewModel(teamAppIds = "1,2,999")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isTeamInvalid)
    }
}
