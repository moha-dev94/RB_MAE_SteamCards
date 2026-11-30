package com.ludotheque.domain.rules

import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Question
import kotlin.random.Random

/** Fabrique les questions du duel à partir des cartes du joueur. Kotlin pur, donc facile à tester. */
object QuestionGenerator {

    const val CHOICE_COUNT = 4
    const val NAME_MASK = "_____"

    /**
     * Choisit une des cartes de l'équipe, masque son nom dans sa description,
     * et propose 4 noms : le bon + 3 leurres pris dans l'album (puis dans le catalogue s'il en manque).
     */
    fun generate(
        teamCards: List<GameCard>,
        album: List<GameCard>,
        catalog: List<GameCard>,
        random: Random = Random.Default,
    ): Question {
        val card = teamCards.random(random)
        val choices = (pickDecoyNames(card, album, catalog, random) + card.name).shuffled(random)
        return Question(
            card = card,
            maskedDescription = maskGameName(card.shortDescription.orEmpty(), card.name),
            choices = choices,
        )
    }

    /** Les leurres viennent d'abord de l'album : connaître ses propres jeux, c'est le cœur du quiz. */
    private fun pickDecoyNames(
        answer: GameCard,
        album: List<GameCard>,
        catalog: List<GameCard>,
        random: Random,
    ): List<String> {
        val albumNames = album.map { it.name }.distinct().filter { it != answer.name }.shuffled(random)
        // Le catalogue ne sert que de complément si l'album contient moins de 3 autres jeux.
        val catalogNames = catalog.map { it.name }.distinct()
            .filter { it != answer.name && it !in albumNames }
            .shuffled(random)
        return (albumNames + catalogNames).take(CHOICE_COUNT - 1)
    }

    /**
     * Remplace le nom du jeu par « _____ » pour ne pas donner la réponse. Dans cet ordre :
     * 1. le nom complet, puis la partie avant « : » (« Granblue Fantasy » pour « Granblue Fantasy: Relink ») ;
     * 2. chaque mot important du nom, car le Store écrit souvent un nom raccourci
     *    (« Crash Bandicoot™ » dans la description de « Crash Bandicoot N. Sane Trilogy »).
     * shortcut: un nom écrit autrement (« CS2 » pour « Counter-Strike 2 ») n'est pas masqué ;
     * il faudrait une liste d'alias par jeu pour faire mieux.
     */
    fun maskGameName(description: String, gameName: String): String {
        val fullNames = listOf(gameName, gameName.substringBefore(":"))
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
            .sortedByDescending { it.length } // le nom complet d'abord, sinon il resterait « _____: Relink »
        val importantWords = gameName.split(" ", ":")
            .filter { word -> word.length >= 4 && !word.all { it.isDigit() } } // ni « of », ni « 2 »
        var maskedDescription = description
        (fullNames + importantWords).forEach { name ->
            maskedDescription = maskedDescription.replace(wholeWordRegex(name), NAME_MASK)
        }
        return maskedDescription
    }

    /**
     * Trouve `text` seulement s'il n'est pas collé à une autre lettre ou un chiffre :
     * masquer « Rust » ne doit pas transformer « Rustique » en « _____ique ».
     */
    private fun wholeWordRegex(text: String): Regex =
        Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(text) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
}
