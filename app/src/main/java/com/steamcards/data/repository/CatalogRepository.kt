package com.steamcards.data.repository

import com.steamcards.domain.model.GameCard
import com.steamcards.domain.model.Rarity
import kotlinx.coroutines.flow.Flow

/**
 * Le catalogue des jeux (CardRules.CATALOG_SIZE) : le télécharge depuis SteamSpy et le garde dans Room.
 * Interface séparée de l'implémentation pour pouvoir écrire un faux repository dans les tests.
 */
interface CatalogRepository {

    /**
     * Retélécharge le catalogue s'il est vide ou vieux de plus de 24 h.
     * Échec seulement si le catalogue est vide ET que le réseau ne répond pas :
     * s'il existe déjà un catalogue, le jeu continue avec l'ancien.
     */
    suspend fun syncCatalogIfNeeded(): Result<Unit>

    /**
     * Télécharge les pages suivantes du catalogue (jeux 1 001 à 5 000) qui manquent encore,
     * une par minute à cause de la limite SteamSpy. À lancer après syncCatalogIfNeeded().
     * En cas d'erreur réseau, s'arrête sans rien casser : on réessaiera au prochain lancement.
     */
    suspend fun downloadMissingPages()

    /** Nombre de jeux du catalogue, mis à jour à chaque page téléchargée. */
    fun observeNbGames(): Flow<Int>

    /** Nombre de jeux du catalogue pour chaque rareté (une rareté absente vaut 0). */
    fun observeNbGamesByRarity(): Flow<Map<Rarity, Int>>

    /** Un jeu du catalogue, ou null s'il n'existe pas. Lu dans Room : fonctionne hors ligne. */
    fun observeGame(appId: Int): Flow<GameCard?>

    /** Tout le catalogue, lu une fois : sert à l'équipe de l'ordinateur et aux leurres du duel. */
    suspend fun getCatalog(): List<GameCard>
}
