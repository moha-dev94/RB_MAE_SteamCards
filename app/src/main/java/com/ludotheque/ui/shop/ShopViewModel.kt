package com.ludotheque.ui.shop

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ludotheque.R
import com.ludotheque.data.repository.CollectionRepository
import com.ludotheque.data.repository.PaymentRefusedException
import com.ludotheque.data.repository.PlayerRepository
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.PackPayment
import com.ludotheque.domain.rules.CardRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Où en est l'ouverture du paquet. sealed : l'écran doit traiter chaque cas, le compilateur le vérifie. */
sealed interface PackState {
    /** Aucun paquet ouvert pour l'instant. */
    data object Idle : PackState

    /** Appels au Store en cours. */
    data object Opening : PackState

    /** `packNumber` change à chaque paquet : l'écran s'en sert pour rejouer l'animation de retournement. */
    data class Opened(val cards: List<GameCard>, val packNumber: Int) : PackState

    /** Message à afficher (texte de strings.xml) ; `canRetry` = afficher le bouton « Réessayer ». */
    data class Error(@StringRes val messageRes: Int, val canRetry: Boolean) : PackState
}

data class ShopUiState(
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    val packState: PackState = PackState.Idle,
)

/**
 * ViewModel de la boutique : vérifie que le joueur peut payer, lance l'ouverture
 * via le repository, et traduit le résultat en état d'écran.
 */
@HiltViewModel
class ShopViewModel @Inject constructor(
    private val collectionRepository: CollectionRepository,
    playerRepository: PlayerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    /** Le dernier mode de paiement tenté, pour que « Réessayer » refasse la même chose. */
    private var lastPayment: PackPayment? = null
    private var openedPackCount = 0

    init {
        viewModelScope.launch {
            // Le solde et le paquet gratuit se mettent à jour tout seuls après chaque ouverture.
            playerRepository.observePlayer().collect { player ->
                _uiState.update { it.copy(coins = player.coins, isFreePackAvailable = player.isFreePackAvailable) }
            }
        }
    }

    fun onOpenFreePack() {
        if (!_uiState.value.isFreePackAvailable) {
            showError(R.string.shop_free_pack_taken, canRetry = false)
            return
        }
        openPack(PackPayment.FREE)
    }

    fun onBuyPack() {
        // Vérification avant tout appel réseau : inutile d'interroger le Store si le joueur ne peut pas payer.
        if (_uiState.value.coins < CardRules.PACK_PRICE) {
            showError(R.string.shop_not_enough_coins, canRetry = false)
            return
        }
        openPack(PackPayment.COINS)
    }

    fun onRetry() {
        val payment = lastPayment ?: return
        openPack(payment)
    }

    private fun openPack(payment: PackPayment) {
        if (_uiState.value.packState == PackState.Opening) return // évite un double clic
        lastPayment = payment
        _uiState.update { it.copy(packState = PackState.Opening) }

        viewModelScope.launch {
            val result = collectionRepository.openPack(payment)
            val cards = result.getOrNull()
            if (cards != null) {
                openedPackCount++
                _uiState.update { it.copy(packState = PackState.Opened(cards, packNumber = openedPackCount)) }
            } else {
                showErrorFor(result.exceptionOrNull(), payment)
            }
        }
    }

    /** Traduit l'erreur du repository en message pour le joueur. */
    private fun showErrorFor(error: Throwable?, payment: PackPayment) {
        when {
            error is PaymentRefusedException && payment == PackPayment.FREE ->
                showError(R.string.shop_free_pack_taken, canRetry = false)
            error is PaymentRefusedException ->
                showError(R.string.shop_not_enough_coins, canRetry = false)
            else -> showError(R.string.shop_network_error, canRetry = true)
        }
    }

    private fun showError(@StringRes messageRes: Int, canRetry: Boolean) {
        _uiState.update { it.copy(packState = PackState.Error(messageRes, canRetry)) }
    }
}
