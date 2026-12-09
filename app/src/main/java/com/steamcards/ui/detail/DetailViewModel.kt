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

/**
 * Ce que l'écran Détail affiche. Trois cas :
 * - isLoading = true : la carte n'a pas encore été lue dans la base ;
 * - isLoading = false et card != null : on affiche la carte ;
 * - isLoading = false et card == null : la carte n'existe pas.
 */
data class DetailUiState(
    val isLoading: Boolean = true,
    val card: GameCard? = null,
)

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

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        if (appId == null) {
            _uiState.value = DetailUiState(isLoading = false, card = null) // carte introuvable
        } else {
            viewModelScope.launch {
                // card vaut null si le jeu n'existe pas : l'écran affichera alors « introuvable ».
                catalogRepository.observeGame(appId).collect { card ->
                    _uiState.value = DetailUiState(isLoading = false, card = card)
                }
            }
        }
    }
}
