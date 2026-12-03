package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Une carte de l'album du joueur, dans la table `owned_cards`.
 * Une seule ligne par jeu : un doublon augmente `quantity` au lieu d'ajouter une ligne.
 */
@Entity(tableName = "owned_cards")
data class OwnedCardEntity(
    /** Même identifiant que GameEntity.appId : c'est ce qui permet la jointure avec `games`. */
    @PrimaryKey val appId: Int,
    val quantity: Int,
    /** Date de la première obtention, en millisecondes depuis 1970 (System.currentTimeMillis()). */
    val obtainedAt: Long,
)
