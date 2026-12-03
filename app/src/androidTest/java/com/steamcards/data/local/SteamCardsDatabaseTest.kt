package com.steamcards.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.steamcards.data.local.entity.GameEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vérifie les requêtes SQL qui portent une règle du jeu.
 * Test instrumenté (sur téléphone ou émulateur) : SQLite n'existe pas sur la JVM du PC.
 * La base est en mémoire : elle est neuve à chaque test et disparaît à la fin.
 */
@RunWith(AndroidJUnit4::class)
class SteamCardsDatabaseTest {

    private lateinit var database: SteamCardsDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SteamCardsDatabase::class.java,
        ).addCallback(SteamCardsDatabase.createPlayerOnFirstLaunch).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun addingSameCardTwice_increasesQuantityInAlbum() = runTest {
        database.gameDao().upsertGames(listOf(sampleGame(appId = 730)))

        database.ownedCardDao().addCard(appId = 730, obtainedAt = 0L)
        database.ownedCardDao().addCard(appId = 730, obtainedAt = 0L)

        val album = database.ownedCardDao().observeAlbum().first()
        assertEquals(1, album.size)
        assertEquals(2, album[0].quantity)
        assertEquals("Counter-Strike 2", album[0].game.name)
    }

    @Test
    fun newDatabase_startsWithOnePlayerAndStartingCoins() = runTest {
        val player = database.playerDao().getPlayer()
        assertEquals(100, player?.coins)
        assertEquals(null, player?.lastFreePackDay)
    }

    @Test
    fun spendCoins_refusesWhenBalanceIsTooLow() = runTest {
        val playerDao = database.playerDao()

        assertEquals(1, playerDao.spendCoins(100))
        assertEquals(0, playerDao.spendCoins(100))
        assertEquals(0, playerDao.getPlayer()?.coins)
    }

    @Test
    fun freePack_canBeTakenOnlyOncePerDay() = runTest {
        val playerDao = database.playerDao()

        assertEquals(1, playerDao.takeFreePack(today = "2026-11-30"))
        assertEquals(0, playerDao.takeFreePack(today = "2026-11-30"))
        assertEquals(1, playerDao.takeFreePack(today = "2026-12-01"))
    }

    private fun sampleGame(appId: Int) = GameEntity(
        appId = appId,
        name = "Counter-Strike 2",
        developer = "Valve",
        owners = "200,000,000 .. 500,000,000",
        popularityRank = 2,
        rarity = "LEGENDARY",
        power = 86,
        shortDescription = null,
        headerImageUrl = null,
    )
}
