package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import kotlin.random.Random

object QuestionGenerator {
    const val NB_CHOICES = 4
    const val NAME_MASK = "_____"

    fun generate(
        teamCards: List<GameCard>,
        album: List<GameCard>,
        catalog: List<GameCard>,
        random: Random = Random.Default,
    ): Question {
        val card = teamCards[random.nextInt(teamCards.size)]

        val choices = pickDecoyNames(card, album, catalog, random)
        choices.add(card.name)
        choices.shuffle(random)

        var description = card.shortDescription
        if (description == null) {
            description = ""
        }

        return Question(
            card = card,
            maskedDescription = maskGameName(description, card.name),
            choices = choices,
        )
    }

    private fun pickDecoyNames(
        answer: GameCard,
        album: List<GameCard>,
        catalog: List<GameCard>,
        random: Random,
    ): ArrayList<String> {
        val usedNames = HashSet<String>()
        usedNames.add(answer.name)

        val albumNames = ArrayList<String>()
        for (game in album) {
            if (!usedNames.contains(game.name)) {
                usedNames.add(game.name)
                albumNames.add(game.name)
            }
        }
        albumNames.shuffle(random)

        val catalogNames = ArrayList<String>()
        for (game in catalog) {
            if (!usedNames.contains(game.name)) {
                usedNames.add(game.name)
                catalogNames.add(game.name)
            }
        }
        catalogNames.shuffle(random)

        val decoys = ArrayList<String>()
        for (name in albumNames) {
            if (decoys.size < NB_CHOICES - 1) {
                decoys.add(name)
            }
        }
        for (name in catalogNames) {
            if (decoys.size < NB_CHOICES - 1) {
                decoys.add(name)
            }
        }
        return decoys
    }

    fun maskGameName(description: String, gameName: String): String {
        val namesToHide = ArrayList<String>()

        val fullName = gameName.trim()
        if (fullName.length >= 3) {
            namesToHide.add(fullName)
        }

        val colonIndex = gameName.indexOf(':')
        if (colonIndex >= 0) {
            val shortName = gameName.substring(0, colonIndex).trim()
            if (shortName.length >= 3 && shortName != fullName) {
                namesToHide.add(shortName)
            }
        }

        val words = gameName.split(" ", ":")
        for (word in words) {
            if (word.length >= 4 && !isOnlyDigits(word)) {
                namesToHide.add(word)
            }
        }

        var maskedDescription = description
        for (name in namesToHide) {
            maskedDescription = replaceWholeWord(maskedDescription, name)
        }
        return maskedDescription
    }

    private fun replaceWholeWord(text: String, word: String): String {
        val result = StringBuilder()
        var i = 0
        while (i < text.length) {
            val sameLetters = text.regionMatches(i, word, 0, word.length, ignoreCase = true)
            val isWholeWord = !isLetterOrDigitAt(text, i - 1) && !isLetterOrDigitAt(text, i + word.length)
            if (sameLetters && isWholeWord) {
                result.append(NAME_MASK)
                i = i + word.length
            } else {
                result.append(text[i])
                i = i + 1
            }
        }
        return result.toString()
    }

    private fun isLetterOrDigitAt(text: String, index: Int): Boolean {
        if (index < 0 || index >= text.length) {
            return false
        }
        return text[index].isLetterOrDigit()
    }

    private fun isOnlyDigits(word: String): Boolean {
        for (c in word) {
            if (!c.isDigit()) {
                return false
            }
        }
        return true
    }
}
