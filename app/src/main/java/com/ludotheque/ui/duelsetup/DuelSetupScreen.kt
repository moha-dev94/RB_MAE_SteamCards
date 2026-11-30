package com.ludotheque.ui.duelsetup

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ludotheque.R
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.Rarity
import com.ludotheque.domain.rules.DuelEngine
import com.ludotheque.ui.components.GameCardView
import com.ludotheque.ui.components.LoadingState
import com.ludotheque.ui.theme.LudothequeTheme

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

/** Préparation du duel sans état : résumé de l'équipe et bouton en haut, cartes de l'album en dessous. */
@Composable
fun DuelSetupScreen(
    uiState: DuelSetupUiState,
    onCardToggled: (appId: Int) -> Unit,
    onStartDuel: () -> Unit,
) {
    when {
        uiState.isLoading -> LoadingState()
        !uiState.hasEnoughCards -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.duel_setup_need_cards, DuelEngine.TEAM_SIZE),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        else -> Column(modifier = Modifier.fillMaxSize()) {
            TeamSummary(uiState = uiState, onStartDuel = onStartDuel)
            SelectableCardGrid(
                cards = uiState.albumCards,
                selectedAppIds = uiState.selectedAppIds,
                onCardToggled = onCardToggled,
            )
        }
    }
}

@Composable
private fun TeamSummary(uiState: DuelSetupUiState, onStartDuel: () -> Unit) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.duel_setup_hint, DuelEngine.TEAM_SIZE), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = stringResource(
                R.string.duel_setup_team,
                uiState.selectedAppIds.size,
                DuelEngine.TEAM_SIZE,
                uiState.teamPower,
            ),
            style = MaterialTheme.typography.titleMedium,
        )
        Button(
            onClick = onStartDuel,
            enabled = uiState.canStartDuel, // actif seulement avec 3 cartes
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.duel_setup_start))
        }
    }
}

@Composable
private fun SelectableCardGrid(
    cards: List<GameCard>,
    selectedAppIds: List<Int>,
    onCardToggled: (appId: Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(8.dp),
    ) {
        items(cards, key = { it.appId }) { card ->
            val isSelected = card.appId in selectedAppIds
            val cardShape = RoundedCornerShape(8.dp)
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    // toggleable : comme une case à cocher, TalkBack annonce « coché / non coché ».
                    .toggleable(value = isSelected, role = Role.Checkbox, onValueChange = { onCardToggled(card.appId) })
                    .border(
                        width = 3.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = cardShape,
                    ),
            ) {
                GameCardView(card = card)
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null, // l'état coché est déjà annoncé par toggleable
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    )
                }
            }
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
    LudothequeTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            DuelSetupScreen(
                uiState = DuelSetupUiState(isLoading = false, albumCards = cards, selectedAppIds = listOf(730, 440)),
                onCardToggled = {},
                onStartDuel = {},
            )
        }
    }
}
