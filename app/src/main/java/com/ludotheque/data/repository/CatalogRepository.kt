package com.ludotheque.data.repository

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
}
