package com.steamcards.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

@Composable
fun AppNavHost(sessionViewModel: SessionViewModel = hiltViewModel()) {
    val isLoggedIn by sessionViewModel.isLoggedIn.collectAsStateWithLifecycle()
    if (isLoggedIn) {
        MainNavigation()
    } else {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LoginRoute(onLoggedIn = sessionViewModel::onLoggedIn)
        }
    }
}

@Composable
private fun MainNavigation() {
    val navController = rememberNavController()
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
                arguments = listOf(navArgument(Routes.ARG_APP_ID) { type = NavType.IntType }),
            ) {
                DetailRoute(onBack = { navController.popBackStack() })
            }
            composable(Routes.DUEL_SETUP) {
                DuelSetupRoute(onStartDuel = { teamAppIds -> navController.navigate(Routes.duel(teamAppIds)) })
            }
            composable(Routes.DUEL) {
                DuelRoute(onBack = { navController.popBackStack(Routes.DUEL_SETUP, inclusive = false) })
            }
        }
    }
}

private fun navigateToTab(navController: NavController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
