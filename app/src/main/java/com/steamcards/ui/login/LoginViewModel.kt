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
    /** Message d'erreur à afficher (texte de strings.xml) ; null = pas d'erreur. */
    @StringRes val errorRes: Int? = null,
    /** true pendant la vérification : le bouton est grisé. */
    val isSubmitting: Boolean = false,
    /** Passe à true quand la connexion a réussi : l'écran ouvre alors l'application. */
    val isLoggedIn: Boolean = false,
)

/** ViewModel de la page de connexion : un nom nouveau crée le compte, un nom connu demande le bon mot de passe. */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onUsernameChanged(username: String) {
        // Au-delà de 20 caractères, le champ n'accepte plus de lettres.
        if (username.length > AccountRules.USERNAME_MAX_LENGTH) {
            return
        }
        _uiState.value = _uiState.value.copy(username = username, errorRes = null)
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(password = password, errorRes = null)
    }

    /** Bouton « Se connecter ». */
    fun onSubmit() {
        val state = _uiState.value
        if (state.isSubmitting) {
            return // évite un double clic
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
