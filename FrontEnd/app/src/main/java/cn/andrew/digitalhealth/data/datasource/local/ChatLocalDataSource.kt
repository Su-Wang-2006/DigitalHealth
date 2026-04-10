package cn.andrew.digitalhealth.data.datasource.local

import cn.andrew.digitalhealth.data.local.dao.ChatMessageDao
import cn.andrew.digitalhealth.data.local.dao.ChatSessionDao
import cn.andrew.digitalhealth.data.local.entity.ChatMessageEntity
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ChatLocalDataSource @Inject constructor(
    private val chatMessageDao: ChatMessageDao,
    private val chatSessionDao: ChatSessionDao
) {
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> = chatMessageDao.observeBySession(sessionId)
    fun observeSessions(): Flow<List<ChatSessionEntity>> = chatSessionDao.observeAll()
    suspend fun getMessages(sessionId: String): List<ChatMessageEntity> = chatMessageDao.getBySession(sessionId)
    suspend fun getSessions(): List<ChatSessionEntity> = chatSessionDao.getAll()
    suspend fun getSession(sessionId: String): ChatSessionEntity? = chatSessionDao.getById(sessionId)
    suspend fun upsertMessage(item: ChatMessageEntity) = chatMessageDao.upsert(item)
    suspend fun upsertMessages(items: List<ChatMessageEntity>) = chatMessageDao.upsertAll(items)
    suspend fun clearMessages(sessionId: String) = chatMessageDao.clearBySession(sessionId)
    suspend fun upsertSession(item: ChatSessionEntity) = chatSessionDao.upsert(item)
    suspend fun upsertSessions(items: List<ChatSessionEntity>) = chatSessionDao.upsertAll(items)
}
