package com.steamcards.data.local

import androidx.room.withTransaction
import javax.inject.Inject

interface TransactionRunner {
    suspend fun runInTransaction(block: suspend () -> Unit)
}

class RoomTransactionRunner @Inject constructor(
    private val database: SteamCardsDatabase,
) : TransactionRunner {
    override suspend fun runInTransaction(block: suspend () -> Unit) {
        database.withTransaction { block() }
    }
}
