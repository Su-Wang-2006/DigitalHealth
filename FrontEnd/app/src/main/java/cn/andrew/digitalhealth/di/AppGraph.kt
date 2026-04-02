package cn.andrew.digitalhealth.di

import android.content.Context
import cn.andrew.digitalhealth.core.database.DatabaseProvider
import cn.andrew.digitalhealth.core.network.RetrofitClient
import cn.andrew.digitalhealth.data.datasource.local.ArchiveLocalDataSource
import cn.andrew.digitalhealth.data.datasource.local.ChatLocalDataSource
import cn.andrew.digitalhealth.data.datasource.local.MemberLocalDataSource
import cn.andrew.digitalhealth.data.datasource.local.MetricLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ArchiveRemoteDataSource
import cn.andrew.digitalhealth.data.datasource.remote.AuthRemoteDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ChatRemoteDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MemberRemoteDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MetricRemoteDataSource
import cn.andrew.digitalhealth.data.repository.AuthRepositoryImpl
import cn.andrew.digitalhealth.data.repository.ArchiveRepository
import cn.andrew.digitalhealth.data.repository.ChatRepository
import cn.andrew.digitalhealth.data.repository.MemberRepository
import cn.andrew.digitalhealth.data.repository.MetricRepository
import cn.andrew.digitalhealth.domain.usecase.archive.FetchArchivesUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.FetchReportDetailUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.ObserveMemberArchivesUseCase
import cn.andrew.digitalhealth.domain.usecase.archive.UploadArchiveUseCase
import cn.andrew.digitalhealth.domain.usecase.auth.LoginUseCase
import cn.andrew.digitalhealth.domain.usecase.auth.RegisterUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.EnsureChatSessionUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.GetChatSessionMessagesUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.ObserveChatSessionsUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SaveChatMessageUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatPhotoUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatTextUseCase
import cn.andrew.digitalhealth.domain.usecase.chat.SendChatVoiceFileUseCase
import cn.andrew.digitalhealth.domain.usecase.member.CreateMemberUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchMemberListUseCase
import cn.andrew.digitalhealth.domain.usecase.member.FetchPrimaryMemberUseCase
import cn.andrew.digitalhealth.domain.usecase.member.ObserveMembersUseCase
import cn.andrew.digitalhealth.domain.usecase.metric.FetchMemberMetricsUseCase
import cn.andrew.digitalhealth.domain.usecase.metric.ObserveMemberMetricsUseCase

object AppGraph {

    @Volatile
    private var initialized = false

    lateinit var memberRepository: MemberRepository
        private set

    lateinit var archiveRepository: ArchiveRepository
        private set

    lateinit var metricRepository: MetricRepository
        private set

    lateinit var chatRepository: ChatRepository
        private set

    lateinit var loginUseCase: LoginUseCase
        private set
    lateinit var registerUseCase: RegisterUseCase
        private set
    lateinit var observeMembersUseCase: ObserveMembersUseCase
        private set
    lateinit var fetchPrimaryMemberUseCase: FetchPrimaryMemberUseCase
        private set
    lateinit var fetchMemberListUseCase: FetchMemberListUseCase
        private set
    lateinit var createMemberUseCase: CreateMemberUseCase
        private set
    lateinit var observeMemberArchivesUseCase: ObserveMemberArchivesUseCase
        private set
    lateinit var uploadArchiveUseCase: UploadArchiveUseCase
        private set
    lateinit var fetchArchivesUseCase: FetchArchivesUseCase
        private set
    lateinit var fetchReportDetailUseCase: FetchReportDetailUseCase
        private set
    lateinit var observeMemberMetricsUseCase: ObserveMemberMetricsUseCase
        private set
    lateinit var fetchMemberMetricsUseCase: FetchMemberMetricsUseCase
        private set
    lateinit var observeChatSessionsUseCase: ObserveChatSessionsUseCase
        private set
    lateinit var getChatSessionMessagesUseCase: GetChatSessionMessagesUseCase
        private set
    lateinit var ensureChatSessionUseCase: EnsureChatSessionUseCase
        private set
    lateinit var saveChatMessageUseCase: SaveChatMessageUseCase
        private set
    lateinit var sendChatTextUseCase: SendChatTextUseCase
        private set
    lateinit var sendChatVoiceFileUseCase: SendChatVoiceFileUseCase
        private set
    lateinit var sendChatPhotoUseCase: SendChatPhotoUseCase
        private set

    fun initialize(context: Context) {
        if (initialized) return

        synchronized(this) {
            if (initialized) return

            val database = DatabaseProvider.getInstance(context)
            val apiService = RetrofitClient.apiService
            val authRemoteDataSource = AuthRemoteDataSource(apiService)
            val memberRemoteDataSource = MemberRemoteDataSource(apiService)
            val archiveRemoteDataSource = ArchiveRemoteDataSource(apiService)
            val metricRemoteDataSource = MetricRemoteDataSource(apiService)
            val chatRemoteDataSource = ChatRemoteDataSource(apiService)

            val memberLocalDataSource = MemberLocalDataSource(database.memberDao())
            val archiveLocalDataSource = ArchiveLocalDataSource(database.archiveDao())
            val metricLocalDataSource = MetricLocalDataSource(database.metricRecordDao())
            val chatLocalDataSource = ChatLocalDataSource(
                chatMessageDao = database.chatMessageDao(),
                chatSessionDao = database.chatSessionDao()
            )

            val authRepository = AuthRepositoryImpl(authRemoteDataSource)

            memberRepository = MemberRepository(
                remoteDataSource = memberRemoteDataSource,
                localDataSource = memberLocalDataSource
            )
            archiveRepository = ArchiveRepository(
                remoteDataSource = archiveRemoteDataSource,
                localDataSource = archiveLocalDataSource
            )
            metricRepository = MetricRepository(
                remoteDataSource = metricRemoteDataSource,
                localDataSource = metricLocalDataSource
            )
            chatRepository = ChatRepository(
                remoteDataSource = chatRemoteDataSource,
                localDataSource = chatLocalDataSource
            )

            loginUseCase = LoginUseCase(authRepository)
            registerUseCase = RegisterUseCase(authRepository)
            observeMembersUseCase = ObserveMembersUseCase(memberRepository)
            fetchPrimaryMemberUseCase = FetchPrimaryMemberUseCase(memberRepository)
            fetchMemberListUseCase = FetchMemberListUseCase(memberRepository)
            createMemberUseCase = CreateMemberUseCase(memberRepository)
            observeMemberArchivesUseCase = ObserveMemberArchivesUseCase(archiveRepository)
            uploadArchiveUseCase = UploadArchiveUseCase(archiveRepository)
            fetchArchivesUseCase = FetchArchivesUseCase(archiveRepository)
            fetchReportDetailUseCase = FetchReportDetailUseCase(archiveRepository)
            observeMemberMetricsUseCase = ObserveMemberMetricsUseCase(metricRepository)
            fetchMemberMetricsUseCase = FetchMemberMetricsUseCase(metricRepository)
            observeChatSessionsUseCase = ObserveChatSessionsUseCase(chatRepository)
            getChatSessionMessagesUseCase = GetChatSessionMessagesUseCase(chatRepository)
            ensureChatSessionUseCase = EnsureChatSessionUseCase(chatRepository)
            saveChatMessageUseCase = SaveChatMessageUseCase(chatRepository)
            sendChatTextUseCase = SendChatTextUseCase(chatRepository)
            sendChatVoiceFileUseCase = SendChatVoiceFileUseCase(chatRepository)
            sendChatPhotoUseCase = SendChatPhotoUseCase(chatRepository)

            initialized = true
        }
    }
}



