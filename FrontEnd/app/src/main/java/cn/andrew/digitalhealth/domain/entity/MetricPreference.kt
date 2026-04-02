package cn.andrew.digitalhealth.domain.entity

data class MetricPreferenceCategory(
    val id: String,
    val name: String,
    val items: List<MetricPreferenceItem>
)

data class MetricPreferenceItem(
    val id: String,
    val name: String,
    val isSelected: Boolean
)
