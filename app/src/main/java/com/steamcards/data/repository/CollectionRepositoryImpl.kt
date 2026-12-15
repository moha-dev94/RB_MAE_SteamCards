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
    private val currentAccount: CurrentAccount,
    private val clock: Clock,
    private val random: Random,
) : CollectionRepository {
    override fun observeAlbum(): Flow<List<OwnedCard>> {
        return ownedCardDao.observeAlbum(currentAccount.username).map { rows -> ownedCardsFrom(rows) }
    }

    override fun observeNbCards(): Flow<Int> {
        return ownedCardDao.observeNbDistinctCards(currentAccount.username)
    }

    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        val catalog = gameCardsFrom(gameDao.getAllGames())
        if (catalog.isEmpty()) {
            return Result.failure(CardsUnavailableException())
        }

        val drawnCards = PackDrawer.drawPack(catalog, random, CardRules.nbCardsFor(payment))
        try {
            val detailedCardsById = LinkedHashMap<Int, GameCard>()
            for (card in drawnCards) {
                if (!detailedCardsById.containsKey(card.appId)) {
                    detailedCardsById[card.appId] = withStoreDetails(card)
                }
            }

            savePack(payment, drawnCards, detailedCardsById.values)

            val packCards = ArrayList<GameCard>()
            for (card in drawnCards) {
                val detailedCard = detailedCardsById[card.appId]
                if (detailedCard != null) {
                    packCards.add(detailedCard)
                }
            }
            return Result.success(packCards)
        } catch (e: IOException) {
            return Result.failure(e)
        } catch (e: HttpException) {
            return Result.failure(e)
        } catch (e: SerializationException) {
            return Result.failure(e)
        } catch (e: PaymentRefusedException) {
            return Result.failure(e)
        }
    }

    override fun observeQuantity(appId: Int): Flow<Int> {
        return ownedCardDao.observeQuantity(currentAccount.username, appId).map { quantity ->
            if (quantity == null) {
                0
            } else {
                quantity
            }
        }
    }

    override suspend fun sellDuplicate(card: GameCard): Boolean {
        var isSold = false
        transactionRunner.runInTransaction {
            val nbRemoved = ownedCardDao.removeOneDuplicate(currentAccount.username, card.appId)
            if (nbRemoved == 1) {
                playerDao.addCoins(currentAccount.username, CardRules.sellPrice(card.rarity))
                isSold = true
            }
        }
        return isSold
    }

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

    private suspend fun savePack(
        payment: PackPayment,
        drawnCards: List<GameCard>,
        detailedCards: Collection<GameCard>,
    ) {
        transactionRunner.runInTransaction {
            val isPaid: Boolean
            if (payment == PackPayment.FREE) {
                val currentPeriod = CardRules.freePackPeriodAt(clock.millis())
                isPaid = playerDao.takeFreePack(currentAccount.username, currentPeriod, CardRules.FREE_PACKS_PER_PERIOD) == 1
            } else {
                isPaid = playerDao.spendCoins(currentAccount.username, CardRules.priceFor(payment)) == 1
            }

            if (!isPaid) {
                throw PaymentRefusedException()
            }

            for (card in detailedCards) {
                val description = card.shortDescription
                val imageUrl = card.headerImageUrl
                if (description != null && imageUrl != null) {
                    gameDao.updateStoreDetails(card.appId, description, imageUrl)
                }
            }
            for (card in drawnCards) {
                ownedCardDao.addCard(currentAccount.username, card.appId, clock.millis())
            }
        }
    }
}
