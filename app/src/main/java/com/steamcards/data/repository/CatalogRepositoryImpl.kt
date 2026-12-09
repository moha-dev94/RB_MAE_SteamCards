package com.steamcards.data.repository

import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.mapper.gameCardFrom
import com.steamcards.data.mapper.gameCardsFrom
import com.steamcards.data.mapper.gameEntityFrom
import com.steamcards.data.remote.SteamSpyApi
import com.steamcards.domain.model.GameCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import javax.inject.Inject

/**
 * Implémentation du catalogue : SteamSpy pour les données fraîches, Room comme cache.
 * @Inject constructor : Hilt sait créer cette classe en lui fournissant l'API, les DAO et l'horloge.
 */
class CatalogRepositoryImpl @Inject constructor(
    private val steamSpyApi: SteamSpyApi,
    private val gameDao: GameDao,
    private val playerDao: PlayerDao,
    private val clock: Clock,
) : CatalogRepository {

    override suspend fun syncCatalogIfNeeded(): Result<Unit> {
        val catalogIsEmpty = gameDao.countGames() == 0
        if (!catalogIsEmpty && !isCatalogOutdated()) {
            return Result.success(Unit) // catalogue récent : on n'appelle pas SteamSpy (limite d'appels)
        }

        try {
            downloadAndSaveCatalog()
        } catch (e: IOException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // pas de réseau, délai dépassé…
        } catch (e: HttpException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // le serveur a répondu une erreur (500, 429…)
        } catch (e: SerializationException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // le format du JSON a changé
        }
        return Result.success(Unit)
    }

    override fun observeGame(appId: Int): Flow<GameCard?> {
        // map : à chaque changement de la ligne en base, on la convertit en GameCard (ou null si absente).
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
        val player = playerDao.getPlayer()
        var lastSync = 0L
        if (player != null) {
            lastSync = player.lastCatalogSync
        }
        return clock.millis() - lastSync > CATALOG_MAX_AGE_MS
    }

    /**
     * Télécharge les 1 000 jeux et les enregistre.
     * Limite : un jeu sorti du top 1 000 reste dans la table (et tirable) avec son ancien rang ;
     * le nettoyer si le catalogue dérive beaucoup d'un jour à l'autre.
     */
    private suspend fun downloadAndSaveCatalog() {
        val topGames = steamSpyApi.getTopGames()

        // L'ordre du JSON est le classement : le 1er jeu a le rang 1.
        val freshGames = ArrayList<GameEntity>()
        var rank = 1
        for (gameDto in topGames.values) {
            freshGames.add(gameEntityFrom(gameDto, rank))
            rank = rank + 1
        }

        gameDao.upsertGames(keepKnownStoreDetails(freshGames))
        playerDao.setLastCatalogSync(clock.millis())
    }

    /**
     * SteamSpy ne fournit ni description ni image : sans cette étape, l'upsert effacerait
     * celles déjà récupérées sur le Store pour les cartes que le joueur possède.
     */
    private suspend fun keepKnownStoreDetails(freshGames: List<GameEntity>): List<GameEntity> {
        // Les jeux déjà en base, rangés par appId pour les retrouver vite.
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
        /** Les données SteamSpy ne changent qu'une fois par jour : inutile de les redemander avant. */
        const val CATALOG_MAX_AGE_MS = 24 * 60 * 60 * 1000L // 24 heures
    }
}
