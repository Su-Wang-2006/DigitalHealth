package cn.andrew.digitalhealth.data.model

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

data class ManualMetricRequest(
    val memberId: Long,
    val metricName: String,
    val metricValue: String? = null,
    val metricUnit: String? = null,
    val systolicValue: String? = null,
    val diastolicValue: String? = null
)

data class ManualMetricResponse(
    val code: Int,
    val msg: String?,
    val message: String?,
    val data: Any?
)
