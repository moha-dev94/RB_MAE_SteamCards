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

enum class PackStatus {
    IDLE,

    OPENING,

    OPENED,

    ERROR,
}

data class ShopUiState(
    val coins: Int = 0,
    val isFreePackAvailable: Boolean = false,
    val nbFreePacksLeft: Int = 0,
    val nextFreePacksAt: Long = 0,
    val packStatus: PackStatus = PackStatus.IDLE,
    val packCards: List<GameCard> = emptyList(),
    val packNumber: Int = 0,
    @StringRes val errorMessageRes: Int = 0,
    val canRetry: Boolean = false,
)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val collectionRepository: CollectionRepository,
    playerRepository: PlayerRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    private var lastPayment: PackPayment? = null
    private var nbOpenedPacks = 0

    init {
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
    }

    fun onOpenFreePack() {
        if (!_uiState.value.isFreePackAvailable) {
            showError(R.string.shop_free_pack_taken, canRetry = false)
            return
        }
        openPack(PackPayment.FREE)
    }

    fun onBuyPack() {
        buyWithCoins(PackPayment.COINS)
    }

    fun onBuyBigPack() {
        buyWithCoins(PackPayment.BIG)
    }

    fun onBackToShop() {
        if (_uiState.value.packStatus == PackStatus.OPENING) {
            return
        }
        _uiState.value = _uiState.value.copy(packStatus = PackStatus.IDLE)
    }

    private fun buyWithCoins(payment: PackPayment) {
        if (_uiState.value.coins < CardRules.priceFor(payment)) {
            showError(R.string.shop_not_enough_coins, canRetry = false)
            return
        }
        openPack(payment)
    }

    fun onRetry() {
        val payment = lastPayment
        if (payment == null) {
            return
        }
        openPack(payment)
    }

    private fun openPack(payment: PackPayment) {
        if (_uiState.value.packStatus == PackStatus.OPENING) {
            return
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
