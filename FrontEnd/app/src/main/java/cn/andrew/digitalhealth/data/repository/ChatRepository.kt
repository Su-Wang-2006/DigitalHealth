package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.core.network.NetworkConfig
import cn.andrew.digitalhealth.data.datasource.local.ChatLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.ChatRemoteDataSource
import cn.andrew.digitalhealth.data.local.entity.ChatSessionEntity
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.mapper.toLocalEntity
import cn.andrew.digitalhealth.domain.entity.ChatMessage
import cn.andrew.digitalhealth.domain.entity.ChatSession
import cn.andrew.digitalhealth.domain.repository.ChatRepository as ChatRepositoryContract
import cn.andrew.digitalhealth.domain.request.ChatPhotoCommand
import cn.andrew.digitalhealth.domain.request.ChatTextCommand
import cn.andrew.digitalhealth.domain.request.ChatVoiceFileCommand
import cn.andrew.digitalhealth.domain.request.FilePayload
import cn.andrew.digitalhealth.domain.result.ChatReplyResult
import cn.andrew.digitalhealth.domain.result.ChatVoiceResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject

class ChatRepository @Inject constructor(
    private val remoteDataSource: ChatRemoteDataSource,
    private val localDataSource: ChatLocalDataSource
) : ChatRepositoryContract {

    private val baseUrl = NetworkConfig.BASE_URL

    override fun observeSession(sessionId: String): Flow<List<ChatMessage>> {
        return localDataSource.observeMessages(sessionId).map { items -> items.map { it.toDomain() } }
    }

    override fun observeSessions(): Flow<List<ChatSession>> {
        return localDataSource.observeSessions().map { sessions -> sessions.map { it.toDomain() } }
    }

    override suspend fun getSessionMessages(sessionId: String): List<ChatMessage> {
        return localDataSource.getMessages(sessionId).map { it.toDomain() }
    }

    override suspend fun getSessions(): List<ChatSession> {
        return localDataSource.getSessions().map { it.toDomain() }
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

        localDataSource.upsertMessage(message.toLocalEntity(sessionId))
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
            localDataSource.upsertMessages(messages.map { it.toLocalEntity(sessionId) })
            messages.forEach { saveMessage(sessionId, it) }
        }
    }

    override suspend fun refreshSessionsFromRemote(): List<ChatSession> {
        val response = remoteDataSource.getSessions()
        val sessions = response.data?.sessions.orEmpty().map { item ->
            ChatSession(
                id = item.sessionId,
                title = item.title,
                lastMessage = item.lastMessage,
                createdAt = item.createdAt,
                updatedAt = item.updatedAt
            )
        }
        if (sessions.isNotEmpty()) {
            localDataSource.upsertSessions(
                sessions.map {
                    ChatSessionEntity(
                        id = it.id,
                        title = it.title,
                        lastMessage = it.lastMessage,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt
                    )
                }
            )
        }
        return sessions
    }

    override suspend fun refreshSessionMessagesFromRemote(sessionId: String): List<ChatMessage> {
        val response = remoteDataSource.getMessages(sessionId)
        val messages = response.data?.messages.orEmpty().map { item ->
            val resolvedImageUrl = item.imageUrl?.takeIf { it.isNotBlank() }?.let(::buildFullMediaUrl)
            ChatMessage(
                id = item.id,
                text = item.text,
                isUser = item.isUser,
                imageUrl = resolvedImageUrl,
                isImage = item.isImage || resolvedImageUrl != null,
                isVoice = item.isVoice,
                voiceDuration = item.voiceDuration,
                voiceFilePath = item.voiceFilePath?.let(::buildFullMediaUrl),
                createdAt = item.createdAt
            )
        }
        if (messages.isNotEmpty()) {
            replaceSessionMessages(sessionId, messages)
        }
        return messages
    }

    private fun buildFullMediaUrl(serverPath: String): String {
        return when {
            serverPath.startsWith("http://") || serverPath.startsWith("https://") -> serverPath
            File(serverPath).isAbsolute -> serverPath
            serverPath.startsWith("/") -> baseUrl + serverPath
            else -> "$baseUrl/$serverPath"
        }
    }

    override suspend fun sendTextMessage(command: ChatTextCommand): ChatReplyResult {
        val response = remoteDataSource.sendTextMessage(command.sessionId, command.message)
        return ChatReplyResult(
            code = response.code,
            message = response.message,
            sessionId = response.data?.sessionId,
            reply = response.data?.reply,
            reportType = response.data?.reportType,
            imageUrl = response.data?.imageUrl
        )
    }

    override suspend fun sendVoiceFile(command: ChatVoiceFileCommand): ChatVoiceResult {
        val response = remoteDataSource.sendVoiceFile(
            sessionId = command.sessionId.asPlainText(),
            duration = command.duration.toString().asPlainText(),
            file = command.file.toMultipart()
        )
        return ChatVoiceResult(
            code = response.code,
            message = response.message,
            sessionId = response.data?.sessionId,
            transcript = response.data?.transcript,
            reply = response.data?.reply,
            duration = response.data?.duration,
            audioUrl = response.data?.audioUrl
        )
    }

    override suspend fun sendPhoto(command: ChatPhotoCommand): ChatReplyResult {
        val response = remoteDataSource.sendPhoto(
            sessionId = command.sessionId.asPlainText(),
            reportType = command.reportType.asPlainText(),
            file = command.file.toMultipart()
        )
        return ChatReplyResult(
            code = response.code,
            message = response.message,
            sessionId = response.data?.sessionId,
            reply = response.data?.reply,
            reportType = response.data?.reportType,
            imageUrl = response.data?.imageUrl
        )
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

private fun String.asPlainText() = toRequestBody("text/plain".toMediaTypeOrNull())

private fun FilePayload.toMultipart(): MultipartBody.Part {
    val requestBody = bytes.toRequestBody(mimeType.toMediaTypeOrNull(), 0, bytes.size)
    return MultipartBody.Part.createFormData(partName, fileName, requestBody)
}
