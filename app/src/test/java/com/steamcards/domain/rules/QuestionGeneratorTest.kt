package com.steamcards.domain.rules

import com.steamcards.fake.sampleCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionGeneratorTest {

    private val stardew = sampleCard(appId = 1, name = "Stardew Valley").copy(
        shortDescription = "Vous héritez de la ferme de votre grand-père dans Stardew Valley.",
    )
    private val team = listOf(stardew, sampleCard(2, "Hades"), sampleCard(3, "Celeste"))
    private val album = team + listOf(sampleCard(4, "Terraria"), sampleCard(5, "Portal 2"))
    private val catalog = List(50) { index -> sampleCard(appId = 100 + index, name = "Catalogue $index") }

    @Test
    fun fourChoices_withExactlyOneCorrectAnswer_andNoDuplicate() {
        repeat(30) { seed ->
            val question = QuestionGenerator.generate(team, album, catalog, Random(seed))

            assertEquals(4, question.choices.size)
            assertEquals(4, question.choices.distinct().size)
            assertEquals(1, question.choices.count { it == question.correctAnswer })
            assertTrue(question.card in team) // la question porte toujours sur une carte de l'équipe
        }
    }

    @Test
    fun decoys_comeFromAlbumFirst() {
        val question = QuestionGenerator.generate(team, album, catalog, Random(1))

        val albumNames = album.map { it.name }
        assertTrue(question.choices.all { it in albumNames }) // l'album a assez de jeux : aucun leurre du catalogue
    }

    @Test
    fun smallAlbum_isCompletedWithCatalogGames() {
        val question = QuestionGenerator.generate(team, album = team, catalog = catalog, random = Random(3))

        // 3 cartes dans l'album = la bonne réponse + seulement 2 leurres : le 3e vient du catalogue.
        assertEquals(4, question.choices.distinct().size)
        assertEquals(1, question.choices.count { it.startsWith("Catalogue") })
    }

    @Test
    fun gameName_isHiddenInDescription() {
        val question = QuestionGenerator.generate(listOf(stardew), album, catalog, Random(0))

        assertFalse(question.maskedDescription.contains("Stardew", ignoreCase = true))
        assertTrue(question.maskedDescription.contains(QuestionGenerator.NAME_MASK))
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
        // Cas réel trouvé en testant sur l'émulateur : le Store n'écrit pas le nom complet.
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
            QuestionGenerator.generate(team, album, catalog, Random(42)),
            QuestionGenerator.generate(team, album, catalog, Random(42)),
        )
    }
}
