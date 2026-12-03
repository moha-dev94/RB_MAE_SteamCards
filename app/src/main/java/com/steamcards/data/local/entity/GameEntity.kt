package com.steamcards.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un jeu du catalogue SteamSpy, stocké dans la table `games`.
 *
 * Cette table sert de cache : une fois le catalogue téléchargé, le jeu fonctionne hors ligne.
 * shortDescription et headerImageUrl restent null tant que personne n'a obtenu la carte,
 * car on n'appelle le Store Steam que pour les cartes tirées dans un paquet.
 */
@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val appId: Int,
    val name: String,
    val developer: String,
    /** Fourchette estimée par SteamSpy, gardée en texte brut, ex. "50,000,000 .. 100,000,000". */
    val owners: String,
    /** Place dans le classement SteamSpy : 1 = le jeu le plus possédé. */
    val popularityRank: Int,
    /** "COMMON", "RARE", "EPIC" ou "LEGENDARY" (nom de l'enum Rarity du domaine). */
    val rarity: String,
    /** Puissance de la carte, de 10 à 100, calculée à partir des avis Steam. */
    val power: Int,
    val shortDescription: String?,
    val headerImageUrl: String?,
)
