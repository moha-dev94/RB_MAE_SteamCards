package com.steamcards.di

import android.content.Context
import androidx.room.Room
import com.steamcards.data.local.SteamCardsDatabase
import com.steamcards.data.local.dao.AccountDao
import com.steamcards.data.local.dao.DuelResultDao
import com.steamcards.data.local.dao.GameDao
import com.steamcards.data.local.dao.OwnedCardDao
import com.steamcards.data.local.dao.PlayerDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Explique à Hilt comment fabriquer la base et les DAO.
 * Les repositories n'ont qu'à demander un GameDao dans leur constructeur : Hilt le fournit.
 */
@Module
@InstallIn(SingletonComponent::class) // une seule instance pour toute la vie de l'application
object DatabaseModule {

    @Provides
    @Singleton // ouvrir la base coûte cher : on ne le fait qu'une fois
    fun provideDatabase(@ApplicationContext context: Context): SteamCardsDatabase =
        Room.databaseBuilder(context, SteamCardsDatabase::class.java, SteamCardsDatabase.DATABASE_NAME)
            .addCallback(SteamCardsDatabase.createPlayerOnFirstLaunch)
            // Migration : la mise à jour garde l'album et les pièces du joueur.
            .addMigrations(SteamCardsDatabase.MIGRATION_1_TO_2, SteamCardsDatabase.MIGRATION_2_TO_3)
            // Filet de sécurité : si une migration manque un jour, la base est effacée au lieu de planter.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideGameDao(database: SteamCardsDatabase): GameDao = database.gameDao()

    @Provides
    fun provideOwnedCardDao(database: SteamCardsDatabase): OwnedCardDao = database.ownedCardDao()

    @Provides
    fun providePlayerDao(database: SteamCardsDatabase): PlayerDao = database.playerDao()

    @Provides
    fun provideDuelResultDao(database: SteamCardsDatabase): DuelResultDao = database.duelResultDao()

    @Provides
    fun provideAccountDao(database: SteamCardsDatabase): AccountDao = database.accountDao()
}
