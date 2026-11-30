package com.ludotheque.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ludotheque.data.local.dao.DuelResultDao
import com.ludotheque.data.local.dao.GameDao
import com.ludotheque.data.local.dao.OwnedCardDao
import com.ludotheque.data.local.dao.PlayerDao
import com.ludotheque.data.local.entity.DuelResultEntity
import com.ludotheque.data.local.entity.GameEntity
import com.ludotheque.data.local.entity.OwnedCardEntity
import com.ludotheque.data.local.entity.PlayerEntity
import com.ludotheque.domain.rules.CardRules

/**
 * La base Room de l'application (fichier ludotheque.db) : 4 tables, une par Entity.
 * Room génère l'implémentation de cette classe abstraite et de chaque DAO à la compilation (KSP).
 * exportSchema = false : pas d'historique de schéma à garder tant qu'on reste en version 1.
 */
@Database(
    entities = [
        GameEntity::class,
        OwnedCardEntity::class,
        PlayerEntity::class,
        DuelResultEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LudothequeDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun ownedCardDao(): OwnedCardDao
    abstract fun playerDao(): PlayerDao
    abstract fun duelResultDao(): DuelResultDao

    companion object {
        const val DATABASE_NAME = "ludotheque.db"

        /**
         * Exécuté une seule fois, quand le fichier de base est créé (premier lancement) :
         * crée l'unique joueur avec ses pièces de départ. Ensuite, la ligne `player` existe toujours.
         */
        val createPlayerOnFirstLaunch = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO player (id, coins, lastFreePackDay, lastCatalogSync) " +
                        "VALUES (${PlayerEntity.SINGLE_PLAYER_ID}, ${CardRules.STARTING_COINS}, NULL, 0)",
                )
            }
        }
    }
}
