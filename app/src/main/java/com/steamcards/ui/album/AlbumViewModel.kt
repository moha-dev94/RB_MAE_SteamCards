package com.steamcards.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.Rarity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AlbumSort {
    POPULARITY,

    NAME,

    POWER,

    RARITY,
}

data class AlbumUiState(
    val isLoading: Boolean = true,
    val allCards: List<OwnedCard> = emptyList(),
    val selectedRarity: Rarity? = null,
    val searchQuery: String = "",
    val sortOrder: AlbumSort = AlbumSort.POPULARITY,
    val nbGamesByRarity: Map<Rarity, Int> = emptyMap(),
) {
    val visibleCards: List<OwnedCard>
        get() {
            val query = searchQuery.trim()
            val cards = ArrayList<OwnedCard>()
            for (ownedCard in allCards) {
                val matchesRarity = selectedRarity == null || ownedCard.card.rarity == selectedRarity
                val matchesSearch = query.isEmpty() || ownedCard.card.name.contains(query, ignoreCase = true)
                if (matchesRarity && matchesSearch) {
                    cards.add(ownedCard)
                }
            }
            sortCards(cards, sortOrder)
            return cards
        }

    val nbGamesInCatalog: Int
        get() {
            var total = 0
            for (nbGames in nbGamesByRarity.values) {
                total = total + nbGames
            }
            return total
        }

    fun nbGamesOfRarity(rarity: Rarity): Int {
        val nbGames = nbGamesByRarity[rarity]
        if (nbGames == null) {
            return 0
        }
        return nbGames
    }

    fun nbOwnedOfRarity(rarity: Rarity): Int {
        var count = 0
        for (ownedCard in allCards) {
            if (ownedCard.card.rarity == rarity) {
                count = count + 1
            }
        }
        return count
    }
}

private fun sortCards(cards: ArrayList<OwnedCard>, sortOrder: AlbumSort) {
    if (sortOrder == AlbumSort.NAME) {
        cards.sortWith(ByName)
    } else if (sortOrder == AlbumSort.POWER) {
        cards.sortWith(ByPowerDescending)
    } else if (sortOrder == AlbumSort.RARITY) {
        cards.sortWith(ByRarityDescending)
    }
}

private object ByName : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        return a.card.name.compareTo(b.card.name, ignoreCase = true)
    }
}

private object ByPowerDescending : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        if (a.card.power != b.card.power) {
            return b.card.power - a.card.power
        }
        return a.card.popularityRank - b.card.popularityRank
    }
}

private object ByRarityDescending : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        if (a.card.rarity != b.card.rarity) {
            return b.card.rarity.ordinal - a.card.rarity.ordinal
        }
        return a.card.popularityRank - b.card.popularityRank
    }
}

@HiltViewModel
class AlbumViewModel @Inject constructor(
    collectionRepository: CollectionRepository,
    catalogRepository: CatalogRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AlbumUiState())
    val uiState: StateFlow<AlbumUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            collectionRepository.observeAlbum().collect { cards ->
                _uiState.value = _uiState.value.copy(isLoading = false, allCards = cards)
            }
        }
        viewModelScope.launch {
            catalogRepository.observeNbGamesByRarity().collect { nbGamesByRarity ->
                _uiState.value = _uiState.value.copy(nbGamesByRarity = nbGamesByRarity)
            }
        }
    }

    fun onRarityFilterSelected(rarity: Rarity?) {
        _uiState.value = _uiState.value.copy(selectedRarity = rarity)
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun onSortOrderSelected(sortOrder: AlbumSort) {
        _uiState.value = _uiState.value.copy(sortOrder = sortOrder)
    }
}
