package com.steamcards.domain.rules

import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import kotlin.random.Random

/**
 * Les règles du duel contre l'ordinateur. Kotlin pur et sans état :
 * chaque fonction reçoit l'état actuel et renvoie le nouvel état, ce qui rend les tests très simples.
 */
object DuelEngine {

    const val TEAM_SIZE = 3
    const val NB_QUESTIONS = 5
    const val WIN_REWARD = 150
    const val DRAW_OR_LOSS_REWARD = 50

    /** L'ordinateur reçoit 3 jeux différents, tirés au hasard dans le catalogue. */
    fun drawComputerTeam(catalog: List<GameCard>, random: Random = Random.Default): List<GameCard> {
        // On retire chaque jeu tiré de la liste : il ne peut donc pas sortir deux fois.
        val remainingGames = ArrayList<GameCard>(catalog)
        val team = ArrayList<GameCard>()
        while (team.size < TEAM_SIZE && remainingGames.isNotEmpty()) {
            val index = random.nextInt(remainingGames.size)
            team.add(remainingGames.removeAt(index))
        }
        return team
    }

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
        var playerPoints = 0
        if (chosenAnswer == question.correctAnswer) {
            playerPoints = question.card.power
        }

        var computerPoints = 0
        if (random.nextBoolean()) {
            val index = random.nextInt(computerTeam.size)
            computerPoints = computerTeam[index].power
        }

        return DuelState(
            playerScore = state.playerScore + playerPoints,
            computerScore = state.computerScore + computerPoints,
            nbAnsweredQuestions = state.nbAnsweredQuestions + 1,
        )
    }

    fun isFinished(state: DuelState): Boolean {
        return state.nbAnsweredQuestions >= NB_QUESTIONS
    }

    fun outcomeOf(state: DuelState): DuelOutcome {
        if (state.playerScore > state.computerScore) {
            return DuelOutcome.WIN
        }
        if (state.playerScore < state.computerScore) {
            return DuelOutcome.LOSS
        }
        return DuelOutcome.DRAW
    }

    /** Victoire : 150 pièces. Défaite ou égalité : 50 pièces, pour que le joueur puisse toujours progresser. */
    fun coinsFor(outcome: DuelOutcome): Int {
        if (outcome == DuelOutcome.WIN) {
            return WIN_REWARD
        }
        return DRAW_OR_LOSS_REWARD
    }
}
