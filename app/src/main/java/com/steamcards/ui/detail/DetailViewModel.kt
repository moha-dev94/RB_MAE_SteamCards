package com.steamcards.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.domain.model.GameCard
import com.steamcards.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Les trois états possibles de l'écran Détail. */
sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val card: GameCard) : DetailUiState
    data object NotFound : DetailUiState
}

/**
 * ViewModel du détail d'une carte.
 * SavedStateHandle contient les arguments de la route : Navigation y range l'appId de "detail/{appId}",
 * et Hilt le donne au ViewModel. L'écran n'a donc pas à transmettre l'appId lui-même.
 */
@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    catalogRepository: CatalogRepository,
) : ViewModel() {

    private val appId: Int? = savedStateHandle.get<Int>(Routes.ARG_APP_ID)

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        if (appId == null) {
            _uiState.value = DetailUiState.NotFound
        } else {
            viewModelScope.launch {
                catalogRepository.observeGame(appId).collect { card ->
                    _uiState.value = if (card == null) DetailUiState.NotFound else DetailUiState.Success(card)
                }
            }
        }
    }
}
