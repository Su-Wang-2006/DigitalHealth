package cn.andrew.digitalhealth.presentation.model

import android.net.Uri

data class MemberItem(
    val id: Long,
    val name: String,
    val birthday: String,
    val gender: String,
    val avatarUrl: String?
)

data class CreateMemberResponse(
    val code: Int,
    val msg: String,
    val data: MemberItem?
)

data class ArchiveItem(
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

data class UploadTask(
    val id: String,
    val memberName: String,
    val isUploading: Boolean = true,
    val isError: Boolean = false,
    val errorMsg: String? = null
)

data class ArchiveFile(
    val uri: Uri,
    val isPdf: Boolean = false
)

data class MetricValue(
    val label: String,
    val value: String
)

data class MetricItem(
    val title: String,
    val unit: String,
    val values: List<MetricValue>
)

data class EditMetricItem(
    val id: String,
    val name: String,
    val isSelected: Boolean
)

data class EditCategory(
    val id: String,
    val name: String,
    val items: List<EditMetricItem>
)

data class ChatSessionSummary(
    val id: String,
    val title: String,
    val lastMessage: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class MetricsResponse(
    val code: Int,
    val msg: String?,
    val data: MetricsData?
)

data class MetricsData(
    val items: List<MetricItemDto>?
)

data class MetricItemDto(
    val metricName: String,
    val unit: String?,
    val values: List<MetricValueDto>?
)

data class MetricValueDto(
    val value: String?,
    val time: String?
)
