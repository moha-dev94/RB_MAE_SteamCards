package com.steamcards.ui.navigation

object Routes {
    const val HOME = "home"
    const val SHOP = "shop"
    const val ALBUM = "album"
    const val DUEL_SETUP = "duel_setup"

    const val ARG_APP_ID = "appId"
    const val ARG_APP_IDS = "appIds"
    const val DETAIL = "detail/{$ARG_APP_ID}"
    const val DUEL = "duel/{$ARG_APP_IDS}"

    fun detail(appId: Int): String = "detail/$appId"

    fun duel(appIds: List<Int>): String = "duel/${appIds.joinToString(",")}"
}
