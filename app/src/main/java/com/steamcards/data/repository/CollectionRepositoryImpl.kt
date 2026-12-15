package com.steamcards.data.repository

import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.OwnedCardDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.mapper.decodeHtmlEntities
import com.steamcards.data.mapper.gameCardsFrom
import com.steamcards.data.mapper.ownedCardsFrom
import com.steamcards.data.remote.SteamStoreApi
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.rules.CardRules
import com.steamcards.domain.rules.PackDrawer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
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

    override fun observeAlbum(): Flow<List<OwnedCard>> {
        // map : à chaque changement de l'album en base, on convertit les lignes en cartes.
        return ownedCardDao.observeAlbum().map { rows -> ownedCardsFrom(rows) }
    }

    override fun observeNbCards(): Flow<Int> {
        return ownedCardDao.observeNbDistinctCards()
    }

    /**
     * Ouverture d'un paquet, dans cet ordre :
     * 1. tirer 5 jeux ; 2. demander leur fiche au Store, un jeu après l'autre ;
     * 3. seulement si tout a réussi : payer et enregistrer, dans une seule transaction.
     */
    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        val catalog = gameCardsFrom(gameDao.getAllGames())
        if (catalog.isEmpty()) {
            return Result.failure(CardsUnavailableException())
        }

        val drawnCards = PackDrawer.drawPack(catalog, random, CardRules.nbCardsFor(payment))
        try {
            // Une seule demande au Store par jeu, même si le jeu est tiré plusieurs fois.
            // LinkedHashMap garde l'ordre d'ajout.
            val detailedCardsById = LinkedHashMap<Int, GameCard>()
            for (card in drawnCards) {
                if (!detailedCardsById.containsKey(card.appId)) {
                    detailedCardsById[card.appId] = withStoreDetails(card)
                }
            }

            savePack(payment, drawnCards, detailedCardsById.values)

            // Les cartes du paquet (5 ou 10), dans l'ordre du tirage, avec leur description et leur image.
            val packCards = ArrayList<GameCard>()
            for (card in drawnCards) {
                val detailedCard = detailedCardsById[card.appId]
                if (detailedCard != null) {
                    packCards.add(detailedCard)
                }
            }
            return Result.success(packCards)
        } catch (e: IOException) {
            return Result.failure(e) // pas de réseau, ou fiche indisponible : rien n'a été débité
        } catch (e: HttpException) {
            return Result.failure(e)
        } catch (e: SerializationException) {
            return Result.failure(e)
        } catch (e: PaymentRefusedException) {
            return Result.failure(e)
        }
    }

    override fun observeQuantity(appId: Int): Flow<Int> {
        // map : la base renvoie null si le jeu n'est pas dans l'album ; on le traduit par 0 exemplaire.
        return ownedCardDao.observeQuantity(appId).map { quantity ->
            if (quantity == null) {
                0
            } else {
                quantity
            }
        }
    }

    override suspend fun sellDuplicate(card: GameCard): Boolean {
        var isSold = false
        // Transaction : impossible de retirer l'exemplaire sans créditer les pièces (ou l'inverse).
        transactionRunner.runInTransaction {
            // La requête refuse elle-même de vendre le dernier exemplaire.
            val nbRemoved = ownedCardDao.removeOneDuplicate(card.appId)
            if (nbRemoved == 1) {
                playerDao.addCoins(CardRules.sellPrice(card.rarity))
                isSold = true
            }
        }
        return isSold
    }

    /** Demande au Store la description et l'image du jeu ; exception si la fiche est absente. */
    private suspend fun withStoreDetails(card: GameCard): GameCard {
        val response = steamStoreApi.getAppDetails(card.appId)[card.appId.toString()]
        if (response == null || !response.success) {
            throw CardsUnavailableException()
        }

        val data = response.data
        if (data == null) {
            throw CardsUnavailableException()
        }

        val description = data.shortDescription
        val imageUrl = data.headerImage
        if (description == null || imageUrl == null) {
            throw CardsUnavailableException()
        }

        return card.copy(shortDescription = decodeHtmlEntities(description), headerImageUrl = imageUrl)
    }

    /** Paiement + enregistrement : tout ou rien grâce à la transaction. */
    private suspend fun savePack(
        payment: PackPayment,
        drawnCards: List<GameCard>,
        detailedCards: Collection<GameCard>,
    ) {
        transactionRunner.runInTransaction {
            // Les requêtes de paiement vérifient elles-mêmes le solde / la date (voir PlayerDao).
            val isPaid: Boolean
            if (payment == PackPayment.FREE) {
                val currentPeriod = CardRules.freePackPeriodAt(clock.millis())
                isPaid = playerDao.takeFreePack(currentPeriod, CardRules.FREE_PACKS_PER_PERIOD) == 1
            } else {
                isPaid = playerDao.spendCoins(CardRules.priceFor(payment)) == 1
            }

            // Lancer une exception ici annule la transaction : aucune carte n'est ajoutée.
            if (!isPaid) {
                throw PaymentRefusedException()
            }

            for (card in detailedCards) {
                val description = card.shortDescription
                val imageUrl = card.headerImageUrl
                // Jamais null ici : withStoreDetails a déjà rempli les deux champs.
                if (description != null && imageUrl != null) {
                    gameDao.updateStoreDetails(card.appId, description, imageUrl)
                }
            }
            for (card in drawnCards) {
                ownedCardDao.addCard(card.appId, clock.millis())
            }
        }
    }
}
