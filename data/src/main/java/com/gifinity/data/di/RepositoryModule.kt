package com.gifinity.data.di

import com.gifinity.data.network.NetworkMonitorImpl
import com.gifinity.data.repository.GifRepositoryImpl
import com.gifinity.data.repository.ThemeRepositoryImpl
import com.gifinity.domain.repository.GifRepository
import com.gifinity.domain.repository.NetworkMonitor
import com.gifinity.domain.repository.ThemeRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindGifRepository(impl: GifRepositoryImpl): GifRepository

    @Binds
    @Singleton
    abstract fun bindThemeRepository(impl: ThemeRepositoryImpl): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindNetworkMonitor(impl: NetworkMonitorImpl): NetworkMonitor
}
