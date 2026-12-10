package com.steamcards.ui.shop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.steamcards.ui.components.CoinChip
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.SectionLabel
import com.steamcards.ui.components.StockBar
import com.steamcards.ui.components.formatHour
import com.steamcards.ui.theme.SteamCardsTheme

@Composable
fun ShopRoute(viewModel: ShopViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ShopScreen(
        uiState = uiState,
        onOpenFreePack = viewModel::onOpenFreePack,
        onBuyPack = viewModel::onBuyPack,
        onBuyBigPack = viewModel::onBuyBigPack,
        onRetry = viewModel::onRetry,
        onBackToShop = viewModel::onBackToShop,
    )
}

/**
 * Boutique sans état, en 3 cas :
 * - ouverture en cours : attente ;
 * - paquet ouvert : les cartes prennent tout l'écran, avec « Retour à la boutique » en bas ;
 * - sinon : les offres (et le message d'erreur s'il y en a un).
 */
@Composable
fun ShopScreen(
    uiState: ShopUiState,
    onOpenFreePack: () -> Unit,
    onBuyPack: () -> Unit,
    onBuyBigPack: () -> Unit,
    onRetry: () -> Unit,
    onBackToShop: () -> Unit,
) {
    if (uiState.packStatus == PackStatus.OPENING) {
        LoadingState()
    } else if (uiState.packStatus == PackStatus.OPENED) {
        OpenedPack(uiState = uiState, onBackToShop = onBackToShop)
    } else {
        Offers(
            uiState = uiState,
            onOpenFreePack = onOpenFreePack,
            onBuyPack = onBuyPack,
            onBuyBigPack = onBuyBigPack,
            onRetry = onRetry,
        )
    }
}

/** Le titre et le solde, puis le paquet gratuit et les deux paquets payants. */
@Composable
private fun Offers(
    uiState: ShopUiState,
    onOpenFreePack: () -> Unit,
    onBuyPack: () -> Unit,
    onBuyBigPack: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.shop_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            CoinChip(coins = uiState.coins)
        }

        if (uiState.packStatus == PackStatus.ERROR) {
            ErrorCard(messageRes = uiState.errorMessageRes, canRetry = uiState.canRetry, onRetry = onRetry)
        }

        FreePackCard(uiState = uiState, onOpenFreePack = onOpenFreePack)

        SectionLabel(text = stringResource(R.string.shop_buy_section), modifier = Modifier.padding(top = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OfferCard(
                name = stringResource(R.string.shop_classic_pack),
                nbCards = CardRules.CARDS_PER_PACK,
                price = CardRules.PACK_PRICE,
                packColor = MaterialTheme.colorScheme.primary,
                packTextColor = MaterialTheme.colorScheme.onPrimary,
                badge = null,
                onBuy = onBuyPack,
                modifier = Modifier.weight(1f),
            )
            // Le Grand paquet est de la couleur du texte : encre foncée en mode clair, crème en mode sombre.
            OfferCard(
                name = stringResource(R.string.shop_big_pack),
                nbCards = CardRules.BIG_PACK_CARDS,
                price = CardRules.BIG_PACK_PRICE,
                packColor = MaterialTheme.colorScheme.onSurface,
                packTextColor = MaterialTheme.colorScheme.surface,
                badge = stringResource(R.string.shop_big_pack_discount),
                onBuy = onBuyBigPack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** Le message d'erreur dans une fiche, avec « Réessayer » si c'est un problème de réseau. */
@Composable
private fun ErrorCard(messageRes: Int, canRetry: Boolean, onRetry: () -> Unit) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(messageRes),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (canRetry) {
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

/** Le paquet gratuit : petit paquet rouge, stock restant en barres, et le grand bouton. */
@Composable
private fun FreePackCard(uiState: ShopUiState, onOpenFreePack: () -> Unit) {
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PackPicture(
                text = "×${CardRules.CARDS_PER_PACK}",
                color = MaterialTheme.colorScheme.primary,
                textColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(width = 60.dp, height = 84.dp),
            )
            Column(
                modifier = Modifier.padding(start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.shop_free_pack_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(
                        R.string.shop_free_pack_info,
                        CardRules.CARDS_PER_PACK,
                        uiState.nbFreePacksLeft,
                        CardRules.FREE_PACKS_PER_PERIOD,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StockBar(filled = uiState.nbFreePacksLeft, total = CardRules.FREE_PACKS_PER_PERIOD)
            }
        }
        Button(
            onClick = onOpenFreePack,
            enabled = uiState.isFreePackAvailable,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            if (uiState.isFreePackAvailable) {
                Text(stringResource(R.string.shop_open_free_pack))
            } else {
                Text(stringResource(R.string.shop_free_packs_back_at, formatHour(uiState.nextFreePacksAt)))
            }
        }
    }
}

/** Une offre payante : l'image du paquet (« ×5 »), son nom, son nombre de cartes et un bouton avec le prix. */
@Composable
private fun OfferCard(
    name: String,
    nbCards: Int,
    price: Int,
    packColor: Color,
    packTextColor: Color,
    badge: String?,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfoCard(modifier = modifier) {
        Box {
            PackPicture(
                text = "×$nbCards",
                color = packColor,
                textColor = packTextColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            )
            if (badge != null) {
                Text(
                    text = badge,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.shop_pack_size, nbCards),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = onBuy, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.shop_pack_price, price),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Le dessin d'un paquet : un rectangle arrondi coloré avec un texte au centre. */
@Composable
private fun PackPicture(text: String, color: Color, textColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(color, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
    }
}

/** Le paquet ouvert prend toute la place, avec le solde en haut et « Retour à la boutique » en bas. */
@Composable
private fun OpenedPack(uiState: ShopUiState, onBackToShop: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.shop_opened_title), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.shop_opened_subtitle, uiState.packCards.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            CoinChip(coins = uiState.coins)
        }
        // weight : le paquet prend toute la hauteur restante entre le titre et le bouton.
        Box(modifier = Modifier.weight(1f)) {
            PackOpening(cards = uiState.packCards, packNumber = uiState.packNumber)
        }
        OutlinedButton(
            onClick = onBackToShop,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .height(48.dp),
        ) {
            Text(stringResource(R.string.shop_back_to_offers))
        }
    }
}

@PreviewLightDark
@Composable
private fun ShopScreenPreview() {
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            ShopScreen(
                uiState = ShopUiState(coins = 500, isFreePackAvailable = true, nbFreePacksLeft = 3),
                onOpenFreePack = {},
                onBuyPack = {},
                onBuyBigPack = {},
                onRetry = {},
                onBackToShop = {},
            )
        }
    }
}
