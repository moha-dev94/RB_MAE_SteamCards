package com.ludotheque.domain.rules

import com.ludotheque.domain.model.GameCard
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
        require(catalog.isNotEmpty()) { "Impossible de tirer un paquet dans un catalogue vide" }
        return List(CardRules.CARDS_PER_PACK) { catalog.random(random) }
    }
}
