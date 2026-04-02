package cn.andrew.digitalhealth.presentation.view.metric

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


