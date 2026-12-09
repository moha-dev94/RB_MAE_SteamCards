package com.steamcards.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.ErrorState
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.formatHour
import com.steamcards.ui.theme.SteamCardsTheme

/**
 * Point d'entrée de l'écran : récupère le ViewModel et son état, puis délègue l'affichage
 * à HomeScreen, qui ne connaît ni le ViewModel ni Hilt (state hoisting).
 */
@Composable
fun HomeRoute(
    onOpenShop: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    // collectAsStateWithLifecycle : arrête d'écouter quand l'application passe en arrière-plan.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onOpenShop = onOpenShop, onRetry = viewModel::onRetry)
}

/** Écran d'accueil sans état : il affiche uiState et remonte les clics. */
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenShop: () -> Unit,
    onRetry: () -> Unit,
) {
    when (uiState.catalogStatus) {
        CatalogStatus.LOADING -> LoadingState()
        CatalogStatus.ERROR -> ErrorState(message = stringResource(R.string.home_catalog_error), onRetry = onRetry)
        CatalogStatus.READY -> HomeContent(uiState, onOpenShop)
    }
}

@Composable
private fun HomeContent(uiState: HomeUiState, onOpenShop: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()) // en paysage, le contenu peut dépasser l'écran
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
        PlayerSummary(uiState)
        Button(
            onClick = onOpenShop,
            enabled = uiState.isFreePackAvailable, // grisé quand les 5 paquets gratuits ont été pris
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (uiState.isFreePackAvailable) {
                Text(stringResource(R.string.home_free_pack_available, uiState.nbFreePacksLeft, CardRules.FREE_PACKS_PER_PERIOD))
            } else {
                Text(stringResource(R.string.home_free_pack_taken, formatHour(uiState.nextFreePacksAt)))
            }
        }
    }
}

/** La « fiche » du joueur : pièces, taille de l'album et bilan des duels. */
@Composable
private fun PlayerSummary(uiState: HomeUiState) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.home_coins, uiState.coins), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.home_card_count, uiState.nbCards))
            Text(stringResource(R.string.home_catalog_size, uiState.nbGames))
            Text(stringResource(R.string.home_duel_record, uiState.wins, uiState.losses))
        }
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                uiState = HomeUiState(
                    catalogStatus = CatalogStatus.READY,
                    coins = 230,
                    isFreePackAvailable = true,
                    nbFreePacksLeft = 3,
                    nbCards = 12,
                    nbGames = 5000,
                    wins = 3,
                    losses = 1,
                ),
                onOpenShop = {},
                onRetry = {},
            )
        }
    }
}
