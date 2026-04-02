package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "archives",
    indices = [
        Index(value = ["memberId"]),
        Index(value = ["reportDate"]),
    ]
)
data class ArchiveEntity(
    @PrimaryKey
    val id: Long,
    val memberId: Long,
    val reportType: String?,
    val reportDate: String?,
    val fileName: String?,
    val filePath: String?,
    val hospitalName: String?,
    val department: String?,
    val diagnosis: String?,
    val status: String?,
    val aiSummary: String?,
    val uploadTime: String?,
    val structuredData: String?
)


