package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import com.steamcards.fake.sampleCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class QuestionGeneratorTest {
    private val stardew = sampleCard(appId = 1, name = "Stardew Valley").copy(
        shortDescription = "Vous héritez de la ferme de votre grand-père dans Stardew Valley.",
    )
    private val team = listOf(stardew, sampleCard(2, "Hades"), sampleCard(3, "Celeste"))
    private val album = team + listOf(sampleCard(4, "Terraria"), sampleCard(5, "Portal 2"), sampleCard(6, "Rust"))
    private val catalog = List(1000) { index ->
        sampleCard(appId = 100 + index, name = "Catalogue $index").copy(popularityRank = index + 1)
    }

    private fun plan(teamCards: List<GameCard>, albumCards: List<GameCard>, seed: Int): List<GameCard> =
        QuestionGenerator.planQuestionCards(teamCards, albumCards, DuelEngine.NB_QUESTIONS, Random(seed))

    @Test
    fun plan_asksEveryTeamCard_andTwoOtherCardsOfTheAlbum() {
        repeat(30) { seed ->
            val cards = plan(team, album, seed)

            assertEquals(DuelEngine.NB_QUESTIONS, cards.size)
            assertTrue(cards.containsAll(team))
            assertEquals(2, cards.count { it !in team })
            assertEquals(cards.size, cards.distinct().size)
        }
    }

    @Test
    fun plan_withOnlyTheTeam_neverAsksACardThreeTimes() {
        repeat(30) { seed ->
            val cards = plan(team, team, seed)

            assertTrue(cards.containsAll(team))
            for (card in team) {
                assertTrue(cards.count { it == card } <= 2)
            }
        }
    }

    @Test
    fun plan_neverAsksTheSameCardTwiceInARow() {
        repeat(30) { seed ->
            val cards = plan(team, team, seed)
            for (i in 1 until cards.size) {
                assertNotEquals(cards[i - 1].appId, cards[i].appId)
            }
        }
    }

    @Test
    fun plan_skipsCardsWithoutDescription() {
        val noDescription = sampleCard(7, "Sans texte").copy(shortDescription = "  ")

        repeat(30) { seed ->
            assertFalse(noDescription in plan(team, album + noDescription, seed))
        }
    }

    @Test
    fun fourChoices_withExactlyOneCorrectAnswer_andNoDuplicate() {
        repeat(30) { seed ->
            val question = QuestionGenerator.generate(stardew, catalog, Random(seed))

            assertEquals(4, question.choices.size)
            assertEquals(4, question.choices.distinct().size)
            assertEquals(1, question.choices.count { it == question.correctAnswer })
            assertEquals(stardew, question.card)
        }
    }

    @Test
    fun decoys_areCatalogGamesOfSimilarPopularity() {
        val answer = stardew.copy(popularityRank = 500)
        val rankByName = catalog.associate { it.name to it.popularityRank }

        repeat(30) { seed ->
            val question = QuestionGenerator.generate(answer, catalog, Random(seed))
            for (choice in question.choices.filter { it != answer.name }) {
                val rank = checkNotNull(rankByName[choice])
                assertTrue(abs(rank - 500) <= QuestionGenerator.DECOY_RANK_WINDOW)
            }
        }
    }

    @Test
    fun decoys_changeFromOneQuestionToAnother() {
        val decoys = HashSet<String>()
        repeat(10) { seed ->
            decoys.addAll(QuestionGenerator.generate(stardew, catalog, Random(seed)).choices)
        }
        decoys.remove(stardew.name)

        assertTrue(decoys.size > 3)
    }

    @Test
    fun smallCatalog_stillGivesFourDistinctChoices() {
        val smallCatalog = listOf(stardew, sampleCard(10, "A"), sampleCard(11, "B"), sampleCard(12, "C"))

        val question = QuestionGenerator.generate(stardew, smallCatalog, Random(0))

        assertEquals(setOf("Stardew Valley", "A", "B", "C"), question.choices.toSet())
    }

    @Test
    fun gameName_isHiddenInDescription() {
        val question = QuestionGenerator.generate(stardew, catalog, Random(0))

        assertFalse(question.maskedDescription.contains("Stardew", ignoreCase = true))
        assertTrue(question.maskedDescription.contains(QuestionGenerator.NAME_MASK))
    }

    @Test
    fun nameWithTrademarkSymbol_isHiddenToo() {
        val masked = QuestionGenerator.maskGameName(
            description = "Call of Duty revient. Le meilleur Call of Duty de la série !",
            gameName = "Call of Duty®",
        )

        assertEquals("_____ revient. Le meilleur _____ de la série !", masked)
    }

    @Test
    fun shortNameBeforeColon_isAlsoHidden() {
        val masked = QuestionGenerator.maskGameName(
            description = "Granblue Fantasy: Relink est un RPG. Plongez dans l'univers de Granblue Fantasy.",
            gameName = "Granblue Fantasy: Relink",
        )

        assertEquals("_____ est un RPG. Plongez dans l'univers de _____.", masked)
    }

    @Test
    fun shortenedNameInDescription_isHiddenWordByWord() {
        val masked = QuestionGenerator.maskGameName(
            description = "Votre marsupial préféré, Crash Bandicoot™, est de retour dans la compilation N. Sane Trilogy !",
            gameName = "Crash Bandicoot N. Sane Trilogy",
        )

        assertFalse(masked.contains("Crash") || masked.contains("Bandicoot") || masked.contains("Trilogy"))
        assertTrue(masked.startsWith("Votre marsupial préféré, _____ _____™"))
    }

    @Test
    fun maskingStopsAtWordBoundaries() {
        val masked = QuestionGenerator.maskGameName(description = "Un monde rustique : survivez dans Rust.", gameName = "Rust")

        assertEquals("Un monde rustique : survivez dans _____.", masked)
    }

    @Test
    fun sameSeed_givesSameQuestion() {
        assertEquals(
            QuestionGenerator.generate(stardew, catalog, Random(42)),
            QuestionGenerator.generate(stardew, catalog, Random(42)),
        )
    }
}
