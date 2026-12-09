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

/** Temps pendant lequel la bonne / mauvaise réponse reste affichée en vert / rouge. */
private const val FEEDBACK_DURATION_MS = 1_200L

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
    private val teamAppIds: List<Int> = readTeamAppIds(savedStateHandle.get<String>(Routes.ARG_APP_IDS))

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
                _uiState.value = _uiState.value.copy(isLoading = false, isTeamInvalid = true)
            }
        }
    }

    /** Lit une seule fois l'album et le catalogue dans Room : le duel marche hors ligne. */
    private suspend fun loadCards() {
        val ownedCards = collectionRepository.observeAlbum().first() // first() : la valeur actuelle, une seule fois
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

    /** Bouton « Rejouer » : nouveau duel avec la même équipe, contre une nouvelle équipe de l'ordinateur. */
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
            return // une seule réponse par question
        }

        duelState = DuelEngine.playRound(duelState, question, answer, computerTeam, random)
        _uiState.value = _uiState.value.copy(
            chosenAnswer = answer,
            playerScore = duelState.playerScore,
            computerScore = duelState.computerScore,
        )

        viewModelScope.launch {
            delay(FEEDBACK_DURATION_MS) // laisse le temps de voir le retour vert ou rouge
            if (DuelEngine.isFinished(duelState)) {
                finishDuel()
            } else {
                showNextQuestion()
            }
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

    /** Lit "730,570,440" et renvoie [730, 570, 440]. Les morceaux qui ne sont pas des nombres sont ignorés. */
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
