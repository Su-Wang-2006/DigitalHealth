package cn.andrew.digitalhealth.di

import cn.andrew.digitalhealth.data.repository.AuthRepositoryImpl
import cn.andrew.digitalhealth.data.repository.ChatRepository
import cn.andrew.digitalhealth.data.repository.MemberRepository
import cn.andrew.digitalhealth.data.repository.MetricRepository
import cn.andrew.digitalhealth.data.repository.OrganRepositoryImpl
import cn.andrew.digitalhealth.data.repository.UploadTaskRepositoryImpl
import cn.andrew.digitalhealth.data.repository.ArchiveRepository as ArchiveRepositoryImpl
import cn.andrew.digitalhealth.domain.repository.ArchiveRepository
import cn.andrew.digitalhealth.domain.repository.AuthRepository
import cn.andrew.digitalhealth.domain.repository.ChatRepository as ChatRepositoryContract
import cn.andrew.digitalhealth.domain.repository.MemberRepository as MemberRepositoryContract
import cn.andrew.digitalhealth.domain.repository.MetricRepository as MetricRepositoryContract
import cn.andrew.digitalhealth.domain.repository.OrganRepository
import cn.andrew.digitalhealth.domain.repository.UploadTaskRepository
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
    abstract fun bindAuthRepository(repository: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindMemberRepository(repository: MemberRepository): MemberRepositoryContract

    @Binds
    @Singleton
    abstract fun bindArchiveRepository(repository: ArchiveRepositoryImpl): ArchiveRepository

    @Binds
    @Singleton
    abstract fun bindMetricRepository(repository: MetricRepository): MetricRepositoryContract

    @Binds
    @Singleton
    abstract fun bindChatRepository(repository: ChatRepository): ChatRepositoryContract

    @Binds
    @Singleton
    abstract fun bindOrganRepository(repository: OrganRepositoryImpl): OrganRepository

    @Binds
    @Singleton
    abstract fun bindUploadTaskRepository(repository: UploadTaskRepositoryImpl): UploadTaskRepository
}
