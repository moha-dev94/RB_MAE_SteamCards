package com.steamcards.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.CoinIcon
import com.steamcards.ui.components.ErrorState
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.StockBar
import com.steamcards.ui.components.formatHour
import com.steamcards.ui.theme.SteamCardsTheme

@Composable
fun HomeRoute(
    onOpenShop: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(uiState = uiState, onOpenShop = onOpenShop, onRetry = viewModel::onRetry)
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenShop: () -> Unit,
    onRetry: () -> Unit,
) {
    if (uiState.catalogStatus == CatalogStatus.LOADING) {
        LoadingState()
    } else if (uiState.catalogStatus == CatalogStatus.ERROR) {
        ErrorState(message = stringResource(R.string.home_catalog_error), onRetry = onRetry)
    } else {
        HomeContent(uiState, onOpenShop)
    }
}

@Composable
private fun HomeContent(uiState: HomeUiState, onOpenShop: () -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                CoinsCard(coins = uiState.coins)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Outlined.CollectionsBookmark, uiState.nbCards, R.string.home_stat_album, Modifier.weight(1f))
                    StatTile(Icons.Outlined.GridView, uiState.nbGames, R.string.home_stat_catalog, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(Icons.Outlined.EmojiEvents, uiState.wins, R.string.home_stat_wins, Modifier.weight(1f))
                    StatTile(Icons.Outlined.HighlightOff, uiState.losses, R.string.home_stat_losses, Modifier.weight(1f))
                }
            }
            FreePacksCard(uiState = uiState, onOpenShop = onOpenShop, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun CoinsCard(coins: Int) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoinIcon(size = 56.dp)
            Column(modifier = Modifier.padding(start = 16.dp)) {
                Text(
                    text = stringResource(R.string.home_coins_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = coins.toString(),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 40.sp,
                )
            }
        }
    }
}

@Composable
private fun StatTile(icon: ImageVector, value: Int, labelRes: Int, modifier: Modifier = Modifier) {
    InfoCard(modifier = modifier.height(160.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
            text = value.toString(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
        )
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FreePacksCard(uiState: HomeUiState, onOpenShop: () -> Unit, modifier: Modifier = Modifier) {
    InfoCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.home_free_packs_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.count_of, uiState.nbFreePacksLeft, CardRules.FREE_PACKS_PER_PERIOD),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        }
        StockBar(filled = uiState.nbFreePacksLeft, total = CardRules.FREE_PACKS_PER_PERIOD)
        Button(
            onClick = onOpenShop,
            enabled = uiState.isFreePackAvailable,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (uiState.isFreePackAvailable) {
                Text(stringResource(R.string.home_open_free_pack))
            } else {
                Text(stringResource(R.string.home_free_pack_taken, formatHour(uiState.nextFreePacksAt)))
            }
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
                    coins = 500,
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
