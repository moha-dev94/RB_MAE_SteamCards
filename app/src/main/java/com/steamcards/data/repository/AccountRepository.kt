package com.steamcards.data.repository

/** Les comptes du joueur, enregistrés sur le téléphone. */
interface AccountRepository {

    /**
     * Connexion :
     * - nom nouveau : le compte est créé, et on est connecté ;
     * - nom déjà présent : connecté seulement si le mot de passe est le bon.
     * Renvoie true si le joueur est connecté.
     */
    suspend fun connect(username: String, password: String): Boolean
}
