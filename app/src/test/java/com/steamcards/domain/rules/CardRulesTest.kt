package com.steamcards.domain.rules

import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardRulesTest {

    @Test
    fun rarity_followsPopularityRankThresholds() {
        // Seuils pour un catalogue de 5 000 jeux : 2 %, 10 % et 35 %.
        assertEquals(Rarity.LEGENDARY, CardRules.rarityForRank(1))
        assertEquals(Rarity.LEGENDARY, CardRules.rarityForRank(100))
        assertEquals(Rarity.EPIC, CardRules.rarityForRank(101))
        assertEquals(Rarity.EPIC, CardRules.rarityForRank(500))
        assertEquals(Rarity.RARE, CardRules.rarityForRank(501))
        assertEquals(Rarity.RARE, CardRules.rarityForRank(1750))
        assertEquals(Rarity.COMMON, CardRules.rarityForRank(1751))
        assertEquals(Rarity.COMMON, CardRules.rarityForRank(5000))
    }

    @Test
    fun rarityThresholds_arePercentagesOfTheCatalog() {
        assertEquals(CardRules.CATALOG_SIZE * 2 / 100, CardRules.LEGENDARY_MAX_RANK)
        assertEquals(CardRules.CATALOG_SIZE * 10 / 100, CardRules.EPIC_MAX_RANK)
        assertEquals(CardRules.CATALOG_SIZE * 35 / 100, CardRules.RARE_MAX_RANK)
    }

    @Test
    fun freePacks_periodsLastTenMinutes() {
        val at1200 = 1_800_000_000_000L - 1_800_000_000_000L % CardRules.FREE_PACKS_PERIOD_MS // début d'une période
        val at1209 = at1200 + 9 * 60 * 1000L
        val at1210 = at1200 + 10 * 60 * 1000L

        assertEquals(CardRules.freePackPeriodAt(at1200), CardRules.freePackPeriodAt(at1209)) // même période
        assertEquals(CardRules.freePackPeriodAt(at1200) + 1, CardRules.freePackPeriodAt(at1210)) // période suivante
        assertEquals(at1210, CardRules.nextFreePacksAt(at1209))
    }

    @Test
    fun freePacks_stockIsFullInANewPeriodAndDecreasesInTheSamePeriod() {
        assertEquals(5, CardRules.nbFreePacksLeft(periodOfLastFreePack = 41, nbFreePacksTaken = 5, currentPeriod = 42))
        assertEquals(3, CardRules.nbFreePacksLeft(periodOfLastFreePack = 42, nbFreePacksTaken = 2, currentPeriod = 42))
        assertEquals(0, CardRules.nbFreePacksLeft(periodOfLastFreePack = 42, nbFreePacksTaken = 5, currentPeriod = 42))
    }

    @Test
    fun bigPack_hasTenCardsAndCostsLessThanTwoClassicPacks() {
        assertEquals(5, CardRules.nbCardsFor(PackPayment.FREE))
        assertEquals(5, CardRules.nbCardsFor(PackPayment.COINS))
        assertEquals(10, CardRules.nbCardsFor(PackPayment.BIG))

        assertEquals(0, CardRules.priceFor(PackPayment.FREE))
        assertEquals(100, CardRules.priceFor(PackPayment.COINS))
        assertEquals(180, CardRules.priceFor(PackPayment.BIG))
        assertTrue(CardRules.priceFor(PackPayment.BIG) < 2 * CardRules.priceFor(PackPayment.COINS))
    }

    @Test
    fun sellPrice_growsWithRarity() {
        assertEquals(10, CardRules.sellPrice(Rarity.COMMON))
        assertEquals(25, CardRules.sellPrice(Rarity.RARE))
        assertEquals(60, CardRules.sellPrice(Rarity.EPIC))
        assertEquals(150, CardRules.sellPrice(Rarity.LEGENDARY))
    }

    @Test
    fun power_isRoundedPercentageOfPositiveReviews() {
        // 8 585 370 positifs sur 10 013 570 avis = 85,7 % → 86
        assertEquals(86, CardRules.powerFromReviews(nbPositiveReviews = 8_585_370, nbNegativeReviews = 1_428_200))
    }

    @Test
    fun power_isAtLeastTenForBadlyRatedGames() {
        assertEquals(10, CardRules.powerFromReviews(nbPositiveReviews = 1, nbNegativeReviews = 99))
    }

    @Test
    fun power_isAtMostHundred() {
        assertEquals(100, CardRules.powerFromReviews(nbPositiveReviews = 500, nbNegativeReviews = 0))
    }

    @Test
    fun power_isTenWhenGameHasNoReviews() {
        assertEquals(10, CardRules.powerFromReviews(nbPositiveReviews = 0, nbNegativeReviews = 0))
    }
}
