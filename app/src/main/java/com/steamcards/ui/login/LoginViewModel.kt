package com.steamcards.ui.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.steamcards.R
import com.steamcards.data.repository.AccountRepository
import com.steamcards.domain.rules.AccountRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    @StringRes val errorRes: Int? = null,
    val isSubmitting: Boolean = false,
    val isLoggedIn: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsernameChanged(username: String) {
        if (AccountRules.lengthOf(username) > AccountRules.USERNAME_MAX_LENGTH) {
            return
        }
        _uiState.value = _uiState.value.copy(username = username, errorRes = null)
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(password = password, errorRes = null)
    }

    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) {
            return
        }
        val username = state.username.trim()
        if (!AccountRules.isValidUsername(username)) {
            showError(R.string.login_error_username)
            return
        }
        if (!AccountRules.isValidPassword(state.password)) {
            showError(R.string.login_error_password)
            return
        }

        _uiState.value = state.copy(isSubmitting = true, errorRes = null)
        viewModelScope.launch {
            val isConnected = accountRepository.connect(username, state.password)
            if (isConnected) {
                _uiState.value = _uiState.value.copy(isSubmitting = false, isLoggedIn = true)
            } else {
                showError(R.string.login_error_name_taken)
            }
        }
    }

    private fun showError(@StringRes messageRes: Int) {
        _uiState.value = _uiState.value.copy(isSubmitting = false, errorRes = messageRes)
    }
}
