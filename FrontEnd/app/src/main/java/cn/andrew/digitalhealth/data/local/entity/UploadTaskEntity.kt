package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "upload_tasks")
data class UploadTaskEntity(
    @PrimaryKey
    val id: String,
    val memberName: String,
    val isUploading: Boolean,
    val isError: Boolean,
    val errorMsg: String?,
    val createdAt: Long
)
