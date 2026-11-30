package com.ludotheque.ui.duel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ludotheque.data.repository.CatalogRepository
import com.ludotheque.data.repository.CollectionRepository
import com.ludotheque.data.repository.PlayerRepository
import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.DuelState
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Question
import com.ludotheque.domain.rules.DuelEngine
import com.ludotheque.domain.rules.QuestionGenerator
import com.ludotheque.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

/** Temps pendant lequel la bonne / mauvaise réponse reste affichée en vert / rouge. */
private const val FEEDBACK_DURATION_MILLIS = 1_200L

/** Résultat affiché dans la boîte de dialogue de fin de duel. */
data class DuelFinalResult(val outcome: DuelOutcome, val coinsEarned: Int)

data class DuelUiState(
    val isLoading: Boolean = true,
    /** true si les cartes de la route ne sont plus dans l'album (cas anormal). */
    val isTeamInvalid: Boolean = false,
    val question: Question? = null,
    /** Numéro de la question affichée, de 1 à 5. */
    val questionNumber: Int = 0,
    val playerScore: Int = 0,
    val computerScore: Int = 0,
    /** Réponse choisie pour la question en cours ; null tant que le joueur n'a pas répondu. */
    val chosenAnswer: String? = null,
    /** Non null quand le duel est terminé : l'écran affiche alors la boîte de dialogue. */
    val finalResult: DuelFinalResult? = null,
)

/**
 * ViewModel du duel : enchaîne les 5 questions, applique les règles de DuelEngine,
 * puis enregistre le résultat et les pièces gagnées.
 */
@HiltViewModel
class DuelViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectionRepository: CollectionRepository,
    private val catalogRepository: CatalogRepository,
    private val playerRepository: PlayerRepository,
    private val random: Random,
) : ViewModel() {

    /** La route "duel/730,570,440" contient les 3 cartes choisies, séparées par des virgules. */
    private val teamAppIds: List<Int> = savedStateHandle.get<String>(Routes.ARG_APP_IDS)
        .orEmpty()
        .split(",")
        .mapNotNull { it.toIntOrNull() }

    private var teamCards: List<GameCard> = emptyList()
    private var albumCards: List<GameCard> = emptyList()
    private var catalog: List<GameCard> = emptyList()
    private var computerTeam: List<GameCard> = emptyList()
    private var duelState = DuelState()

    private val _uiState = MutableStateFlow(DuelUiState())
    val uiState: StateFlow<DuelUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            loadCards()
            if (teamCards.size == DuelEngine.TEAM_SIZE && catalog.isNotEmpty()) {
                startDuel()
            } else {
                _uiState.update { it.copy(isLoading = false, isTeamInvalid = true) }
            }
        }
    }

    /** Lit une seule fois l'album et le catalogue dans Room : le duel marche hors ligne. */
    private suspend fun loadCards() {
        albumCards = collectionRepository.observeAlbum().first().map { it.card } // first() : la valeur actuelle
        catalog = catalogRepository.getCatalog()
        teamCards = albumCards.filter { it.appId in teamAppIds }
    }

    /** Bouton « Rejouer » : nouveau duel avec la même équipe, contre une nouvelle équipe de l'ordinateur. */
    fun onReplay() {
        startDuel()
    }

    fun onAnswer(answer: String) {
        val state = _uiState.value
        val question = state.question ?: return
        if (state.chosenAnswer != null) return // une seule réponse par question

        duelState = DuelEngine.playRound(duelState, question, answer, computerTeam, random)
        _uiState.update {
            it.copy(chosenAnswer = answer, playerScore = duelState.playerScore, computerScore = duelState.computerScore)
        }

        viewModelScope.launch {
            delay(FEEDBACK_DURATION_MILLIS) // laisse le temps de voir le retour vert ou rouge
            if (DuelEngine.isFinished(duelState)) finishDuel() else showNextQuestion()
        }
    }

    private fun startDuel() {
        computerTeam = DuelEngine.drawComputerTeam(catalog, random)
        duelState = DuelState()
        _uiState.value = DuelUiState(isLoading = false)
        showNextQuestion()
    }

    private fun showNextQuestion() {
        val question = QuestionGenerator.generate(teamCards, albumCards, catalog, random)
        _uiState.update {
            it.copy(question = question, questionNumber = duelState.answeredQuestions + 1, chosenAnswer = null)
        }
    }

    private suspend fun finishDuel() {
        val outcome = DuelEngine.outcomeOf(duelState)
        val coinsEarned = DuelEngine.coinsFor(outcome)
        playerRepository.saveDuelResult(duelState, outcome, coinsEarned)
        _uiState.update { it.copy(finalResult = DuelFinalResult(outcome, coinsEarned)) }
    }
}
