package com.ludotheque.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ludotheque.data.local.entity.GameEntity
import kotlinx.coroutines.flow.Flow

/** Accès à la table `games` (le catalogue). Room écrit le code SQL d'implémentation à notre place. */
@Dao
interface GameDao {

    /** 0 au tout premier lancement : il faut alors télécharger le catalogue SteamSpy. */
    @Query("SELECT COUNT(*) FROM games")
    suspend fun countGames(): Int

    /** Tout le catalogue (environ 1 000 lignes) : sert au tirage des paquets et à la synchronisation. */
    @Query("SELECT * FROM games ORDER BY popularityRank")
    suspend fun getAllGames(): List<GameEntity>

    /** Un jeu observé en continu : l'écran Détail se met à jour tout seul si la ligne change. */
    @Query("SELECT * FROM games WHERE appId = :appId")
    fun observeGame(appId: Int): Flow<GameEntity?>

    /**
     * Insère les nouveaux jeux et remplace ceux qui existent déjà.
     * Attention : la ligne est remplacée en entier. Avant d'appeler, le repository doit recopier
     * shortDescription et headerImageUrl déjà connus, sinon ils seraient écrasés par null.
     */
    @Upsert
    suspend fun upsertGames(games: List<GameEntity>)

    /** Enregistre la description et l'image venues du Store Steam, après l'ouverture d'un paquet. */
    @Query(
        "UPDATE games SET shortDescription = :shortDescription, headerImageUrl = :headerImageUrl " +
            "WHERE appId = :appId",
    )
    suspend fun updateStoreDetails(appId: Int, shortDescription: String, headerImageUrl: String)
}
