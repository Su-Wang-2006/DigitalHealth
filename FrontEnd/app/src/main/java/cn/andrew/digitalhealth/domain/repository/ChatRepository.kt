package cn.andrew.digitalhealth.domain.repository

import cn.andrew.digitalhealth.domain.entity.ChatMessage
import cn.andrew.digitalhealth.domain.entity.ChatSession
import cn.andrew.digitalhealth.domain.request.ChatPhotoCommand
import cn.andrew.digitalhealth.domain.request.ChatTextCommand
import cn.andrew.digitalhealth.domain.request.ChatVoiceFileCommand
import cn.andrew.digitalhealth.domain.result.ChatReplyResult
import cn.andrew.digitalhealth.domain.result.ChatVoiceResult
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeSession(sessionId: String): Flow<List<ChatMessage>>
    fun observeSessions(): Flow<List<ChatSession>>
    suspend fun getSessionMessages(sessionId: String): List<ChatMessage>
    suspend fun getSessions(): List<ChatSession>
    suspend fun ensureSession(sessionId: String, title: String, createdAt: Long = System.currentTimeMillis())
    suspend fun saveMessage(sessionId: String, message: ChatMessage)
    suspend fun replaceSessionMessages(sessionId: String, messages: List<ChatMessage>)
    suspend fun refreshSessionsFromRemote(): List<ChatSession>
    suspend fun refreshSessionMessagesFromRemote(sessionId: String): List<ChatMessage>
    suspend fun sendTextMessage(command: ChatTextCommand): ChatReplyResult
    suspend fun sendVoiceFile(command: ChatVoiceFileCommand): ChatVoiceResult
    suspend fun sendPhoto(command: ChatPhotoCommand): ChatReplyResult
}
