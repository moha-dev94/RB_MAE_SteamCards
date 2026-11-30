package com.ludotheque.di

import com.ludotheque.data.repository.CatalogRepository
import com.ludotheque.data.repository.CatalogRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/**
 * Relie chaque interface de repository à son implémentation.
 * Les ViewModels demandent l'interface : en test, on leur passe un faux (« fake ») à la place.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    companion object {
        /** L'heure courante passe par un Clock : les tests peuvent ainsi fixer la date. */
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()
    }
}
