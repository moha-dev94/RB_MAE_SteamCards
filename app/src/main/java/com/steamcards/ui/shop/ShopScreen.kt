package com.steamcards.ui.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun ShopRoute(viewModel: ShopViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ShopScreen(
        uiState = uiState,
        onOpenFreePack = viewModel::onOpenFreePack,
        onBuyPack = viewModel::onBuyPack,
        onRetry = viewModel::onRetry,
    )
}

/** Boutique sans état : les boutons en haut, le paquet (ou l'attente / l'erreur) en dessous. */
@Composable
fun ShopScreen(
    uiState: ShopUiState,
    onOpenFreePack: () -> Unit,
    onBuyPack: () -> Unit,
    onRetry: () -> Unit,
) {
    val isOpening = uiState.packStatus == PackStatus.OPENING
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.home_coins, uiState.coins), style = MaterialTheme.typography.titleLarge)
            Button(
                onClick = onOpenFreePack,
                enabled = uiState.isFreePackAvailable && !isOpening,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.isFreePackAvailable) {
                    Text(stringResource(R.string.shop_open_free_pack, uiState.nbFreePacksLeft, CardRules.FREE_PACKS_PER_PERIOD))
                } else {
                    Text(stringResource(R.string.shop_free_packs_back_at, formatHour(uiState.nextFreePacksAt)))
                }
            }
            OutlinedButton(onClick = onBuyPack, enabled = !isOpening, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.shop_buy_pack, CardRules.PACK_PRICE))
            }
        }
        Box(modifier = Modifier.weight(1f)) { // weight : le paquet prend toute la hauteur restante
            PackContent(uiState = uiState, onRetry = onRetry)
        }
    }
}

@Composable
private fun PackContent(uiState: ShopUiState, onRetry: () -> Unit) {
    if (uiState.packStatus == PackStatus.IDLE) {
        CenteredMessage(stringResource(R.string.shop_hint))
    } else if (uiState.packStatus == PackStatus.OPENING) {
        LoadingState()
    } else if (uiState.packStatus == PackStatus.OPENED) {
        PackOpening(cards = uiState.packCards, packNumber = uiState.packNumber)
    } else if (uiState.canRetry) {
        ErrorState(message = stringResource(uiState.errorMessageRes), onRetry = onRetry)
    } else {
        CenteredMessage(stringResource(uiState.errorMessageRes))
    }
}

@Composable
private fun CenteredMessage(message: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text = message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

@PreviewLightDark
@Composable
private fun ShopScreenPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ShopScreen(
                uiState = ShopUiState(coins = 40, isFreePackAvailable = false, packStatus = PackStatus.IDLE),
                onOpenFreePack = {},
                onBuyPack = {},
                onRetry = {},
            )
        }
    }
}
