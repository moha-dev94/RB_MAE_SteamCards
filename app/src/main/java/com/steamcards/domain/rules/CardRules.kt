package com.steamcards.domain.rules

import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.model.Rarity

/**
 * Les règles des cartes, regroupées à un seul endroit pour pouvoir équilibrer le jeu facilement.
 * Kotlin pur (aucun import Android) : se teste avec un simple test JUnit.
 */
object CardRules {

    // Taille du catalogue : SteamSpy renvoie les jeux par pages de 1 000, du plus possédé au moins possédé.
    // Pour avoir plus ou moins de jeux, il suffit de changer CATALOG_PAGES.
    const val GAMES_PER_PAGE = 1000
    const val CATALOG_PAGES = 5
    const val CATALOG_SIZE = GAMES_PER_PAGE * CATALOG_PAGES // 5 000 jeux

    // Rareté selon le rang de popularité (1 = jeu le plus possédé sur Steam), en pourcentage du catalogue :
    // ainsi les proportions restent les mêmes, quel que soit le nombre de pages.
    const val LEGENDARY_MAX_RANK = CATALOG_SIZE * 2 / 100  // 2 % du catalogue (rangs 1 à 100)
    const val EPIC_MAX_RANK = CATALOG_SIZE * 10 / 100      // 8 % de plus (rangs 101 à 500)
    const val RARE_MAX_RANK = CATALOG_SIZE * 35 / 100      // 25 % de plus (rangs 501 à 1 750), le reste est Commune (65 %)

    const val MIN_POWER = 10
    const val MAX_POWER = 100

    /** Pièces données au joueur au tout premier lancement. */
    const val STARTING_COINS = 500

    // Paquets gratuits : un stock de 5, remis à 5 toutes les 10 minutes (à 10:00, 10:10, 10:20…).
    const val FREE_PACKS_PER_PERIOD = 5
    const val FREE_PACKS_PERIOD_MS = 10 * 60 * 1000L // 10 minutes

    /**
     * Numéro de la période de 10 minutes qui contient cet instant (en millisecondes depuis 1970).
     * Deux instants de la même période ont le même numéro : c'est ce qu'on compare pour savoir
     * si le stock de paquets gratuits a été rechargé.
     */
    fun freePackPeriodAt(timeMillis: Long): Long {
        return timeMillis / FREE_PACKS_PERIOD_MS
    }

    /** Début de la période suivante : le moment où le stock repasse à 5. */
    fun nextFreePacksAt(timeMillis: Long): Long {
        return (freePackPeriodAt(timeMillis) + 1) * FREE_PACKS_PERIOD_MS
    }

    /**
     * Paquets gratuits encore disponibles.
     * Si le dernier paquet a été pris dans une période précédente, le stock est plein.
     */
    fun nbFreePacksLeft(periodOfLastFreePack: Long, nbFreePacksTaken: Int, currentPeriod: Long): Int {
        if (periodOfLastFreePack != currentPeriod) {
            return FREE_PACKS_PER_PERIOD
        }
        val nbLeft = FREE_PACKS_PER_PERIOD - nbFreePacksTaken
        if (nbLeft < 0) {
            return 0
        }
        return nbLeft
    }

    /** Prix d'un paquet acheté (en plus du paquet gratuit quotidien). */
    const val PACK_PRICE = 100

    const val CARDS_PER_PACK = 5

    /** Grand paquet : 2 fois plus de cartes, un peu moins cher que 2 paquets Classiques. */
    const val BIG_PACK_PRICE = 180
    const val BIG_PACK_CARDS = 10

    /** Nombre de cartes du paquet selon le mode de paiement : 10 pour le Grand paquet, 5 sinon. */
    fun nbCardsFor(payment: PackPayment): Int {
        if (payment == PackPayment.BIG) {
            return BIG_PACK_CARDS
        }
        return CARDS_PER_PACK
    }

    /** Prix en pièces du paquet : 0 pour le paquet gratuit. */
    fun priceFor(payment: PackPayment): Int {
        if (payment == PackPayment.BIG) {
            return BIG_PACK_PRICE
        }
        if (payment == PackPayment.COINS) {
            return PACK_PRICE
        }
        return 0
    }

    // Prix de revente d'un doublon : plus la carte est rare, plus elle rapporte.
    const val SELL_PRICE_COMMON = 10
    const val SELL_PRICE_RARE = 25
    const val SELL_PRICE_EPIC = 60
    const val SELL_PRICE_LEGENDARY = 150

    /** Pièces gagnées en vendant un exemplaire en double de cette rareté. */
    fun sellPrice(rarity: Rarity): Int {
        if (rarity == Rarity.LEGENDARY) {
            return SELL_PRICE_LEGENDARY
        }
        if (rarity == Rarity.EPIC) {
            return SELL_PRICE_EPIC
        }
        if (rarity == Rarity.RARE) {
            return SELL_PRICE_RARE
        }
        return SELL_PRICE_COMMON
    }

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
