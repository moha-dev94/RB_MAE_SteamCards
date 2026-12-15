package com.steamcards.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.steamcards.data.repository.CurrentAccount
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

private const val KEY_USERNAME = "username"

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val currentAccount: CurrentAccount,
) : ViewModel() {

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    init {
        val savedUsername = savedStateHandle.get<String>(KEY_USERNAME)
        if (savedUsername != null) {
            currentAccount.username = savedUsername
            _isLoggedIn.value = true
        }
    }

    fun onLoggedIn() {
        savedStateHandle[KEY_USERNAME] = currentAccount.username
        _isLoggedIn.value = true
    }
}
