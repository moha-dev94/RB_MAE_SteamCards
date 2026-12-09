package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Le profil du joueur, dans la table `player`.
 * Le jeu est solo : la table ne contient qu'une seule ligne, toujours avec l'id 1.
 */
@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val id: Int = SINGLE_PLAYER_ID,
    val coins: Int,
    /** Période de 10 minutes du dernier paquet gratuit pris (voir CardRules.freePackPeriodAt) ; 0 = jamais. */
    val freePackPeriod: Long,
    /** Nombre de paquets gratuits déjà pris pendant cette période (de 0 à 5). */
    val nbFreePacksTaken: Int,
    /** Date du dernier téléchargement du catalogue SteamSpy (millisecondes) ; 0 = jamais. */
    val lastCatalogSync: Long,
) {
    companion object {
        /** Identifiant de l'unique ligne. Les requêtes de PlayerDao écrivent "WHERE id = 1". */
        const val SINGLE_PLAYER_ID = 1
    }
}
