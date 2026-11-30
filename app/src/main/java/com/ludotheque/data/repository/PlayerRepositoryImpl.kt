package com.ludotheque.data.repository

import com.ludotheque.data.local.dao.DuelResultDao
import com.ludotheque.data.local.dao.PlayerDao
import com.ludotheque.domain.model.DuelRecord
import com.ludotheque.domain.model.Player
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class PlayerRepositoryImpl @Inject constructor(
    private val playerDao: PlayerDao,
    private val duelResultDao: DuelResultDao,
    private val clock: Clock,
) : PlayerRepository {

    override fun observePlayer(): Flow<Player> =
        playerDao.observePlayer()
            .filterNotNull() // la ligne existe toujours (créée avec la base), on écarte juste le type nullable
            .map { playerEntity ->
                val today = LocalDate.now(clock).toString() // format "yyyy-MM-dd", comme en base
                Player(
                    coins = playerEntity.coins,
                    isFreePackAvailable = playerEntity.lastFreePackDay != today,
                )
            }

    override fun observeDuelRecord(): Flow<DuelRecord> = duelResultDao.observeDuelRecord()
}
