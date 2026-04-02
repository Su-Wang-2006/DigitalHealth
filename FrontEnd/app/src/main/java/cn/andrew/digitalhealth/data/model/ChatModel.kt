package cn.andrew.digitalhealth.data.model

// --- 请求参数模型 ---
data class ChatTextRequest(
    val sessionId: String,
    val message: String
)

data class ChatVoiceRequest(
    val sessionId: String,
    val transcript: String
)

// --- 响应结果模型 ---
// 你的后端 ApiResponse 对应这个基础结构
data class ChatBaseResponse<T>(
    val code: Int,
    val message: String,
    val data: T?
)

data class ChatReplyData(
    val sessionId: String,
    val reply: String,
    val reportType: String? = null,
    val imageUrl: String? = null  // 添加这个字段来接收图片URL
)

data class ChatVoiceResponse(
    val code: Int,
    val message: String,
    val data: ChatVoiceData?
)

data class ChatVoiceData(
    val sessionId: String,
    val transcript: String?,      // 语音识别文字
    val reply: String,          // AI回复
    val duration: Int?          // 语音时长（秒）
)