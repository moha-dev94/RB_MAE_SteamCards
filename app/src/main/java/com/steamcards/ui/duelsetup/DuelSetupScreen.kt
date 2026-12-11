package com.steamcards.ui.duelsetup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.steamcards.R
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.DuelEngine
import com.steamcards.ui.components.GameCardView
import com.steamcards.ui.components.InfoCard
import com.steamcards.ui.components.LoadingState
import com.steamcards.ui.components.SectionLabel
import com.steamcards.ui.theme.SteamCardsTheme

@Composable
fun DuelSetupRoute(
    onStartDuel: (teamAppIds: List<Int>) -> Unit,
    viewModel: DuelSetupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DuelSetupScreen(
        uiState = uiState,
        onCardToggled = viewModel::onCardToggled,
        onStartDuel = { onStartDuel(uiState.selectedAppIds) },
    )
}

/**
 * Préparation du duel sans état. Tout l'écran est une seule grille qui défile :
 * le titre et la fiche « Ton équipe » sont ses premiers éléments, sur toute la largeur (GridItemSpan),
 * puis viennent les cartes de l'album, 2 par ligne.
 */
@Composable
fun DuelSetupScreen(
    uiState: DuelSetupUiState,
    onCardToggled: (appId: Int) -> Unit,
    onStartDuel: () -> Unit,
) {
    if (uiState.isLoading) {
        LoadingState()
        return
    }
    if (!uiState.hasEnoughCards) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.duel_setup_need_cards, DuelEngine.TEAM_SIZE),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp), // 2 colonnes en portrait, plus en paysage
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Header(uiState = uiState, onStartDuel = onStartDuel)
        }
        items(uiState.albumCards, key = { it.appId }) { card ->
            SelectableCard(
                card = card,
                isSelected = uiState.selectedAppIds.contains(card.appId),
                onCardToggled = onCardToggled,
            )
        }
    }
}

/** Le titre, la consigne, la fiche « Ton équipe » et le petit titre « TON ALBUM ». */
@Composable
private fun Header(uiState: DuelSetupUiState, onStartDuel: () -> Unit) {
    Column(
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.duel_setup_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.duel_setup_hint, DuelEngine.TEAM_SIZE),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TeamCard(uiState = uiState, onStartDuel = onStartDuel)
        SectionLabel(text = stringResource(R.string.duel_setup_album_section))
    }
}

/** « Ton équipe » : la puissance totale, 3 emplacements (pleins ou vides) et le bouton de lancement. */
@Composable
private fun TeamCard(uiState: DuelSetupUiState, onStartDuel: () -> Unit) {
    val selectedCards = uiState.selectedCards
    InfoCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.duel_setup_team_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.duel_setup_power) + " ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = uiState.teamPower.toString(),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 0 until DuelEngine.TEAM_SIZE) {
                if (i < selectedCards.size) {
                    TeamSlot(card = selectedCards[i], modifier = Modifier.weight(1f))
                } else {
                    EmptySlot(modifier = Modifier.weight(1f))
                }
            }
        }
        Button(
            onClick = onStartDuel,
            enabled = uiState.canStartDuel, // actif seulement avec 3 cartes
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(stringResource(R.string.duel_setup_start, uiState.selectedAppIds.size, DuelEngine.TEAM_SIZE))
        }
    }
}

/** Un emplacement rempli : le nom du jeu et sa puissance, sur fond rouge. */
@Composable
private fun TeamSlot(card: GameCard, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(64.dp)
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = card.name,
            color = MaterialTheme.colorScheme.onPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp,
        )
        Text(
            text = card.power.toString(),
            color = MaterialTheme.colorScheme.onPrimary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
    }
}

/** Un emplacement encore vide : juste un contour. */
@Composable
private fun EmptySlot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(64.dp)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(10.dp)),
    )
}

/** Une carte de l'album : un toucher la choisit (contour rouge et coche), un second la retire. */
@Composable
private fun SelectableCard(card: GameCard, isSelected: Boolean, onCardToggled: (appId: Int) -> Unit) {
    var borderColor = Color.Transparent
    if (isSelected) {
        borderColor = MaterialTheme.colorScheme.primary
    }
    Box(
        modifier = Modifier
            .padding(6.dp)
            // toggleable : comme une case à cocher, TalkBack annonce « coché / non coché ».
            .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onCardToggled(card.appId) })
            .border(width = 3.dp, color = borderColor, shape = RoundedCornerShape(8.dp)),
    ) {
        GameCardView(card = card)
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null, // l'état coché est déjà annoncé par toggleable
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(50)),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DuelSetupScreenPreview() {
    val cards = listOf(
        GameCard(730, "Counter-Strike 2", "Valve", "", 2, Rarity.LEGENDARY, 86, null, null),
        GameCard(570, "Dota 2", "Valve", "", 1, Rarity.LEGENDARY, 80, null, null),
        GameCard(440, "Team Fortress 2", "Valve", "", 3, Rarity.LEGENDARY, 91, null, null),
    )
    SteamCardsTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DuelSetupScreen(
                uiState = DuelSetupUiState(isLoading = false, albumCards = cards, selectedAppIds = listOf(730, 440)),
                onCardToggled = {},
                onStartDuel = {},
            )
        }
    }
}
