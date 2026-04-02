package cn.andrew.digitalhealth.data.datasource.remote

import cn.andrew.digitalhealth.data.datasource.remote.api.ApiService
import cn.andrew.digitalhealth.data.model.ChatBaseResponse
import cn.andrew.digitalhealth.data.model.ChatReplyData
import cn.andrew.digitalhealth.data.model.ChatTextRequest
import cn.andrew.digitalhealth.data.model.ChatVoiceResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import javax.inject.Inject

class ChatRemoteDataSource @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun sendTextMessage(request: ChatTextRequest): ChatBaseResponse<ChatReplyData> =
        apiService.sendChatText(request)

    suspend fun sendVoiceFile(sessionId: RequestBody, file: MultipartBody.Part): ChatVoiceResponse =
        apiService.sendChatVoiceFile(sessionId, file)

    suspend fun sendPhoto(
        sessionId: RequestBody,
        reportType: RequestBody,
        file: MultipartBody.Part
    ): ChatBaseResponse<ChatReplyData> = apiService.sendChatPhoto(sessionId, reportType, file)
}
