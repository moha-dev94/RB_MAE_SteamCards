package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.steamcards.data.local.entity.OwnedCardEntity
import com.steamcards.data.local.entity.OwnedCardWithGame
import kotlinx.coroutines.flow.Flow

@Dao
interface OwnedCardDao {
    @Query(
        """
        SELECT games.*, owned_cards.quantity
        FROM owned_cards
        INNER JOIN games ON games.appId = owned_cards.appId
        WHERE owned_cards.username = :username
        ORDER BY games.popularityRank
        """,
    )
    fun observeAlbum(username: String): Flow<List<OwnedCardWithGame>>

    @Query("SELECT COUNT(*) FROM owned_cards WHERE username = :username")
    fun observeNbDistinctCards(username: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(card: OwnedCardEntity): Long

    @Query("UPDATE owned_cards SET quantity = quantity + 1 WHERE username = :username AND appId = :appId")
    suspend fun incrementQuantity(username: String, appId: Int)

    @Query("SELECT quantity FROM owned_cards WHERE username = :username AND appId = :appId")
    fun observeQuantity(username: String, appId: Int): Flow<Int?>

    @Query(
        "UPDATE owned_cards SET quantity = quantity - 1 " +
            "WHERE username = :username AND appId = :appId AND quantity > 1",
    )
    suspend fun removeOneDuplicate(username: String, appId: Int): Int

    @Transaction
    suspend fun addCard(username: String, appId: Int, obtainedAt: Long) {
        val newCard = OwnedCardEntity(username = username, appId = appId, quantity = 1, obtainedAt = obtainedAt)
        val insertedRowId = insertIfAbsent(newCard)
        val isDuplicate = insertedRowId == -1L
        if (isDuplicate) {
            incrementQuantity(username, appId)
        }
    }
}
