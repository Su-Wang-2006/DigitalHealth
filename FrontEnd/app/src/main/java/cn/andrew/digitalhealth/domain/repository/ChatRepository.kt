package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatSessionSummary
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import cn.andrew.digitalhealth.presentation.viewmodel.ChatMessage
import kotlinx.coroutines.flow.Flow
import okhttp3.MultipartBody
import okhttp3.RequestBody

interface ChatRepository {
    fun observeSession(sessionId: String): Flow<List<ChatMessage>>
    fun observeSessions(): Flow<List<ChatSessionSummary>>
    suspend fun getSessionMessages(sessionId: String): List<ChatMessage>
    suspend fun getSessions(): List<ChatSessionSummary>
    suspend fun ensureSession(sessionId: String, title: String, createdAt: Long = System.currentTimeMillis())
    suspend fun saveMessage(sessionId: String, message: ChatMessage)
    suspend fun replaceSessionMessages(sessionId: String, messages: List<ChatMessage>)
    suspend fun sendTextMessage(request: ChatTextRequest): ChatBaseResponse<ChatReplyData>
    suspend fun sendVoiceFile(sessionId: RequestBody, file: MultipartBody.Part): ChatVoiceResponse
    suspend fun sendPhoto(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData>
}


