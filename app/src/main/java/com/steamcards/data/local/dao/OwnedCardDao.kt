package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.steamcards.data.local.entity.OwnedCardEntity
import com.steamcards.data.local.entity.OwnedCardWithGame
import kotlinx.coroutines.flow.Flow

/** Accès à la table `owned_cards` (l'album du joueur). */
@Dao
interface OwnedCardDao {

    /**
     * L'album complet : chaque carte possédée avec les infos de son jeu.
     * C'est un Flow : l'album se rafraîchit tout seul dès qu'un paquet ajoute des cartes.
     */
    @Query(
        """
        SELECT games.*, owned_cards.quantity
        FROM owned_cards
        INNER JOIN games ON games.appId = owned_cards.appId
        ORDER BY games.popularityRank
        """,
    )
    fun observeAlbum(): Flow<List<OwnedCardWithGame>>

    /** Nombre de jeux différents dans l'album (un doublon compte une seule fois). */
    @Query("SELECT COUNT(*) FROM owned_cards")
    fun observeNbDistinctCards(): Flow<Int>

    /** Ajoute la carte si le joueur ne l'a pas. Renvoie -1 si elle existait déjà (insertion ignorée). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(card: OwnedCardEntity): Long

    @Query("UPDATE owned_cards SET quantity = quantity + 1 WHERE appId = :appId")
    suspend fun incrementQuantity(appId: Int)

    /** Nombre d'exemplaires possédés d'un jeu, suivi en continu ; null si le joueur ne l'a pas. */
    @Query("SELECT quantity FROM owned_cards WHERE appId = :appId")
    fun observeQuantity(appId: Int): Flow<Int?>

    /**
     * Retire un exemplaire, seulement s'il en reste au moins 2 : on ne peut vendre que des doublons.
     * Renvoie 1 si c'est fait, 0 sinon.
     */
    @Query("UPDATE owned_cards SET quantity = quantity - 1 WHERE appId = :appId AND quantity > 1")
    suspend fun removeOneDuplicate(appId: Int): Int

    /**
     * Ajoute une carte à l'album : nouvelle carte → quantité 1, doublon → quantité + 1.
     * @Transaction garantit que les deux requêtes s'exécutent ensemble ou pas du tout.
     */
    @Transaction
    suspend fun addCard(appId: Int, obtainedAt: Long) {
        val insertedRowId = insertIfAbsent(OwnedCardEntity(appId = appId, quantity = 1, obtainedAt = obtainedAt))
        val isDuplicate = insertedRowId == -1L
        if (isDuplicate) {
            incrementQuantity(appId)
        }
    }
}
