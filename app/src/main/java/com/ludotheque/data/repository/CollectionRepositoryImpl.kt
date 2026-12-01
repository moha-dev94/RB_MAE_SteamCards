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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlin.random.Random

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

    override fun observeNbCards(): Flow<Int> = ownedCardDao.observeNbDistinctCards()

    /**
     * Ouverture d'un paquet, dans cet ordre :
     * 1. tirer 5 jeux ; 2. demander leur fiche au Store, un jeu après l'autre ;
     * 3. seulement si tout a réussi : payer et enregistrer, dans une seule transaction.
     */
    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        val catalog = gameDao.getAllGames().map { it.toDomain() }
        if (catalog.isEmpty()) return Result.failure(CardsUnavailableException())

        val drawnCards = PackDrawer.drawPack(catalog, random)
        return try {
            // Une seule demande au Store par jeu, même si le jeu est tiré plusieurs fois.
            val cardsById = drawnCards.distinctBy { it.appId }.associate { it.appId to withStoreDetails(it) }
            savePack(payment, drawnCards, cardsById.values)
            Result.success(drawnCards.map { cardsById.getValue(it.appId) })
        } catch (e: IOException) {
            Result.failure(e) // pas de réseau, ou fiche indisponible : rien n'a été débité
        } catch (e: HttpException) {
            Result.failure(e)
        } catch (e: SerializationException) {
            Result.failure(e)
        } catch (e: PaymentRefusedException) {
            Result.failure(e)
        }
    }

    /** Demande au Store la description et l'image du jeu ; exception si la fiche est absente. */
    private suspend fun withStoreDetails(card: GameCard): GameCard {
        val resp = steamStoreApi.getAppDetails(card.appId)[card.appId.toString()]
        val data = if (resp?.success == true) resp.data else null
        val desc = data?.shortDescription
        val imgUrl = data?.headerImage
        if (desc == null || imgUrl == null) throw CardsUnavailableException()
        return card.copy(shortDescription = decodeHtmlEntities(desc), headerImageUrl = imgUrl)
    }

    /** Paiement + enregistrement : tout ou rien grâce à la transaction. */
    private suspend fun savePack(
        payment: PackPayment,
        drawnCards: List<GameCard>,
        detailedCards: Collection<GameCard>,
    ) {
        transactionRunner.runInTransaction {
            // Les requêtes de paiement vérifient elles-mêmes le solde / la date (voir PlayerDao).
            val isPaid = when (payment) {
                PackPayment.FREE -> playerDao.takeFreePack(today = LocalDate.now(clock).toString()) == 1
                PackPayment.COINS -> playerDao.spendCoins(CardRules.PACK_PRICE) == 1
            }
            // Lancer une exception ici annule la transaction : aucune carte n'est ajoutée.
            if (!isPaid) throw PaymentRefusedException()

            detailedCards.forEach { card ->
                // orEmpty() : jamais vide ici, withStoreDetails a déjà rempli les deux champs.
                gameDao.updateStoreDetails(card.appId, card.shortDescription.orEmpty(), card.headerImageUrl.orEmpty())
            }
            drawnCards.forEach { card -> ownedCardDao.addCard(card.appId, obtainedAt = clock.millis()) }
        }
    }
}
