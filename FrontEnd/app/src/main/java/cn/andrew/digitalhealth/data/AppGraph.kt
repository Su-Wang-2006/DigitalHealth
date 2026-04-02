package cn.andrew.digitalhealth.data

import android.content.Context
import cn.andrew.digitalhealth.data.local.db.DatabaseProvider
import cn.andrew.digitalhealth.data.network.RetrofitClient
import cn.andrew.digitalhealth.data.repository.ArchiveRepository
import cn.andrew.digitalhealth.data.repository.ChatRepository
import cn.andrew.digitalhealth.data.repository.MemberRepository
import cn.andrew.digitalhealth.data.repository.MetricRepository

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

    fun initialize(context: Context) {
        if (initialized) return

        synchronized(this) {
            if (initialized) return

            val database = DatabaseProvider.getInstance(context)
            val apiService = RetrofitClient.apiService

            memberRepository = MemberRepository(
                apiService = apiService,
                memberDao = database.memberDao()
            )
            archiveRepository = ArchiveRepository(
                apiService = apiService,
                archiveDao = database.archiveDao()
            )
            metricRepository = MetricRepository(
                apiService = apiService,
                metricRecordDao = database.metricRecordDao()
            )
            chatRepository = ChatRepository(
                apiService = apiService,
                chatMessageDao = database.chatMessageDao(),
                chatSessionDao = database.chatSessionDao()
            )

            initialized = true
        }
    }
}
