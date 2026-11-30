package com.ludotheque.ui.navigation

/**
 * Toutes les routes de navigation, en chaînes de caractères, regroupées ici
 * pour ne jamais taper une route « à la main » ailleurs dans le code.
 */
object Routes {
    // Les 4 onglets de la barre du bas
    const val HOME = "home"
    const val SHOP = "shop"
    const val ALBUM = "album"
    const val DUEL_SETUP = "duel_setup"

    // Écrans qui s'ouvrent par-dessus les onglets (barre du bas masquée)
    const val ARG_APP_ID = "appId"
    const val ARG_APP_IDS = "appIds"
    const val DETAIL = "detail/{$ARG_APP_ID}"
    const val DUEL = "duel/{$ARG_APP_IDS}"

    /** Construit la route du détail d'une carte, ex. "detail/730". */
    fun detail(appId: Int): String = "detail/$appId"

    /** Construit la route du duel avec les 3 cartes choisies, ex. "duel/730,570,440". */
    fun duel(appIds: List<Int>): String = "duel/${appIds.joinToString(",")}"
}
