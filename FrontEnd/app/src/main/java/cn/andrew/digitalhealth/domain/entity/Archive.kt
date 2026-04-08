package cn.andrew.digitalhealth.domain.entity

data class Archive(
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
    val processingStage: String? = null,
    val structuredReady: Boolean = false,
    val aiSummaryReady: Boolean = false,
    val portraitReady: Boolean = false,
    val isCompleted: Boolean = false,
    val structuredData: String? = null
)
