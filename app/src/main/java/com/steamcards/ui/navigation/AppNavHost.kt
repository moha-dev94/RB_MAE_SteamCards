package com.steamcards.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.steamcards.ui.album.AlbumRoute
import com.steamcards.ui.detail.DetailRoute
import com.steamcards.ui.duel.DuelRoute
import com.steamcards.ui.duelsetup.DuelSetupRoute
import com.steamcards.ui.home.HomeRoute
import com.steamcards.ui.login.LoginRoute
import com.steamcards.ui.shop.ShopRoute

/**
 * Point d'entrée de l'interface : tant que le joueur n'est pas connecté, on n'affiche que la page de connexion.
 * rememberSaveable : il reste connecté après une rotation de l'écran, mais doit se reconnecter
 * à chaque nouveau lancement de l'application.
 */
@Composable
fun AppNavHost() {
    var isLoggedIn by rememberSaveable { mutableStateOf(false) }
    if (isLoggedIn) {
        MainNavigation()
    } else {
        // Surface : la page de connexion n'est pas dans le Scaffold, il lui faut le fond du thème (clair ou sombre).
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LoginRoute(onLoggedIn = { isLoggedIn = true })
        }
    }
}

/**
 * Graphe de navigation de l'application : associe chaque route à son écran.
 * Chaque écran reçoit des lambdas (onCardClick, onBack…) : c'est ici seulement qu'on navigue.
 */
@Composable
private fun MainNavigation() {
    val navController = rememberNavController()
    // On observe l'écran courant pour savoir quel onglet surligner et s'il faut afficher la barre.
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (currentRoute in bottomTabRoutes) {
                BottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = { route -> navigateToTab(navController, route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeRoute(onOpenShop = { navigateToTab(navController, Routes.SHOP) })
            }
            composable(Routes.SHOP) {
                ShopRoute()
            }
            composable(Routes.ALBUM) {
                AlbumRoute(onCardClick = { appId -> navController.navigate(Routes.detail(appId)) })
            }
            composable(
                route = Routes.DETAIL,
                // L'argument est typé : DetailViewModel le lit en Int dans son SavedStateHandle.
                arguments = listOf(navArgument(Routes.ARG_APP_ID) { type = NavType.IntType }),
            ) {
                DetailRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.DUEL_SETUP) {
                DuelSetupRoute(onStartDuel = { teamAppIds -> navController.navigate(Routes.duel(teamAppIds)) })
            }
            composable(Routes.DUEL) {
                // Retour précis vers la préparation : un double clic sur « Retour » ne remonte pas deux écrans.
                DuelRoute(onBack = { navController.popBackStack(Routes.DUEL_SETUP, inclusive = false) })
            }
        }
    }
}

/**
 * Navigation standard entre onglets : on ne garde qu'un exemplaire de chaque onglet
 * dans la pile (launchSingleTop) et on retrouve l'état de l'onglet quand on y revient.
 */
private fun navigateToTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
