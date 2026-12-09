package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Question
import kotlin.random.Random

/** Fabrique les questions du duel à partir des cartes du joueur. Kotlin pur, donc facile à tester. */
object QuestionGenerator {

    const val NB_CHOICES = 4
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

    /** Les leurres viennent d'abord de l'album : connaître ses propres jeux, c'est le cœur du quiz. */
    private fun pickDecoyNames(
        answer: GameCard,
        album: List<GameCard>,
        catalog: List<GameCard>,
        random: Random,
    ): ArrayList<String> {
        // Les noms déjà pris : un HashSet trouve un nom tout de suite, même parmi les 5 000 jeux du catalogue.
        val usedNames = HashSet<String>()
        usedNames.add(answer.name)

        // Les noms de l'album, sans la bonne réponse et sans doublon.
        val albumNames = ArrayList<String>()
        for (game in album) {
            if (!usedNames.contains(game.name)) {
                usedNames.add(game.name)
                albumNames.add(game.name)
            }
        }
        albumNames.shuffle(random)

        // Le catalogue ne sert que de complément si l'album contient moins de 3 autres jeux.
        val catalogNames = ArrayList<String>()
        for (game in catalog) {
            if (!usedNames.contains(game.name)) {
                usedNames.add(game.name)
                catalogNames.add(game.name)
            }
        }
        catalogNames.shuffle(random)

        // On prend les noms de l'album en premier, puis ceux du catalogue, jusqu'à avoir 3 leurres.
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

    /**
     * Remplace le nom du jeu par « _____ » pour ne pas donner la réponse. Dans cet ordre :
     * 1. le nom complet, puis la partie avant « : » (« Granblue Fantasy » pour « Granblue Fantasy: Relink ») ;
     * 2. chaque mot important du nom, car le Store écrit souvent un nom raccourci
     *    (« Crash Bandicoot™ » dans la description de « Crash Bandicoot N. Sane Trilogy »).
     * Limite : un nom écrit autrement (« CS2 » pour « Counter-Strike 2 ») n'est pas masqué ;
     * il faudrait une liste d'alias par jeu pour faire mieux.
     */
    fun maskGameName(description: String, gameName: String): String {
        val namesToHide = ArrayList<String>()

        // 1. Le nom complet en premier, sinon il resterait « _____: Relink ».
        val fullName = gameName.trim()
        if (fullName.length >= 3) {
            namesToHide.add(fullName)
        }

        // Puis la partie avant « : », si le nom en contient un.
        val colonIndex = gameName.indexOf(':')
        if (colonIndex >= 0) {
            val shortName = gameName.substring(0, colonIndex).trim()
            if (shortName.length >= 3 && shortName != fullName) {
                namesToHide.add(shortName)
            }
        }

        // 2. Les mots importants : au moins 4 lettres (ni « of ») et pas seulement des chiffres (ni « 2 »).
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

    /**
     * Remplace `word` par « _____ » partout dans `text`, sans tenir compte des majuscules,
     * mais seulement s'il n'est pas collé à une autre lettre ou un chiffre :
     * masquer « Rust » ne doit pas transformer « Rustique » en « _____ique ».
     */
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

    /** true si le caractère à cette position est une lettre ou un chiffre (false en dehors du texte). */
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
