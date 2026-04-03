package cn.andrew.digitalhealth.data.model

data class OrganResponse(
    val categories: List<CategoryData> = emptyList()
)

data class CategoryData(
    val typeName: String,
    val status: String,
    // 接收后端返回的 Object 列表，实质上是 Map
    val findings: List<Any> = emptyList()
)

// UI 渲染使用的完整数据类型
data class FindingData(
    val organName: String,      // 器官名
    val overallAssessment: String, // 评价
    val summaryText: String,    // 健康总结
    val medicalHistory: String, // 历史记录
    val relatedReports: List<String>, // 相关报告
    val recommendations: String, // 日常建议
    val date: String,           // 日期
    val abnormal: Boolean       // 是否异常
)

