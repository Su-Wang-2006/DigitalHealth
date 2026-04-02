package cn.andrew.digitalhealth.domain.usecase.chat

import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.domain.repository.ChatRepository
import cn.andrew.digitalhealth.domain.entity.ChatMessage
import okhttp3.MultipartBody
import okhttp3.RequestBody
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

class SendChatTextUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(request: ChatTextRequest) = repository.sendTextMessage(request)
}

class SendChatVoiceFileUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(sessionId: RequestBody, file: MultipartBody.Part) =
        repository.sendVoiceFile(sessionId, file)
}

class SendChatPhotoUseCase @Inject constructor(private val repository: ChatRepository) {
    suspend operator fun invoke(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ) = repository.sendPhoto(sessionId, reportType, file)
}


