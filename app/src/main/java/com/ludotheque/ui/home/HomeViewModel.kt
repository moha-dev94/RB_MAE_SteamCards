package com.ludotheque.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ludotheque.data.repository.CatalogRepository
import com.ludotheque.data.repository.CollectionRepository
import com.ludotheque.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Où en est le téléchargement du catalogue SteamSpy. */
enum class CatalogStatus { LOADING, READY, ERROR }

/** Tout ce que l'écran d'accueil affiche. Valeurs par défaut = état avant le premier chargement. */
data class HomeUiState(
    val catalogStatus: CatalogStatus = CatalogStatus.LOADING,
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    val cardCount: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
)

/**
 * ViewModel de l'accueil : synchronise le catalogue au lancement, et suit les chiffres du joueur.
 * Il survit à la rotation de l'écran : la synchronisation n'est pas relancée à chaque rotation.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val playerRepository: PlayerRepository,
    private val collectionRepository: CollectionRepository,
) : ViewModel() {

    // Privé et modifiable dans le ViewModel ; public et en lecture seule pour l'écran.
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observePlayerStats()
        syncCatalog()
    }

    /** Bouton « Réessayer » de l'état d'erreur. */
    fun onRetry() {
        syncCatalog()
    }

    private fun syncCatalog() {
        _uiState.update { it.copy(catalogStatus = CatalogStatus.LOADING) }
        viewModelScope.launch {
            val result = catalogRepository.syncCatalogIfNeeded()
            val status = if (result.isSuccess) CatalogStatus.READY else CatalogStatus.ERROR
            _uiState.update { it.copy(catalogStatus = status) }
        }
    }

    private fun observePlayerStats() {
        viewModelScope.launch {
            // combine : à chaque changement d'un des trois flux, ce bloc reçoit la dernière valeur des trois.
            combine(
                playerRepository.observePlayer(),
                collectionRepository.observeCardCount(),
                playerRepository.observeDuelRecord(),
            ) { player, cardCount, duelRecord ->
                _uiState.update {
                    it.copy(
                        coins = player.coins,
                        isFreePackAvailable = player.isFreePackAvailable,
                        cardCount = cardCount,
                        wins = duelRecord.wins,
                        losses = duelRecord.losses,
                    )
                }
            }.collect() // collect() démarre l'écoute ; elle dure tant que le ViewModel existe
        }
    }
}
