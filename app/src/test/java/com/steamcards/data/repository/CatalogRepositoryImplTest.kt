package com.steamcards.data.repository

import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.data.remote.SteamSpyApi
import com.steamcards.data.remote.dto.SteamSpyGameDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

/**
 * Mockito remplace l'API et les DAO par des objets simulés :
 * on choisit ce qu'ils renvoient (whenever) et on vérifie ce qui a été appelé (verify).
 */
class CatalogRepositoryImplTest {

    private val now = Instant.parse("2026-11-30T12:00:00Z")
    private val fixedClock = Clock.fixed(now, ZoneOffset.UTC)

    private val steamSpyApi = mock<SteamSpyApi>()
    // Par défaut, aucun jeu connu. Sans ça, Mockito renverrait null pour cette fonction suspend.
    private val gameDao = mock<GameDao> {
        on { getAllGames() } doReturn emptyList()
    }
    private val playerDao = mock<PlayerDao>()
    private val repository = CatalogRepositoryImpl(steamSpyApi, gameDao, playerDao, fixedClock)

    @Test
    fun emptyCatalog_isDownloadedWithRanksInJsonOrder() = runTest {
        givenCatalogSize(0)
        givenLastSyncHoursAgo(null)
        whenever(steamSpyApi.getTopGames(0)).thenReturn(steamSpyResponse(570, 730))

        val result = repository.syncCatalogIfNeeded()

        assertTrue(result.isSuccess)
        val savedGames = captureSavedGames()
        assertEquals(listOf(570, 730), savedGames.map { it.appId })
        assertEquals(listOf(1, 2), savedGames.map { it.popularityRank })
        verify(playerDao).setLastCatalogSync(now.toEpochMilli())
    }

    @Test
    fun recentCatalog_isNotDownloadedAgain() = runTest {
        givenCatalogSize(1000)
        givenLastSyncHoursAgo(2)

        val result = repository.syncCatalogIfNeeded()

        assertTrue(result.isSuccess)
        verify(steamSpyApi, never()).getTopGames(any())
    }

    @Test
    fun catalogOlderThan24Hours_isDownloadedAgain() = runTest {
        givenCatalogSize(1000)
        givenLastSyncHoursAgo(25)
        whenever(steamSpyApi.getTopGames(0)).thenReturn(steamSpyResponse(730))

        repository.syncCatalogIfNeeded()

        verify(steamSpyApi).getTopGames(0)
    }

    @Test
    fun networkError_withExistingCatalog_keepsOldCatalog() = runTest {
        givenCatalogSize(1000)
        givenLastSyncHoursAgo(25)
        // thenAnswer : Mockito refuse thenThrow(IOException) sur une fonction Kotlin (exception « vérifiée »).
        whenever(steamSpyApi.getTopGames(0)).thenAnswer { throw IOException("Pas de réseau") }

        val result = repository.syncCatalogIfNeeded()

        assertTrue(result.isSuccess) // le jeu continue avec l'ancien catalogue
        verify(gameDao, never()).upsertGames(any())
    }

    @Test
    fun networkError_withEmptyCatalog_isAFailure() = runTest {
        givenCatalogSize(0)
        givenLastSyncHoursAgo(null)
        whenever(steamSpyApi.getTopGames(0)).thenAnswer { throw IOException("Pas de réseau") }

        val result = repository.syncCatalogIfNeeded()

        assertTrue(result.isFailure) // l'écran devra afficher l'erreur et « Réessayer »
    }

    @Test
    fun knownStoreDetails_areNotErasedBySync() = runTest {
        givenCatalogSize(1000)
        givenLastSyncHoursAgo(25)
        val ownedGame = GameEntity(
            appId = 730, name = "Counter-Strike 2", developer = "Valve", owners = "", popularityRank = 2,
            rarity = "LEGENDARY", power = 86,
            shortDescription = "Un jeu de tir", headerImageUrl = "https://exemple/730.jpg",
        )
        whenever(gameDao.getAllGames()).thenReturn(listOf(ownedGame))
        whenever(steamSpyApi.getTopGames(0)).thenReturn(steamSpyResponse(730))

        repository.syncCatalogIfNeeded()

        val savedGame = captureSavedGames().single()
        assertEquals("Un jeu de tir", savedGame.shortDescription)
        assertEquals("https://exemple/730.jpg", savedGame.headerImageUrl)
    }

    @Test
    fun missingPage_isDownloadedWithRanksAfterThePreviousPages() = runTest {
        // Toutes les pages sont déjà en base, sauf la page 1 (rangs 1 001 à 2 000).
        whenever(gameDao.countGamesBetweenRanks(any(), any())).thenReturn(1000)
        whenever(gameDao.countGamesBetweenRanks(1000, 2000)).thenReturn(0)
        whenever(steamSpyApi.getTopGames(1)).thenReturn(steamSpyResponse(111, 222))

        repository.downloadMissingPages() // runTest saute l'attente de 61 s

        verify(steamSpyApi).getTopGames(1)
        verify(steamSpyApi, never()).getTopGames(2)
        val savedGames = captureSavedGames()
        assertEquals(listOf(1001, 1002), savedGames.map { it.popularityRank })
    }

    @Test
    fun missingPages_networkError_stopsWithoutCrashing() = runTest {
        whenever(gameDao.countGamesBetweenRanks(any(), any())).thenReturn(0) // aucune page suivante en base
        whenever(steamSpyApi.getTopGames(any())).thenAnswer { throw IOException("Pas de réseau") }

        repository.downloadMissingPages()

        verify(steamSpyApi).getTopGames(1) // essaie la page 1…
        verify(steamSpyApi, never()).getTopGames(2) // …puis s'arrête
        verify(gameDao, never()).upsertGames(any())
    }

    // --- Outils pour préparer les tests ---

    private suspend fun givenCatalogSize(size: Int) {
        whenever(gameDao.countGames()).thenReturn(size)
    }

    /** null = le catalogue n'a jamais été synchronisé. */
    private suspend fun givenLastSyncHoursAgo(hours: Long?) {
        val lastSync = if (hours == null) 0L else now.toEpochMilli() - TimeUnit.HOURS.toMillis(hours)
        whenever(playerDao.getPlayer())
            .thenReturn(PlayerEntity(coins = 100, freePackPeriod = 0, nbFreePacksTaken = 0, lastCatalogSync = lastSync))
    }

    private fun steamSpyResponse(vararg appIds: Int): Map<String, SteamSpyGameDto> =
        appIds.associate { appId -> appId.toString() to SteamSpyGameDto(appid = appId, name = "Jeu $appId") }

    /** Récupère la liste passée à gameDao.upsertGames(...). */
    private suspend fun captureSavedGames(): List<GameEntity> {
        val captor = argumentCaptor<List<GameEntity>>()
        verify(gameDao).upsertGames(captor.capture())
        return captor.firstValue
    }
}
