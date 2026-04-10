package cn.andrew.digitalhealth.domain.usecase.chat

import cn.andrew.digitalhealth.domain.entity.ChatMessage
import cn.andrew.digitalhealth.domain.repository.ChatRepository
import cn.andrew.digitalhealth.domain.request.ChatPhotoCommand
import cn.andrew.digitalhealth.domain.request.ChatTextCommand
import cn.andrew.digitalhealth.domain.request.ChatVoiceFileCommand
import javax.inject.Inject

class ObserveChatSessionsUseCase @Inject constructor(private val repository: ChatRepository) {
    operator fun invoke() = repository.observeSessions()
}

class GetChatSessionMessagesUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String) = repository.getSessionMessages(sessionId)
}

class EnsureChatSessionUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, title: String, createdAt: Long = System.currentTimeMillis()) {
        repository.ensureSession(sessionId, title, createdAt)
    }
}

class SaveChatMessageUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, message: ChatMessage) = repository.saveMessage(sessionId, message)
}

class RefreshChatSessionsUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke() = repository.refreshSessionsFromRemote()
}

class RefreshChatSessionMessagesUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String) = repository.refreshSessionMessagesFromRemote(sessionId)
}

class SendChatTextUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(command: ChatTextCommand) = repository.sendTextMessage(command)
}

class SendChatVoiceFileUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(command: ChatVoiceFileCommand) = repository.sendVoiceFile(command)
}

class SendChatPhotoUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(command: ChatPhotoCommand) = repository.sendPhoto(command)
}
