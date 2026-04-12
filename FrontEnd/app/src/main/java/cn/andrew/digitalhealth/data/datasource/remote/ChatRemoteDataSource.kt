package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatMessagesPayload
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatSessionsPayload
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

class ChatRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun sendTextMessage(sessionId: String, message: String): ChatBaseResponse<ChatReplyData> =
        apiService.sendChatText(ChatTextRequest(sessionId = sessionId, message = message))

    suspend fun sendVoiceFile(
        sessionId: RequestBody,
        duration: RequestBody,
        file: MultipartBody.Part
    ): ChatVoiceResponse = apiService.sendChatVoiceFile(sessionId, duration, file)

    suspend fun sendPhoto(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData> = apiService.sendChatPhoto(sessionId, reportType, file)

    suspend fun getSessions(): ChatBaseResponse<ChatSessionsPayload> = apiService.getChatSessions()

    suspend fun getMessages(sessionId: String): ChatBaseResponse<ChatMessagesPayload> =
        apiService.getChatMessages(sessionId)
}
