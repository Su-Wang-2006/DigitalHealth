package cn.andrew.digitalhealth.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * 1. 上传报告后的响应
 * 对应后端 `uploadReport` 方法返回的 Map
 */
data class OcrResponse(
    val code: Int,
    val msg: String,
    // 后端返回的是 reportId、status、imageCount
    val data: UploadResult?
)

data class UploadResult(
    val reportId: Long,
    val status: String,
    val imageCount: Int
)

/**
 * 2. 档案列表的总响应结构
 */
data class ArchiveListResponse(
    val code: Int,
    val msg: String,
    // 后端字段名就是 data，这里不再额外映射
    val data: List<ArchiveItem>?
)

/**
 * 3. 单个档案卡片的数据模型，对应后端的 ReportItem
 */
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
    // 该字段只会在详情接口返回，列表接口里可能为 null
    val structuredData: String? = null
)

data class ArchiveDetailResponse(
    val code: Int,
    val msg: String,
    val data: ArchiveItem?  // 复用 ArchiveItem，因为字段一致
)

/**
 * 4. AI 分析响应
 */
data class AiAnalysisResponse(
    val code: Int,
    @SerializedName("msg") val message: String, // 后端统一使用 msg
    @SerializedName("data") val analysisResult: String? // AI 结果通常也放在 data 中
)

data class UploadTask(
    val id: String = UUID.randomUUID().toString(),
    val memberName: String,
    val isUploading: Boolean = true,
    val isError: Boolean = false,
    val errorMsg: String? = null
)

