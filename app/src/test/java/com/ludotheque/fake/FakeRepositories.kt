package com.ludotheque.fake

import com.ludotheque.data.repository.CatalogRepository
import com.ludotheque.data.repository.CollectionRepository
import com.ludotheque.data.repository.PaymentRefusedException
import com.ludotheque.data.repository.PlayerRepository
import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.DuelRecord
import com.ludotheque.domain.model.DuelState
import com.ludotheque.domain.model.GameCard
import com.ludotheque.domain.model.OwnedCard
import com.ludotheque.domain.model.PackPayment
import com.ludotheque.domain.model.Player
import com.ludotheque.domain.model.Rarity
import com.ludotheque.domain.rules.CardRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/*
 * Faux repositories écrits à la main pour tester les ViewModels :
 * les données vivent en mémoire, et le test les modifie directement.
 * Plus lisible qu'un mock : on voit exactement ce que fait chaque fonction.
 */

class FakePlayerRepository : PlayerRepository {
    val player = MutableStateFlow(Player(coins = CardRules.STARTING_COINS, isFreePackAvailable = true))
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

    override fun observeGame(appId: Int): Flow<GameCard?> = games.map { it[appId] }

    override suspend fun getCatalog(): List<GameCard> = games.value.values.toList()
}

/** Simule l'ouverture de paquet en appliquant les mêmes règles de paiement que la vraie base. */
class FakeCollectionRepository(
    private val playerRepository: FakePlayerRepository,
) : CollectionRepository {
    val album = MutableStateFlow<List<OwnedCard>>(emptyList())
    val cardCount = MutableStateFlow(0)
    var isNetworkAvailable = true
    val payments = mutableListOf<PackPayment>()

    override fun observeAlbum(): Flow<List<OwnedCard>> = album
    override fun observeCardCount(): Flow<Int> = cardCount

    override suspend fun openPack(payment: PackPayment): Result<List<GameCard>> {
        payments += payment
        if (!isNetworkAvailable) return Result.failure(IOException("Pas de réseau"))

        val player = playerRepository.player.value
        val newPlayer = when (payment) {
            PackPayment.FREE ->
                if (player.isFreePackAvailable) player.copy(isFreePackAvailable = false) else null
            PackPayment.COINS ->
                if (player.coins >= CardRules.PACK_PRICE) player.copy(coins = player.coins - CardRules.PACK_PRICE) else null
        } ?: return Result.failure(PaymentRefusedException())

        playerRepository.player.value = newPlayer
        val cards = List(CardRules.CARDS_PER_PACK) { index -> sampleCard(appId = index + 1) }
        cardCount.value += cards.size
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
