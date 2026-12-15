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

enum class CatalogStatus { LOADING, READY, ERROR }

data class HomeUiState(
    val catalogStatus: CatalogStatus = CatalogStatus.LOADING,
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    val nbFreePacksLeft: Int = 0,
    val nextFreePacksAt: Long = 0,
    val nbCards: Int = 0,
    val nbGames: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogRepository: CatalogRepository,
    private val playerRepository: PlayerRepository,
    private val collectionRepository: CollectionRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var isDownloadingMorePages = false

    init {
        observePlayerStats()
        syncCatalog()
    }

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

    private fun downloadMorePages() {
        if (isDownloadingMorePages) {
            return
        }
        isDownloadingMorePages = true
        viewModelScope.launch {
            catalogRepository.downloadMissingPages()
        }
    }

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
