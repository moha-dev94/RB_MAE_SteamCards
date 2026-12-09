package com.steamcards.domain.rules

import com.steamcards.domain.model.GameCard
import kotlin.random.Random

/**
 * Tire le contenu d'un paquet. Pas de tirage pondéré : les proportions du catalogue
 * (2 % de Légendaires, 65 % de Communes…) suffisent à rendre les Légendaires rares.
 */
object PackDrawer {

    /**
     * Tire 5 cartes au hasard dans le catalogue. Une même carte peut sortir deux fois (doublon).
     * `random` est un paramètre pour que les tests utilisent Random(seed) et obtiennent toujours le même tirage.
     */
    fun drawPack(catalog: List<GameCard>, random: Random = Random.Default): List<GameCard> {
        if (catalog.isEmpty()) {
            throw IllegalArgumentException("Impossible de tirer un paquet dans un catalogue vide")
        }

        val pack = ArrayList<GameCard>()
        for (i in 0 until CardRules.CARDS_PER_PACK) {
            val index = random.nextInt(catalog.size)
            pack.add(catalog[index])
        }
        return pack
    }
}
