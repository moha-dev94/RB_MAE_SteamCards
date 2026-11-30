package com.ludotheque.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ludotheque.data.repository.CollectionRepository
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.domain.model.Rarity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
        get() = if (selectedRarity == null) allCards else allCards.filter { it.card.rarity == selectedRarity }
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
                _uiState.update { it.copy(isLoading = false, allCards = cards) }
            }
        }
    }

    /** null = afficher toutes les raretés. */
    fun onRarityFilterSelected(rarity: Rarity?) {
        _uiState.update { it.copy(selectedRarity = rarity) }
    }
}
