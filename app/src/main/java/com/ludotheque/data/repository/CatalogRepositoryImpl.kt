package com.ludotheque.data.repository

import com.ludotheque.data.local.dao.GameDao
import com.ludotheque.data.local.dao.PlayerDao
import com.ludotheque.data.local.entity.GameEntity
import com.ludotheque.data.mapper.toDomain
import com.ludotheque.data.mapper.toEntity
import com.ludotheque.data.remote.SteamSpyApi
import com.ludotheque.domain.model.GameCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.util.concurrent.TimeUnit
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

        return try {
            downloadAndSaveCatalog()
            Result.success(Unit)
        } catch (error: IOException) {
            failureOnlyIfNoCatalog(catalogIsEmpty, error) // pas de réseau, délai dépassé…
        } catch (error: HttpException) {
            failureOnlyIfNoCatalog(catalogIsEmpty, error) // le serveur a répondu une erreur (500, 429…)
        } catch (error: SerializationException) {
            failureOnlyIfNoCatalog(catalogIsEmpty, error) // le format du JSON a changé
        }
    }

    override fun observeGame(appId: Int): Flow<GameCard?> =
        gameDao.observeGame(appId).map { gameEntity -> gameEntity?.toDomain() }

    override suspend fun getCatalog(): List<GameCard> = gameDao.getAllGames().map { it.toDomain() }

    private suspend fun isCatalogOutdated(): Boolean {
        val lastSync = playerDao.getPlayer()?.lastCatalogSync ?: 0L
        return clock.millis() - lastSync > CATALOG_MAX_AGE_MILLIS
    }

    /**
     * Télécharge les 1 000 jeux et les enregistre.
     * shortcut: un jeu sorti du top 1 000 reste dans la table (et tirable) avec son ancien rang ;
     * le nettoyer si le catalogue dérive beaucoup d'un jour à l'autre.
     */
    private suspend fun downloadAndSaveCatalog() {
        // L'ordre du JSON est le classement : le 1er jeu a le rang 1.
        val freshGames = steamSpyApi.getTopGames().values.mapIndexed { index, gameDto ->
            gameDto.toEntity(popularityRank = index + 1)
        }
        gameDao.upsertGames(keepKnownStoreDetails(freshGames))
        playerDao.setLastCatalogSync(clock.millis())
    }

    /**
     * SteamSpy ne fournit ni description ni image : sans cette étape, l'upsert effacerait
     * celles déjà récupérées sur le Store pour les cartes que le joueur possède.
     */
    private suspend fun keepKnownStoreDetails(freshGames: List<GameEntity>): List<GameEntity> {
        val knownGamesById = gameDao.getAllGames().associateBy { it.appId }
        return freshGames.map { freshGame ->
            val knownGame = knownGamesById[freshGame.appId]
            freshGame.copy(
                shortDescription = knownGame?.shortDescription,
                headerImageUrl = knownGame?.headerImageUrl,
            )
        }
    }

    private fun failureOnlyIfNoCatalog(catalogIsEmpty: Boolean, error: Exception): Result<Unit> =
        if (catalogIsEmpty) Result.failure(error) else Result.success(Unit)

    companion object {
        /** Les données SteamSpy ne changent qu'une fois par jour : inutile de les redemander avant. */
        val CATALOG_MAX_AGE_MILLIS = TimeUnit.HOURS.toMillis(24)
    }
}
