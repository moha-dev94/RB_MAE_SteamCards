package com.steamcards.domain.rules

import com.steamcards.domain.model.Rarity

/**
 * Les règles des cartes, regroupées à un seul endroit pour pouvoir équilibrer le jeu facilement.
 * Kotlin pur (aucun import Android) : se teste avec un simple test JUnit.
 */
object CardRules {

    // Rareté selon le rang de popularité (1 = jeu le plus possédé sur Steam).
    const val LEGENDARY_MAX_RANK = 20  // rangs 1 à 20 : 2 % du catalogue
    const val EPIC_MAX_RANK = 100      // rangs 21 à 100 : 8 %
    const val RARE_MAX_RANK = 350      // rangs 101 à 350 : 25 %, le reste est Commune (65 %)

    const val MIN_POWER = 10
    const val MAX_POWER = 100

    /** Pièces données au joueur au tout premier lancement. */
    const val STARTING_COINS = 100

    /** Prix d'un paquet acheté (en plus du paquet gratuit quotidien). */
    const val PACK_PRICE = 100

    const val CARDS_PER_PACK = 5

    /** Plus un jeu est populaire, plus sa carte est rare. */
    fun rarityForRank(popularityRank: Int): Rarity {
        if (popularityRank <= LEGENDARY_MAX_RANK) {
            return Rarity.LEGENDARY
        }
        if (popularityRank <= EPIC_MAX_RANK) {
            return Rarity.EPIC
        }
        if (popularityRank <= RARE_MAX_RANK) {
            return Rarity.RARE
        }
        return Rarity.COMMON
    }

    /**
     * Puissance = pourcentage d'avis positifs, borné entre 10 et 100.
     * Un petit jeu adoré peut donc être une Commune très puissante.
     */
    fun powerFromReviews(nbPositiveReviews: Int, nbNegativeReviews: Int): Int {
        val nbReviews = nbPositiveReviews + nbNegativeReviews
        if (nbReviews == 0) {
            return MIN_POWER
        }

        // Calcul en Double : nbPositiveReviews * 100 dépasserait la limite d'un Int pour les très gros jeux.
        val positivePercent = Math.round(nbPositiveReviews * 100.0 / nbReviews).toInt()

        if (positivePercent < MIN_POWER) {
            return MIN_POWER
        }
        if (positivePercent > MAX_POWER) {
            return MAX_POWER
        }
        return positivePercent
    }
}
