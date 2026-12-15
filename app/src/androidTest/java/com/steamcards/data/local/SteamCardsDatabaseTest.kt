package com.steamcards.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SteamCardsDatabaseTest {
    private lateinit var database: SteamCardsDatabase

    @Before
    fun createDatabase() = runTest {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            SteamCardsDatabase::class.java,
        ).build()
        database.playerDao().insertPlayerIfAbsent(newPlayer("rafael"))
        database.playerDao().insertPlayerIfAbsent(newPlayer("amine"))
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun addingSameCardTwice_increasesQuantityInAlbum() = runTest {
        database.gameDao().upsertGames(listOf(sampleGame(appId = 730)))

        database.ownedCardDao().addCard(username = "rafael", appId = 730, obtainedAt = 0L)
        database.ownedCardDao().addCard(username = "rafael", appId = 730, obtainedAt = 0L)

        val album = database.ownedCardDao().observeAlbum("rafael").first()
        assertEquals(1, album.size)
        assertEquals(2, album[0].quantity)
        assertEquals("Counter-Strike 2", album[0].game.name)
    }

    @Test
    fun twoAccounts_haveTheirOwnAlbumAndCoins() = runTest {
        database.gameDao().upsertGames(listOf(sampleGame(appId = 730)))
        val playerDao = database.playerDao()

        database.ownedCardDao().addCard(username = "rafael", appId = 730, obtainedAt = 0L)
        playerDao.spendCoins("rafael", 100)

        assertEquals(1, database.ownedCardDao().observeAlbum("rafael").first().size)
        assertEquals(0, database.ownedCardDao().observeAlbum("amine").first().size)
        assertEquals(CardRules.STARTING_COINS - 100, playerDao.getPlayer("rafael")?.coins)
        assertEquals(CardRules.STARTING_COINS, playerDao.getPlayer("amine")?.coins)
    }

    @Test
    fun newPlayer_startsWithStartingCoins() = runTest {
        val player = database.playerDao().getPlayer("rafael")
        assertEquals(CardRules.STARTING_COINS, player?.coins)
        assertEquals(0, player?.nbFreePacksTaken)
    }

    @Test
    fun spendCoins_refusesWhenBalanceIsTooLow() = runTest {
        val playerDao = database.playerDao()

        assertEquals(1, playerDao.spendCoins("rafael", CardRules.STARTING_COINS))
        assertEquals(0, playerDao.spendCoins("rafael", 100))
        assertEquals(0, playerDao.getPlayer("rafael")?.coins)
    }

    @Test
    fun freePacks_fivePerPeriod() = runTest {
        val playerDao = database.playerDao()

        for (i in 1..5) {
            assertEquals(1, playerDao.takeFreePack("rafael", period = 100, maxPacks = 5))
        }
        assertEquals(0, playerDao.takeFreePack("rafael", period = 100, maxPacks = 5))
        assertEquals(1, playerDao.takeFreePack("amine", period = 100, maxPacks = 5))
        assertEquals(1, playerDao.takeFreePack("rafael", period = 101, maxPacks = 5))
        assertEquals(1, playerDao.getPlayer("rafael")?.nbFreePacksTaken)
    }

    @Test
    fun accountName_isFoundWhateverTheCase() = runTest {
        database.accountDao().insertAccount(AccountEntity(username = "Rafael", passwordHash = "x"))

        assertNotNull(database.accountDao().getAccount("rafael"))
        assertNotNull(database.accountDao().getAccount("RAFAEL"))
    }

    private fun newPlayer(username: String) = PlayerEntity(
        username = username,
        coins = CardRules.STARTING_COINS,
        freePackPeriod = 0,
        nbFreePacksTaken = 0,
        lastCatalogSync = 0,
    )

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
