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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.rarityLabelRes
import com.steamcards.ui.theme.SteamCardsTheme
import com.steamcards.ui.theme.rarityColor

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

/**
 * Album sans état. Tout l'écran est une seule grille qui défile : l'en-tête (titre, tri, recherche,
 * progression, filtres) est son premier élément, sur toute la largeur (GridItemSpan), puis viennent les cartes.
 */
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

    // visibleCards filtre et trie à chaque lecture : on le calcule une seule fois ici.
    val visibleCards = uiState.visibleCards
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp), // 2 colonnes en portrait, plus en paysage
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            AlbumHeader(
                uiState = uiState,
                onRarityFilterSelected = onRarityFilterSelected,
                onSearchQueryChanged = onSearchQueryChanged,
                onSortOrderSelected = onSortOrderSelected,
            )
        }
        if (visibleCards.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.album_no_card_for_filter),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(24.dp),
                )
            }
        }
        // key : Compose reconnaît chaque carte d'une recomposition à l'autre (un jeu = une case dans l'album).
        items(visibleCards, key = { it.card.appId }) { ownedCard ->
            Box(modifier = Modifier.padding(6.dp)) {
                GameCardView(
                    card = ownedCard.card,
                    modifier = Modifier.clickable { onCardClick(ownedCard.card.appId) },
                )
                if (ownedCard.quantity > 1) {
                    DuplicateBadge(
                        quantity = ownedCard.quantity,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    )
                }
            }
        }
    }
}

/** Le titre et le bouton de tri, la recherche, la fiche de progression et les filtres. */
@Composable
private fun AlbumHeader(
    uiState: AlbumUiState,
    onRarityFilterSelected: (Rarity?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSortOrderSelected: (AlbumSort) -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.album_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            SortMenu(sortOrder = uiState.sortOrder, onSortOrderSelected = onSortOrderSelected)
        }
        SearchField(query = uiState.searchQuery, onQueryChange = onSearchQueryChanged)
        CollectionProgress(uiState = uiState)
        RarityFilters(selectedRarity = uiState.selectedRarity, onRarityFilterSelected = onRarityFilterSelected)
    }
}

/** Barre de recherche arrondie, avec une croix pour l'effacer. */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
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
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
    )
}

/** « Collection 420 / 5000 », la barre de progression, puis le compte de chaque rareté. */
@Composable
private fun CollectionProgress(uiState: AlbumUiState) {
    val nbOwned = uiState.allCards.size
    val nbTotal = uiState.nbGamesInCatalog
    val progress = fractionOf(nbOwned, nbTotal)
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.album_progress_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.count_of, nbOwned, nbTotal),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            trackColor = MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
        )
        // De la plus rare à la plus courante : Légendaire, Épique, Rare, Commune.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (rarity in Rarity.entries.reversed()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(rarityLabelRes(rarity)),
                        color = rarityColor(rarity),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.count_of, uiState.nbOwnedOfRarity(rarity), uiState.nbGamesOfRarity(rarity)),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Part de la collection obtenue, entre 0 et 1 (0 si le catalogue est vide, pour ne pas diviser par 0). */
private fun fractionOf(nbOwned: Int, nbTotal: Int): Float {
    if (nbTotal == 0) {
        return 0f
    }
    return nbOwned.toFloat() / nbTotal
}

/** Petit bouton « (icône) Popularité » qui ouvre un menu avec les 4 ordres possibles. */
@Composable
private fun SortMenu(sortOrder: AlbumSort, onSortOrderSelected: (AlbumSort) -> Unit) {
    // État purement visuel (menu ouvert ou fermé) : il reste dans l'écran.
    var isMenuOpen by remember { mutableStateOf(false) }
    // Box : le menu s'ouvre juste sous le bouton.
    Box {
        OutlinedButton(onClick = { isMenuOpen = true }) {
            Icon(
                Icons.AutoMirrored.Outlined.Sort,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(18.dp),
            )
            Text(stringResource(sortLabelRes(sortOrder)))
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

/** Rangée de filtres : « Toutes » puis une puce par rareté. Défile horizontalement si l'écran est étroit. */
@Composable
private fun RarityFilters(selectedRarity: Rarity?, onRarityFilterSelected: (Rarity?) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedRarity == null,
            onClick = { onRarityFilterSelected(null) },
            label = { Text(stringResource(R.string.album_filter_all)) },
        )
        for (rarity in Rarity.entries.reversed()) { // de Légendaire à Commune
            FilterChip(
                selected = selectedRarity == rarity,
                onClick = { onRarityFilterSelected(rarity) },
                label = { Text(stringResource(rarityLabelRes(rarity))) },
            )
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
