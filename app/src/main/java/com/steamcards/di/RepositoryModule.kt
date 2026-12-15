package com.steamcards.di

import com.steamcards.data.local.RoomTransactionRunner
import com.steamcards.data.local.TransactionRunner
import com.steamcards.data.repository.AccountRepository
import com.steamcards.data.repository.AccountRepositoryImpl
import com.steamcards.data.repository.CatalogRepository
import com.steamcards.data.repository.CatalogRepositoryImpl
import com.steamcards.data.repository.CollectionRepository
import com.steamcards.data.repository.CollectionRepositoryImpl
import com.steamcards.data.repository.PlayerRepository
import com.steamcards.data.repository.PlayerRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlin.random.Random

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(impl: CollectionRepositoryImpl): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindPlayerRepository(impl: PlayerRepositoryImpl): PlayerRepository

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    abstract fun bindTransactionRunner(impl: RoomTransactionRunner): TransactionRunner

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun provideRandom(): Random = Random.Default
    }
}
