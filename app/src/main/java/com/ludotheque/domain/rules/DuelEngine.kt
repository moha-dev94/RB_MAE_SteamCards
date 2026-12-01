package com.ludotheque.domain.rules

import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.DuelState
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Question
import kotlin.random.Random

/**
 * Les règles du duel contre l'ordinateur. Kotlin pur et sans état :
 * chaque fonction reçoit l'état actuel et renvoie le nouvel état, ce qui rend les tests très simples.
 */
object DuelEngine {

    const val TEAM_SIZE = 3
    const val NB_QUESTIONS = 5
    const val WIN_REWARD = 100
    const val DRAW_OR_LOSS_REWARD = 30

    /** L'ordinateur reçoit 3 jeux différents, tirés au hasard dans le catalogue. */
    fun drawComputerTeam(catalog: List<GameCard>, random: Random = Random.Default): List<GameCard> =
        catalog.shuffled(random).take(TEAM_SIZE)

    /**
     * Joue une question :
     * - bonne réponse : le joueur marque la puissance de la carte concernée, sinon 0 ;
     * - l'ordinateur a une chance sur deux de marquer la puissance d'une de ses cartes, au hasard.
     */
    fun playRound(
        state: DuelState,
        question: Question,
        chosenAnswer: String,
        computerTeam: List<GameCard>,
        random: Random = Random.Default,
    ): DuelState {
        val playerPoints = if (chosenAnswer == question.correctAnswer) question.card.power else 0
        val computerPoints = if (random.nextBoolean()) computerTeam.random(random).power else 0
        return state.copy(
            playerScore = state.playerScore + playerPoints,
            computerScore = state.computerScore + computerPoints,
            nbAnsweredQuestions = state.nbAnsweredQuestions + 1,
        )
    }

    fun isFinished(state: DuelState): Boolean = state.nbAnsweredQuestions >= NB_QUESTIONS

    fun outcomeOf(state: DuelState): DuelOutcome = when {
        state.playerScore > state.computerScore -> DuelOutcome.WIN
        state.playerScore < state.computerScore -> DuelOutcome.LOSS
        else -> DuelOutcome.DRAW
    }

    /** Victoire : 100 pièces. Défaite ou égalité : 30 pièces, pour que le joueur puisse toujours progresser. */
    fun coinsFor(outcome: DuelOutcome): Int =
        if (outcome == DuelOutcome.WIN) WIN_REWARD else DRAW_OR_LOSS_REWARD
}
