package com.steamcards.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.dao.DuelResultDao
import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.OwnedCardDao
import com.steamcards.data.local.dao.PlayerDao
import com.steamcards.data.local.entity.AccountEntity
import com.steamcards.data.local.entity.DuelResultEntity
import com.steamcards.data.local.entity.GameEntity
import com.steamcards.data.local.entity.OwnedCardEntity
import com.steamcards.data.local.entity.PlayerEntity
import com.steamcards.domain.rules.CardRules

/**
 * La base Room de l'application (fichier steamcards.db) : 4 tables, une par Entity.
 * Room génère l'implémentation de cette classe abstraite et de chaque DAO à la compilation (KSP).
 * Version 2 : la table `player` compte les paquets gratuits par période de 10 minutes (voir MIGRATION_1_TO_2).
 * Version 3 : ajout de la table `account` pour la page de connexion (voir MIGRATION_2_TO_3).
 * exportSchema = false : pas d'historique de schéma exporté dans un fichier.
 */
@Database(
    entities = [
        GameEntity::class,
        OwnedCardEntity::class,
        PlayerEntity::class,
        DuelResultEntity::class,
        AccountEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class SteamCardsDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun ownedCardDao(): OwnedCardDao
    abstract fun playerDao(): PlayerDao
    abstract fun duelResultDao(): DuelResultDao
    abstract fun accountDao(): AccountDao

    companion object {
        const val DATABASE_NAME = "steamcards.db"

        /**
         * Exécuté une seule fois, quand le fichier de base est créé (premier lancement) :
         * crée l'unique joueur avec ses pièces de départ. Ensuite, la ligne `player` existe toujours.
         */
        val createPlayerOnFirstLaunch = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO player (id, coins, freePackPeriod, nbFreePacksTaken, lastCatalogSync) " +
                        "VALUES (${PlayerEntity.SINGLE_PLAYER_ID}, ${CardRules.STARTING_COINS}, 0, 0, 0)",
                )
            }
        }

        /**
         * Passage de la version 1 à la version 2, sans perdre l'album ni le catalogue :
         * seule la table `player` change (lastFreePackDay est remplacée par freePackPeriod et nbFreePacksTaken).
         * SQLite ne sait pas supprimer une colonne sur les anciens Android : on crée une nouvelle table,
         * on y recopie le joueur, puis on remplace l'ancienne.
         */
        val MIGRATION_1_TO_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE player_new (" +
                        "id INTEGER NOT NULL, " +
                        "coins INTEGER NOT NULL, " +
                        "freePackPeriod INTEGER NOT NULL, " +
                        "nbFreePacksTaken INTEGER NOT NULL, " +
                        "lastCatalogSync INTEGER NOT NULL, " +
                        "PRIMARY KEY(id))",
                )
                // +400 pièces : la différence entre les nouvelles pièces de départ (500) et les anciennes (100).
                db.execSQL(
                    "INSERT INTO player_new (id, coins, freePackPeriod, nbFreePacksTaken, lastCatalogSync) " +
                        "SELECT id, coins + 400, 0, 0, lastCatalogSync FROM player",
                )
                db.execSQL("DROP TABLE player")
                db.execSQL("ALTER TABLE player_new RENAME TO player")
            }
        }

        /** Passage de la version 2 à la version 3 : on ajoute seulement la table `account`, vide. */
        val MIGRATION_2_TO_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE account (" +
                        "username TEXT NOT NULL, " +
                        "passwordHash TEXT NOT NULL, " +
                        "PRIMARY KEY(username))",
                )
            }
        }
    }
}
