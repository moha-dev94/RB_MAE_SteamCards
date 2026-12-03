package com.steamcards.ui.duelsetup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.rules.DuelEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DuelSetupUiState(
    val isLoading: Boolean = true,
    val albumCards: List<GameCard> = emptyList(),
    /** appId des cartes choisies, dans l'ordre du choix. */
    val selectedAppIds: List<Int> = emptyList(),
) {
    val hasEnoughCards: Boolean
        get() = albumCards.size >= DuelEngine.TEAM_SIZE

    val canStartDuel: Boolean
        get() = selectedAppIds.size == DuelEngine.TEAM_SIZE

    val teamPower: Int
        get() = albumCards.filter { it.appId in selectedAppIds }.sumOf { it.power }
}

/** ViewModel de la préparation du duel : le joueur choisit 3 cartes de son album. */
@HiltViewModel
class DuelSetupViewModel @Inject constructor(
    collectionRepository: CollectionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DuelSetupUiState())
    val uiState: StateFlow<DuelSetupUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            collectionRepository.observeAlbum().collect { ownedCards ->
                _uiState.update { it.copy(isLoading = false, albumCards = ownedCards.map { owned -> owned.card }) }
            }
        }
    }

    /** Un toucher sélectionne la carte, un second la désélectionne. Au-delà de 3, le toucher est ignoré. */
    fun onCardToggled(appId: Int) {
        _uiState.update { state ->
            val selected = state.selectedAppIds
            val newSelection = when {
                appId in selected -> selected - appId
                selected.size < DuelEngine.TEAM_SIZE -> selected + appId
                else -> selected // équipe déjà complète
            }
            state.copy(selectedAppIds = newSelection)
        }
    }
}
