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

/** Ordre d'affichage des cartes de l'album. */
enum class AlbumSort {
    /** Du jeu le plus possédé sur Steam au moins possédé (l'ordre de la base). */
    POPULARITY,

    /** Par ordre alphabétique. */
    NAME,

    /** De la plus puissante à la moins puissante. */
    POWER,

    /** De la plus rare (Légendaire) à la plus courante (Commune). */
    RARITY,
}

data class AlbumUiState(
    /** true jusqu'à la première lecture de la base, pour ne pas afficher « album vide » trop tôt. */
    val isLoading: Boolean = true,
    val allCards: List<OwnedCard> = emptyList(),
    /** Rareté choisie dans les filtres ; null = « Toutes ». */
    val selectedRarity: Rarity? = null,
    /** Texte tapé dans la recherche ; vide = pas de recherche. */
    val searchQuery: String = "",
    val sortOrder: AlbumSort = AlbumSort.POPULARITY,
    /** Nombre de jeux du catalogue pour chaque rareté, pour la progression de la collection. */
    val nbGamesByRarity: Map<Rarity, Int> = emptyMap(),
) {
    /** Les cartes à afficher : filtrées par rareté et par recherche, puis triées. */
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

    /** Nombre total de jeux dans le catalogue (somme de toutes les raretés). */
    val nbGamesInCatalog: Int
        get() {
            var total = 0
            for (nbGames in nbGamesByRarity.values) {
                total = total + nbGames
            }
            return total
        }

    /** Nombre de jeux de cette rareté dans le catalogue. */
    fun nbGamesOfRarity(rarity: Rarity): Int {
        val nbGames = nbGamesByRarity[rarity]
        if (nbGames == null) {
            return 0
        }
        return nbGames
    }

    /** Nombre de jeux différents de cette rareté dans l'album (un doublon compte une seule fois). */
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

/** Trie la liste sur place. POPULARITY : rien à faire, la base renvoie déjà les cartes dans cet ordre. */
private fun sortCards(cards: ArrayList<OwnedCard>, sortOrder: AlbumSort) {
    if (sortOrder == AlbumSort.NAME) {
        cards.sortWith(ByName)
    } else if (sortOrder == AlbumSort.POWER) {
        cards.sortWith(ByPowerDescending)
    } else if (sortOrder == AlbumSort.RARITY) {
        cards.sortWith(ByRarityDescending)
    }
}

// Un Comparator dit qui passe en premier : un nombre négatif si a passe avant b, positif si b passe avant a.

private object ByName : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        return a.card.name.compareTo(b.card.name, ignoreCase = true)
    }
}

private object ByPowerDescending : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        if (a.card.power != b.card.power) {
            return b.card.power - a.card.power // la plus puissante d'abord
        }
        return a.card.popularityRank - b.card.popularityRank // à égalité : la plus populaire d'abord
    }
}

private object ByRarityDescending : Comparator<OwnedCard> {
    override fun compare(a: OwnedCard, b: OwnedCard): Int {
        if (a.card.rarity != b.card.rarity) {
            // Dans l'enum Rarity, COMMON est en premier et LEGENDARY en dernier : on inverse pour avoir la plus rare d'abord.
            return b.card.rarity.ordinal - a.card.rarity.ordinal
        }
        return a.card.popularityRank - b.card.popularityRank
    }
}

/**
 * ViewModel de l'album : suit les cartes possédées et la taille du catalogue (depuis Room, donc hors ligne),
 * ainsi que les filtres, la recherche et le tri choisis.
 */
@HiltViewModel
class AlbumViewModel @Inject constructor(
    collectionRepository: CollectionRepository,
    catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlbumUiState())
    val uiState: StateFlow<AlbumUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Chaque nouveau paquet ouvert ou doublon vendu met l'album à jour tout seul (Flow Room).
            collectionRepository.observeAlbum().collect { cards ->
                _uiState.value = _uiState.value.copy(isLoading = false, allCards = cards)
            }
        }
        viewModelScope.launch {
            // Le catalogue grandit pendant le téléchargement des pages suivantes : la progression suit.
            catalogRepository.observeNbGamesByRarity().collect { nbGamesByRarity ->
                _uiState.value = _uiState.value.copy(nbGamesByRarity = nbGamesByRarity)
            }
        }
    }

    /** null = afficher toutes les raretés. */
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
