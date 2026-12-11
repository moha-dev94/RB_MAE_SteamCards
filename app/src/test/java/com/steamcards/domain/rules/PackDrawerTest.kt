package com.steamcards.domain.rules

import com.steamcards.fake.sampleCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PackDrawerTest {

    private val catalog = List(1000) { index -> sampleCard(appId = index + 1) }

    @Test
    fun pack_alwaysHasFiveCards() {
        repeat(20) {
            assertEquals(5, PackDrawer.drawPack(catalog).size)
        }
    }

    @Test
    fun sameSeed_givesSamePack() {
        val firstPack = PackDrawer.drawPack(catalog, Random(seed = 42))
        val secondPack = PackDrawer.drawPack(catalog, Random(seed = 42))

        assertEquals(firstPack, secondPack)
    }

    @Test
    fun cards_comeFromTheCatalog() {
        val pack = PackDrawer.drawPack(catalog, Random(seed = 7))

        assertTrue(catalog.containsAll(pack))
    }

    @Test
    fun bigPack_hasTenCards() {
        assertEquals(10, PackDrawer.drawPack(catalog, Random(seed = 3), nbCards = 10).size)
    }

    @Test
    fun duplicates_arePossible() {
        // Catalogue d'un seul jeu : les 5 cartes sont forcément ce jeu (5 exemplaires = 4 doublons).
        val pack = PackDrawer.drawPack(listOf(sampleCard(appId = 730)))

        assertEquals(List(5) { 730 }, pack.map { it.appId })
    }
}
