package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.ChatLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ChatRemoteDataSource
import cn.andrew.digitalhealth.data.local.dao.ChatMessageDao
import cn.andrew.digitalhealth.data.local.dao.ChatSessionDao
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import cn.andrew.digitalhealth.data.local.mapper.toEntity
import cn.andrew.digitalhealth.data.local.mapper.toModel
import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatSessionSummary
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import cn.andrew.digitalhealth.domain.repository.ChatRepository as ChatRepositoryContract
import cn.andrew.digitalhealth.presentation.viewmodel.ChatMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ChatRepository(
    private val remoteDataSource: ChatRemoteDataSource,
    private val localDataSource: ChatLocalDataSource
) : ChatRepositoryContract {

    override fun observeSession(sessionId: String): Flow<List<ChatMessage>> {
        return localDataSource.observeMessages(sessionId).map { items -> items.map { it.toModel() } }
    }

    override fun observeSessions(): Flow<List<ChatSessionSummary>> {
        return localDataSource.observeSessions().map { sessions -> sessions.map { it.toModel() } }
    }

    override suspend fun getSessionMessages(sessionId: String): List<ChatMessage> {
        return localDataSource.getMessages(sessionId).map { it.toModel() }
    }

    override suspend fun getSessions(): List<ChatSessionSummary> {
        return localDataSource.getSessions().map { it.toModel() }
    }

    override suspend fun ensureSession(sessionId: String, title: String, createdAt: Long) {
        val existing = localDataSource.getSession(sessionId)
        if (existing == null) {
            localDataSource.upsertSession(
                ChatSessionEntity(
                    id = sessionId,
                    title = title,
                    lastMessage = title,
                    createdAt = createdAt,
                    updatedAt = createdAt
                )
            )
        }
    }

    override suspend fun saveMessage(sessionId: String, message: ChatMessage) {
        val now = System.currentTimeMillis()
        val existingSession = localDataSource.getSession(sessionId)
        val nextTitle = buildSessionTitle(existingSession?.title, message)
        val createdAt = existingSession?.createdAt ?: now

        localDataSource.upsertMessage(message.toEntity(sessionId))
        localDataSource.upsertSession(
            ChatSessionEntity(
                id = sessionId,
                title = nextTitle,
                lastMessage = buildSessionPreview(message),
                createdAt = createdAt,
                updatedAt = now
            )
        )
    }

    override suspend fun replaceSessionMessages(sessionId: String, messages: List<ChatMessage>) {
        localDataSource.clearMessages(sessionId)
        if (messages.isNotEmpty()) {
            localDataSource.upsertMessages(messages.map { it.toEntity(sessionId) })
            messages.forEach { saveMessage(sessionId, it) }
        }
    }

    override suspend fun sendTextMessage(request: ChatTextRequest): ChatBaseResponse<ChatReplyData> {
        return remoteDataSource.sendTextMessage(request)
    }

    override suspend fun sendVoiceFile(
        sessionId: RequestBody,
        file: MultipartBody.Part
    ): ChatVoiceResponse {
        return remoteDataSource.sendVoiceFile(sessionId, file)
    }

    override suspend fun sendPhoto(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData> {
        return remoteDataSource.sendPhoto(sessionId, reportType, file)
    }

    private fun buildSessionTitle(existingTitle: String?, message: ChatMessage): String {
        val normalizedExisting = existingTitle?.trim().orEmpty()
        if (normalizedExisting.isNotEmpty() && normalizedExisting != DEFAULT_SESSION_TITLE) {
            return normalizedExisting
        }
        if (message.isUser && message.text.isNotBlank()) {
            return message.text.take(TITLE_MAX_LENGTH)
        }
        return normalizedExisting.ifBlank { DEFAULT_SESSION_TITLE }
    }

    private fun buildSessionPreview(message: ChatMessage): String {
        return when {
            message.isImage -> "[鍥剧墖] ${message.text}".trim()
            message.isVoice -> "[璇煶] ${message.text}".trim()
            else -> message.text
        }.take(PREVIEW_MAX_LENGTH)
    }

    companion object {
        private const val DEFAULT_SESSION_TITLE = "鏂扮殑鍋ュ悍闂瓟"
        private const val TITLE_MAX_LENGTH = 18
        private const val PREVIEW_MAX_LENGTH = 40
    }
}


