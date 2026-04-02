package cn.andrew.digitalhealth.data.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * 1. 涓婁紶鎶ュ憡鍚庣殑鍝嶅簲
 * 瀵瑰簲鍚庣 uploadReport 鏂规硶杩斿洖鐨?Map
 */
data class OcrResponse(
    val code: Int,
    val msg: String,
    // 鍚庣杩斿洖鐨勬槸 reportId, status, imageCount
    val data: UploadResult?
)

data class UploadResult(
    val reportId: Long,
    val status: String,
    val imageCount: Int
)

/**
 * 2. 妗ｆ鍒楄〃鐨勬€诲搷搴旂粨鏋?
 */
data class ArchiveListResponse(
    val code: Int,
    val msg: String,
    // 銆愪慨鏀广€戝垹鎺?@SerializedName("token")锛屽悗绔唬鐮侀噷瀹氫箟鐨勯敭鍚嶅氨鏄?data
    val data: List<ArchiveItem>?
)

/**
 * 3. 鍗曚釜妗ｆ鍗＄墖鐨勬暟鎹ā鍨?(瀵瑰簲鍚庣鐨?ReportItem)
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
    // 銆愭柊澧炪€戣繖涓瓧娈靛彧鍦ㄨ鎯呮帴鍙ｈ繑鍥烇紝鍒楄〃鍙兘涓簄ull
    val structuredData: String? = null
)

data class ArchiveDetailResponse(
    val code: Int,
    val msg: String,
    val data: ArchiveItem?  // 澶嶇敤 ArchiveItem锛屽洜涓哄瓧娈典竴鑷?
)

/**
 * 4. AI 鍒嗘瀽鍝嶅簲
 */
data class AiAnalysisResponse(
    val code: Int,
    @SerializedName("msg") val message: String, // 鍚庣缁熶竴鐢?msg
    @SerializedName("data") val analysisResult: String? // 閫氬父 AI 缁撴灉涔熶細鏀惧湪 data 閲?
)

data class UploadTask(
    val id: String = UUID.randomUUID().toString(),
    val memberName: String,
    val isUploading: Boolean = true,
    val isError: Boolean = false,
    val errorMsg: String? = null
)

