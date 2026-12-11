package com.steamcards.fake

import com.steamcards.data.repository.AccountRepository
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.data.repository.PaymentRefusedException
import com.steamcards.data.repository.PlayerRepository
import com.steamcards.domain.model.DuelOutcome
import com.steamcards.domain.model.DuelRecord
import com.steamcards.domain.model.DuelState
import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.OwnedCard
import com.steamcards.domain.model.PackPayment
import com.steamcards.domain.model.Player
import com.steamcards.domain.model.Rarity
import com.steamcards.domain.rules.CardRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/*
 * Faux repositories écrits à la main pour tester les ViewModels :
 * les données vivent en mémoire, et le test les modifie directement.
 * Plus lisible qu'un mock : on voit exactement ce que fait chaque fonction.
 */

/** Faux comptes en mémoire : nom → mot de passe (en clair, c'est un test). */
class FakeAccountRepository : AccountRepository {
    val accounts = mutableMapOf<String, String>()

    override suspend fun connect(username: String, password: String): Boolean {
        val savedPassword = accounts[username]
        if (savedPassword == null) {
            accounts[username] = password
            return true
        }
        return savedPassword == password
    }
}

class FakePlayerRepository : PlayerRepository {
    val player = MutableStateFlow(
        Player(coins = CardRules.STARTING_COINS, nbFreePacksLeft = CardRules.FREE_PACKS_PER_PERIOD, nextFreePacksAt = 0),
    )
    val duelRecord = MutableStateFlow(DuelRecord(wins = 0, losses = 0))

    /** Les résultats enregistrés, pour que le test vérifie ce que le ViewModel a sauvegardé. */
    val savedDuels = mutableListOf<Pair<DuelState, DuelOutcome>>()

    override fun observePlayer(): Flow<Player> = player
    override fun observeDuelRecord(): Flow<DuelRecord> = duelRecord

    override suspend fun saveDuelResult(finalState: DuelState, outcome: DuelOutcome, coinsEarned: Int) {
        savedDuels += finalState to outcome
        player.value = player.value.copy(coins = player.value.coins + coinsEarned)
    }
}

class FakeCatalogRepository : CatalogRepository {
    /** Ce que renverra le prochain appel ; le test le change pour simuler une panne réseau. */
    var nextResult: Result<Unit> = Result.success(Unit)
    var syncCallCount = 0

    /** Les jeux connus du faux catalogue, par appId. */
    val games = MutableStateFlow<Map<Int, GameCard>>(emptyMap())

    override suspend fun syncCatalogIfNeeded(): Result<Unit> {
        syncCallCount++
        return nextResult
    }

    var downloadMissingPagesCallCount = 0

    override suspend fun downloadMissingPages() {
        downloadMissingPagesCallCount++
    }

    /** Nombre de jeux du faux catalogue ; le test le change pour simuler l'arrivée de nouvelles pages. */
    val nbGames = MutableStateFlow(0)

    override fun observeNbGames(): Flow<Int> = nbGames

    /** Nombre de jeux par rareté du faux catalogue. */
    val nbGamesByRarity = MutableStateFlow<Map<Rarity, Int>>(emptyMap())

    override fun observeNbGamesByRarity(): Flow<Map<Rarity, Int>> = nbGamesByRarity

    override fun observeGame(appId: Int): Flow<GameCard?> = games.map { it[appId] }

    override suspend fun getCatalog(): List<GameCard> = games.value.values.toList()
}

/** Simule l'ouverture de paquet en appliquant les mêmes règles de paiement que la vraie base. */
class FakeCollectionRepository(
    private val playerRepository: FakePlayerRepository,
) : CollectionRepository {
    val album = MutableStateFlow<List<OwnedCard>>(emptyList())
    val nbCards = MutableStateFlow(0)
    var isNetworkAvailable = true
    val payments = mutableListOf<PackPayment>()

    override fun observeAlbum(): Flow<List<OwnedCard>> = album
    override fun observeNbCards(): Flow<Int> = nbCards

    override fun observeQuantity(appId: Int): Flow<Int> =
        album.map { cards -> cards.firstOrNull { it.card.appId == appId }?.quantity ?: 0 }

    /** Mêmes règles que la vraie base : il faut au moins 2 exemplaires, et les pièces sont créditées. */
    override suspend fun sellDuplicate(card: GameCard): Boolean {
        val ownedCard = album.value.firstOrNull { it.card.appId == card.appId }
        if (ownedCard == null || ownedCard.quantity < 2) return false

        album.value = album.value.map { if (it.card.appId == card.appId) it.copy(quantity = it.quantity - 1) else it }
        val player = playerRepository.player.value
        playerRepository.player.value = player.copy(coins = player.coins + CardRules.sellPrice(card.rarity))
        return true
    }

    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        payments += payment
        if (!isNetworkAvailable) return Result.failure(IOException("Pas de réseau"))

        val player = playerRepository.player.value
        val newPlayer = when (payment) {
            PackPayment.FREE ->
                if (player.isFreePackAvailable) player.copy(nbFreePacksLeft = player.nbFreePacksLeft - 1) else null
            PackPayment.COINS, PackPayment.BIG -> {
                val price = CardRules.priceFor(payment)
                if (player.coins >= price) player.copy(coins = player.coins - price) else null
            }
        } ?: return Result.failure(PaymentRefusedException())

        playerRepository.player.value = newPlayer
        val cards = List(CardRules.nbCardsFor(payment)) { index -> sampleCard(appId = index + 1) }
        nbCards.value += cards.size
        return Result.success(cards)
    }
}

fun sampleCard(
    appId: Int,
    name: String = "Jeu $appId",
    rarity: Rarity = Rarity.COMMON,
    power: Int = 50,
) = GameCard(
    appId = appId,
    name = name,
    developer = "Studio",
    owners = "",
    popularityRank = 500,
    rarity = rarity,
    power = power,
    shortDescription = "Description de $name",
    headerImageUrl = null,
)
