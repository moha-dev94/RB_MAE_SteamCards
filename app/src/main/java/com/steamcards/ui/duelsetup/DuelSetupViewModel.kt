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

    /** Les cartes choisies, dans l'ordre du choix (pour les 3 emplacements de l'équipe). */
    val selectedCards: List<GameCard>
        get() {
            val cards = ArrayList<GameCard>()
            for (appId in selectedAppIds) {
                for (card in albumCards) {
                    if (card.appId == appId) {
                        cards.add(card)
                    }
                }
            }
            return cards
        }

    /** Somme des puissances des cartes choisies. */
    val teamPower: Int
        get() {
            var total = 0
            for (card in albumCards) {
                if (selectedAppIds.contains(card.appId)) {
                    total = total + card.power
                }
            }
            return total
        }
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
                val cards = ArrayList<GameCard>()
                for (ownedCard in ownedCards) {
                    cards.add(ownedCard.card)
                }
                _uiState.value = _uiState.value.copy(isLoading = false, albumCards = cards)
            }
        }
    }

    /** Un toucher sélectionne la carte, un second la désélectionne. Au-delà de 3, le toucher est ignoré. */
    fun onCardToggled(appId: Int) {
        val state = _uiState.value
        // Nouvelle liste (copie) : on ne modifie jamais la liste de l'état actuel.
        val newSelection = ArrayList<Int>(state.selectedAppIds)
        if (newSelection.contains(appId)) {
            newSelection.remove(appId) // remove(Object) : enlève la valeur, pas la position
        } else if (newSelection.size < DuelEngine.TEAM_SIZE) {
            newSelection.add(appId)
        }
        // Sinon : équipe déjà complète, le toucher est ignoré.
        _uiState.value = state.copy(selectedAppIds = newSelection)
    }
}
