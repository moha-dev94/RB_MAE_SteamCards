package com.steamcards.data.repository

import com.steamcards.domain.model.GameCard
import kotlinx.coroutines.flow.Flow

/**
 * Le catalogue des 1 000 jeux : le télécharge depuis SteamSpy et le garde dans Room.
 * Interface séparée de l'implémentation pour pouvoir écrire un faux repository dans les tests.
 */
interface CatalogRepository {

    /**
     * Retélécharge le catalogue s'il est vide ou vieux de plus de 24 h.
     * Échec seulement si le catalogue est vide ET que le réseau ne répond pas :
     * s'il existe déjà un catalogue, le jeu continue avec l'ancien.
     */
    suspend fun syncCatalogIfNeeded(): Result<Unit>

    /** Un jeu du catalogue, ou null s'il n'existe pas. Lu dans Room : fonctionne hors ligne. */
    fun observeGame(appId: Int): Flow<GameCard?>

    /** Tout le catalogue, lu une fois : sert à l'équipe de l'ordinateur et aux leurres du duel. */
    suspend fun getCatalog(): List<GameCard>
}
