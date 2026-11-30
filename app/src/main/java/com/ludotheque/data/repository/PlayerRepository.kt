package com.ludotheque.data.repository

import com.ludotheque.domain.model.DuelRecord
import com.ludotheque.domain.model.Player
import kotlinx.coroutines.flow.Flow

/** Le profil du joueur : pièces, paquet gratuit du jour, bilan des duels. */
interface PlayerRepository {

    /** Se met à jour tout seul à chaque changement de la table `player`. */
    fun observePlayer(): Flow<Player>

    fun observeDuelRecord(): Flow<DuelRecord>
}
