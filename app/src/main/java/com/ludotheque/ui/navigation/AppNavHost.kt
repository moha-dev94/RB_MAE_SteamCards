package com.ludotheque.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ludotheque.R
import com.ludotheque.ui.components.PlaceholderScreen
import com.ludotheque.ui.home.HomeRoute
import com.ludotheque.ui.shop.ShopRoute

/**
 * Graphe de navigation de l'application : associe chaque route à son écran.
 * Les écrans encore provisoires (PlaceholderScreen) seront remplacés par leur XxxRoute
 * dans les phases suivantes.
 */
@Composable
fun AppNavHost() {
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
                PlaceholderScreen(
                    title = stringResource(R.string.screen_album),
                    actionLabel = stringResource(R.string.placeholder_open_detail),
                    onAction = { navController.navigate(Routes.detail(appId = 730)) },
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(Routes.ARG_APP_ID) { type = NavType.IntType }),
            ) { backStackEntry ->
                val appId = backStackEntry.arguments?.getInt(Routes.ARG_APP_ID) ?: 0
                PlaceholderScreen(title = stringResource(R.string.screen_detail, appId))
            }
            composable(Routes.DUEL_SETUP) {
                PlaceholderScreen(
                    title = stringResource(R.string.screen_duel_setup),
                    actionLabel = stringResource(R.string.placeholder_start_duel),
                    onAction = { navController.navigate(Routes.duel(listOf(730, 570, 440))) },
                )
            }
            composable(Routes.DUEL) { backStackEntry ->
                val appIds = backStackEntry.arguments?.getString(Routes.ARG_APP_IDS).orEmpty()
                PlaceholderScreen(title = stringResource(R.string.screen_duel, appIds))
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
