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
    val selectedAppIds: List<Int> = emptyList(),
) {
    val hasEnoughCards: Boolean
        get() = albumCards.size >= DuelEngine.TEAM_SIZE

    val canStartDuel: Boolean
        get() = selectedAppIds.size == DuelEngine.TEAM_SIZE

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

    fun onCardToggled(appId: Int) {
        val state = _uiState.value
        val newSelection = ArrayList<Int>(state.selectedAppIds)
        if (newSelection.contains(appId)) {
            newSelection.remove(appId)
        } else if (newSelection.size < DuelEngine.TEAM_SIZE) {
            newSelection.add(appId)
        }
        _uiState.value = state.copy(selectedAppIds = newSelection)
    }
}
