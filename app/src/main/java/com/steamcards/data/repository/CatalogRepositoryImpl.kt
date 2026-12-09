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
            downloadPage(0) // la première page (jeux 1 à 1 000) suffit pour commencer à jouer
            playerDao.setLastCatalogSync(clock.millis())
        } catch (e: IOException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // pas de réseau, délai dépassé…
        } catch (e: HttpException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // le serveur a répondu une erreur (500, 429…)
        } catch (e: SerializationException) {
            return failureOnlyIfNoCatalog(catalogIsEmpty, e) // le format du JSON a changé
        }
        return Result.success(Unit)
    }

    override suspend fun downloadMissingPages() {
        for (page in 1 until CardRules.CATALOG_PAGES) {
            if (isPageDownloaded(page)) {
                continue // déjà en base : rien à faire pour cette page
            }

            // SteamSpy n'accepte qu'un appel « all » par minute : on attend avant chaque page.
            delay(STEAMSPY_DELAY_MS)
            try {
                downloadPage(page)
            } catch (e: IOException) {
                return // pas de réseau : on s'arrête, les pages manquantes seront demandées au prochain lancement
            } catch (e: HttpException) {
                return // erreur du serveur (ex. 429 si on a appelé trop vite)
            } catch (e: SerializationException) {
                return
            }
        }
    }

    override fun observeNbGames(): Flow<Int> {
        return gameDao.observeNbGames()
    }

    override fun observeNbGamesByRarity(): Flow<Map<Rarity, Int>> {
        // map : à chaque changement du catalogue, on range les lignes dans une Map rareté → nombre.
        return gameDao.observeNbGamesByRarity().map { rows ->
            val nbGamesByRarity = HashMap<Rarity, Int>()
            for (row in rows) {
                nbGamesByRarity[Rarity.valueOf(row.rarity)] = row.nbGames
            }
            nbGamesByRarity
        }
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

    /** true si au moins un jeu de cette page est déjà en base (page 1 = rangs 1 001 à 2 000). */
    private suspend fun isPageDownloaded(page: Int): Boolean {
        val firstRankOfPage = page * CardRules.GAMES_PER_PAGE
        val nbGames = gameDao.countGamesBetweenRanks(firstRankOfPage, firstRankOfPage + CardRules.GAMES_PER_PAGE)
        return nbGames > 0
    }

    /**
     * Télécharge une page de 1 000 jeux et l'enregistre.
     * Limites :
     * - seule la page 0 est retéléchargée chaque jour ; les autres gardent le classement du jour où elles ont été téléchargées ;
     * - un jeu sorti du classement reste dans la table (et tirable) avec son ancien rang.
     */
    private suspend fun downloadPage(page: Int) {
        val topGames = steamSpyApi.getTopGames(page)

        // L'ordre du JSON est le classement : le 1er jeu de la page 0 a le rang 1, celui de la page 1 le rang 1 001.
        val freshGames = ArrayList<GameEntity>()
        var rank = page * CardRules.GAMES_PER_PAGE + 1
        for (gameDto in topGames.values) {
            freshGames.add(gameEntityFrom(gameDto, rank))
            rank = rank + 1
        }

        gameDao.upsertGames(keepKnownStoreDetails(freshGames))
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

        /** SteamSpy limite `request=all` à 1 appel par minute : 61 s pour garder une petite marge. */
        const val STEAMSPY_DELAY_MS = 61 * 1000L
    }
}
