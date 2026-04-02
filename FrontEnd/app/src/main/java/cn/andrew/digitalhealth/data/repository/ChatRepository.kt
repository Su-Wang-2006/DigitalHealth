package cn.andrew.digitalhealth.data.repository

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
import cn.andrew.digitalhealth.data.network.ApiService
import cn.andrew.digitalhealth.viewmodel.ChatMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ChatRepository(
    private val apiService: ApiService,
    private val chatMessageDao: ChatMessageDao,
    private val chatSessionDao: ChatSessionDao
) {

    fun observeSession(sessionId: String): Flow<List<ChatMessage>> {
        return chatMessageDao.observeBySession(sessionId).map { items -> items.map { it.toModel() } }
    }

    fun observeSessions(): Flow<List<ChatSessionSummary>> {
        return chatSessionDao.observeAll().map { sessions -> sessions.map { it.toModel() } }
    }

    suspend fun getSessionMessages(sessionId: String): List<ChatMessage> {
        return chatMessageDao.getBySession(sessionId).map { it.toModel() }
    }

    suspend fun getSessions(): List<ChatSessionSummary> {
        return chatSessionDao.getAll().map { it.toModel() }
    }

    suspend fun ensureSession(sessionId: String, title: String, createdAt: Long = System.currentTimeMillis()) {
        val existing = chatSessionDao.getById(sessionId)
        if (existing == null) {
            chatSessionDao.upsert(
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

    suspend fun saveMessage(sessionId: String, message: ChatMessage) {
        val now = System.currentTimeMillis()
        val existingSession = chatSessionDao.getById(sessionId)
        val nextTitle = buildSessionTitle(existingSession?.title, message)
        val createdAt = existingSession?.createdAt ?: now

        chatMessageDao.upsert(message.toEntity(sessionId))
        chatSessionDao.upsert(
            ChatSessionEntity(
                id = sessionId,
                title = nextTitle,
                lastMessage = buildSessionPreview(message),
                createdAt = createdAt,
                updatedAt = now
            )
        )
    }

    suspend fun replaceSessionMessages(sessionId: String, messages: List<ChatMessage>) {
        chatMessageDao.clearBySession(sessionId)
        if (messages.isNotEmpty()) {
            chatMessageDao.upsertAll(messages.map { it.toEntity(sessionId) })
            messages.forEach { saveMessage(sessionId, it) }
        }
    }

    suspend fun sendTextMessage(request: ChatTextRequest): ChatBaseResponse<ChatReplyData> {
        return apiService.sendChatText(request)
    }

    suspend fun sendVoiceFile(
        sessionId: RequestBody,
        file: MultipartBody.Part
    ): ChatVoiceResponse {
        return apiService.sendChatVoiceFile(sessionId, file)
    }

    suspend fun sendPhoto(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData> {
        return apiService.sendChatPhoto(sessionId, reportType, file)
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
            message.isImage -> "[图片] ${message.text}".trim()
            message.isVoice -> "[语音] ${message.text}".trim()
            else -> message.text
        }.take(PREVIEW_MAX_LENGTH)
    }

    companion object {
        private const val DEFAULT_SESSION_TITLE = "新的健康问答"
        private const val TITLE_MAX_LENGTH = 18
        private const val PREVIEW_MAX_LENGTH = 40
    }
}
