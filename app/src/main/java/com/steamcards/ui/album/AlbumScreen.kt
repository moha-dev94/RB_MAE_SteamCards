package com.steamcards.ui.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.rarityLabelRes
import com.steamcards.ui.theme.SteamCardsTheme

@Composable
fun AlbumRoute(
    onCardClick: (appId: Int) -> Unit,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AlbumScreen(
        uiState = uiState,
        onRarityFilterSelected = viewModel::onRarityFilterSelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onSortOrderSelected = viewModel::onSortOrderSelected,
        onCardClick = onCardClick,
    )
}

/** Album sans état : recherche, progression, tri et filtres en haut, la grille des cartes possédées en dessous. */
@Composable
fun AlbumScreen(
    uiState: AlbumUiState,
    onRarityFilterSelected: (Rarity?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSortOrderSelected: (AlbumSort) -> Unit,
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
        SearchField(query = uiState.searchQuery, onQueryChange = onSearchQueryChanged)
        CollectionProgress(
            nbOwned = uiState.allCards.size,
            nbTotal = uiState.nbGamesInCatalog,
            sortOrder = uiState.sortOrder,
            onSortOrderSelected = onSortOrderSelected,
        )
        RarityFilters(uiState = uiState, onRarityFilterSelected = onRarityFilterSelected)

        // visibleCards filtre et trie à chaque lecture : on le calcule une seule fois ici.
        val visibleCards = uiState.visibleCards
        if (visibleCards.isEmpty()) {
            CenteredMessage(stringResource(R.string.album_no_card_for_filter))
        } else {
            CardGrid(cards = visibleCards, onCardClick = onCardClick)
        }
    }
}

/** Barre de recherche par nom, avec une croix pour l'effacer. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        placeholder = { Text(stringResource(R.string.album_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.album_search_clear))
                }
            }
        },
        singleLine = true,
    )
}

/** « Collection : 42 / 5000 », le menu de tri à droite, et une barre de progression en dessous. */
@Composable
private fun CollectionProgress(
    nbOwned: Int,
    nbTotal: Int,
    sortOrder: AlbumSort,
    onSortOrderSelected: (AlbumSort) -> Unit,
) {
    val progress = fractionOf(nbOwned, nbTotal)
    Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.album_progress, nbOwned, nbTotal),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f), // pousse le menu de tri à droite
            )
            SortMenu(sortOrder = sortOrder, onSortOrderSelected = onSortOrderSelected)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
        )
    }
}

/** Part de la collection obtenue, entre 0 et 1 (0 si le catalogue est vide, pour ne pas diviser par 0). */
private fun fractionOf(nbOwned: Int, nbTotal: Int): Float {
    if (nbTotal == 0) {
        return 0f
    }
    return nbOwned.toFloat() / nbTotal
}

/** Bouton « Trier : Popularité » qui ouvre un petit menu avec les 4 ordres possibles. */
@Composable
private fun SortMenu(sortOrder: AlbumSort, onSortOrderSelected: (AlbumSort) -> Unit) {
    // État purement visuel (menu ouvert ou fermé) : il reste dans l'écran.
    var isMenuOpen by remember { mutableStateOf(false) }
    // Box : le menu s'ouvre juste sous le bouton.
    Box {
        TextButton(onClick = { isMenuOpen = true }) {
            Text(stringResource(R.string.album_sort_label, stringResource(sortLabelRes(sortOrder))))
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            for (order in AlbumSort.entries) {
                DropdownMenuItem(
                    text = { Text(stringResource(sortLabelRes(order))) },
                    onClick = {
                        onSortOrderSelected(order)
                        isMenuOpen = false
                    },
                )
            }
        }
    }
}

private fun sortLabelRes(sortOrder: AlbumSort): Int {
    if (sortOrder == AlbumSort.NAME) {
        return R.string.album_sort_name
    }
    if (sortOrder == AlbumSort.POWER) {
        return R.string.album_sort_power
    }
    if (sortOrder == AlbumSort.RARITY) {
        return R.string.album_sort_rarity
    }
    return R.string.album_sort_popularity
}

/**
 * Rangée de filtres : « Toutes » puis une puce par rareté, avec la progression de chaque rareté
 * (ex. « LÉGENDAIRE 3/100 »). Défile horizontalement si l'écran est étroit.
 */
@Composable
private fun RarityFilters(uiState: AlbumUiState, onRarityFilterSelected: (Rarity?) -> Unit) {
    val selectedRarity = uiState.selectedRarity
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
        for (rarity in Rarity.entries.reversed()) { // de Légendaire à Commune
            val label = stringResource(
                R.string.album_rarity_count,
                stringResource(rarityLabelRes(rarity)),
                uiState.nbOwnedOfRarity(rarity),
                uiState.nbGamesOfRarity(rarity),
            )
            FilterChip(
                selected = selectedRarity == rarity,
                onClick = { onRarityFilterSelected(rarity) },
                label = { Text(label) },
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
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            AlbumScreen(
                uiState = AlbumUiState(
                    isLoading = false,
                    allCards = sampleCards,
                    nbGamesByRarity = mapOf(
                        Rarity.LEGENDARY to 100,
                        Rarity.EPIC to 400,
                        Rarity.RARE to 1250,
                        Rarity.COMMON to 3250,
                    ),
                ),
                onRarityFilterSelected = {},
                onSearchQueryChanged = {},
                onSortOrderSelected = {},
                onCardClick = {},
            )
        }
    }
}
