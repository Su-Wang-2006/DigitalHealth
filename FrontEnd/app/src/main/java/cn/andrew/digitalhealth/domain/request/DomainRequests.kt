package cn.andrew.digitalhealth.domain.request

data class FilePayload(
    val partName: String,
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray
)

data class CreateMemberCommand(
    val name: String,
    val birthday: String,
    val gender: String,
    val avatar: FilePayload? = null
)

data class UploadArchiveCommand(
    val memberId: Long,
    val reportType: String,
    val reportDate: String,
    val files: List<FilePayload>
)

data class ChatTextCommand(
    val sessionId: String,
    val message: String
)

data class ChatVoiceFileCommand(
    val sessionId: String,
    val duration: Int,
    val file: FilePayload
)

data class ChatPhotoCommand(
    val sessionId: String,
    val reportType: String,
    val file: FilePayload
)
