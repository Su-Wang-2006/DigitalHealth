package cn.andrew.digitalhealth.domain.entity

data class ChatSession(
    val id: String,
    val title: String,
    val lastMessage: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val imageUrl: String? = null,
    val isImage: Boolean = false,
    val isVoice: Boolean = false,
    val voiceDuration: Int = 0,
    val voiceFilePath: String? = null,
    val isPlaying: Boolean = false,
    val playProgress: Float = 0f,
    val createdAt: Long = System.currentTimeMillis()
)
