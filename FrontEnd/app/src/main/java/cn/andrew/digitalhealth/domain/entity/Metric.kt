package cn.andrew.digitalhealth.domain.entity

data class Metric(
    val title: String,
    val unit: String,
    val values: List<MetricValue>
)

data class MetricValue(
    val label: String,
    val value: String
)
