package cn.andrew.digitalhealth.data.model

data class OrganResponse(
    val categories: List<CategoryData> = emptyList()
)

data class CategoryData(
    val typeName: String,
    val status: String,
    // 鎺ユ敹鍚庣杩斿洖鐨?Object 鍒楄〃锛堝疄璐ㄦ槸 Map锛?
    val findings: List<Any> = emptyList()
)

// UI 娓叉煋浣跨敤鐨勫畬鏁存暟鎹被
data class FindingData(
    val organName: String,      // 鍣ㄥ畼鍚?
    val overallAssessment: String, // 璇勪环
    val summaryText: String,    // 鍋ュ悍鎬荤粨
    val medicalHistory: String, // 鍘嗗彶璁板綍
    val relatedReports: List<String>, // 鐩稿叧鎶ュ憡
    val recommendations: String, // 鏃ュ父寤鸿
    val date: String,           // 鏃ユ湡
    val abnormal: Boolean       // 鏄惁寮傚父
)

