package com.steamcards.domain.rules

import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.Question
import com.steamcards.fake.sampleCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DuelEngineTest {

    private val playerCard = sampleCard(appId = 1, name = "Hades", power = 95)
    private val question = Question(playerCard, "_____ est un rogue-like.", listOf("Hades", "Celeste", "Terraria", "Portal 2"))
    private val computerTeam = listOf(sampleCard(10, power = 40), sampleCard(11, power = 60), sampleCard(12, power = 80))

    @Test
    fun correctAnswer_scoresCardPower() {
        val newState = DuelEngine.playRound(DuelState(), question, "Hades", computerTeam, Random(0))

        assertEquals(95, newState.playerScore)
        assertEquals(1, newState.nbAnsweredQuestions)
    }

    @Test
    fun wrongAnswer_scoresZero() {
        val newState = DuelEngine.playRound(DuelState(), question, "Celeste", computerTeam, Random(0))

        assertEquals(0, newState.playerScore)
    }

    @Test
    fun computer_scoresZeroOrThePowerOfOneOfItsCards() {
        val possibleComputerPoints = setOf(0) + computerTeam.map { it.power }
        val seenPoints = (0 until 50).map { seed ->
            DuelEngine.playRound(DuelState(), question, "Hades", computerTeam, Random(seed)).computerScore
        }

        assertTrue(seenPoints.all { it in possibleComputerPoints })
        assertTrue(0 in seenPoints) // sur 50 essais, l'ordinateur rate au moins une fois…
        assertTrue(seenPoints.any { it > 0 }) // …et marque au moins une fois
    }

    @Test
    fun duel_endsAfterFiveQuestions() {
        var state = DuelState()
        repeat(4) { state = DuelEngine.playRound(state, question, "Hades", computerTeam, Random(it)) }
        assertFalse(DuelEngine.isFinished(state))

        state = DuelEngine.playRound(state, question, "Hades", computerTeam, Random(4))

        assertTrue(DuelEngine.isFinished(state))
    }

    @Test
    fun outcome_andCoins() {
        assertEquals(DuelOutcome.WIN, DuelEngine.outcomeOf(DuelState(playerScore = 200, computerScore = 150)))
        assertEquals(DuelOutcome.LOSS, DuelEngine.outcomeOf(DuelState(playerScore = 100, computerScore = 150)))
        assertEquals(DuelOutcome.DRAW, DuelEngine.outcomeOf(DuelState(playerScore = 150, computerScore = 150)))

        assertEquals(100, DuelEngine.coinsFor(DuelOutcome.WIN))
        assertEquals(30, DuelEngine.coinsFor(DuelOutcome.LOSS))
        assertEquals(30, DuelEngine.coinsFor(DuelOutcome.DRAW))
    }

    @Test
    fun computerTeam_hasThreeDifferentGames() {
        val catalog = List(100) { sampleCard(appId = it) }

        val team = DuelEngine.drawComputerTeam(catalog, Random(7))

        assertEquals(3, team.size)
        assertEquals(3, team.distinct().size)
    }
}
