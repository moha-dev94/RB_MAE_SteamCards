package com.ludotheque.di

import android.content.Context
import androidx.room.Room
import com.ludotheque.data.local.LudothequeDatabase
import com.ludotheque.data.local.dao.DuelResultDao
import com.ludotheque.data.local.dao.GameDao
import com.ludotheque.data.local.dao.OwnedCardDao
import com.ludotheque.data.local.dao.PlayerDao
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
    fun provideDatabase(@ApplicationContext context: Context): LudothequeDatabase =
        Room.databaseBuilder(context, LudothequeDatabase::class.java, LudothequeDatabase.DATABASE_NAME)
            .addCallback(LudothequeDatabase.createPlayerOnFirstLaunch)
            // Développement uniquement : si le schéma change, la base est effacée au lieu de planter.
            // Avant une vraie mise en production, il faudrait écrire des Migration.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideGameDao(database: LudothequeDatabase): GameDao = database.gameDao()

    @Provides
    fun provideOwnedCardDao(database: LudothequeDatabase): OwnedCardDao = database.ownedCardDao()

    @Provides
    fun providePlayerDao(database: LudothequeDatabase): PlayerDao = database.playerDao()

    @Provides
    fun provideDuelResultDao(database: LudothequeDatabase): DuelResultDao = database.duelResultDao()
}
