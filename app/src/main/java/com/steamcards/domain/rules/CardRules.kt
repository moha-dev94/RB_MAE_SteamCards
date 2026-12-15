package com.steamcards.domain.rules

import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.model.Rarity

object CardRules {
    const val GAMES_PER_PAGE = 1000
    const val CATALOG_PAGES = 5
    const val CATALOG_SIZE = GAMES_PER_PAGE * CATALOG_PAGES

    const val LEGENDARY_MAX_RANK = CATALOG_SIZE * 2 / 100
    const val EPIC_MAX_RANK = CATALOG_SIZE * 10 / 100
    const val RARE_MAX_RANK = CATALOG_SIZE * 35 / 100

    const val MIN_POWER = 10
    const val MAX_POWER = 100

    const val STARTING_COINS = 500

    const val FREE_PACKS_PER_PERIOD = 5
    const val FREE_PACKS_PERIOD_MS = 10 * 60 * 1000L

    fun freePackPeriodAt(timeMillis: Long): Long {
        return timeMillis / FREE_PACKS_PERIOD_MS
    }

    fun nextFreePacksAt(timeMillis: Long): Long {
        return (freePackPeriodAt(timeMillis) + 1) * FREE_PACKS_PERIOD_MS
    }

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

    const val PACK_PRICE = 100

    const val CARDS_PER_PACK = 5

    const val BIG_PACK_PRICE = 180
    const val BIG_PACK_CARDS = 10

    fun nbCardsFor(payment: PackPayment): Int {
        if (payment == PackPayment.BIG) {
            return BIG_PACK_CARDS
        }
        return CARDS_PER_PACK
    }

    fun priceFor(payment: PackPayment): Int {
        if (payment == PackPayment.BIG) {
            return BIG_PACK_PRICE
        }
        if (payment == PackPayment.COINS) {
            return PACK_PRICE
        }
        return 0
    }

    const val SELL_PRICE_COMMON = 10
    const val SELL_PRICE_RARE = 25
    const val SELL_PRICE_EPIC = 60
    const val SELL_PRICE_LEGENDARY = 150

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

    fun powerFromReviews(nbPositiveReviews: Int, nbNegativeReviews: Int): Int {
        val nbReviews = nbPositiveReviews + nbNegativeReviews
        if (nbReviews == 0) {
            return MIN_POWER
        }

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
