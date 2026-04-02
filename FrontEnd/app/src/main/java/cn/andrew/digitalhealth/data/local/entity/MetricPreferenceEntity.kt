package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "metric_preferences")
data class MetricPreferenceEntity(
    @PrimaryKey
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val itemName: String,
    val isSelected: Boolean,
    val categoryOrder: Int,
    val itemOrder: Int
)
