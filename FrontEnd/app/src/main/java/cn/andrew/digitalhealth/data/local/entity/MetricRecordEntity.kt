package cn.andrew.digitalhealth.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "metric_records",
    indices = [
        Index(value = ["memberId"]),
        Index(value = ["metricName"]),
        Index(value = ["memberId", "metricName"]),
    ]
)
data class MetricRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,
    val memberId: Long,
    val metricName: String,
    val unit: String?,
    val value: String?,
    val time: String?
)


