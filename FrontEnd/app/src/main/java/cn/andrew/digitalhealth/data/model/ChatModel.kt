package cn.andrew.digitalhealth.data.model

import com.google.gson.annotations.SerializedName

data class ChatTextRequest(
    val sessionId: String,
    val message: String
)

data class ChatVoiceRequest(
    val sessionId: String,
    val transcript: String
)

data class ChatBaseResponse<T>(
    val code: Int,
    val message: String,
    val data: T?
)

data class ChatReplyData(
    val sessionId: String,
    val reply: String,
    val reportType: String? = null,
    val imageUrl: String? = null
)

data class ChatVoiceResponse(
    val code: Int,
    val message: String,
    val data: ChatVoiceData?
)

data class ChatVoiceData(
    val sessionId: String,
    val transcript: String?,
    val reply: String,
    val duration: Int?,
    val audioUrl: String?
)

data class ChatSessionSummary(
    val id: String,
    val title: String,
    val lastMessage: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ChatRemoteSessionItem(
    val sessionId: String,
    val title: String,
    val lastMessage: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ChatRemoteMessageItem(
    val id: String,
    val text: String,
    @SerializedName(value = "isUser", alternate = ["user"])
    val isUser: Boolean,
    val imageUrl: String? = null,
    @SerializedName(value = "isImage", alternate = ["image"])
    val isImage: Boolean = false,
    @SerializedName(value = "isVoice", alternate = ["voice"])
    val isVoice: Boolean = false,
    val voiceDuration: Int = 0,
    val voiceFilePath: String? = null,
    val createdAt: Long
)

data class ChatSessionsPayload(
    val sessions: List<ChatRemoteSessionItem> = emptyList()
)

data class ChatMessagesPayload(
    val messages: List<ChatRemoteMessageItem> = emptyList()
)
