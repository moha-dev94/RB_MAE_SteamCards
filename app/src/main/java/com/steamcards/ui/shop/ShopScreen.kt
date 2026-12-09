package com.steamcards.ui.shop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.rules.CardRules
import com.steamcards.ui.components.ErrorState
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.theme.SteamCardsTheme
import kotlinx.coroutines.delay

private const val FLIP_DURATION_MILLIS = 600
private const val DELAY_BETWEEN_CARDS_MILLIS = 400L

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
                Text(stringResource(R.string.shop_open_free_pack))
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
        OpenedPack(cards = uiState.packCards, packNumber = uiState.packNumber)
    } else if (uiState.canRetry) {
        ErrorState(message = stringResource(uiState.errorMessageRes), onRetry = onRetry)
    } else {
        CenteredMessage(stringResource(uiState.errorMessageRes))
    }
}

/** Les 5 cartes du paquet, qui se retournent l'une après l'autre. */
@Composable
private fun OpenedPack(cards: List<GameCard>, packNumber: Int) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp), // 2 colonnes en portrait, plus en paysage
        contentPadding = PaddingValues(8.dp),
    ) {
        // Clé unique par paquet et par position : un même jeu peut apparaître deux fois dans un paquet,
        // donc l'appId seul ne suffirait pas (deux éléments avec la même clé font planter la grille).
        itemsIndexed(cards, key = { index, card -> "$packNumber-$index-${card.appId}" }) { index, card ->
            FlippingCard(
                card = card,
                revealDelayMillis = index * DELAY_BETWEEN_CARDS_MILLIS,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

/**
 * Carte qui commence face cachée puis se retourne (l'unique animation de l'application).
 * La rotation autour de l'axe vertical (rotationY) va de 0° à 180° :
 * avant 90°, on voit le dos ; après 90°, on voit la face.
 */
@Composable
private fun FlippingCard(card: GameCard, revealDelayMillis: Long, modifier: Modifier = Modifier) {
    // État purement visuel, donc gardé dans l'écran et pas dans le ViewModel.
    // rememberSaveable : une carte déjà retournée le reste après une rotation de l'écran.
    var isRevealed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(revealDelayMillis)
        isRevealed = true
    }
    val rotation by animateFloatAsState(
        targetValue = if (isRevealed) 180f else 0f,
        animationSpec = tween(durationMillis = FLIP_DURATION_MILLIS),
        label = "retournement de carte",
    )
    val isFaceVisible = rotation >= 90f

    Box(
        modifier = modifier.graphicsLayer {
            rotationY = rotation
            cameraDistance = 12f * density // sans ça, la perspective déforme trop la carte
        },
    ) {
        // La face est toujours là (c'est elle qui donne sa taille à la carte), mais invisible au début.
        // Elle est pré-tournée de 180° pour ne pas apparaître à l'envers une fois retournée.
        GameCardView(
            card = card,
            modifier = Modifier.graphicsLayer {
                rotationY = 180f
                alpha = if (isFaceVisible) 1f else 0f
            },
        )
        if (!isFaceVisible) {
            CardBack(Modifier.matchParentSize())
        }
    }
}

/** Le dos d'une fiche : le nom de l'application, comme un tampon de bibliothèque. */
@Composable
private fun CardBack(modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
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
