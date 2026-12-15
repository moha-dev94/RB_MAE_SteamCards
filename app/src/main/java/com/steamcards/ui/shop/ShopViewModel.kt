package com.steamcards.ui.shop

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.R
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.data.repository.PaymentRefusedException
import com.steamcards.data.repository.PlayerRepository
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.rules.CardRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Où en est l'ouverture du paquet. */
enum class PackStatus {
    /** Aucun paquet ouvert pour l'instant. */
    IDLE,

    /** Appels au Store en cours. */
    OPENING,

    /** Le paquet est ouvert : ses cartes sont dans packCards. */
    OPENED,

    /** Erreur : le message est dans errorMessageRes. */
    ERROR,
}

data class ShopUiState(
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    /** Paquets gratuits encore disponibles (0 à 5). */
    val nbFreePacksLeft: Int = 0,
    /** Heure à laquelle les paquets gratuits reviennent (millisecondes depuis 1970). */
    val nextFreePacksAt: Long = 0,
    val packStatus: PackStatus = PackStatus.IDLE,
    /** Les cartes du dernier paquet ouvert (5, ou 10 pour le Grand paquet) (utilisé quand packStatus = OPENED). */
    val packCards: List<GameCard> = emptyList(),
    /** Change à chaque paquet : l'écran s'en sert pour rejouer l'animation de retournement. */
    val packNumber: Int = 0,
    /** Message à afficher, texte de strings.xml (utilisé quand packStatus = ERROR). */
    @StringRes val errorMessageRes: Int = 0,
    /** true = afficher le bouton « Réessayer » avec le message d'erreur. */
    val canRetry: Boolean = false,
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
    private var nbOpenedPacks = 0

    init {
        viewModelScope.launch {
            // Le solde et le paquet gratuit se mettent à jour tout seuls après chaque ouverture.
            playerRepository.observePlayer().collect { player ->
                _uiState.value = _uiState.value.copy(
                    coins = player.coins,
                    isFreePackAvailable = player.isFreePackAvailable,
                    nbFreePacksLeft = player.nbFreePacksLeft,
                    nextFreePacksAt = player.nextFreePacksAt,
                )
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

    /** Paquet Classique : 5 cartes. */
    fun onBuyPack() {
        buyWithCoins(PackPayment.COINS)
    }

    /** Grand paquet : 10 cartes. */
    fun onBuyBigPack() {
        buyWithCoins(PackPayment.BIG)
    }

    /** Bouton « Retour à la boutique » sous un paquet ouvert : on revient aux offres. */
    fun onBackToShop() {
        if (_uiState.value.packStatus == PackStatus.OPENING) {
            return // on ne quitte pas pendant l'ouverture
        }
        _uiState.value = _uiState.value.copy(packStatus = PackStatus.IDLE)
    }

    private fun buyWithCoins(payment: PackPayment) {
        // Vérification avant tout appel réseau : inutile d'interroger le Store si le joueur ne peut pas payer.
        if (_uiState.value.coins < CardRules.priceFor(payment)) {
            showError(R.string.shop_not_enough_coins, canRetry = false)
            return
        }
        openPack(payment)
    }

    fun onRetry() {
        val payment = lastPayment
        if (payment == null) {
            return // aucun paquet n'a encore été tenté
        }
        openPack(payment)
    }

    private fun openPack(payment: PackPayment) {
        if (_uiState.value.packStatus == PackStatus.OPENING) {
            return // évite un double clic
        }
        lastPayment = payment
        _uiState.value = _uiState.value.copy(packStatus = PackStatus.OPENING)

        viewModelScope.launch {
            val result = collectionRepository.openPack(payment)
            val cards = result.getOrNull()
            if (cards != null) {
                nbOpenedPacks = nbOpenedPacks + 1
                _uiState.value = _uiState.value.copy(
                    packStatus = PackStatus.OPENED,
                    packCards = cards,
                    packNumber = nbOpenedPacks,
                )
            } else {
                showErrorFor(result.exceptionOrNull(), payment)
            }
        }
    }

    /** Traduit l'erreur du repository en message pour le joueur. */
    private fun showErrorFor(e: Throwable?, payment: PackPayment) {
        if (e is PaymentRefusedException && payment == PackPayment.FREE) {
            showError(R.string.shop_free_pack_taken, canRetry = false)
        } else if (e is PaymentRefusedException) {
            showError(R.string.shop_not_enough_coins, canRetry = false)
        } else {
            showError(R.string.shop_network_error, canRetry = true)
        }
    }

    private fun showError(@StringRes messageRes: Int, canRetry: Boolean) {
        _uiState.value = _uiState.value.copy(
            packStatus = PackStatus.ERROR,
            errorMessageRes = messageRes,
            canRetry = canRetry,
        )
    }
}
