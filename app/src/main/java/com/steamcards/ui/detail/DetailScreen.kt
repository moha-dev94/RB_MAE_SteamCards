package com.steamcards.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.theme.SteamCardsTheme

private const val STEAM_STORE_PAGE_URL = "https://store.steampowered.com/app/"

@Composable
fun DetailRoute(viewModel: DetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // LocalUriHandler : ouvre une adresse dans le navigateur du téléphone, sans écrire d'Intent nous-mêmes.
    val uriHandler = LocalUriHandler.current
    DetailScreen(
        uiState = uiState,
        onOpenSteamPage = { appId -> uriHandler.openUri("$STEAM_STORE_PAGE_URL$appId") },
        onSellDuplicate = viewModel::onSellDuplicate,
    )
}

@Composable
fun DetailScreen(
    uiState: DetailUiState,
    onOpenSteamPage: (appId: Int) -> Unit,
    onSellDuplicate: () -> Unit,
) {
    val card = uiState.card
    if (uiState.isLoading) {
        LoadingState()
    } else if (card == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.detail_not_found), textAlign = TextAlign.Center)
        }
    } else {
        CardDetail(
            card = card,
            quantity = uiState.quantity,
            canSellDuplicate = uiState.canSellDuplicate,
            onOpenSteamPage = onOpenSteamPage,
            onSellDuplicate = onSellDuplicate,
        )
    }
}

/** La carte en grand, les exemplaires possédés, puis la description et le lien vers la page Steam. */
@Composable
private fun CardDetail(
    card: GameCard,
    quantity: Int,
    canSellDuplicate: Boolean,
    onOpenSteamPage: (appId: Int) -> Unit,
    onSellDuplicate: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // widthIn : en paysage, la carte ne s'étire pas sur toute la largeur de l'écran.
        GameCardView(card = card, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth())
        if (quantity > 0) {
            Text(stringResource(R.string.detail_quantity, quantity), style = MaterialTheme.typography.titleSmall)
            // Grisé tant que le joueur n'a qu'un exemplaire : on ne vend que les doublons.
            OutlinedButton(onClick = onSellDuplicate, enabled = canSellDuplicate) {
                Text(stringResource(R.string.detail_sell_duplicate, CardRules.sellPrice(card.rarity)))
            }
        }
        Text(
            text = card.shortDescription ?: stringResource(R.string.detail_no_description),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.widthIn(max = 480.dp),
        )
        if (card.owners.isNotBlank()) {
            Text(
                text = stringResource(R.string.detail_owners, card.owners),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            )
        }
        Button(onClick = { onOpenSteamPage(card.appId) }) {
            Icon(
                Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null, // le texte du bouton suffit
                modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
            )
            Text(stringResource(R.string.detail_open_steam))
        }
    }
}

@PreviewLightDark
@Composable
private fun DetailScreenPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DetailScreen(
                uiState = DetailUiState(
                    isLoading = false,
                    quantity = 2,
                    card = GameCard(
                        appId = 413150,
                        name = "Stardew Valley",
                        developer = "ConcernedApe",
                        owners = "20,000,000 .. 50,000,000",
                        popularityRank = 40,
                        rarity = Rarity.EPIC,
                        power = 98,
                        shortDescription = "Vous héritez de l'ancienne ferme de votre grand-père dans Stardew Valley.",
                        headerImageUrl = null,
                    ),
                ),
                onOpenSteamPage = {},
                onSellDuplicate = {},
            )
        }
    }
}
