package com.ludotheque.ui.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ludotheque.R
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.domain.model.Rarity
import com.ludotheque.ui.components.GameCardView
import com.ludotheque.ui.components.LoadingState
import com.ludotheque.ui.components.rarityLabelRes
import com.ludotheque.ui.theme.LudothequeTheme

@Composable
fun AlbumRoute(
    onCardClick: (appId: Int) -> Unit,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AlbumScreen(
        uiState = uiState,
        onRarityFilterSelected = viewModel::onRarityFilterSelected,
        onCardClick = onCardClick,
    )
}

/** Album sans état : les filtres en haut, la grille des cartes possédées en dessous. */
@Composable
fun AlbumScreen(
    uiState: AlbumUiState,
    onRarityFilterSelected: (Rarity?) -> Unit,
    onCardClick: (appId: Int) -> Unit,
) {
    if (uiState.isLoading) {
        LoadingState()
        return
    }
    if (uiState.allCards.isEmpty()) {
        CenteredMessage(stringResource(R.string.album_empty))
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        RarityFilters(selectedRarity = uiState.selectedRarity, onRarityFilterSelected = onRarityFilterSelected)
        if (uiState.visibleCards.isEmpty()) {
            CenteredMessage(stringResource(R.string.album_no_card_for_filter))
        } else {
            CardGrid(cards = uiState.visibleCards, onCardClick = onCardClick)
        }
    }
}

/** Rangée de filtres : « Toutes » puis une puce par rareté. Défile horizontalement si l'écran est étroit. */
@Composable
private fun RarityFilters(selectedRarity: Rarity?, onRarityFilterSelected: (Rarity?) -> Unit) {
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedRarity == null,
            onClick = { onRarityFilterSelected(null) },
            label = { Text(stringResource(R.string.album_filter_all)) },
        )
        Rarity.entries.reversed().forEach { rarity -> // de Légendaire à Commune
            FilterChip(
                selected = selectedRarity == rarity,
                onClick = { onRarityFilterSelected(rarity) },
                label = { Text(stringResource(rarityLabelRes(rarity))) },
            )
        }
    }
}

@Composable
private fun CardGrid(cards: List<OwnedCard>, onCardClick: (appId: Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(8.dp),
    ) {
        // key : Compose reconnaît chaque carte d'une recomposition à l'autre (un jeu = une case dans l'album).
        items(cards, key = { it.card.appId }) { ownedCard ->
            Box(modifier = Modifier.padding(8.dp)) {
                GameCardView(
                    card = ownedCard.card,
                    modifier = Modifier.clickable { onCardClick(ownedCard.card.appId) },
                )
                if (ownedCard.quantity > 1) {
                    DuplicateBadge(
                        quantity = ownedCard.quantity,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    )
                }
            }
        }
    }
}

/** Pastille « x2 » sur les cartes possédées en plusieurs exemplaires. */
@Composable
private fun DuplicateBadge(quantity: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Text(
            text = stringResource(R.string.album_duplicate_badge, quantity),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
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
private fun AlbumScreenPreview() {
    val sampleCards = listOf(
        OwnedCard(GameCard(730, "Counter-Strike 2", "Valve", "", 2, Rarity.LEGENDARY, 86, null, null), quantity = 2),
        OwnedCard(GameCard(413150, "Stardew Valley", "ConcernedApe", "", 40, Rarity.EPIC, 98, null, null), quantity = 1),
    )
    LudothequeTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            AlbumScreen(
                uiState = AlbumUiState(isLoading = false, allCards = sampleCards),
                onRarityFilterSelected = {},
                onCardClick = {},
            )
        }
    }
}
