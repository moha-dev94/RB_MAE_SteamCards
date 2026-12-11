package com.steamcards.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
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
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.theme.SteamCardsTheme

private const val STEAM_STORE_PAGE_URL = "https://store.steampowered.com/app/"

@Composable
fun DetailRoute(
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // LocalUriHandler : ouvre une adresse dans le navigateur du téléphone, sans écrire d'Intent nous-mêmes.
    val uriHandler = LocalUriHandler.current
    DetailScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenSteamPage = { appId -> uriHandler.openUri("$STEAM_STORE_PAGE_URL$appId") },
        onSellDuplicate = viewModel::onSellDuplicate,
    )
}

@Composable
fun DetailScreen(
    uiState: DetailUiState,
    onBack: () -> Unit,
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
            onBack = onBack,
            onOpenSteamPage = onOpenSteamPage,
            onSellDuplicate = onSellDuplicate,
        )
    }
}

/**
 * En haut : le bouton retour, la carte en grand, la description. En bas, à portée de pouce :
 * les exemplaires avec le bouton de vente, et « Voir sur Steam ».
 * Même technique que l'accueil : SpaceBetween pousse les boutons en bas, et tout défile sur un petit écran.
 */
@Composable
private fun CardDetail(
    card: GameCard,
    quantity: Int,
    canSellDuplicate: Boolean,
    onBack: () -> Unit,
    onOpenSteamPage: (appId: Int) -> Unit,
    onSellDuplicate: () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedIconButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.detail_back))
                }
                // widthIn : en paysage, la carte ne s'étire pas sur toute la largeur de l'écran.
                GameCardView(card = card, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth())
                var description = card.shortDescription
                if (description == null) {
                    description = stringResource(R.string.detail_no_description)
                }
                Text(text = description, style = MaterialTheme.typography.bodyLarge)
                if (card.owners.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.detail_owners, card.owners),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (quantity > 0) {
                    CopiesCard(
                        quantity = quantity,
                        sellPrice = CardRules.sellPrice(card.rarity),
                        canSellDuplicate = canSellDuplicate,
                        onSellDuplicate = onSellDuplicate,
                    )
                }
                Button(
                    onClick = { onOpenSteamPage(card.appId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null, // le texte du bouton suffit
                        modifier = Modifier.padding(end = ButtonDefaults.IconSpacing),
                    )
                    Text(stringResource(R.string.detail_open_steam))
                }
            }
        }
    }
}

/** « Exemplaires possédés 3 » et le bouton de vente, grisé tant qu'il n'y a qu'un exemplaire. */
@Composable
private fun CopiesCard(quantity: Int, sellPrice: Int, canSellDuplicate: Boolean, onSellDuplicate: () -> Unit) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.detail_quantity_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = quantity.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        }
        OutlinedButton(
            onClick = onSellDuplicate,
            enabled = canSellDuplicate,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.detail_sell_duplicate, sellPrice))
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
                onBack = {},
                onOpenSteamPage = {},
                onSellDuplicate = {},
            )
        }
    }
}
