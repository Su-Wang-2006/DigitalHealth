package cn.andrew.digitalhealth.data.repository

import cn.andrew.digitalhealth.data.datasource.local.MetricLocalDataSource
import cn.andrew.digitalhealth.data.datasource.local.MetricPreferenceLocalDataSource
import cn.andrew.digitalhealth.data.datasource.remote.MetricRemoteDataSource
import cn.andrew.digitalhealth.data.local.entity.MetricPreferenceEntity
import cn.andrew.digitalhealth.data.local.mapper.toEntities
import cn.andrew.digitalhealth.data.local.mapper.toMetricItemDtos
import cn.andrew.digitalhealth.data.mapper.toDomain
import cn.andrew.digitalhealth.data.model.ManualMetricRequest
import cn.andrew.digitalhealth.domain.entity.Metric
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceCategory
import cn.andrew.digitalhealth.domain.entity.MetricPreferenceItem
import cn.andrew.digitalhealth.domain.repository.MetricRepository as MetricRepositoryContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MetricRepository @Inject constructor(
    private val remoteDataSource: MetricRemoteDataSource,
    private val localDataSource: MetricLocalDataSource,
    private val metricPreferenceLocalDataSource: MetricPreferenceLocalDataSource
) : MetricRepositoryContract {

    override fun observeMemberMetrics(memberId: Long): Flow<List<Metric>> {
        return localDataSource.observeByMember(memberId).map { records ->
            records.toMetricItemDtos().map { it.toDomain() }
        }
    }

    override suspend fun fetchMemberMetrics(memberId: Long, limit: Int): List<Metric> {
        return try {
            val response = remoteDataSource.getMemberMetrics(memberId, limit)
            if (response.code == 200) {
                val items = response.data?.items.orEmpty()
                localDataSource.clearByMember(memberId)
                val entities = items.toEntities(memberId)
                if (entities.isNotEmpty()) {
                    localDataSource.insertAll(entities)
                }
                items.map { it.toDomain() }
            } else {
                localDataSource.getByMember(memberId).toMetricItemDtos().map { it.toDomain() }
            }
        } catch (_: Exception) {
            localDataSource.getByMember(memberId).toMetricItemDtos().map { it.toDomain() }
        }
    }

    override suspend fun addManualMetric(
        memberId: Long,
        metricName: String,
        metricValue: String,
        metricUnit: String?
    ) {
        val response = remoteDataSource.addManualMetric(
            ManualMetricRequest(
                memberId = memberId,
                metricName = metricName,
                metricValue = metricValue,
                metricUnit = metricUnit
            )
        )
        if (response.code != 200) {
            throw IllegalStateException(response.message ?: response.msg ?: "手动录入失败")
        }
    }

    override suspend fun addManualBloodPressure(
        memberId: Long,
        systolicValue: String,
        diastolicValue: String
    ) {
        val response = remoteDataSource.addManualMetric(
            ManualMetricRequest(
                memberId = memberId,
                metricName = "血压",
                metricUnit = "mmHg",
                systolicValue = systolicValue,
                diastolicValue = diastolicValue
            )
        )
        if (response.code != 200) {
            throw IllegalStateException(response.message ?: response.msg ?: "手动录入失败")
        }
    }

    override suspend fun getMetricPreferences(): List<MetricPreferenceCategory> {
        return metricPreferenceLocalDataSource.getAll().toDomainCategories()
    }

    override suspend fun saveMetricPreferences(categories: List<MetricPreferenceCategory>) {
        metricPreferenceLocalDataSource.replaceAll(categories.toEntities())
    }
}

private fun List<MetricPreferenceEntity>.toDomainCategories(): List<MetricPreferenceCategory> {
    return groupBy { it.categoryId }
        .toList()
        .sortedBy { (_, items) -> items.minOfOrNull { it.categoryOrder } ?: Int.MAX_VALUE }
        .map { (categoryId, items) ->
            val sortedItems = items.sortedBy { it.itemOrder }
            MetricPreferenceCategory(
                id = categoryId,
                name = sortedItems.firstOrNull()?.categoryName.orEmpty(),
                items = sortedItems.map { item ->
                    MetricPreferenceItem(
                        id = item.id,
                        name = item.itemName,
                        isSelected = item.isSelected
                    )
                }
            )
        }
}

private fun List<MetricPreferenceCategory>.toEntities(): List<MetricPreferenceEntity> {
    return flatMapIndexed { categoryIndex, category ->
        category.items.mapIndexed { itemIndex, item ->
            MetricPreferenceEntity(
                id = item.id,
                categoryId = category.id,
                categoryName = category.name,
                itemName = item.name,
                isSelected = item.isSelected,
                categoryOrder = categoryIndex,
                itemOrder = itemIndex
            )
        }
    }
}
