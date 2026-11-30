package com.ludotheque.data.repository

import com.ludotheque.data.local.TransactionRunner
import com.ludotheque.data.local.dao.GameDao
import com.ludotheque.data.local.dao.OwnedCardDao
import com.ludotheque.data.local.dao.PlayerDao
import com.ludotheque.data.mapper.decodeHtmlEntities
import com.ludotheque.data.mapper.toDomain
import com.ludotheque.data.remote.SteamStoreApi
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.domain.model.PackPayment
import com.ludotheque.domain.rules.CardRules
import com.ludotheque.domain.rules.PackDrawer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

/** Description et image d'un jeu, récupérées sur le Store pour habiller la carte. */
private data class StoreDetails(val shortDescription: String, val headerImageUrl: String)

class CollectionRepositoryImpl @Inject constructor(
    private val steamStoreApi: SteamStoreApi,
    private val gameDao: GameDao,
    private val ownedCardDao: OwnedCardDao,
    private val playerDao: PlayerDao,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    private val random: Random,
) : CollectionRepository {

    override fun observeAlbum(): Flow<List<OwnedCard>> =
        ownedCardDao.observeAlbum().map { rows -> rows.map { it.toDomain() } }

    override fun observeCardCount(): Flow<Int> = ownedCardDao.observeDistinctCardCount()

    /**
     * Ouverture d'un paquet, dans cet ordre :
     * 1. tirer 5 jeux ; 2. demander leurs fiches au Store en parallèle ;
     * 3. seulement si tout a réussi : payer et enregistrer, dans une seule transaction.
     */
    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        val catalog = gameDao.getAllGames().map { it.toDomain() }
        if (catalog.isEmpty()) return Result.failure(CardsUnavailableException())

        val drawnCards = PackDrawer.drawPack(catalog, random)
        return try {
            val detailsByAppId = fetchStoreDetails(drawnCards.map { it.appId }.distinct())
            savePack(payment, drawnCards, detailsByAppId)
            Result.success(drawnCards.map { card -> card.withDetails(detailsByAppId.getValue(card.appId)) })
        } catch (error: IOException) {
            Result.failure(error) // pas de réseau, ou fiche indisponible : rien n'a été débité
        } catch (error: HttpException) {
            Result.failure(error)
        } catch (error: SerializationException) {
            Result.failure(error)
        } catch (error: PaymentRefusedException) {
            Result.failure(error)
        }
    }

    /**
     * Appelle le Store pour tous les jeux en même temps (un `async` par jeu), puis attend
     * toutes les réponses (`awaitAll`). Si un seul appel échoue, les autres sont annulés
     * et l'exception remonte jusqu'à openPack.
     */
    private suspend fun fetchStoreDetails(appIds: List<Int>): Map<Int, StoreDetails> = coroutineScope {
        appIds
            .map { appId -> async { appId to fetchOneGameDetails(appId) } }
            .awaitAll()
            .toMap()
    }

    private suspend fun fetchOneGameDetails(appId: Int): StoreDetails {
        val response = steamStoreApi.getAppDetails(appId)[appId.toString()]
        val data = if (response?.success == true) response.data else null
        val description = data?.shortDescription
        val imageUrl = data?.headerImage
        if (description == null || imageUrl == null) throw CardsUnavailableException()
        return StoreDetails(decodeHtmlEntities(description), imageUrl)
    }

    /** Paiement + enregistrement : tout ou rien grâce à la transaction. */
    private suspend fun savePack(
        payment: PackPayment,
        drawnCards: List<GameCard>,
        detailsByAppId: Map<Int, StoreDetails>,
    ) {
        transactionRunner.runInTransaction {
            // Les requêtes de paiement vérifient elles-mêmes le solde / la date (voir PlayerDao).
            val paymentAccepted = when (payment) {
                PackPayment.FREE -> playerDao.takeFreePack(today = LocalDate.now(clock).toString()) == 1
                PackPayment.COINS -> playerDao.spendCoins(CardRules.PACK_PRICE) == 1
            }
            // Lancer une exception ici annule la transaction : aucune carte n'est ajoutée.
            if (!paymentAccepted) throw PaymentRefusedException()

            detailsByAppId.forEach { (appId, details) ->
                gameDao.updateStoreDetails(appId, details.shortDescription, details.headerImageUrl)
            }
            drawnCards.forEach { card -> ownedCardDao.addCard(card.appId, obtainedAt = clock.millis()) }
        }
    }

    private fun GameCard.withDetails(details: StoreDetails): GameCard =
        copy(shortDescription = details.shortDescription, headerImageUrl = details.headerImageUrl)
}
