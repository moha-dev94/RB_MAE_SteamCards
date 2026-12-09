package com.steamcards.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.data.repository.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Où en est le téléchargement du catalogue SteamSpy. */
enum class CatalogStatus { LOADING, READY, ERROR }

/** Tout ce que l'écran d'accueil affiche. Valeurs par défaut = état avant le premier chargement. */
data class HomeUiState(
    val catalogStatus: CatalogStatus = CatalogStatus.LOADING,
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    /** Paquets gratuits encore disponibles (0 à 5). */
    val nbFreePacksLeft: Int = 0,
    /** Heure à laquelle les paquets gratuits reviennent (millisecondes depuis 1970). */
    val nextFreePacksAt: Long = 0,
    val nbCards: Int = 0,
    /** Nombre de jeux dans le catalogue : augmente pendant le téléchargement des pages suivantes. */
    val nbGames: Int = 0,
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

    /** Pour ne lancer qu'une seule fois le téléchargement des pages suivantes (même après « Réessayer »). */
    private var isDownloadingMorePages = false

    init {
        observePlayerStats()
        syncCatalog()
    }

    /** Bouton « Réessayer » de l'état d'erreur. */
    fun onRetry() {
        syncCatalog()
    }

    private fun syncCatalog() {
        _uiState.value = _uiState.value.copy(catalogStatus = CatalogStatus.LOADING)
        viewModelScope.launch {
            val result = catalogRepository.syncCatalogIfNeeded()
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(catalogStatus = CatalogStatus.READY)
                downloadMorePages()
            } else {
                _uiState.value = _uiState.value.copy(catalogStatus = CatalogStatus.ERROR)
            }
        }
    }

    /**
     * La première page suffit pour jouer : les suivantes arrivent en arrière-plan, une par minute.
     * viewModelScope : le téléchargement continue tant que l'accueil existe (il reste en mémoire sous les autres onglets).
     */
    private fun downloadMorePages() {
        if (isDownloadingMorePages) {
            return
        }
        isDownloadingMorePages = true
        viewModelScope.launch {
            catalogRepository.downloadMissingPages()
        }
    }

    /**
     * Quatre écoutes séparées : chacune met à jour sa partie de l'écran dès que sa donnée change.
     * collect() écoute en continu, tant que le ViewModel existe.
     */
    private fun observePlayerStats() {
        viewModelScope.launch {
            playerRepository.observePlayer().collect { player ->
                _uiState.value = _uiState.value.copy(
                    coins = player.coins,
                    isFreePackAvailable = player.isFreePackAvailable,
                    nbFreePacksLeft = player.nbFreePacksLeft,
                    nextFreePacksAt = player.nextFreePacksAt,
                )
            }
        }
        viewModelScope.launch {
            collectionRepository.observeNbCards().collect { nbCards ->
                _uiState.value = _uiState.value.copy(nbCards = nbCards)
            }
        }
        viewModelScope.launch {
            catalogRepository.observeNbGames().collect { nbGames ->
                _uiState.value = _uiState.value.copy(nbGames = nbGames)
            }
        }
        viewModelScope.launch {
            playerRepository.observeDuelRecord().collect { duelRecord ->
                _uiState.value = _uiState.value.copy(wins = duelRecord.wins, losses = duelRecord.losses)
            }
        }
    }
}
