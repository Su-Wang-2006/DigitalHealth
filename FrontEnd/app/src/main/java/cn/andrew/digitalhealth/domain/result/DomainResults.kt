package cn.andrew.digitalhealth.domain.result

import cn.andrew.digitalhealth.domain.entity.Member

data class LoginResult(
    val code: Int,
    val msg: String,
    val token: String?
)

data class RegisterResult(
    val code: Int,
    val msg: String,
    val userId: String?
)

data class MemberCreationResult(
    val code: Int,
    val msg: String,
    val member: Member?
)

data class UploadArchiveResult(
    val code: Int,
    val msg: String,
    val reportId: Long?,
    val status: String?,
    val imageCount: Int?
)

data class ChatReplyResult(
    val code: Int,
    val message: String,
    val sessionId: String?,
    val reply: String?,
    val reportType: String?,
    val imageUrl: String?
)

data class ChatVoiceResult(
    val code: Int,
    val message: String,
    val sessionId: String?,
    val transcript: String?,
    val reply: String?,
    val duration: Int?,
    val audioUrl: String?
)
