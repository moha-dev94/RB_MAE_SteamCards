package com.steamcards.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.steamcards.MainDispatcherRule
import com.steamcards.fake.FakeCatalogRepository
import com.steamcards.fake.sampleCard
import com.steamcards.ui.navigation.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // advanceUntilIdle() est marqué « expérimental »
class DetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val catalogRepository = FakeCatalogRepository()

    /** Simule ce que fait Navigation : l'argument de la route "detail/{appId}" est rangé dans le SavedStateHandle. */
    private fun createViewModel(appId: Int?) = DetailViewModel(
        savedStateHandle = SavedStateHandle(if (appId == null) emptyMap() else mapOf(Routes.ARG_APP_ID to appId)),
        catalogRepository = catalogRepository,
    )

    @Test
    fun knownGame_isShown() = runTest {
        val card = sampleCard(appId = 730, name = "Counter-Strike 2")
        catalogRepository.games.value = mapOf(730 to card)

        val viewModel = createViewModel(appId = 730)
        assertEquals(DetailUiState(isLoading = true, card = null), viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(DetailUiState(isLoading = false, card = card), viewModel.uiState.value)
    }

    @Test
    fun unknownGame_isNotFound() = runTest {
        val viewModel = createViewModel(appId = 999)
        advanceUntilIdle()

        assertEquals(DetailUiState(isLoading = false, card = null), viewModel.uiState.value)
    }

    @Test
    fun missingArgument_isNotFound() = runTest {
        val viewModel = createViewModel(appId = null)

        assertEquals(DetailUiState(isLoading = false, card = null), viewModel.uiState.value)
    }
}
