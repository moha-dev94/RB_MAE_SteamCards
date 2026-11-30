package com.ludotheque.domain.rules

import com.ludotheque.domain.model.Rarity
import org.junit.Assert.assertEquals
import org.junit.Test

class CardRulesTest {

    @Test
    fun rarity_followsPopularityRankThresholds() {
        assertEquals(Rarity.LEGENDARY, CardRules.rarityForRank(1))
        assertEquals(Rarity.LEGENDARY, CardRules.rarityForRank(20))
        assertEquals(Rarity.EPIC, CardRules.rarityForRank(21))
        assertEquals(Rarity.EPIC, CardRules.rarityForRank(100))
        assertEquals(Rarity.RARE, CardRules.rarityForRank(101))
        assertEquals(Rarity.RARE, CardRules.rarityForRank(350))
        assertEquals(Rarity.COMMON, CardRules.rarityForRank(351))
        assertEquals(Rarity.COMMON, CardRules.rarityForRank(1000))
    }

    @Test
    fun power_isRoundedPercentageOfPositiveReviews() {
        // 8 585 370 positifs sur 10 013 570 avis = 85,7 % → 86
        assertEquals(86, CardRules.powerFromReviews(positiveReviews = 8_585_370, negativeReviews = 1_428_200))
    }

    @Test
    fun power_isAtLeastTenForBadlyRatedGames() {
        assertEquals(10, CardRules.powerFromReviews(positiveReviews = 1, negativeReviews = 99))
    }

    @Test
    fun power_isAtMostHundred() {
        assertEquals(100, CardRules.powerFromReviews(positiveReviews = 500, negativeReviews = 0))
    }

    @Test
    fun power_isTenWhenGameHasNoReviews() {
        assertEquals(10, CardRules.powerFromReviews(positiveReviews = 0, negativeReviews = 0))
    }
}
