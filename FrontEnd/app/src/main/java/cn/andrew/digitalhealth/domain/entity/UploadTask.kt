package cn.andrew.digitalhealth.domain.entity

data class UploadTask(
    val id: String,
    val memberName: String,
    val isUploading: Boolean,
    val isError: Boolean,
    val errorMsg: String?,
    val createdAt: Long
)
