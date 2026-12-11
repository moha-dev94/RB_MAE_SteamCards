package com.steamcards.ui.login

import com.steamcards.MainDispatcherRule
import com.steamcards.R
import com.steamcards.fake.FakeAccountRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val accountRepository = FakeAccountRepository()

    @Test
    fun emptyFields_showAnError() = runTest {
        val viewModel = LoginViewModel(accountRepository)

        viewModel.onSubmit()
        assertEquals(R.string.login_error_username, viewModel.uiState.value.errorRes)

        viewModel.onUsernameChanged("rafael") // corriger le champ efface l'erreur
        assertNull(viewModel.uiState.value.errorRes)
        viewModel.onSubmit()
        assertEquals(R.string.login_error_password, viewModel.uiState.value.errorRes)
    }

    @Test
    fun username_stopsAt20Characters() = runTest {
        val viewModel = LoginViewModel(accountRepository)

        viewModel.onUsernameChanged("a".repeat(20))
        viewModel.onUsernameChanged("a".repeat(21)) // la 21e lettre est ignorée

        assertEquals("a".repeat(20), viewModel.uiState.value.username)
    }

    @Test
    fun newName_createsTheAccountAndLogsIn() = runTest {
        val viewModel = LoginViewModel(accountRepository)

        viewModel.onUsernameChanged("  rafael ") // les espaces autour du nom sont retirés
        viewModel.onPasswordChanged("secret")
        viewModel.onSubmit()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoggedIn)
        assertEquals("secret", accountRepository.accounts["rafael"])
    }

    @Test
    fun takenName_wrongPasswordShowsError_rightPasswordLogsIn() = runTest {
        accountRepository.accounts["rafael"] = "secret"
        val viewModel = LoginViewModel(accountRepository)

        viewModel.onUsernameChanged("rafael")
        viewModel.onPasswordChanged("mauvais")
        viewModel.onSubmit()
        advanceUntilIdle()
        assertEquals(R.string.login_error_name_taken, viewModel.uiState.value.errorRes)
        assertFalse(viewModel.uiState.value.isLoggedIn)

        viewModel.onPasswordChanged("secret")
        viewModel.onSubmit()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isLoggedIn)
    }
}
