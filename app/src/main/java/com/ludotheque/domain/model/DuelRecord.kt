package com.ludotheque.domain.model

/**
 * Bilan des duels affiché sur l'accueil.
 * Room remplit directement cette classe : ses champs portent le nom des colonnes de la requête.
 */
data class DuelRecord(
    val wins: Int,
    val losses: Int,
)
