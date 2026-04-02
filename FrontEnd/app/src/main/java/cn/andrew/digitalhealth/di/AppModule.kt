package cn.andrew.digitalhealth.di

import android.content.Context
import cn.andrew.digitalhealth.core.database.AppDatabase
import cn.andrew.digitalhealth.core.database.DatabaseProvider
import cn.andrew.digitalhealth.core.network.RetrofitClient
import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideApiService(): ApiService = RetrofitClient.apiService

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return DatabaseProvider.getInstance(context)
    }
}
