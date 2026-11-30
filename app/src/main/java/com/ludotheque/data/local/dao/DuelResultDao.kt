package com.ludotheque.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.ludotheque.data.local.entity.DuelResultEntity
import kotlinx.coroutines.flow.Flow

/** Accès à la table `duel_results` (historique des duels). */
@Dao
interface DuelResultDao {

    @Insert
    suspend fun insertResult(result: DuelResultEntity)

    /** Nombre de duels avec ce résultat ("WIN", "LOSS" ou "DRAW") : pour le bilan de l'accueil. */
    @Query("SELECT COUNT(*) FROM duel_results WHERE outcome = :outcome")
    fun observeCountByOutcome(outcome: String): Flow<Int>
}
