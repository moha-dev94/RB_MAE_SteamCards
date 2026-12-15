package com.steamcards.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.domain.model.GameCard
import com.steamcards.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DetailUiState(
    val isLoading: Boolean = true,
    val card: GameCard? = null,
    val quantity: Int = 0,
) {
    val canSellDuplicate: Boolean
        get() = quantity > 1
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    catalogRepository: CatalogRepository,
    private val collectionRepository: CollectionRepository,
) : ViewModel() {
    private val appId: Int? = savedStateHandle.get<Int>(Routes.ARG_APP_ID)

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        if (appId == null) {
            _uiState.value = DetailUiState(isLoading = false, card = null)
        } else {
            viewModelScope.launch {
                catalogRepository.observeGame(appId).collect { card ->
                    _uiState.value = _uiState.value.copy(isLoading = false, card = card)
                }
            }
            viewModelScope.launch {
                collectionRepository.observeQuantity(appId).collect { quantity ->
                    _uiState.value = _uiState.value.copy(quantity = quantity)
                }
            }
        }
    }

    fun onSellDuplicate() {
        val card = _uiState.value.card
        if (card == null || !_uiState.value.canSellDuplicate) {
            return
        }
        viewModelScope.launch {
            collectionRepository.sellDuplicate(card)
        }
    }
}
