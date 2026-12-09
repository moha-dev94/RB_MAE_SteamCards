package com.steamcards.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlbumUiState(
    /** true jusqu'à la première lecture de la base, pour ne pas afficher « album vide » trop tôt. */
    val isLoading: Boolean = true,
    val allCards: List<OwnedCard> = emptyList(),
    /** Rareté choisie dans les filtres ; null = « Toutes ». */
    val selectedRarity: Rarity? = null,
) {
    /** Les cartes à afficher, selon le filtre. Calculées à partir des deux champs ci-dessus. */
    val visibleCards: List<OwnedCard>
        get() {
            if (selectedRarity == null) {
                return allCards
            }
            val cards = ArrayList<OwnedCard>()
            for (ownedCard in allCards) {
                if (ownedCard.card.rarity == selectedRarity) {
                    cards.add(ownedCard)
                }
            }
            return cards
        }
}

/** ViewModel de l'album : suit les cartes possédées (depuis Room, donc hors ligne) et le filtre choisi. */
@HiltViewModel
class AlbumViewModel @Inject constructor(
    collectionRepository: CollectionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumUiState())
    val uiState: StateFlow<AlbumUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Chaque nouveau paquet ouvert met l'album à jour tout seul (Flow Room).
            collectionRepository.observeAlbum().collect { cards ->
                _uiState.value = _uiState.value.copy(isLoading = false, allCards = cards)
            }
        }
    }

    /** null = afficher toutes les raretés. */
    fun onRarityFilterSelected(rarity: Rarity?) {
        _uiState.value = _uiState.value.copy(selectedRarity = rarity)
    }
}
