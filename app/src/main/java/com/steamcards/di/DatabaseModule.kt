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

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SteamCardsDatabase =
        Room.databaseBuilder(context, SteamCardsDatabase::class.java, SteamCardsDatabase.DATABASE_NAME)
            .addMigrations(
                SteamCardsDatabase.MIGRATION_1_TO_2,
                SteamCardsDatabase.MIGRATION_2_TO_3,
                SteamCardsDatabase.MIGRATION_3_TO_4,
            )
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
