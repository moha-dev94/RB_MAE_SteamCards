package com.steamcards.data.repository

import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.mapper.gameCardFrom
import com.steamcards.data.mapper.gameCardsFrom
import com.steamcards.data.mapper.gameEntityFrom
import com.steamcards.data.remote.SteamSpyApi
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

class CatalogRepositoryImpl @Inject constructor(
    private val steamSpyApi: SteamSpyApi,
    private val gameDao: GameDao,
    private val playerDao: PlayerDao,
    private val clock: Clock,
) : CatalogRepository {
    override suspend fun syncCatalogIfNeeded(): Result<Unit> {
        val catalogIsEmpty = gameDao.countGames() == 0
        if (!catalogIsEmpty && !isCatalogOutdated()) {
            return Result.success(Unit)
        }

        try {
            downloadPage(0)
            playerDao.setLastCatalogSync(clock.millis())
        } catch (e: IOException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e)
        } catch (e: HttpException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e)
        } catch (e: SerializationException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e)
        }
        return Result.success(Unit)
    }

    override suspend fun downloadMissingPages() {
        for (page in 1 until CardRules.CATALOG_PAGES) {
            if (isPageDownloaded(page)) {
                continue
            }

            delay(STEAMSPY_DELAY_MS)
            try {
                downloadPage(page)
            } catch (e: IOException) {
                return
            } catch (e: HttpException) {
                return
            } catch (e: SerializationException) {
                return
            }
        }
    }

    override fun observeNbGames(): Flow<Int> {
        return gameDao.observeNbGames()
    }

    override fun observeNbGamesByRarity(): Flow<Map<Rarity, Int>> {
        return gameDao.observeNbGamesByRarity().map { rows ->
            val nbGamesByRarity = HashMap<Rarity, Int>()
            for (row in rows) {
                nbGamesByRarity[Rarity.valueOf(row.rarity)] = row.nbGames
            }
            nbGamesByRarity
        }
    }

    override fun observeGame(appId: Int): Flow<GameCard?> {
        return gameDao.observeGame(appId).map { gameEntity ->
            if (gameEntity == null) {
                null
            } else {
                gameCardFrom(gameEntity)
            }
        }
    }

    override suspend fun getCatalog(): List<GameCard> {
        return gameCardsFrom(gameDao.getAllGames())
    }

    private suspend fun isCatalogOutdated(): Boolean {
        var lastSync = playerDao.getLastCatalogSync()
        if (lastSync == null) {
            lastSync = 0L
        }
        return clock.millis() - lastSync > CATALOG_MAX_AGE_MS
    }

    private suspend fun isPageDownloaded(page: Int): Boolean {
        val firstRankOfPage = page * CardRules.GAMES_PER_PAGE
        val nbGames = gameDao.countGamesBetweenRanks(firstRankOfPage, firstRankOfPage + CardRules.GAMES_PER_PAGE)
        return nbGames > 0
    }

    private suspend fun downloadPage(page: Int) {
        val topGames = steamSpyApi.getTopGames(page)

        val freshGames = ArrayList<GameEntity>()
        var rank = page * CardRules.GAMES_PER_PAGE + 1
        for (gameDto in topGames.values) {
            freshGames.add(gameEntityFrom(gameDto, rank))
            rank = rank + 1
        }

        gameDao.upsertGames(keepKnownStoreDetails(freshGames))
    }

    private suspend fun keepKnownStoreDetails(freshGames: List<GameEntity>): List<GameEntity> {
        val knownGamesById = HashMap<Int, GameEntity>()
        for (knownGame in gameDao.getAllGames()) {
            knownGamesById[knownGame.appId] = knownGame
        }

        val result = ArrayList<GameEntity>()
        for (freshGame in freshGames) {
            val knownGame = knownGamesById[freshGame.appId]
            if (knownGame == null) {
                result.add(freshGame)
            } else {
                result.add(
                    freshGame.copy(
                        shortDescription = knownGame.shortDescription,
                        headerImageUrl = knownGame.headerImageUrl,
                    ),
                )
            }
        }
        return result
    }

    private fun failureOnlyIfNoCatalog(catalogIsEmpty: Boolean, e: Exception): Result<Unit> {
        if (catalogIsEmpty) {
            return Result.failure(e)
        }
        return Result.success(Unit)
    }

    companion object {
        const val CATALOG_MAX_AGE_MS = 24 * 60 * 60 * 1000L

        const val STEAMSPY_DELAY_MS = 61 * 1000L
    }
}
