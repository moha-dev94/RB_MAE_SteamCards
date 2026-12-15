package com.steamcards.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.steamcards.data.local.entity.DuelResultEntity
import com.steamcards.domain.model.DuelRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface DuelResultDao {
    @Insert
    suspend fun insertResult(result: DuelResultEntity)

    @Query(
        """
        SELECT COUNT(CASE WHEN outcome = 'WIN' THEN 1 END) AS wins,
               COUNT(CASE WHEN outcome = 'LOSS' THEN 1 END) AS losses
        FROM duel_results
        WHERE username = :username
        """,
    )
    fun observeDuelRecord(username: String): Flow<DuelRecord>
}
