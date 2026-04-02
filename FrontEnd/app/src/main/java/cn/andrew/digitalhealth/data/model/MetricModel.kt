package cn.andrew.digitalhealth.data.model

data class MetricItem(
    val title: String,
    val unit: String,
    val values: List<MetricValue>
)

data class MetricValue(
    val label: String,
    val value: String
)

data class EditCategory(
    val id: String,
    val name: String,
    val items: List<EditMetricItem>
)

data class EditMetricItem(
    val id: String,
    val name: String,
    val isSelected: Boolean
)


