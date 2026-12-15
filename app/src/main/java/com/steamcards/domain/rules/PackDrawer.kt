package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import kotlin.random.Random

object PackDrawer {
    fun drawPack(
        catalog: List<GameCard>,
        random: Random = Random.Default,
        nbCards: Int = CardRules.CARDS_PER_PACK,
    ): List<GameCard> {
        if (catalog.isEmpty()) {
            throw IllegalArgumentException("Impossible de tirer un paquet dans un catalogue vide")
        }

        val pack = ArrayList<GameCard>()
        for (i in 0 until nbCards) {
            val index = random.nextInt(catalog.size)
            pack.add(catalog[index])
        }
        return pack
    }
}
