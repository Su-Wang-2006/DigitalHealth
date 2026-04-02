package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chat_messages",
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["createdAt"]),
    ]
)
data class ChatMessageEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val text: String,
    val isUser: Boolean,
    val imageUrl: String?,
    val isImage: Boolean,
    val isVoice: Boolean,
    val voiceDuration: Int,
    val voiceFilePath: String?,
    val createdAt: Long
)


