package com.ludotheque.data.repository

import com.ludotheque.domain.model.DuelOutcome
import com.ludotheque.domain.model.DuelRecord
import com.ludotheque.domain.model.DuelState
import com.ludotheque.domain.model.Player
import kotlinx.coroutines.flow.Flow

/** Le profil du joueur : pièces, paquet gratuit du jour, bilan des duels. */
interface PlayerRepository {

    /** Se met à jour tout seul à chaque changement de la table `player`. */
    fun observePlayer(): Flow<Player>

    fun observeDuelRecord(): Flow<DuelRecord>

    /** Fin de duel : crédite les pièces gagnées et enregistre le résultat dans l'historique, ensemble. */
    suspend fun saveDuelResult(finalState: DuelState, outcome: DuelOutcome, coinsEarned: Int)
}
