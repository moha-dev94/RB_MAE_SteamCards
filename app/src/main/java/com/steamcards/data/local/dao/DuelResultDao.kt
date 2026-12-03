package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.steamcards.data.local.entity.DuelResultEntity
import com.steamcards.domain.model.DuelRecord
import kotlinx.coroutines.flow.Flow

/** Accès à la table `duel_results` (historique des duels). */
@Dao
interface DuelResultDao {

    @Insert
    suspend fun insertResult(result: DuelResultEntity)

    /**
     * Victoires et défaites en une seule requête, pour le bilan de l'accueil.
     * COUNT(CASE ...) ne compte que les lignes qui correspondent, et vaut 0 si la table est vide.
     */
    @Query(
        """
        SELECT COUNT(CASE WHEN outcome = 'WIN' THEN 1 END) AS wins,
               COUNT(CASE WHEN outcome = 'LOSS' THEN 1 END) AS losses
        FROM duel_results
        """,
    )
    fun observeDuelRecord(): Flow<DuelRecord>
}
