package com.ludotheque.data.local

import androidx.room.withTransaction
import javax.inject.Inject

/**
 * Exécute un bloc dans une transaction : soit tout est enregistré, soit rien.
 * Si le bloc lance une exception, toutes ses écritures sont annulées (rollback).
 *
 * Interface plutôt qu'un appel direct à Room : dans les tests, un faux runner exécute
 * simplement le bloc, sans avoir besoin d'une vraie base de données.
 */
interface TransactionRunner {
    suspend fun runInTransaction(block: suspend () -> Unit)
}

/** Version réelle, qui s'appuie sur la transaction de Room. */
class RoomTransactionRunner @Inject constructor(
    private val database: LudothequeDatabase,
) : TransactionRunner {

    override suspend fun runInTransaction(block: suspend () -> Unit) {
        database.withTransaction { block() }
    }
}
