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

@Database(
    entities = [
        GameEntity::class,
        OwnedCardEntity::class,
        PlayerEntity::class,
        DuelResultEntity::class,
        AccountEntity::class,
    ],
    version = 4,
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
                db.execSQL(
                    "INSERT INTO player_new (id, coins, freePackPeriod, nbFreePacksTaken, lastCatalogSync) " +
                        "SELECT id, coins + 400, 0, 0, lastCatalogSync FROM player",
                )
                db.execSQL("DROP TABLE player")
                db.execSQL("ALTER TABLE player_new RENAME TO player")
            }
        }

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

        val MIGRATION_3_TO_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE player_new (" +
                        "username TEXT NOT NULL, " +
                        "coins INTEGER NOT NULL, " +
                        "freePackPeriod INTEGER NOT NULL, " +
                        "nbFreePacksTaken INTEGER NOT NULL, " +
                        "lastCatalogSync INTEGER NOT NULL, " +
                        "PRIMARY KEY(username))",
                )
                db.execSQL(
                    "INSERT INTO player_new (username, coins, freePackPeriod, nbFreePacksTaken, lastCatalogSync) " +
                        "SELECT account.username, player.coins, player.freePackPeriod, " +
                        "player.nbFreePacksTaken, player.lastCatalogSync " +
                        "FROM account, player",
                )
                db.execSQL("DROP TABLE player")
                db.execSQL("ALTER TABLE player_new RENAME TO player")

                db.execSQL(
                    "CREATE TABLE owned_cards_new (" +
                        "username TEXT NOT NULL, " +
                        "appId INTEGER NOT NULL, " +
                        "quantity INTEGER NOT NULL, " +
                        "obtainedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(username, appId))",
                )
                db.execSQL(
                    "INSERT INTO owned_cards_new (username, appId, quantity, obtainedAt) " +
                        "SELECT account.username, owned_cards.appId, owned_cards.quantity, owned_cards.obtainedAt " +
                        "FROM account, owned_cards",
                )
                db.execSQL("DROP TABLE owned_cards")
                db.execSQL("ALTER TABLE owned_cards_new RENAME TO owned_cards")

                db.execSQL(
                    "CREATE TABLE duel_results_new (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "username TEXT NOT NULL, " +
                        "playerScore INTEGER NOT NULL, " +
                        "computerScore INTEGER NOT NULL, " +
                        "outcome TEXT NOT NULL, " +
                        "coinsEarned INTEGER NOT NULL, " +
                        "playedAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO duel_results_new " +
                        "(username, playerScore, computerScore, outcome, coinsEarned, playedAt) " +
                        "SELECT account.username, duel_results.playerScore, duel_results.computerScore, " +
                        "duel_results.outcome, duel_results.coinsEarned, duel_results.playedAt " +
                        "FROM account, duel_results",
                )
                db.execSQL("DROP TABLE duel_results")
                db.execSQL("ALTER TABLE duel_results_new RENAME TO duel_results")
            }
        }
    }
}
