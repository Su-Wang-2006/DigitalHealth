package cn.andrew.digitalhealth.di

import cn.andrew.digitalhealth.core.database.AppDatabase
import cn.andrew.digitalhealth.data.local.dao.ArchiveDao
import cn.andrew.digitalhealth.data.local.dao.ChatMessageDao
import cn.andrew.digitalhealth.data.local.dao.ChatSessionDao
import cn.andrew.digitalhealth.data.local.dao.MemberDao
import cn.andrew.digitalhealth.data.local.dao.MetricRecordDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object DaoModule {

    @Provides
    fun provideMemberDao(database: AppDatabase): MemberDao = database.memberDao()

    @Provides
    fun provideArchiveDao(database: AppDatabase): ArchiveDao = database.archiveDao()

    @Provides
    fun provideMetricRecordDao(database: AppDatabase): MetricRecordDao = database.metricRecordDao()

    @Provides
    fun provideChatMessageDao(database: AppDatabase): ChatMessageDao = database.chatMessageDao()

    @Provides
    fun provideChatSessionDao(database: AppDatabase): ChatSessionDao = database.chatSessionDao()
}
