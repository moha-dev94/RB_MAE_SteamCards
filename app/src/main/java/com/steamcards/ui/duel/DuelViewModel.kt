package com.steamcards.ui.duel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.data.repository.PlayerRepository
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import com.steamcards.domain.rules.DuelEngine
import com.steamcards.domain.rules.QuestionGenerator
import com.steamcards.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

private const val FEEDBACK_DURATION_MS = 1_200L

data class DuelFinalResult(val outcome: DuelOutcome, val coinsEarned: Int)

data class DuelUiState(
    val isLoading: Boolean = true,
    val isTeamInvalid: Boolean = false,
    val question: Question? = null,
    val questionNumber: Int = 0,
    val playerScore: Int = 0,
    val computerScore: Int = 0,
    val chosenAnswer: String? = null,
    val finalResult: DuelFinalResult? = null,
)

@HiltViewModel
class DuelViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectionRepository: CollectionRepository,
    private val catalogRepository: CatalogRepository,
    private val playerRepository: PlayerRepository,
    private val random: Random,
) : ViewModel() {
    private val teamAppIds: List<Int> = readTeamAppIds(savedStateHandle.get<String>(Routes.ARG_APP_IDS))

    private var teamCards: List<GameCard> = emptyList()
    private var albumCards: List<GameCard> = emptyList()
    private var catalog: List<GameCard> = emptyList()
    private var computerTeam: List<GameCard> = emptyList()
    private var plannedCards: List<GameCard> = emptyList()
    private var duelState = DuelState()

    private val _uiState = MutableStateFlow(DuelUiState())
    val uiState: StateFlow<DuelUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            loadCards()
            if (teamCards.size == DuelEngine.TEAM_SIZE && catalog.isNotEmpty()) {
                startDuel()
            } else {
                _uiState.value = _uiState.value.copy(isLoading = false, isTeamInvalid = true)
            }
        }
    }

    private suspend fun loadCards() {
        val ownedCards = collectionRepository.observeAlbum().first()
        val album = ArrayList<GameCard>()
        val team = ArrayList<GameCard>()
        for (ownedCard in ownedCards) {
            album.add(ownedCard.card)
            if (teamAppIds.contains(ownedCard.card.appId)) {
                team.add(ownedCard.card)
            }
        }
        albumCards = album
        teamCards = team
        catalog = catalogRepository.getCatalog()
    }

    fun onReplay() {
        startDuel()
    }

    fun onAnswer(answer: String) {
        val state = _uiState.value
        val question = state.question
        if (question == null) {
            return
        }
        if (state.chosenAnswer != null) {
            return
        }

        duelState = DuelEngine.playRound(duelState, question, answer, computerTeam, random)
        _uiState.value = _uiState.value.copy(
            chosenAnswer = answer,
            playerScore = duelState.playerScore,
            computerScore = duelState.computerScore,
        )

        viewModelScope.launch {
            delay(FEEDBACK_DURATION_MS)
            if (DuelEngine.isFinished(duelState)) {
                finishDuel()
            } else {
                showNextQuestion()
            }
        }
    }

    private fun startDuel() {
        computerTeam = DuelEngine.drawComputerTeam(catalog, random)
        plannedCards = QuestionGenerator.planQuestionCards(teamCards, albumCards, DuelEngine.NB_QUESTIONS, random)
        duelState = DuelState()
        _uiState.value = DuelUiState(isLoading = false)
        showNextQuestion()
    }

    private fun showNextQuestion() {
        val card = plannedCards[duelState.nbAnsweredQuestions % plannedCards.size]
        val question = QuestionGenerator.generate(card, catalog, random)
        _uiState.value = _uiState.value.copy(
            question = question,
            questionNumber = duelState.nbAnsweredQuestions + 1,
            chosenAnswer = null,
        )
    }

    private suspend fun finishDuel() {
        val outcome = DuelEngine.outcomeOf(duelState)
        val coinsEarned = DuelEngine.coinsFor(outcome)
        playerRepository.saveDuelResult(duelState, outcome, coinsEarned)
        _uiState.value = _uiState.value.copy(finalResult = DuelFinalResult(outcome, coinsEarned))
    }

    private fun readTeamAppIds(route: String?): List<Int> {
        val appIds = ArrayList<Int>()
        if (route == null) {
            return appIds
        }
        for (part in route.split(",")) {
            val appId = part.toIntOrNull()
            if (appId != null) {
                appIds.add(appId)
            }
        }
        return appIds
    }
}
