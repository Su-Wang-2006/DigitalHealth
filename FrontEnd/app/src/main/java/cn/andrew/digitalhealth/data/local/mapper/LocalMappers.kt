package cn.andrew.digitalhealth.data.local.mapper

import cn.andrew.digitalhealth.data.local.entity.MetricRecordEntity
import cn.andrew.digitalhealth.data.model.MetricItemDto
import cn.andrew.digitalhealth.data.model.MetricValueDto

fun List<MetricItemDto>.toEntities(memberId: Long): List<MetricRecordEntity> {
    return flatMap { item ->
        item.values.orEmpty().map { value ->
            MetricRecordEntity(
                memberId = memberId,
                metricName = item.metricName,
                unit = item.unit,
                value = value.value,
                time = value.time
            )
        }
    }
}

fun List<MetricRecordEntity>.toMetricItemDtos(): List<MetricItemDto> {
    return groupBy { it.metricName }
        .map { (metricName, records) ->
            MetricItemDto(
                metricName = metricName,
                unit = records.firstOrNull()?.unit,
                values = records
                    .sortedWith(
                        compareByDescending<MetricRecordEntity> { it.time.orEmpty() }
                            .thenByDescending { it.localId }
                    )
                    .map { record ->
                        MetricValueDto(
                            value = record.value,
                            time = record.time
                        )
                    }
            )
        }
        .sortedBy { it.metricName }
}
