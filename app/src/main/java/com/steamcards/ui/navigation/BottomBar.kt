package com.steamcards.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.steamcards.R
import com.steamcards.ui.theme.SteamCardsTheme

/** Un onglet de la barre du bas : sa route, son texte et son icône. */
private data class BottomTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, R.string.tab_home, Icons.Outlined.Home),
    BottomTab(Routes.SHOP, R.string.tab_shop, Icons.Outlined.Storefront),
    BottomTab(Routes.ALBUM, R.string.tab_album, Icons.Outlined.CollectionsBookmark),
    BottomTab(Routes.DUEL_SETUP, R.string.tab_duel, Icons.Outlined.SportsEsports),
)

/** Routes où la barre du bas est visible (elle est masquée sur Détail et Duel). */
val bottomTabRoutes: List<String> = bottomTabs.map { it.route }

/**
 * Barre de navigation du bas. Composable sans état (stateless) : elle reçoit l'onglet courant
 * et prévient le parent d'un clic, c'est AppNavHost qui navigue réellement.
 */
@Composable
fun BottomBar(
    currentRoute: String?,
    onTabSelected: (route: String) -> Unit,
) {
    NavigationBar {
        bottomTabs.forEach { tab ->
            NavigationBarItem(
                selected = currentRoute == tab.route,
                onClick = { onTabSelected(tab.route) },
                // Le texte sous l'icône sert déjà de description pour TalkBack.
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.labelRes)) },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BottomBarPreview() {
    SteamCardsTheme {
        BottomBar(currentRoute = Routes.ALBUM, onTabSelected = {})
    }
}
