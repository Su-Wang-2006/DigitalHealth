package cn.andrew.digitalhealth.data.model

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
    val duration: Int?
)

data class ChatSessionSummary(
    val id: String,
    val title: String,
    val lastMessage: String,
    val createdAt: Long,
    val updatedAt: Long
)


