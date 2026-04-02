package cn.andrew.digitalhealth.domain.usecase.chat

import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.domain.repository.ChatRepository
import cn.andrew.digitalhealth.presentation.viewmodel.ChatMessage
import okhttp3.MultipartBody
import okhttp3.RequestBody

class ObserveChatSessionsUseCase(private val repository: ChatRepository) {
    operator fun invoke() = repository.observeSessions()
}

class GetChatSessionMessagesUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String) = repository.getSessionMessages(sessionId)
}

class EnsureChatSessionUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, title: String, createdAt: Long = System.currentTimeMillis()) {
        repository.ensureSession(sessionId, title, createdAt)
    }
}

class SaveChatMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: String, message: ChatMessage) = repository.saveMessage(sessionId, message)
}

class SendChatTextUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(request: ChatTextRequest) = repository.sendTextMessage(request)
}

class SendChatVoiceFileUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: RequestBody, file: MultipartBody.Part) =
        repository.sendVoiceFile(sessionId, file)
}

class SendChatPhotoUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ) = repository.sendPhoto(sessionId, reportType, file)
}


