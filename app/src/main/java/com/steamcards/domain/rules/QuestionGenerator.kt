package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import kotlin.math.abs
import kotlin.random.Random

object QuestionGenerator {
    const val NB_CHOICES = 4
    const val NAME_MASK = "_____"
    const val DECOY_RANK_WINDOW = 100
    private const val MAX_SHUFFLES = 50

    fun planQuestionCards(
        teamCards: List<GameCard>,
        album: List<GameCard>,
        nbQuestions: Int,
        random: Random = Random.Default,
    ): List<GameCard> {
        var team = cardsWithDescription(teamCards)
        if (team.isEmpty()) {
            team = ArrayList(teamCards)
        }
        team.shuffle(random)

        val teamIds = HashSet<Int>()
        for (card in teamCards) {
            teamIds.add(card.appId)
        }
        val otherCards = ArrayList<GameCard>()
        for (card in cardsWithDescription(album)) {
            if (!teamIds.contains(card.appId)) {
                otherCards.add(card)
            }
        }
        otherCards.shuffle(random)

        val plan = ArrayList<GameCard>()
        for (card in team) {
            if (plan.size < nbQuestions) {
                plan.add(card)
            }
        }
        for (card in otherCards) {
            if (plan.size < nbQuestions) {
                plan.add(card)
            }
        }
        var index = 0
        while (plan.size < nbQuestions && team.isNotEmpty()) {
            plan.add(team[index % team.size])
            index = index + 1
        }

        plan.shuffle(random)
        var nbShuffles = 1
        while (hasSameCardTwiceInARow(plan) && nbShuffles < MAX_SHUFFLES) {
            plan.shuffle(random)
            nbShuffles = nbShuffles + 1
        }
        return plan
    }

    fun generate(
        card: GameCard,
        catalog: List<GameCard>,
        random: Random = Random.Default,
    ): Question {
        val choices = pickDecoyNames(card, catalog, random)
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

    private fun cardsWithDescription(cards: List<GameCard>): ArrayList<GameCard> {
        val result = ArrayList<GameCard>()
        for (card in cards) {
            val description = card.shortDescription
            if (description != null && description.isNotBlank()) {
                result.add(card)
            }
        }
        return result
    }

    private fun hasSameCardTwiceInARow(plan: List<GameCard>): Boolean {
        for (i in 1 until plan.size) {
            if (plan[i].appId == plan[i - 1].appId) {
                return true
            }
        }
        return false
    }

    private fun pickDecoyNames(
        answer: GameCard,
        catalog: List<GameCard>,
        random: Random,
    ): ArrayList<String> {
        val usedNames = HashSet<String>()
        usedNames.add(answer.name)

        val similarGames = ArrayList<String>()
        val otherGames = ArrayList<String>()
        for (game in catalog) {
            if (!usedNames.contains(game.name)) {
                usedNames.add(game.name)
                if (abs(game.popularityRank - answer.popularityRank) <= DECOY_RANK_WINDOW) {
                    similarGames.add(game.name)
                } else {
                    otherGames.add(game.name)
                }
            }
        }
        similarGames.shuffle(random)
        otherGames.shuffle(random)

        val decoys = ArrayList<String>()
        for (name in similarGames) {
            if (decoys.size < NB_CHOICES - 1) {
                decoys.add(name)
            }
        }
        for (name in otherGames) {
            if (decoys.size < NB_CHOICES - 1) {
                decoys.add(name)
            }
        }
        return decoys
    }

    fun maskGameName(description: String, gameName: String): String {
        val fullNames = ArrayList<String>()
        val words = ArrayList<String>()
        addNamesToHide(gameName, fullNames, words)
        val nameWithoutSymbols = removeTrademarkSymbols(gameName)
        if (nameWithoutSymbols != gameName) {
            addNamesToHide(nameWithoutSymbols, fullNames, words)
        }

        var maskedDescription = description
        for (name in fullNames) {
            maskedDescription = replaceWholeWord(maskedDescription, name)
        }
        for (word in words) {
            maskedDescription = replaceWholeWord(maskedDescription, word)
        }
        return maskedDescription
    }

    private fun addNamesToHide(gameName: String, fullNames: ArrayList<String>, words: ArrayList<String>) {
        val fullName = gameName.trim()
        if (fullName.length >= 3) {
            fullNames.add(fullName)
        }

        val colonIndex = gameName.indexOf(':')
        if (colonIndex >= 0) {
            val shortName = gameName.substring(0, colonIndex).trim()
            if (shortName.length >= 3 && shortName != fullName) {
                fullNames.add(shortName)
            }
        }

        for (word in gameName.split(" ", ":")) {
            if (word.length >= 4 && !isOnlyDigits(word)) {
                words.add(word)
            }
        }
    }

    private fun removeTrademarkSymbols(name: String): String {
        val result = StringBuilder()
        for (c in name) {
            if (c != '\u2122' && c != '\u00AE' && c != '\u00A9') {
                result.append(c)
            }
        }
        return result.toString()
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
